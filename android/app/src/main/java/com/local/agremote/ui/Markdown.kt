package com.local.agremote.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.AbsoluteSizeSpan
import android.text.style.RelativeSizeSpan
import android.text.style.ReplacementSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import android.util.TypedValue
import android.widget.TextView
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.withLink
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonVisitor
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.layout.onSizeChanged
import org.commonmark.node.Code
import org.commonmark.node.HtmlInline
import org.commonmark.node.Link
import org.commonmark.node.Node
import kotlin.math.ceil

internal sealed interface MdSeg {
    data class Prose(val text: String) : MdSeg
    data class Code(val lang: String, val code: String) : MdSeg
    /** 表格：aligns 每列 'l' / 'c' / 'r' */
    data class Table(val header: List<String>, val aligns: List<Char>, val rows: List<List<String>>) : MdSeg
}

/** 拆表格的一行：去掉首尾的 |，按没转义的 | 分格 */
private fun tableCells(line: String): List<String> {
    var t = line.trim()
    if (t.startsWith("|")) t = t.substring(1)
    if (t.endsWith("|") && !t.endsWith("\\|")) t = t.dropLast(1)
    val out = ArrayList<String>(); val cur = StringBuilder(); var code = false
    var i = 0
    while (i < t.length) {
        val c = t[i]
        when {
            c == '\\' && i + 1 < t.length && t[i + 1] == '|' -> { cur.append('|'); i++ }
            c == '`' -> { code = !code; cur.append(c) }
            c == '|' && !code -> { out += cur.toString().trim(); cur.setLength(0) }
            else -> cur.append(c)
        }
        i++
    }
    out += cur.toString().trim()
    return out
}

private val tableDelim = Regex("^\\s*\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)*\\|?\\s*$")

/** 把正文里的 GFM 表格拆出来（表格前后的正文照旧交给 Markwon） */
internal fun splitTables(text: String): List<MdSeg> {
    if (!text.contains('|')) return listOf(MdSeg.Prose(text))
    val lines = text.split('\n')
    val out = ArrayList<MdSeg>(); val buf = ArrayList<String>()
    fun flush() { val p = buf.joinToString("\n").trim('\n'); if (p.isNotBlank()) out += MdSeg.Prose(p); buf.clear() }
    var i = 0
    while (i < lines.size) {
        val head = lines[i]
        if (i + 1 < lines.size && head.contains('|') && tableDelim.matches(lines[i + 1])) {
            val h0 = tableCells(head); val d = tableCells(lines[i + 1])
            if (h0.isNotEmpty()) {
                val raw = ArrayList<List<String>>()
                var j = i + 2
                while (j < lines.size && lines[j].isNotBlank() && lines[j].contains('|')) { raw += tableCells(lines[j]); j++ }
                // 模型常写错列数（比如表头漏了“序号”那一列）：列数按最多的那行算，缺的表头补空格。
                // 每行第一格都是题号之类的短编号时，漏的多半是最前面那列，空表头补在最前面
                val n = maxOf(h0.size, d.size, raw.maxOfOrNull { it.size } ?: 0)
                val numbered = raw.isNotEmpty() && raw.all { r -> r.size == n && Regex("^[#\\d.\\-—–]{0,4}$").matches(r[0].trim()) }
                val h = if (h0.size < n && numbered) List(n - h0.size) { "" } + h0 else List(n) { h0.getOrElse(it) { "" } }
                val dd = if (d.size < n && numbered) List(n - d.size) { "---" } + d else List(n) { d.getOrElse(it) { "---" } }
                val aligns = dd.map { val x = it.trim(); when { x.startsWith(":") && x.endsWith(":") -> 'c'; x.endsWith(":") -> 'r'; else -> 'l' } }
                val rows = raw.map { r -> List(n) { r.getOrElse(it) { "" } } }
                flush(); out += MdSeg.Table(h, aligns, rows); i = j; continue
            }
        }
        buf += head; i++
    }
    flush()
    return out
}

/** 把围栏代码块拆出来单独渲染（带右上角复制按钮），其余正文仍交给 Markwon。 */
private fun splitMarkdown(text: String): List<MdSeg> =
    splitFences(text).flatMap { if (it is MdSeg.Prose) splitTables(it.text) else listOf(it) }

private fun splitFences(text: String): List<MdSeg> {
    if (!text.contains("```") && !text.contains("~~~")) return listOf(MdSeg.Prose(text))
    val out = ArrayList<MdSeg>()
    val lines = text.split('\n')
    val buf = StringBuilder()
    var fenceChar = ' '
    var fenceLen = 0
    var lang = ""
    fun flushProse() {
        val s = buf.toString().trim('\n')
        if (s.isNotBlank()) out.add(MdSeg.Prose(s))
        buf.setLength(0)
    }
    for (line in lines) {
        val trimmed = line.trimStart()
        if (fenceLen == 0) {
            val ch = trimmed.firstOrNull()
            if (ch == '`' || ch == '~') {
                var n = 0
                while (n < trimmed.length && trimmed[n] == ch) n++
                if (n >= 3) {
                    val info = trimmed.substring(n).trim()
                    if (ch != '`' || !info.contains('`')) {
                        flushProse()
                        fenceChar = ch
                        fenceLen = n
                        lang = info.substringBefore(' ').trim()
                        continue
                    }
                }
            }
            if (buf.isNotEmpty()) buf.append('\n')
            buf.append(line)
        } else {
            val isClose = trimmed.length >= fenceLen &&
                trimmed.takeWhile { it == fenceChar }.length >= fenceLen &&
                trimmed.dropWhile { it == fenceChar }.isBlank()
            if (isClose) {
                out.add(MdSeg.Code(lang, buf.toString()))
                buf.setLength(0)
                fenceLen = 0
                lang = ""
            } else {
                if (buf.isNotEmpty()) buf.append('\n')
                buf.append(line)
            }
        }
    }
    if (fenceLen > 0) {
        out.add(MdSeg.Code(lang, buf.toString()))
    } else {
        flushProse()
    }
    return out
}

/** 用原生 TextView 渲染 Markdown（Markwon），代码块单独渲染并带右上角复制按钮。 */
@Composable
fun Markdown(text: String, modifier: Modifier = Modifier, sizeSp: Float = 15.5f, onLink: ((String) -> Unit)? = null, color: androidx.compose.ui.graphics.Color? = null) {
    val segs = remember(text) { splitMarkdown(text) }
    if (segs.size == 1 && segs[0] is MdSeg.Prose) {
        MarkwonText((segs[0] as MdSeg.Prose).text, modifier, sizeSp, onLink, color)
        return
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        segs.forEach { seg ->
            when (seg) {
                is MdSeg.Prose -> MarkwonText(seg.text, Modifier.fillMaxWidth(), sizeSp, onLink, color)
                is MdSeg.Code -> CodeBlockCard(seg.lang, seg.code, onLink)
                is MdSeg.Table -> TableCard(seg, sizeSp, onLink)
            }
        }
    }
}

