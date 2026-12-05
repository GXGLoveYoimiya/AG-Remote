package com.local.agremote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/** 把相机/相册/文件选出来的东西读成附件。照片会缩到长边 2048 再转 JPEG，免得传得太慢。 */
object Attachments {
    private const val LARGE_FILE_BYTES = 16L * 1024 * 1024
    private val uploadSeq = java.util.concurrent.atomic.AtomicInteger(0)

    fun cameraUri(ctx: Context): Uri {
        val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
        val f = File(dir, "photo_${System.currentTimeMillis()}.jpg")
        return androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
    }

    /** 读取 Uri 显示的文件名（供附件读取和分享弹窗共用）。 */
    fun displayName(ctx: Context, uri: Uri): String {
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
        runCatching {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) {
                    val v = c.getString(0)
                    if (!v.isNullOrBlank()) name = v
                }
            }
        }
        return name.ifBlank { "file" }
    }

    /** 启动时清理缓存里超过 1 天的旧上传临时文件。 */
    fun cleanOldUploads(ctx: Context) {
        runCatching {
            val dir = File(ctx.cacheDir, "uploads")
            if (!dir.exists()) return
            val cutoff = System.currentTimeMillis() - 24L * 60 * 60 * 1000
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.lastModified() < cutoff) f.delete()
            }
        }
    }

    private fun querySize(ctx: Context, uri: Uri): Long? = runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0).takeIf { it > 0L } else null
        }
    }.getOrNull()

    /** 用 64KB 缓冲把 Uri 流式复制到 cacheDir/uploads/ 下的新文件，不整份读进内存。 */
    private fun copyUriToUploadCache(ctx: Context, uri: Uri, name: String): File {
        val dir = File(ctx.cacheDir, "uploads").apply { mkdirs() }
        val rawSafe = name.replace(Regex("[\\\\/:*?\"<>|\\x00-\\x1f]"), "_").ifBlank { "file" }
        val safe = if (rawSafe.length > 100) {
            val dot = rawSafe.lastIndexOf('.')
            val ext = if (dot > 0 && rawSafe.length - dot <= 16) rawSafe.substring(dot) else ""
            rawSafe.take(100 - ext.length) + ext
        } else rawSafe
        val dest = File(dir, "${System.currentTimeMillis()}_${uploadSeq.incrementAndGet()}_$safe")
        try {
            val buf = ByteArray(64 * 1024)
            val ins = ctx.contentResolver.openInputStream(uri) ?: throw IllegalStateException("读不到这个文件")
            ins.use { i ->
                dest.outputStream().use { o ->
                    while (true) {
                        val n = i.read(buf)
                        if (n < 0) break
                        o.write(buf, 0, n)
                    }
                }
            }
            return dest
        } catch (t: Throwable) {
            runCatching { dest.delete() }
            throw t
        }
    }

    suspend fun load(ctx: Context, uri: Uri): Attachment = withContext(Dispatchers.IO) {
        try {
            val cr = ctx.contentResolver
            val name = displayName(ctx, uri)
            val mime = (cr.getType(uri) ?: guessMime(name)).ifBlank { guessMime(name) }
            // 非 GIF 图片会压缩成 JPEG，和 <= 16MB 的文件一样走内存方式；大于 16MB 或查不到大小的非图片走流式缓存
            val isCompressibleImage = mime.startsWith("image/") && mime != "image/gif"
            if (isCompressibleImage) {
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: throw IllegalStateException("读不到这个文件")
                return@withContext loadBytes(name, mime, bytes, ctx, uri)
            }
            val knownSize = querySize(ctx, uri)
            if (knownSize != null && knownSize <= LARGE_FILE_BYTES) {
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: throw IllegalStateException("读不到这个文件")
                return@withContext loadBytes(name, mime, bytes, ctx, uri)
            }
            val cached = copyUriToUploadCache(ctx, uri, name)
            val actualSize = cached.length()
            if (actualSize <= LARGE_FILE_BYTES) {
                val bytes = try {
                    cached.readBytes()
                } finally {
                    runCatching { cached.delete() }
                }
                return@withContext loadBytes(name, mime, bytes, ctx, uri)
            }
            val thumb = if (mime.startsWith("video/")) {
                videoThumbFromFile(cached) ?: videoThumbFromUri(ctx, uri)
            } else null
            Attachment(name, mime, "", actualSize, thumb, localFile = cached)
        } catch (e: OutOfMemoryError) {
            throw IllegalStateException("文件太大，手机内存放不下", e)
        }
    }

    suspend fun loadBytes(name: String, mime: String, bytes: ByteArray, ctx: Context? = null, uri: Uri? = null): Attachment =
        withContext(Dispatchers.IO) {
            try {
                val safeName = name.ifBlank { "pasted_${System.currentTimeMillis()}.png" }
                val safeMime = mime.ifBlank { guessMime(safeName) }
                if (safeMime.startsWith("image/") && safeMime != "image/gif") {
                    val full = decodeScaled(bytes, 2048) ?: throw IllegalStateException("图片打不开")
                    val out = ByteArrayOutputStream()
                    full.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    val jpg = out.toByteArray()
                    val thumb = Bitmap.createScaledBitmap(full, 160, (160f * full.height / full.width).toInt().coerceAtLeast(1), true)
                    val n = if (safeName.contains('.')) safeName.substringBeforeLast('.') + ".jpg" else "$safeName.jpg"
                    Attachment(n, "image/jpeg", Base64.encodeToString(jpg, Base64.NO_WRAP), jpg.size.toLong(), thumb)
                } else {
                    val thumb = if (safeMime.startsWith("video/") && ctx != null && uri != null) videoThumbFromUri(ctx, uri) else null
                    Attachment(safeName, safeMime, Base64.encodeToString(bytes, Base64.NO_WRAP), bytes.size.toLong(), thumb)
                }
            } catch (e: OutOfMemoryError) {
                throw IllegalStateException("文件太大，手机内存放不下", e)
            }
        }

    private fun videoThumbFromUri(ctx: Context, uri: Uri): Bitmap? = runCatching {
        val mmr = android.media.MediaMetadataRetriever()
        try {
            mmr.setDataSource(ctx, uri)
            val frame = mmr.getFrameAtTime(0) ?: mmr.frameAtTime ?: return null
            scaleThumb(frame, 240)
        } finally { runCatching { mmr.release() } }
    }.getOrNull()

    fun videoThumbFromFile(f: File): Bitmap? = runCatching {
        val mmr = android.media.MediaMetadataRetriever()
        try {
            mmr.setDataSource(f.absolutePath)
            val frame = mmr.getFrameAtTime(0) ?: mmr.frameAtTime ?: return null
            scaleThumb(frame, 240)
        } finally { runCatching { mmr.release() } }
    }.getOrNull()

    private fun scaleThumb(bmp: Bitmap, maxSide: Int): Bitmap {
        val side = maxOf(bmp.width, bmp.height).coerceAtLeast(1)
        if (side <= maxSide) return bmp
        val k = maxSide.toFloat() / side
        return Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt().coerceAtLeast(1), (bmp.height * k).toInt().coerceAtLeast(1), true)
    }

    private fun decodeScaled(bytes: ByteArray, maxSide: Int): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        var sample = 1
        while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val side = maxOf(bmp.width, bmp.height)
        if (side <= maxSide) return bmp
        val k = maxSide.toFloat() / side
        return Bitmap.createScaledBitmap(bmp, (bmp.width * k).toInt(), (bmp.height * k).toInt(), true)
    }

    fun mimeOf(name: String) = guessMime(name)

    private fun guessMime(name: String) = when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"; "jpg", "jpeg" -> "image/jpeg"; "webp" -> "image/webp"; "gif" -> "image/gif"
        "pdf" -> "application/pdf"; "txt", "log" -> "text/plain"; "md" -> "text/markdown"; "json" -> "application/json"
        "csv" -> "text/csv"; "html", "htm" -> "text/html"; "zip" -> "application/zip"; "apk" -> "application/vnd.android.package-archive"
        "markdown" -> "text/markdown"; "bmp" -> "image/bmp"
        "mp4", "m4v" -> "video/mp4"; "mov" -> "video/quicktime"; "webm" -> "video/webm"; "mkv" -> "video/x-matroska"; "3gp" -> "video/3gpp"
        "mp3" -> "audio/mpeg"; "wav" -> "audio/wav"
        "kt", "kts", "java", "py", "js", "mjs", "ts", "c", "cpp", "h", "go", "rs", "sh", "ps1", "bat", "cmd", "css", "ini",
        "toml", "yaml", "yml", "xml", "gradle" -> "text/plain"
        else -> "application/octet-stream"
    }
}