/** 单元格里的行内格式：粗体、斜体、行内代码、删除线、链接、<br> 换行 */
@Composable
private fun cellText(src: String, onLink: ((String) -> Unit)?): androidx.compose.ui.text.AnnotatedString {
    val ctx = LocalContext.current
    val linkColor = accentText(MaterialTheme.colorScheme.primary)
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val re = Regex("\\*\\*(.+?)\\*\\*|__(.+?)__|~~(.+?)~~|`([^`]+)`|\\[([^\\]]+)]\\(([^)\\s]+)[^)]*\\)|(?<![\\w*])\\*([^*]+)\\*(?!\\w)|<br\\s*/?>", RegexOption.IGNORE_CASE)
    return remember(src, linkColor, codeBg) {
        androidx.compose.ui.text.buildAnnotatedString {
            fun plain(t: String) = append(t.replace("\\*", "*").replace("\\_", "_"))
            // 粗体、删除线、链接、斜体里面还可能套着代码等格式（如 **季節（`きせつ`）**）：里面的文字再解析一遍
            fun inline(text: String) {
                var pos = 0
                for (m in re.findAll(text)) {
                    plain(text.substring(pos, m.range.first)); pos = m.range.last + 1
                    val g = m.groupValues
                    when {
                        g[1].isNotEmpty() || g[2].isNotEmpty() -> withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)) { inline(g[1].ifEmpty { g[2] }) }
                        g[3].isNotEmpty() -> withStyle(androidx.compose.ui.text.SpanStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)) { inline(g[3]) }
                        g[4].isNotEmpty() -> {
                            val st = length
                            withStyle(androidx.compose.ui.text.SpanStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)) { append(g[4]) }
                            addStringAnnotation(CODE_TAG, "", st, length)
                        }
                        g[5].isNotEmpty() -> {
                            val url = g[6]
                            withLink(androidx.compose.ui.text.LinkAnnotation.Clickable(url, androidx.compose.ui.text.TextLinkStyles(androidx.compose.ui.text.SpanStyle(color = linkColor))) {
                                if (onLink != null) onLink(url) else openWebLink(ctx, url)
                            }) { inline(g[5]) }
                        }
                        g[7].isNotEmpty() -> withStyle(androidx.compose.ui.text.SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) { inline(g[7]) }
                        else -> append('\n')
                    }
                }
                plain(text.substring(pos))
            }
            inline(src)
        }
    }
}

private const val CODE_TAG = "md-code"

/**
 * 表格单元格：行内代码画成圆角小胶囊（和正文一样），每一行单独画、上下留空隙，
 * 折行时不会和上下行的底色连成一块。
 */
@Composable
private fun TableCell(txt: androidx.compose.ui.text.AnnotatedString, style: androidx.compose.ui.text.TextStyle, header: Boolean,
                      align: androidx.compose.ui.text.style.TextAlign) {
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHighest
    var layout by remember(txt) { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val codes = remember(txt) { txt.getStringAnnotations(CODE_TAG, 0, txt.length) }
    Text(txt,
        Modifier.padding(horizontal = 12.dp, vertical = 8.dp).drawBehind {
            val l = layout ?: return@drawBehind
            val padX = 3.dp.toPx(); val padY = 1.dp.toPx(); val r = 5.dp.toPx()
            for (a in codes) {
                if (a.start >= a.end || a.end > l.layoutInput.text.length) continue
                val first = l.getLineForOffset(a.start); val last = l.getLineForOffset(a.end - 1)
                for (ln in first..last) {
                    val s0 = maxOf(a.start, l.getLineStart(ln)); val e0 = minOf(a.end, l.getLineEnd(ln, visibleEnd = true))
                    if (s0 >= e0) continue
                    val x1 = l.getHorizontalPosition(s0, true)
                    val x2 = if (e0 >= l.getLineEnd(ln, visibleEnd = true)) l.getLineRight(ln) else l.getHorizontalPosition(e0, true)
                    val left = minOf(x1, x2) - padX; val right = maxOf(x1, x2) + padX
                    // 胶囊高度按字号来，不按行高：上下行之间留出空隙
                    val base = l.getLineBaseline(ln)
                    val fs = style.fontSize.toPx()
                    val top = base - fs * 0.95f - padY; val bottom = base + fs * 0.25f + padY
                    drawRoundRect(codeBg, androidx.compose.ui.geometry.Offset(left, top),
                        androidx.compose.ui.geometry.Size(right - left, bottom - top), androidx.compose.ui.geometry.CornerRadius(r, r))
                }
            }
        },
        style = style,
        fontWeight = if (header) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
        textAlign = align,
        onTextLayout = { layout = it })
}

/** Markdown 表格：列宽按内容（太宽的列折行），整张表放不下时可以左右滑动；带边框和表头底色 */
@Composable
private fun TableCard(t: MdSeg.Table, sizeSp: Float, onLink: ((String) -> Unit)?) {
    val cs = MaterialTheme.colorScheme
    val line = cs.outlineVariant
    val headBg = cs.surfaceContainerHigh
    val shape = RoundedCornerShape(10.dp)
    val cols = t.header.size
    val all = listOf(t.header) + t.rows
    val texts = all.map { r -> r.map { cellText(it, onLink) } }
    val style = MaterialTheme.typography.bodyMedium.copy(
        fontSize = androidx.compose.ui.unit.TextUnit(sizeSp * 0.92f, androidx.compose.ui.unit.TextUnitType.Sp),
        lineHeight = androidx.compose.ui.unit.TextUnit(sizeSp * 0.92f * 1.8f, androidx.compose.ui.unit.TextUnitType.Sp))
    val grid = remember { object { var colX = IntArray(0); var rowY = IntArray(0) } }
    androidx.compose.foundation.text.selection.SelectionContainer {
        Box(Modifier.clip(shape).border(1.dp, line, shape).horizontalScroll(rememberScrollState())) {
            androidx.compose.ui.layout.Layout(
                modifier = Modifier.drawBehind {
                    if (grid.rowY.size > 1) drawRect(headBg, size = androidx.compose.ui.geometry.Size(size.width, grid.rowY[1].toFloat()))
                    val w = 1.dp.toPx()
                    for (k in 1 until grid.rowY.size - 1) drawLine(line, androidx.compose.ui.geometry.Offset(0f, grid.rowY[k].toFloat()), androidx.compose.ui.geometry.Offset(size.width, grid.rowY[k].toFloat()), w)
                    for (k in 1 until grid.colX.size - 1) drawLine(line, androidx.compose.ui.geometry.Offset(grid.colX[k].toFloat(), 0f), androidx.compose.ui.geometry.Offset(grid.colX[k].toFloat(), size.height), w)
                },
                content = {
                    texts.forEachIndexed { r, row ->
                        row.forEachIndexed { c, txt ->
                            TableCell(txt, style, r == 0,
                                when (t.aligns.getOrElse(c) { 'l' }) { 'c' -> androidx.compose.ui.text.style.TextAlign.Center; 'r' -> androidx.compose.ui.text.style.TextAlign.End; else -> androidx.compose.ui.text.style.TextAlign.Start })
                        }
                    }
                },
            ) { ms, _ ->
                val maxCol = 240.dp.roundToPx(); val minCol = 48.dp.roundToPx()
                val widths = IntArray(cols) { c -> (0 until all.size).maxOf { r -> ms[r * cols + c].maxIntrinsicWidth(Int.MAX_VALUE) }.coerceIn(minCol, maxCol) }
                val placeables = ms.mapIndexed { i, m -> m.measure(androidx.compose.ui.unit.Constraints.fixedWidth(widths[i % cols])) }
                val heights = IntArray(all.size) { r -> (0 until cols).maxOf { c -> placeables[r * cols + c].height } }
                grid.colX = IntArray(cols + 1).also { for (c in 0 until cols) it[c + 1] = it[c] + widths[c] }
                grid.rowY = IntArray(all.size + 1).also { for (r in all.indices) it[r + 1] = it[r] + heights[r] }
                layout(grid.colX[cols], grid.rowY[all.size]) {
                    placeables.forEachIndexed { i, p -> p.place(grid.colX[i % cols], grid.rowY[i / cols]) }
                }
            }
        }
    }
}

@Composable
private fun codeColors(): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // Claude 样式：顶栏 F0EFEB、正文 F3F4EF（深色模式用对应的深灰）
    return if (dark) androidx.compose.ui.graphics.Color(0xFF2B2A27) to androidx.compose.ui.graphics.Color(0xFF232320)
    else androidx.compose.ui.graphics.Color(0xFFF0EFEB) to androidx.compose.ui.graphics.Color(0xFFF3F4EF)
}

/** 对话列表的滚动状态：代码框切换“源码/预览”高度变化时用来补偿，避免倒序列表里内容往上跳。 */
val LocalChatListState = androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.foundation.lazy.LazyListState?> { null }

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun CodeBlockCard(lang: String, code: String, onLink: ((String) -> Unit)? = null) {
    val ctx = LocalContext.current
    val toastVm = LocalToastVm.current
    var copied by remember(code) { mutableStateOf(false) }
    val isMd = remember(lang) { lang.equals("markdown", true) || lang.equals("md", true) }
    var showSource by remember(code, isMd) { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    val (headBg, bodyBg) = codeColors()
    val label = lang.ifBlank { tr("代码") }
    LaunchedEffect(copied) { if (copied) { delay(1500); copied = false } }
    fun copyCode() {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        if (isMd && !showSource) {
            // 预览状态复制渲染后的内容：纯文本不带 Markdown 符号，支持富文本的地方粘贴为格式化文本
            val sp = Markwon.create(ctx).toMarkdown(code)
            val html = android.text.Html.toHtml(sp, android.text.Html.TO_HTML_PARAGRAPH_LINES_CONSECUTIVE)
            cm.setPrimaryClip(ClipData.newHtmlText("code", sp.toString().trimEnd(), html))
        } else cm.setPrimaryClip(ClipData.newPlainText("code", code))
        copied = true
        if (Build.VERSION.SDK_INT < 33) {
            if (toastVm != null) toastVm.showToast("已复制")
            else Toast.makeText(ctx, I18n.t("已复制"), Toast.LENGTH_SHORT).show()
        }
    }
    val lines = remember(code) { code.trimEnd('\n').split('\n') }
    val codeStyle = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = if (lang.isBlank()) FontFamily.Default else FontFamily.Monospace,
        fontSize = 15.sp, lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurface,
    )
    val iconTint = MaterialTheme.colorScheme.onSurface
    // 切换源码/预览：两种内容都预先测量好高度，切换时在同一帧按高度差滚动列表，
    // 代码框顶部停在原处，也不会先闪一帧被顶上去的画面（倒序列表默认会把它往上顶）
    val chatList = LocalChatListState.current
    val bodyH = remember { intArrayOf(0, 0) } // [预览高度, 源码高度]
    fun toggleSource() { showSource = !showSource }
    var fullSource by remember { mutableStateOf(false) } // 全屏里独立切换，不改对话里的代码框（否则它变高被顶出屏幕，全屏面板也跟着被关掉）
    val sourceView: @Composable () -> Unit = {
        SelectionContainer {
            Column(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                lines.forEach { Text(it.ifEmpty { " " }, softWrap = false, style = codeStyle) }
            }
        }
    }
    Surface(color = bodyBg, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                Modifier.fillMaxWidth().background(headBg).padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isMd) {
                    Text(
                        if (showSource) tr("预览") else tr("源码"),
                        Modifier.clip(RoundedCornerShape(8.dp)).clickable { toggleSource() }.padding(horizontal = 8.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { copyCode() }, modifier = Modifier.size(40.dp)) {
                    Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, tr("复制"), Modifier.size(19.dp),
                        tint = if (copied) MaterialTheme.colorScheme.primary else iconTint)
                }
                IconButton(onClick = { fullSource = showSource; expanded = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.OpenInFull, tr("全屏"), Modifier.size(18.dp), tint = iconTint)
                }
            }
            if (isMd) {
                androidx.compose.ui.layout.Layout(content = {
                    MarkwonText(code, Modifier.fillMaxWidth().padding(16.dp), sizeSp = 14.5f, onLink = onLink)
                    sourceView()
                }) { ms, c ->
                    val ps = ms.map { it.measure(c.copy(minHeight = 0)) }
                    bodyH[0] = ps[0].height; bodyH[1] = ps[1].height
                    val v = ps[if (showSource) 1 else 0] // 只放置当前显示的那个，另一个只测量不显示
                    // 高度固定取两者较高的：切换源码/预览时代码框高度不变，对话列表不跳也不闪
                    layout(v.width, maxOf(ps[0].height, ps[1].height)) { v.place(0, 0) }
                }
            } else sourceView()
        }
    }
    if (expanded) {
        var menu by remember { mutableStateOf(false) }
        AppBottomSheet(
            onDismissRequest = { expanded = false },
            containerColor = bodyBg,
            contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) },
        ) { dismiss ->
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                IconButton(onClick = dismiss, Modifier.align(Alignment.CenterStart)) { Icon(Icons.Rounded.Close, tr("关闭")) }
                Text(label, Modifier.align(Alignment.Center), style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                    if (isMd) {
                        Text(
                            if (fullSource) tr("预览") else tr("源码"),
                            Modifier.clip(RoundedCornerShape(8.dp)).clickable { fullSource = !fullSource }.padding(horizontal = 8.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { copyCode() }) {
                        Icon(if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy, tr("复制"), tint = if (copied) MaterialTheme.colorScheme.primary else iconTint)
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, tr("更多")) }
                        androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                            androidx.compose.material3.DropdownMenuItem(text = { Text(tr("分享")) }, leadingIcon = { Icon(Icons.Rounded.Share, null) }, onClick = {
                                menu = false
                                val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, code) }
                                runCatching { ctx.startActivity(Intent.createChooser(send, I18n.t("分享")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            })
                        }
                    }
                }
            }
            val numW = (lines.size.toString().length * 10 + 6).dp
            if (isMd && !fullSource) {
                Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).navigationBarsPadding().sheetFlingGuard().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp)) {
                    MarkwonText(code, Modifier.fillMaxWidth(), sizeSp = 15f, onLink = onLink)
                }
            } else SelectionContainer {
                Column(
                    Modifier.fillMaxWidth().fillMaxHeight(0.88f).navigationBarsPadding().sheetFlingGuard().verticalScroll(rememberScrollState())
                        .padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    lines.forEachIndexed { i, line ->
                        Row {
                            androidx.compose.foundation.text.selection.DisableSelection {
                                Text("${i + 1}", Modifier.width(numW), style = codeStyle.copy(color = MaterialTheme.colorScheme.outline), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(line.ifEmpty { " " }, Modifier.weight(1f), softWrap = true, style = codeStyle)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 解决 CommonMark 在“正文+**标点内容**正文”（如 `显示**“你好”**时`、`改为**`AG`**吧`）时
 * 因左右 flanking 规则导致星号原样露出的问题：只在配对的 `**...**` 内侧是标点且外侧紧贴文字时，
 * 给外侧补一个极细空格（U+200A）。
 */
private fun fixCjkBold(s: String): String {
    if (!s.contains("**")) return s
    val re = Regex("""(`+[^`\n]+`+)|(\*\*(?!\s)(?:[^*\n]|`+[^`\n]+`+)+?(?<!\s)\*\*)""")
    val sb = StringBuilder(s.length + 12)
    var last = 0
    for (m in re.findAll(s)) {
        sb.append(s, last, m.range.first)
        if (m.groups[1] != null) {
            sb.append(m.value)
        } else {
            val full = m.value
            val inner = full.substring(2, full.length - 2)
            val prev = s.getOrNull(m.range.first - 1)
            val next = s.getOrNull(m.range.last + 1)
            val firstIn = inner.firstOrNull()
            val lastIn = inner.lastOrNull()
            val needLeft = prev != null && prev.isLetterOrDigit() && firstIn != null && !firstIn.isLetterOrDigit() && !firstIn.isWhitespace()
            val needRight = next != null && next.isLetterOrDigit() && lastIn != null && !lastIn.isLetterOrDigit() && !lastIn.isWhitespace()
            if (needLeft) sb.append('\u200A')
            sb.append(full)
            if (needRight) sb.append('\u200A')
        }
        last = m.range.last + 1
    }
    sb.append(s, last, s.length)
    return sb.toString()
}

/** 自动把裸露的 http(s):// 链接转为 Markdown 链接（跳过行内代码和已有 [text](url)）。 */
private fun linkifyBareUrls(s: String): String {
    if (!s.contains("http://") && !s.contains("https://")) return s
    val re = Regex("""(`+[^`\n]+`+)|(\[[^\]]*\]\([^)]+\))|(<https?://[^>\s]+>)|(https?://[^\s<>)\]"'，。；：！？、】）》]+)""")
    return re.replace(s) { m ->
        when {
            m.groups[1] != null || m.groups[2] != null || m.groups[3] != null -> m.value
            else -> {
                var u = m.value
                var trail = ""
                while (u.isNotEmpty() && u.last() in charArrayOf('.', ',', ';', ':', '!', '?', ')', ']')) {
                    trail = u.last() + trail
                    u = u.dropLast(1)
                }
                if (u.startsWith("http://") || u.startsWith("https://")) "[$u]($u)$trail" else m.value
            }
        }
    }
}

/** Antigravity 风格圆角链接胶囊（柔和主色底 + 主色文字，不画生硬下划线）。 */
private class RoundedLinkSpan(
    private val bgColor: Int,
    private val textColor: Int,
    private val radius: Float,
    private val padH: Float,
    private val marginH: Float,
    private val padV: Float,
    private val mono: Boolean = false,
) : ReplacementSpan() {
    private val rect = RectF()

    override fun getSize(paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
        val oldTf = paint.typeface
        if (mono) paint.typeface = Typeface.MONOSPACE
        val w = paint.measureText(text, start, end)
        paint.typeface = oldTf
        return ceil(w + padH * 2f + marginH * 2f).toInt()
    }

    override fun draw(
        canvas: Canvas, text: CharSequence, start: Int, end: Int,
        x: Float, top: Int, y: Int, bottom: Int, paint: Paint,
    ) {
        val oldColor = paint.color
        val oldTf = paint.typeface
        val oldUl = paint.isUnderlineText
        if (mono) paint.typeface = Typeface.MONOSPACE
        paint.isUnderlineText = false
        val w = paint.measureText(text, start, end)
        val fm = paint.fontMetrics
        val rTop = (y + fm.ascent - padV).coerceAtLeast(top.toFloat())
        val rBottom = (y + fm.descent + padV).coerceAtMost(bottom.toFloat())
        rect.set(x + marginH, rTop, x + marginH + w + padH * 2f, rBottom)
        paint.color = bgColor
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.color = textColor
        canvas.drawText(text, start, end, x + marginH + padH, y.toFloat(), paint)
        paint.color = oldColor
        paint.typeface = oldTf
        paint.isUnderlineText = oldUl
    }
}

/** 圆角行内代码胶囊：紧贴文字高度绘制，避免与上下行碰撞，且短词不会中间折断。 */
/** 大致的显示宽度：中日韩等全角字符算 2，其余算 1（判断行内代码能不能画成不折行的胶囊） */
internal fun displayWidth(s: String): Int = s.sumOf { c ->
    val b = Character.UnicodeBlock.of(c)
    val wide = b == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS || b == Character.UnicodeBlock.HIRAGANA ||
        b == Character.UnicodeBlock.KATAKANA || b == Character.UnicodeBlock.HANGUL_SYLLABLES ||
        b == Character.UnicodeBlock.CJK_SYMBOLS_AND_PUNCTUATION || b == Character.UnicodeBlock.ENCLOSED_ALPHANUMERICS ||
        b == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
        (b == Character.UnicodeBlock.HALFWIDTH_AND_FULLWIDTH_FORMS && c !in '\uFF61'..'\uFFDC') // 半角片假名仍算 1
    if (wide) 2 else 1
}

private val U_TAG = Regex("</?(u|ins)>", RegexOption.IGNORE_CASE)

/** 行内代码里模型常写 `<u>残業</u>` 表示画线词：去掉标签，返回去掉后的文字和要画下划线的范围 */
internal fun stripUnderlineTags(src: String): Pair<String, List<IntRange>> {
    if (!U_TAG.containsMatchIn(src)) return src to emptyList()
    val out = StringBuilder()
    val ranges = mutableListOf<IntRange>()
    var open = -1
    var last = 0
    for (m in U_TAG.findAll(src)) {
        out.append(src, last, m.range.first)
        last = m.range.last + 1
        if (!m.value.startsWith("</")) { if (open < 0) open = out.length }
        else if (open >= 0) { if (out.length > open) ranges += open until out.length; open = -1 }
    }
    out.append(src, last, src.length)
    return out.toString() to ranges
}

private class RoundedCodeSpan(
    private val bgColor: Int,
    private val textColor: Int,
    private val textSizePx: Float,
    private val radius: Float,
    private val padH: Float,
    private val marginH: Float,
    private val padV: Float,
    private val underlines: List<IntRange> = emptyList(),
) : ReplacementSpan() {
    private val rect = RectF()

    override fun getSize(paint: Paint, text: CharSequence, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
        val oldTf = paint.typeface
        val oldSz = paint.textSize
        paint.typeface = Typeface.MONOSPACE
        paint.textSize = textSizePx
        val w = paint.measureText(text, start, end)
        paint.typeface = oldTf
        paint.textSize = oldSz
        return ceil(w + padH * 2f + marginH * 2f).toInt()
    }

    override fun draw(
        canvas: Canvas, text: CharSequence, start: Int, end: Int,
        x: Float, top: Int, y: Int, bottom: Int, paint: Paint,
    ) {
        val oldColor = paint.color
        val oldTf = paint.typeface
        val oldSz = paint.textSize
        paint.typeface = Typeface.MONOSPACE
        paint.textSize = textSizePx
        val w = paint.measureText(text, start, end)
        val fm = paint.fontMetrics
        val rTop = (y + fm.ascent - padV).coerceAtLeast(top.toFloat())
        val rBottom = (y + fm.descent + padV).coerceAtMost(bottom.toFloat())
        rect.set(x + marginH, rTop, x + marginH + w + padH * 2f, rBottom)
        paint.color = bgColor
        canvas.drawRoundRect(rect, radius, radius, paint)
        paint.color = textColor
        canvas.drawText(text, start, end, x + marginH + padH, y.toFloat(), paint)
        if (underlines.isNotEmpty()) {
            val oldStroke = paint.strokeWidth
            paint.strokeWidth = (textSizePx / 16f).coerceAtLeast(1f)
            val uy = y + textSizePx * 0.14f
            val x0 = x + marginH + padH
            for (r in underlines) {
                val a = (start + r.first).coerceIn(start, end)
                val b = (start + r.last + 1).coerceIn(start, end)
                if (b <= a) continue
                canvas.drawLine(x0 + paint.measureText(text, start, a), uy, x0 + paint.measureText(text, start, b), uy, paint)
            }
            paint.strokeWidth = oldStroke
        }
        paint.color = oldColor
        paint.typeface = oldTf
        paint.textSize = oldSz
    }
}

/** 跨行行内代码背景标记：由 [MarkdownTextView] 按每行字高逐行绘制分离的圆角背景，避免上下行粘连。 */
private class MultiLineCodeBgSpan(val bgColor: Int)

private class MarkdownTextView(context: Context) : TextView(context) {
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val bgRect = RectF()

    override fun onDraw(canvas: Canvas) {
        val sp = text as? Spanned
        val lo = layout
        if (sp != null && lo != null) {
            val spans = sp.getSpans(0, sp.length, MultiLineCodeBgSpan::class.java)
            if (spans.isNotEmpty()) {
                val d = resources.displayMetrics.density
                val radius = 6f * d
                val padH = 3f * d
                val padV = 1.5f * d
                val fm = paint.fontMetrics
                val padL = totalPaddingLeft.toFloat()
                val padT = totalPaddingTop.toFloat()
                for (span in spans) {
                    val sStart = sp.getSpanStart(span)
                    val sEnd = sp.getSpanEnd(span)
                    if (sStart < 0 || sEnd <= sStart) continue
                    bgPaint.color = span.bgColor
                    val firstLine = lo.getLineForOffset(sStart)
                    val lastLine = lo.getLineForOffset(sEnd)
                    for (line in firstLine..lastLine) {
                        val lStart = maxOf(sStart, lo.getLineStart(line))
                        val lEnd = minOf(sEnd, lo.getLineVisibleEnd(line))
                        if (lEnd <= lStart) continue
                        val x0 = lo.getPrimaryHorizontal(lStart)
                        val x1 = if (lEnd == lo.getLineVisibleEnd(line) && line < lastLine) {
                            lo.getLineRight(line)
                        } else {
                            lo.getPrimaryHorizontal(lEnd)
                        }
                        val left = (minOf(x0, x1) + padL - padH).coerceAtLeast(0f)
                        val right = (maxOf(x0, x1) + padL + padH).coerceAtMost(width.toFloat())
                        if (right <= left) continue
                        val baseline = lo.getLineBaseline(line) + padT
                        val lTop = lo.getLineTop(line) + padT
                        val lBottom = lo.getLineBottom(line) + padT
                        val top = (baseline + fm.ascent - padV).coerceAtLeast(lTop)
                        val bottom = (baseline + fm.descent + padV).coerceAtMost(lBottom)
                        bgRect.set(left, top, right, bottom)
                        canvas.drawRoundRect(bgRect, radius, radius, bgPaint)
                    }
                }
            }
        }
        super.onDraw(canvas)
    }
}

@Composable
private fun MarkwonText(text: String, modifier: Modifier = Modifier, sizeSp: Float = 15.5f, onLink: ((String) -> Unit)? = null, color: androidx.compose.ui.graphics.Color? = null) {
    val ctx = LocalContext.current
    val appTypeface = LocalAppTypeface.current
    val cs = MaterialTheme.colorScheme
    val fg = (color ?: cs.onSurface).toArgb()
    val link = accentText(cs.primary).toArgb()
    val linkBg = cs.primaryContainer.copy(alpha = 0.52f).toArgb()
    val codeBg = cs.surfaceContainerHighest.copy(alpha = 0.72f).toArgb()
    val dm = ctx.resources.displayMetrics
    val codeSizePx = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, sizeSp * 0.90f, dm)
    val density = dm.density
    val linkHandler = androidx.compose.runtime.rememberUpdatedState(onLink)
    val processed = remember(text) { linkifyBareUrls(fixCjkBold(normalizeMath(text))) }
    val markwon = remember(fg, link, linkBg, codeBg, sizeSp) {
        Markwon.builder(ctx)
            .usePlugin(StrikethroughPlugin.create())
            .usePlugin(TablePlugin.create(ctx))
            // 数学公式：$$…$$ 独占几行是公式块，行内的 $$…$$ 是行内公式（其他写法先由 normalizeMath 统一）
            .usePlugin(io.noties.markwon.inlineparser.MarkwonInlineParserPlugin.create())
            .usePlugin(io.noties.markwon.ext.latex.JLatexMathPlugin.create(
                android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP, sizeSp, dm)) { b ->
                b.inlinesEnabled(true)
                b.theme().textColor(fg)
                b.errorHandler { latex, _ -> null.also { android.util.Log.w("AGRemote", "公式渲染失败: $latex") } }
            })
            .usePlugin(object : AbstractMarkwonPlugin() {
                override fun configureConfiguration(builder: io.noties.markwon.MarkwonConfiguration.Builder) {
                    builder.linkResolver { view, url ->
                        val h = linkHandler.value
                        if (h != null) h(url) else openWebLink(view.context, url)
                    }
                }

                override fun configureVisitor(builder: MarkwonVisitor.Builder) {
                    // 收紧段落之间的空白高度，避免出现大段留白
                    builder.blockHandler(object : MarkwonVisitor.BlockHandler {
                        override fun blockStart(visitor: MarkwonVisitor, node: Node) {
                            visitor.ensureNewLine()
                        }

                        override fun blockEnd(visitor: MarkwonVisitor, node: Node) {
                            if (visitor.hasNext(node)) {
                                visitor.ensureNewLine()
                                val start = visitor.length()
                                visitor.forceNewLine()
                                visitor.builder().setSpan(
                                    RelativeSizeSpan(0.42f),
                                    start, visitor.length(),
                                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                                )
                            }
                        }
                    })
                    // 行内代码：短内容用圆角胶囊，长内容正常折行；若位于链接内则用主色高亮
                    builder.on(Code::class.java) { visitor, code ->
                        val start = visitor.length()
                        val (literal, underlines) = stripUnderlineTags(code.literal)
                        val inLink = code.parent is Link
                        visitor.builder().append(literal)
                        for (r in underlines) visitor.builder().setSpan(UnderlineSpan(), start + r.first, start + r.last + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        if (displayWidth(literal) <= 26 && !literal.contains('\n')) { // 按显示宽度算：中日文全角字算两个，太宽的胶囊一行放不下会被截断
                            visitor.builder().setSpan(
                                RoundedCodeSpan(
                                    bgColor = if (inLink) linkBg else codeBg,
                                    textColor = if (inLink) link else fg,
                                    textSizePx = codeSizePx,
                                    radius = 6f * density,
                                    padH = 5f * density,
                                    marginH = 2f * density,
                                    padV = 1.5f * density,
                                    underlines = underlines,
                                ),
                                start, visitor.length(),
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                            )
                        } else {
                            visitor.builder().setSpan(MultiLineCodeBgSpan(if (inLink) linkBg else codeBg), start, visitor.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            visitor.builder().setSpan(TypefaceSpan("monospace"), start, visitor.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            visitor.builder().setSpan(AbsoluteSizeSpan(codeSizePx.toInt()), start, visitor.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                    }
                    // 正文里的 HTML 标签：<u>/<ins> 画下划线，<br> 换行，其余标签不显示
                    val uStarts = ArrayDeque<Int>()
                    builder.on(HtmlInline::class.java) { visitor, node ->
                        val tag = node.literal.trim().lowercase()
                        when {
                            tag == "<u>" || tag == "<ins>" -> uStarts.addLast(visitor.length())
                            tag == "</u>" || tag == "</ins>" -> uStarts.removeLastOrNull()?.let {
                                if (visitor.length() > it) visitor.builder().setSpan(UnderlineSpan(), it, visitor.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            }
                            tag.matches(Regex("<br\\s*/?>")) -> visitor.forceNewLine()
                        }
                    }
                    // 链接：短标签用 Antigravity 风格圆角主色胶囊，长链接正常折行高亮
                    builder.on(Link::class.java) { visitor, linkNode ->
                        val start = visitor.length()
                        visitor.visitChildren(linkNode)
                        val end = visitor.length()
                        val labelLen = end - start
                        val hasCodeChild = linkNode.firstChild is Code && linkNode.firstChild == linkNode.lastChild
                        if (labelLen in 1..34 && !hasCodeChild) {
                            visitor.builder().setSpan(
                                RoundedLinkSpan(
                                    bgColor = linkBg,
                                    textColor = link,
                                    radius = 7f * density,
                                    padH = 6f * density,
                                    marginH = 2f * density,
                                    padV = 1.5f * density,
                                ),
                                start, end,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                            )
                        }
                        io.noties.markwon.core.CoreProps.LINK_DESTINATION.set(visitor.renderProps(), linkNode.destination)
                        visitor.setSpansForNodeOptional(linkNode, start)
                    }
                }

                override fun configureTheme(builder: MarkwonTheme.Builder) {
                    builder.linkColor(link)
                        .codeBackgroundColor(codeBg)
                        .codeBlockBackgroundColor(codeBg)
                        .codeTypeface(Typeface.MONOSPACE)
                        .codeBlockTypeface(Typeface.MONOSPACE)
                        .codeTextSize(codeSizePx.toInt())
                        .codeBlockMargin((10 * density).toInt())
                        .headingBreakHeight(0)
                        .bulletWidth((6 * density).toInt())
                }
            })
            .build()
    }
    AndroidView(
        modifier = modifier,
        factory = { c ->
            MarkdownTextView(c).apply {
                setTextIsSelectable(true)
                movementMethod = LinkMovementMethod.getInstance()
                setLineSpacing(4f * density, 1.22f)
            }
        },
        update = { tv ->
            tv.setTextColor(fg)
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            val tf = appTypeface ?: android.graphics.Typeface.DEFAULT
            if (tv.typeface != tf) tv.typeface = tf
            if (tv.tag != processed) {
                val md = alignInlineMath(markwon, markwon.toMarkdown(processed)) { tv.width - tv.totalPaddingLeft - tv.totalPaddingRight }
                markwon.setParsedMarkdown(tv, md)
                fitInlineMath(tv, md)
                tv.tag = processed
            }
        },
    )
}


/**
 * 行内公式换成 [InlineMathSpan]：公式的基线对齐文字基线（和正常排版一样），左右多余的留白去掉，
 * 只有公式比字高时才撑开行距；比一行还宽的由公式插件缩到一行宽。
 */
private fun alignInlineMath(markwon: Markwon, src: android.text.Spanned, textWidth: () -> Int): android.text.Spanned {
    val spans = src.getSpans(0, src.length, io.noties.markwon.ext.latex.JLatexAsyncDrawableSpan::class.java)
        .filter { it.javaClass != io.noties.markwon.ext.latex.JLatexAsyncDrawableSpan::class.java } // 子类 = 行内公式；本类 = 公式块
    if (spans.isEmpty()) return src
    val out = android.text.SpannableStringBuilder(src)
    val theme = markwon.configuration().theme()
    for (s in spans) {
        val st = out.getSpanStart(s); val en = out.getSpanEnd(s); val fl = out.getSpanFlags(s)
        out.removeSpan(s)
        // 列表等的缩进：这一段文字实际能用的宽度要再减掉
        val indent = out.getSpans(st, en, android.text.style.LeadingMarginSpan::class.java).sumOf { it.getLeadingMargin(false) }
        out.setSpan(InlineMathSpan(theme, s.drawable) { (textWidth() - indent).coerceAtLeast(0) }, st, en, fl)
    }
    return out
}

private class InlineMathSpan(theme: io.noties.markwon.core.MarkwonTheme, private val d: io.noties.markwon.image.AsyncDrawable,
                             val maxWidth: () -> Int) :
    io.noties.markwon.image.AsyncDrawableSpan(theme, d, ALIGN_BASELINE, false) {

    private fun icon() = (d.result as? ru.noties.jlatexmath.JLatexMathDrawable)?.icon()

    /** 公式图片实际大小 / 原始大小（插件会把比一行还宽的公式缩到一行宽） */
    private fun ratio(): Float {
        val ih = icon()?.iconHeight ?: return 1f
        return if (ih > 0) d.bounds.height().toFloat() / ih else 1f
    }

    /** 公式库在公式四周各留了约 0.18 个字宽的空白：左右只留一点，公式和中文标点、和相邻的另一段公式之间不再有空隙 */
    private fun trim(textSize: Float): Pair<Float, Float> {
        val ins = icon()?.insets ?: return 0f to 0f
        val keep = textSize * 0.05f
        val r = ratio()
        return (ins.left * r - keep).coerceAtLeast(0f) to (ins.right * r - keep).coerceAtLeast(0f)
    }

    fun ready() = d.hasResult()

    fun widthPx(textSize: Float): Int {
        val (l, r) = trim(textSize)
        return (d.bounds.width() - l - r + 0.5f).toInt().coerceAtLeast(1)
    }

    /** 公式基线以下的高度；拿不到时返回 null，按居中摆放 */
    private fun depth(): Float? = icon()?.let { it.iconDepth * ratio() }

    private fun prepare(paint: android.graphics.Paint, canvasWidth: Int = 0) {
        // 公式图片要先知道一行有多宽才会定下尺寸（原来的 span 在 draw 里做这一步，这里替换掉了，得自己做）
        val w = maxWidth().takeIf { it > 0 } ?: canvasWidth
        if (w > 0) d.initWithKnownDimensions(w, paint.textSize)
    }

    /** 公式顶部相对基线的位置 */
    private fun topFromBaseline(paint: android.graphics.Paint): Float {
        val h = d.bounds.height().toFloat()
        val dep = depth()
        if (dep != null) return -(h - dep)
        val p = paint.fontMetricsInt
        return (p.ascent + p.descent) / 2f - h / 2f
    }

    override fun getSize(paint: android.graphics.Paint, text: CharSequence?, start: Int, end: Int, fm: android.graphics.Paint.FontMetricsInt?): Int {
        prepare(paint)
        if (!d.hasResult()) return (paint.measureText(text, start, end) + 0.5f).toInt()
        if (fm != null) {
            val p = paint.fontMetricsInt
            val top = kotlin.math.floor(topFromBaseline(paint)).toInt()
            val bottom = kotlin.math.ceil(topFromBaseline(paint) + d.bounds.height()).toInt()
            fm.ascent = minOf(p.ascent, top); fm.top = minOf(p.top, top)
            fm.descent = maxOf(p.descent, bottom); fm.bottom = maxOf(p.bottom, bottom)
        }
        return widthPx(paint.textSize)
    }

    override fun draw(canvas: android.graphics.Canvas, text: CharSequence?, start: Int, end: Int, x: Float,
                      top: Int, y: Int, bottom: Int, paint: android.graphics.Paint) {
        prepare(paint, canvas.width)
        if (!d.hasResult()) return
        val save = canvas.save()
        canvas.translate(x - trim(paint.textSize).first, y + topFromBaseline(paint))
        d.draw(canvas)
        canvas.restoreToCount(save)
    }
}

/** 拆开的行内公式之间的分隔符：关系符（= ≈ ≤ …）前 / 加减号前；排版时换成可折行或不可折行 */
internal const val MATH_SEP_REL = '\u200B'
internal const val MATH_SEP_BIN = '\u2063'
private const val NO_BREAK = '\u2060'
private const val ZW_BREAK = '\u200B'
private const val TAG_MATH_SRC = 0x7A6E0002
private const val TAG_MATH_LISTENER = 0x7A6E0003

/**
 * 长公式折行：拆开的一条公式整条放得下一行时，几段之间都不许折行（整条一起换到下一行）；
 * 放不下才允许在关系符处折；某一段关系式自己还放不下，再允许在它的加减号处折。
 * 要等公式图片都画好、知道宽度后才能算，所以晚一点再改一次文字。
 */
private fun fitInlineMath(tv: android.widget.TextView, original: android.text.Spanned, tries: Int = 0) {
    tv.setTag(TAG_MATH_SRC, original)
    if (tv.getTag(TAG_MATH_LISTENER) == null) {
        tv.setTag(TAG_MATH_LISTENER, true)
        // 宽度变了（比如转屏）就按新宽度重新算
        tv.addOnLayoutChangeListener { v, l, _, r, _, ol, _, or, _ ->
            if (r - l != or - ol) (v.getTag(TAG_MATH_SRC) as? android.text.Spanned)?.let { fitInlineMath(v as android.widget.TextView, it) }
        }
    }
    tv.postDelayed({
        if (tv.getTag(TAG_MATH_SRC) !== original) return@postDelayed
        val spans = original.getSpans(0, original.length, InlineMathSpan::class.java).sortedBy { original.getSpanStart(it) }
        if (spans.size < 2) return@postDelayed
        if (tv.width == 0 || spans.any { !it.ready() }) {
            if (tries < 50) fitInlineMath(tv, original, tries + 1)
            return@postDelayed
        }
        val ts = tv.paint.textSize
        val sb = android.text.SpannableStringBuilder(original)
        fun sepAfter(k: Int): Char? {
            val e = original.getSpanEnd(spans[k])
            if (k + 1 >= spans.size || original.getSpanStart(spans[k + 1]) != e + 1) return null
            return original[e].takeIf { it == MATH_SEP_REL || it == MATH_SEP_BIN }
        }
        var changed = false
        var i = 0
        while (i < spans.size) {
            var j = i
            while (j + 1 < spans.size && sepAfter(j) != null) j++
            if (j > i) {
                val line = spans[i].maxWidth()
                val total = (i..j).sumOf { spans[it].widthPx(ts) }
                // 按关系符分成几段关系式（每段里可能还有加减号处的切点）
                val rels = mutableListOf<IntRange>()
                var a = i
                while (a <= j) {
                    var b = a
                    while (b < j && sepAfter(b) == MATH_SEP_BIN) b++
                    rels += a..b
                    a = b + 1
                }
                rels.forEachIndexed { n, r ->
                    val relW = r.sumOf { spans[it].widthPx(ts) }
                    for (k in r.first until r.last) { // 加减号处：这段关系式一行放不下才许折
                        val pos = original.getSpanEnd(spans[k])
                        sb.replace(pos, pos + 1, (if (relW > line) ZW_BREAK else NO_BREAK).toString()); changed = true
                    }
                    if (n + 1 < rels.size) { // 关系符处
                        val nextW = rels[n + 1].sumOf { spans[it].widthPx(ts) }
                        val c = when {
                            total <= line -> NO_BREAK   // 整条放得下：不折
                            nextW > line -> '\n'        // 下一段关系式自己就超过一行：从关系符另起一行，再在它的加减号处折
                            else -> ZW_BREAK            // 放不下时可以在这里折
                        }
                        val pos = original.getSpanEnd(spans[r.last])
                        sb.replace(pos, pos + 1, c.toString()); changed = true
                    }
                }
            }
            i = j + 1
        }
        if (!changed) return@postDelayed
        tv.setText(sb, android.widget.TextView.BufferType.SPANNABLE)
        io.noties.markwon.image.AsyncDrawableScheduler.schedule(tv)
    }, if (tries == 0) 0L else 60L)
}

/**
 * 把模型常用的几种公式写法统一成 Markwon 公式插件认识的格式：
 * \[…\] 和 $$…$$ → 独占几行的 $$ 公式块；\(…\) 和 $…$ → 行内 $$…$$。行内代码里的不动；
 * 像 “$5 和 $10” 这样的金额不会被当成公式（开头结尾不能是空格，后面不能紧跟数字字母）。
 */
internal fun normalizeMath(src: String): String {
    if (!src.contains('$') && !src.contains("\\(") && !src.contains("\\[")) return src
    // 1) 公式块（可以跨行）
    var t = Regex("""\\\[([\s\S]+?)\\\]""").replace(src) { "\n$$\n" + it.groupValues[1].trim() + "\n$$\n" }
    t = Regex("""\$\$([\s\S]+?)\$\$""").replace(t) { m ->
        val body = m.groupValues[1]
        val lineStart = m.range.first == 0 || t[m.range.first - 1] == '\n'
        val lineEnd = m.range.last + 1 >= t.length || t[m.range.last + 1] == '\n'
        // 独占一行（或本来就跨行）的按公式块显示，句子中间的按行内公式
        if (body.contains('\n') || (lineStart && lineEnd)) "\n$$\n" + body.trim() + "\n$$\n"
        else "\u0000" + body.trim() + "\u0001"
    }
    // 2) 行内公式：跳过 `行内代码`
    val out = StringBuilder()
    var last = 0
    val inlineDollar = Regex("""(?<![\\$\w])\$(?![\s$])([^$\n]+?)(?<![\s\\])\$(?![\w$])""")
    val inlineParen = Regex("""\\\((.+?)\\\)""")
    fun conv(s: String) = inlineDollar.replace(inlineParen.replace(s) { "\u0000" + it.groupValues[1].trim() + "\u0001" }) {
        "\u0000" + it.groupValues[1] + "\u0001"
    }
    for (m in Regex("`+[^`]*`+").findAll(t)) {
        out.append(conv(t.substring(last, m.range.first))).append(m.value)
        last = m.range.last + 1
    }
    out.append(conv(t.substring(last)))
    // 3) 长的行内公式先在最外层的 = ≈ ≤ ≥ ≠ 前拆段，某段还很长再在加减号前拆（整条公式是一张图，本身不能折行）。
    //    段与段之间放分隔符，真正在哪折行由排版时按宽度决定（fitInlineMath）
    var split = Regex("\u0000([^\u0001]*)\u0001").replace(out) { m -> joinMathPieces(m.groupValues[1]) }
    // 4) 公式和紧挨着的标点之间不许折行（不然冒号、逗号会跑到下一行开头，左括号会留在上一行末尾）
    split = Regex("\u0001(?=[，。：；！？、）」』》,.:;!?)\\]])").replace(split, "\u0001\u2060")
    split = Regex("(?<=[（「『《(\\[])\u0000").replace(split, "\u2060\u0000")
    return split.replace("\u0000", "$$").replace("\u0001", "$$").replace(Regex("\n{3,}"), "\n\n")
}

/**
 * 一条行内公式 → 拆好的几段（\u0000…\u0001 包着），段之间是 [MATH_SEP_REL] / [MATH_SEP_BIN]。
 * 拆开后运算符两边的间距要自己补：前一段末尾补上运算符左边的空（换行时它在行尾，看不见）；
 * 加减号在一段开头会被当成正负号、右边没有空，所以在它后面也补上。
 */
internal fun joinMathPieces(body: String): String {
    val pieces = mutableListOf<Pair<String, Char?>>() // 段 + 它前面的分隔符
    splitInlineMath(body).forEachIndexed { ri, r ->
        splitBinaryMath(r).forEachIndexed { bi, piece ->
            pieces += piece to (if (ri == 0 && bi == 0) null else if (bi == 0) MATH_SEP_REL else MATH_SEP_BIN)
        }
    }
    if (pieces.size == 1) return "\u0000" + body + "\u0001"
    val sb = StringBuilder()
    pieces.forEachIndexed { k, (piece, sep) ->
        var text = piece
        if (sep == MATH_SEP_BIN) { // 运算符右边的空
            val op = Regex("^\\\\[A-Za-z]+").find(text)?.value ?: text.take(1)
            text = op + "\\:" + text.substring(op.length)
        }
        val next = pieces.getOrNull(k + 1)?.second
        if (next == MATH_SEP_REL) text += "\\;" else if (next == MATH_SEP_BIN) text += "\\:" // 运算符左边的空
        if (sep != null) sb.append(sep)
        sb.append('\u0000').append(text).append('\u0001')
    }
    return sb.toString()
}

/** 在最外层（不在 {} () [] 和 \left…\right 里）找切点；短公式、带环境的、括号配不上的不切 */
private fun topLevelCuts(body: String, onCommand: (name: String, at: Int) -> Boolean, onChar: (c: Char, at: Int) -> Boolean): List<String> {
    if (body.length < 30 || body.contains("\\begin")) return listOf(body)
    val cmd = Regex("\\\\[A-Za-z]+")
    val cuts = mutableListOf<Int>()
    var depth = 0
    var i = 0
    while (i < body.length) {
        val c = body[i]
        if (c == '\\') {
            val name = cmd.matchAt(body, i)?.value
            if (name == null) { i += 2; continue } // \{ \, 之类的转义
            when (name) {
                "\\left" -> depth++
                "\\right" -> depth--
                else -> if (depth == 0 && i > 0 && onCommand(name, i)) cuts += i
            }
            i += name.length
            continue
        }
        when {
            c == '{' || c == '(' || c == '[' -> depth++ // 括号里面的不拆：(a-b)^2 里的减号、(x=1) 里的等号
            c == '}' || c == ')' || c == ']' -> depth--
            depth == 0 && i > 0 && onChar(c, i) -> cuts += i
        }
        i++
    }
    if (cuts.isEmpty() || depth != 0) return listOf(body)
    val parts = mutableListOf<String>()
    var from = 0
    for (k in cuts) {
        val seg = body.substring(from, k).trim()
        if (seg.isNotEmpty()) parts += seg
        from = k
    }
    body.substring(from).trim().takeIf { it.isNotEmpty() }?.let { parts += it }
    return if (parts.size > 1) parts else listOf(body)
}

/** 关系符（= ≈ ≤ ≥ ≠ ≡）前切开 */
internal fun splitInlineMath(body: String): List<String> {
    val rel = setOf("\\approx", "\\leq", "\\geq", "\\neq", "\\le", "\\ge", "\\ne", "\\equiv")
    return topLevelCuts(body, { name, _ -> name in rel }, { c, _ -> c == '=' })
}

/** 二元加减号（+ − ± ∓ · ×）前切开；正负号（前面是运算符或开头的）不切 */
internal fun splitBinaryMath(body: String): List<String> {
    val ops = setOf("\\pm", "\\mp", "\\cdot", "\\times")
    fun binaryAt(at: Int): Boolean {
        val prev = body.substring(0, at).trimEnd().lastOrNull() ?: return false
        return prev.isLetterOrDigit() || prev in ")]}|!'"
    }
    return topLevelCuts(body, { name, at -> name in ops && binaryAt(at) }, { c, at -> (c == '+' || c == '-') && binaryAt(at) })
}

/** 只打开网页类链接；对 http(s) 优先直接指定系统默认浏览器包名，避免被 B 站/知乎/淘宝等 App Links 劫持。 */
fun openWebLink(ctx: android.content.Context, url: String) {
    if (!url.startsWith("http://") && !url.startsWith("https://") && !url.startsWith("mailto:") && !url.startsWith("tel:")) {
        android.widget.Toast.makeText(ctx, I18n.t("无法打开这个链接"), android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    if (url.startsWith("http://") || url.startsWith("https://")) {
        intent.addCategory(android.content.Intent.CATEGORY_BROWSABLE)
        val probe = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://example.invalid"))
            .addCategory(android.content.Intent.CATEGORY_BROWSABLE)
        val browserPkg = runCatching {
            ctx.packageManager.resolveActivity(probe, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        }.getOrNull()
        if (!browserPkg.isNullOrBlank() && browserPkg != "android" && browserPkg != ctx.packageName) {
            intent.setPackage(browserPkg)
        }
    }
    runCatching {
        ctx.startActivity(intent)
    }.onFailure {
        // 指定默认浏览器失败时回退普通 ACTION_VIEW
        runCatching {
            intent.setPackage(null)
            ctx.startActivity(intent)
        }.onFailure {
            android.widget.Toast.makeText(ctx, I18n.t("没有可以打开这个链接的应用"), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}

/** 弹出系统应用选择器，让用户自由选择用哪个浏览器或对应 App（如 B 站/知乎等）打开链接。 */
fun openWebLinkChooser(ctx: android.content.Context, url: String) {
    if (!url.startsWith("http://") && !url.startsWith("https://") && !url.startsWith("mailto:") && !url.startsWith("tel:")) {
        android.widget.Toast.makeText(ctx, I18n.t("无法打开这个链接"), android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
    val chooser = android.content.Intent.createChooser(intent, I18n.t("选择打开应用"))
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching {
        ctx.startActivity(chooser)
    }.onFailure {
        android.widget.Toast.makeText(ctx, I18n.t("没有可以打开这个链接的应用"), android.widget.Toast.LENGTH_SHORT).show()
    }
}
