package com.local.agremote

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import java.io.ByteArrayOutputStream
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Antigravity 2.35+ 的实时语音通话（电脑上 language_server 的 /voice/ws，经电脑端服务原样转发）。
 * 上行：VoiceClientMessage.mic_audio（16 kHz 单声道 s16le），每 40 ms 一包；
 * 下行：VoiceServerMessage —— voice_audio（24 kHz s16le）、status、user_speech（你说的话）、
 *       voice_transcript（AI 说的话）、clear_audio（被你打断，立刻停播）。播放速度由服务端处理。
 */
class VoiceCall(private val ctx: Context, private val api: Api) {
    enum class Phase { Connecting, Listening, Retrying, Ended, Failed }
    /** at：这句话最早出现的时间（你开始说 / AI 开始说），用来排序 */
    data class Line(val user: Boolean, val seq: Int, val text: String, val interim: Boolean = false, val at: Long = System.currentTimeMillis(),
                    val seen: Long = System.currentTimeMillis(), // seen：手机收到这句文字的时间（和电脑记录的“转成文字”时间对应）
                    val late: Boolean = false, // 补记的：AI 还在说、你没打断它时收到的你的话（AI 先听到了才回答，文字晚到）
                    val lost: Boolean = false) // 识别出来了但电脑一直没确认、没发给 AI（识别卡住或断线后换了会话）：一直显示成灰色

    private val _phase = MutableStateFlow(Phase.Connecting); val phase = _phase.asStateFlow()
    private val _lines = MutableStateFlow<List<Line>>(emptyList()); val lines = _lines.asStateFlow()
    private val _convId = MutableStateFlow<String?>(null); val convId = _convId.asStateFlow()
    private val _error = MutableStateFlow<String?>(null); val error = _error.asStateFlow()
    private val _micLevel = MutableStateFlow(0f); val micLevel = _micLevel.asStateFlow()
    private val _aiLevel = MutableStateFlow(0f); val aiLevel = _aiLevel.asStateFlow()
    private val _muted = MutableStateFlow(false); val muted = _muted.asStateFlow()
    private val _speaker = MutableStateFlow(true); val speaker = _speaker.asStateFlow()
    private val _startedAt = MutableStateFlow(0L); val startedAt = _startedAt.asStateFlow()
    /** 短暂提示（只在真的断线重连时“网络不稳，正在重连…”），几秒后自动消失 */
    private val _hint = MutableStateFlow<String?>(null); val hint = _hint.asStateFlow()

    @Volatile private var ws: WebSocket? = null
    /** 气泡列表会在收消息、看门狗、重连几个线程里改：改的时候都拿这把锁，免得互相覆盖丢掉一次修改 */
    private val lineLock = Any()
    @Volatile private var running = false
    private var recThread: Thread? = null
    private var playThread: Thread? = null
    private var track: AudioTrack? = null
    private val playQueue = LinkedBlockingQueue<ByteArray>()
    @Volatile private var volume = 1f
    private val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var prevMode = AudioManager.MODE_NORMAL

    /** 开始通话。convId 为空时电脑端会先建一个新对话，status 里会带回对话 ID。 */
    fun start(convId: String?, model: String, voice: String, speed: Double, volumePercent: Int) {
        if (running) return
        running = true
        volume = (volumePercent / 100f).coerceIn(0f, 1f)
        _convId.value = convId
        _phase.value = Phase.Connecting
        _startedAt.value = System.currentTimeMillis()
        setupAudioRoute()
        startPlayer()
        connModel = model; connVoice = voice; connSpeed = speed
        openSocket()
        startWatchdog()
    }

    // ---------------- 自动恢复：尽量让人感觉不到出问题 ----------------
    private var connModel = ""; private var connVoice = ""; private var connSpeed = 1.0
    @Volatile private var retries = 0
    @Volatile private var lastInterimAt = 0L   // 最近一次收到“还没说完”的识别文字
    @Volatile private var lastAiAt = 0L        // 最近一次收到 AI 的文字/声音
    @Volatile private var lastReconnectAt = 0L

    /** 每次重连，电脑的句子编号会从 1 重新开始：加上这个偏移，避免新说的话被写进重连前同编号的旧气泡 */
    @Volatile private var seqBase = 0
    private var socketCount = 0

    @Volatile private var pending: Any? = null // 正在建立的这次连接（回调可能比 ws = me 先到）

    private fun openSocket() {
        if (socketCount++ > 0) seqBase += 100_000
        val token = Any(); pending = token
        fun current(w: WebSocket) = ws === w || (pending === token && ws !== w).also { if (it) { val old = ws; ws = w; if (old != null && old !== w) runCatching { old.cancel() } } }
        lateinit var me: WebSocket
        me = api.voiceSocket(_convId.value.orEmpty(), connModel, connVoice, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                if (!current(webSocket)) return
                retries = 0
                if (connSpeed != 1.0) sendSettings(connSpeed)
                if (recThread?.isAlive != true) startRecorder()
            }
            override fun onMessage(webSocket: WebSocket, bytes: ByteString) { if (current(webSocket)) handle(bytes.toByteArray()) }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (running && current(webSocket)) reconnectOrFinish(null)
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!running || !current(webSocket)) return
                when (response?.code) {
                    401 -> finish("未配对")
                    503 -> finish("找不到 Antigravity，请确认它正在运行")
                    404 -> finish("电脑端服务版本太旧，请更新")
                    else -> reconnectOrFinish(t.message ?: "连接断开")
                }
            }
        })
        val old = ws
        ws = me
        if (old !== me) runCatching { old?.cancel() } // 回调可能已经先把 ws 设成了 me // 同一时间只留一个语音会话（看门狗和断线重连撞在一起时也不会多开）
    }

    /** 网络抖一下断开了：悄悄重连（最多 3 次），实在连不上才结束通话 */
    private fun reconnectOrFinish(err: String?) {
        if (retries >= 3) { finish(err); return }
        retries++
        showHint("网络不稳，正在重连…") // 只有真的断线才提示；识别卡住的自动恢复是无声的
        Thread {
            Thread.sleep(600L * retries)
            if (running) {
                lastReconnectAt = System.currentTimeMillis()
                // 旧会话里还没识别完的话不会再有结果了：留成灰色气泡，不留在识别区
                synchronized(lineLock) { _lines.value = _lines.value.map { if (it.user && it.interim) it.copy(interim = false, lost = true, seen = lastReconnectAt) else it } }
                openSocket()
            }
        }.start()
    }

    /** 语音识别偶尔会卡住：给了临时文字却一直不给最终结果，AI 就一直不回。
     *  你停下来 10 秒仍没结果、AI 也没动静（先给电脑自己补救的时间），就换一个新的语音会话（同一个对话），不做任何提示 */
    private fun startWatchdog() {
        Thread {
            while (running) {
                Thread.sleep(1000)
                val now = System.currentTimeMillis()
                val stuck = lastInterimAt > 0 && now - lastInterimAt > 10_000 && now - lastVoiceAt > 10_000 &&
                    lastAiAt < lastInterimAt && now - lastReconnectAt > 10_000 && _phase.value == Phase.Listening
                if (running && stuck) {
                    lastInterimAt = 0
                    lastReconnectAt = now
                    // 卡住的那句不删：留成灰色气泡，表示识别出来了但没发出去
                    synchronized(lineLock) { _lines.value = _lines.value.map { if (it.user && it.interim) it.copy(interim = false, lost = true, seen = now) else it } }
                    openSocket()
                }
            }
        }.apply { isDaemon = true }.start()
    }

    private fun showHint(text: String) {
        _hint.value = text
        Thread { Thread.sleep(4000); if (_hint.value == text) _hint.value = null }.apply { isDaemon = true }.start()
    }

    fun stop() { if (running) finish(null) }

    /** 没带对话发起时电脑会新建一个；知道它的 ID 后记下来，重连和发附件都用它 */
    fun adoptConversation(id: String) { if (_convId.value.isNullOrBlank() && id.isNotBlank()) _convId.value = id }

    fun setMuted(m: Boolean) { _muted.value = m }

    fun setVolume(percent: Int) { volume = (percent / 100f).coerceIn(0f, 1f); track?.setVolume(volume) }

    /** 播放速度：服务端按这个速度生成/调整 AI 的语音。 */
    fun setSpeed(speed: Double) { connSpeed = speed; sendSettings(speed) } // 记下来，断线重连后沿用

    fun setSpeaker(on: Boolean) { _speaker.value = on; routeSpeaker(on) }

    /** 通话中换模型（Antigravity 用来干活的模型，枚举数字由电脑端给出）。 */
    fun setModel(number: Int) {
        if (number <= 0) return
        connModel = number.toString() // 记下来，断线重连后沿用
        val inner = ByteArrayOutputStream(); Pb.writeTag(inner, 1, 0); Pb.writeVarint(inner, number.toLong())
        val o = ByteArrayOutputStream(); Pb.writeTag(o, 3, 2); Pb.writeVarint(o, inner.size().toLong()); o.write(inner.toByteArray())
        ws?.send(o.toByteArray().toByteString())
    }

    private fun micOpen() = !_muted.value

    // ---------------- 音频 ----------------

    private fun setupAudioRoute() {
        prevMode = am.mode
        am.mode = AudioManager.MODE_IN_COMMUNICATION // 让系统的回声消除生效（外放时不会把 AI 的声音录回去）
        routeSpeaker(_speaker.value)
    }

    @Suppress("DEPRECATION")
    private fun routeSpeaker(on: Boolean) {
        if (Build.VERSION.SDK_INT >= 31) {
            if (on) am.availableCommunicationDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                ?.let { am.setCommunicationDevice(it) }
            else am.clearCommunicationDevice()
        } else am.isSpeakerphoneOn = on
    }

    private fun startPlayer() {
        val rate = 24000
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(maxOf(min, rate / 5 * 2)) // 约 200 ms，够平滑又不拖延迟
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        t.setVolume(volume)
        t.play()
        track = t
        playThread = Thread({
            try {
                while (running) {
                    val buf = playQueue.poll(200, TimeUnit.MILLISECONDS)
                    if (buf == null) { _aiLevel.value = 0f; continue }
                    _aiLevel.value = level(buf, buf.size)
                    if (t.write(buf, 0, buf.size) < 0) break
                    lastPlayAt = System.currentTimeMillis()
                }
            } catch (_: Exception) {
            } finally {
                // 播放器只在这个线程里释放：挂断时不会在它写声音的同时被别的线程释放（那样会闪退）
                runCatching { t.pause(); t.flush(); t.stop() }
                runCatching { t.release() }
            }
        }, "voice-play").apply { start() }
    }

    @SuppressLint("MissingPermission")
    private fun startRecorder() {
        recThread = Thread({
            val rate = 16000
            val frame = ByteArray(rate / 25 * 2) // 40 ms
            val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val rec = runCatching {
                AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, rate, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, maxOf(min, frame.size * 4))
            }.getOrNull()
            if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) { finish("无法打开麦克风"); return@Thread }
            val aec = if (AcousticEchoCanceler.isAvailable()) runCatching { AcousticEchoCanceler.create(rec.audioSessionId)?.apply { enabled = true } }.getOrNull() else null
            val ns = if (NoiseSuppressor.isAvailable()) runCatching { NoiseSuppressor.create(rec.audioSessionId)?.apply { enabled = true } }.getOrNull() else null
            try {
                rec.startRecording()
                val silence = ByteArray(frame.size)
                while (running) {
                    val n = rec.read(frame, 0, frame.size)
                    if (n <= 0) break
                    val open = micOpen()
                    val lv = if (open) level(frame, n) else 0f
                    _micLevel.value = lv
                    // 记下每次“开始说话”的时刻（安静 0.8 秒后音量起来）：识别文字要晚几秒才到，排序用这个时刻
                    val now = System.currentTimeMillis()
                    // 防回声：AI 的声音正在外放时，麦克风收到的大多是它自己的回声（会被当成你说的话，还会盖掉你的话）。
                    // 这时只有声音明显比回声大（你在打断它）才发给电脑，其余时间发静音；一旦打开就保持 0.8 秒，免得把你的话切碎
                    val playing = playQueue.isNotEmpty() || now - lastPlayAt < 400
                    if (playing && lv > 0.6f) gateUntil = now + 800
                    val pass = !playing || now < gateUntil
                    if (lv > 0.3f && pass) { // AI 外放时的回声不算你开口
                        if (now - lastVoiceAt > 800) synchronized(speechOnsets) { speechOnsets.addLast(now); while (speechOnsets.size > 20) speechOnsets.removeFirst() }
                        lastVoiceAt = now
                    }
                    ws?.send(micAudio(if (open && pass) frame else silence, n))
                }
            } catch (_: Exception) {
            } finally {
                runCatching { rec.stop() }; rec.release(); aec?.release(); ns?.release()
            }
        }, "voice-rec").apply { start() }
    }

    private fun level(buf: ByteArray, n: Int): Float {
        var sum = 0.0; var i = 0
        while (i + 1 < n) { val v = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xff)).toShort().toDouble(); sum += v * v; i += 2 }
        val rms = kotlin.math.sqrt(sum / (n / 2).coerceAtLeast(1))
        val db = 20 * kotlin.math.log10(rms.coerceAtLeast(1.0))
        return ((db - 35) / 40).toFloat().coerceIn(0f, 1f)
    }

    private fun finish(err: String?) {
        if (!running) return
        running = false
        _error.value = err
        _phase.value = if (err == null) Phase.Ended else Phase.Failed
        runCatching { ws?.close(1000, "bye") }
        ws = null
        playQueue.clear()
        runCatching { track?.pause(); track?.flush() } // 立刻静音；真正释放交给播放线程收尾
        track = null
        _micLevel.value = 0f; _aiLevel.value = 0f
        runCatching {
            if (Build.VERSION.SDK_INT >= 31) am.clearCommunicationDevice() else @Suppress("DEPRECATION") { am.isSpeakerphoneOn = false }
            am.mode = prevMode
        }
    }

    // ---------------- 协议 ----------------

    private fun handle(b: ByteArray) {
        for (f in Pb.parse(b)) when (f.no) {
            1 -> if (running) { lastAiAt = System.currentTimeMillis(); playQueue.offer(f.bytes) } // voice_audio
            2 -> {                                                              // status
                val s = Pb.parse(f.bytes)
                Pb.str(s, 6).takeIf { it.isNotBlank() }?.let { _convId.value = it }
                when (Pb.int(s, 1)) {
                    1 -> _phase.value = Phase.Connecting
                    2 -> _phase.value = Phase.Listening
                    3 -> _phase.value = Phase.Retrying
                    5 -> finish(Pb.str(s, 3).ifBlank { failureText(Pb.int(s, 2)) })
                }
            }
            7 -> {                                                              // voice_transcript：AI 说的话（分段到达）
                val s = Pb.parse(f.bytes)
                synchronized(lineLock) { appendAi(seqBase + Pb.int(s, 2), Pb.str(s, 1)) }
            }
            8 -> {                                                              // user_speech：识别出的你说的话
                val s = Pb.parse(f.bytes)
                synchronized(lineLock) { upsertUser(seqBase + Pb.int(s, 2), Pb.str(s, 1).trim(), Pb.int(s, 3) != 0) }
            }
            9 -> { lastClearAt = System.currentTimeMillis(); playQueue.clear(); track?.let { runCatching { it.pause(); it.flush(); it.play() } } } // clear_audio：被打断
        }
    }

    private fun failureText(reason: Int) = when (reason) {
        1 -> "语音服务暂时不可用"
        2 -> "请求太频繁，请稍后再试"
        5 -> "没有使用实时语音的权限"
        6 -> "连接超时"
        9 -> "对话已不存在"
        else -> "语音通话失败"
    }

    @Volatile private var lastPlayAt = 0L   // 最近一次往扬声器写 AI 声音的时间
    @Volatile private var gateUntil = 0L    // AI 外放时，你大声说话打开麦克风到这个时间
    private val speechOnsets = ArrayDeque<Long>()
    @Volatile private var lastVoiceAt = 0L

    @Volatile private var lastAssignedOnset = 0L
    @Volatile private var lastClearAt = 0L
    @Volatile private var lastAiLineAt = 0L

    /** AI 正在说话（声音还在播 / 刚收到它的文字），而且你没有打断它 */
    private fun aiStillTalking(): Boolean {
        val now = System.currentTimeMillis()
        val talking = playQueue.isNotEmpty() || _aiLevel.value > 0.02f || now - lastAiAt < 1500
        return talking && lastAiLineAt > 0 && lastClearAt < lastAiLineAt
    }

    /** 和 takeOnset 一样找这句的开口时刻，但不占用它 */
    private fun peekOnset(): Long {
        val now = System.currentTimeMillis()
        synchronized(speechOnsets) { return speechOnsets.lastOrNull { it > lastAssignedOnset && it <= now && now - it <= 30_000 } ?: now }
    }

    /** 新的一句话：用它出现之前最近的一次“开始说话”（30 秒内、且没被上一句用过），没有就用现在。
     *  不用“最早的一次”：开头有一次杂音被当成开口时，后面每句都会错位到前一次 */
    private fun takeOnset(): Long {
        val now = System.currentTimeMillis()
        synchronized(speechOnsets) {
            while (speechOnsets.isNotEmpty() && now - speechOnsets.first() > 30_000) speechOnsets.removeFirst()
            val t = speechOnsets.lastOrNull { it > lastAssignedOnset && it <= now } ?: return now
            lastAssignedOnset = t
            return t
        }
    }

    /** 电脑把 AI 回答之后你新说的话接在了上一句后面（同一个编号）：原编号 → (已经显示在旧气泡里的文字, 新气泡的编号) */
    private val splits = HashMap<Int, Pair<String, Int>>()
    private var splitSeq = 900_000_000

    /** 去掉开头已经显示过的部分（识别可能顺手改了前面几个字，对不上就按长度去） */
    private fun afterPrefix(text: String, pre: String): String =
        (if (text.startsWith(pre)) text.substring(pre.length) else text.drop(pre.length)).trimStart('。', '，', '、', '.', ',', ' ', '？', '?')

    private fun upsertUser(seq0: Int, text0: String, interim: Boolean) {
        if (text0.isEmpty()) return
        lastInterimAt = if (interim) System.currentTimeMillis() else 0L
        var seq = seq0; var text = text0
        splits[seq0]?.let { (pre, ns) -> seq = ns; text = afterPrefix(text0, pre); if (text.isEmpty()) return }
        val cur = _lines.value
        val i = cur.indexOfLast { it.user && it.seq == seq }
        if (i >= 0 && text != cur[i].text) {
            // 这句开口之后 AI 已经回答过，而且回答开始后你又开口了：新增的内容是你回复 AI 的新话，放进新气泡
            val ai = cur.lastOrNull { !it.user && it.at > cur[i].at }
            val onset = ai?.let { a -> synchronized(speechOnsets) { speechOnsets.lastOrNull { it > a.at && it > lastAssignedOnset } } }
            if (ai != null && onset != null) {
                val pre = (splits[seq0]?.first ?: "") + cur[i].text
                val add = afterPrefix(text0, pre)
                if (add.isNotEmpty()) {
                    lastAssignedOnset = onset
                    val ns = splitSeq++
                    splits[seq0] = pre to ns
                    // 旧气泡里那部分 AI 已经回答过了，算说完了（不然它会一直留在识别区）
                    _lines.value = cur.toMutableList().also { it[i] = cur[i].copy(interim = false) } + Line(true, ns, add, interim, at = onset)
                    return
                }
            }
        }
        _lines.value = if (i >= 0) cur.toMutableList().also { it[i] = cur[i].copy(text = text, interim = cur[i].interim && interim /* 已确认说完的不会再退回识别区 */) } else cur + Line(true, seq, text, interim, late = !interim && aiStillTalking() && peekOnset() < lastAiLineAt /* 开口在 AI 这句之后的不算补记 */, at = takeOnset())
    }

    /** 还在排队没播出的 AI 声音有多长（24 kHz 16 位单声道 = 48000 字节/秒）：新的一句要等它们播完才会响 */
    private fun queuedMs(): Long = playQueue.sumOf { it.size.toLong() } * 1000L / 48000L

    private fun appendAi(seq: Int, text: String) {
        if (text.isEmpty()) return
        lastAiAt = System.currentTimeMillis()
        val cur0 = _lines.value
        // AI 开始回答了：它之前你说的话它已经听到了，就算电脑没给出最终识别结果也算说完（不再留在识别区）
        val cur = if (cur0.lastOrNull()?.let { !it.user && it.seq == seq } == true) cur0
            else cur0.map { if (it.user && it.interim && !it.lost) it.copy(interim = false) else it }
        val last = cur.lastOrNull()
        _lines.value = if (last != null && !last.user && last.seq == seq) cur.dropLast(1) + last.copy(text = last.text + text)
        else cur + Line(false, seq, text.trimStart(), at = (System.currentTimeMillis() + queuedMs()).also { lastAiLineAt = System.currentTimeMillis() })
    }

    private fun micAudio(pcm: ByteArray, n: Int): ByteString {
        val o = ByteArrayOutputStream(n + 8)
        Pb.writeTag(o, 2, 2); Pb.writeVarint(o, n.toLong()); o.write(pcm, 0, n)
        return o.toByteArray().toByteString()
    }

    private fun sendSettings(speed: Double) {
        val inner = ByteArrayOutputStream()
        Pb.writeTag(inner, 2, 1); val bits = java.lang.Double.doubleToLongBits(speed)
        for (k in 0 until 8) inner.write(((bits ushr (8 * k)) and 0xff).toInt())
        val o = ByteArrayOutputStream()
        Pb.writeTag(o, 3, 2); Pb.writeVarint(o, inner.size().toLong()); o.write(inner.toByteArray())
        ws?.send(o.toByteArray().toByteString())
    }
}

/** 够用的 protobuf 读写（语音协议只用到 varint / 长度前缀 / 64 位定长）。 */
object Pb {
    class Field(val no: Int, val wire: Int, val num: Long, val bytes: ByteArray)

    fun parse(b: ByteArray): List<Field> {
        val out = ArrayList<Field>(); var i = 0
        fun varint(): Long { var r = 0L; var s = 0; while (i < b.size) { val c = b[i++].toInt() and 0xff; r = r or ((c and 0x7f).toLong() shl s); if (c < 0x80) break; s += 7 }; return r }
        while (i < b.size) {
            val tag = varint(); val no = (tag ushr 3).toInt(); val wt = (tag and 7).toInt()
            when (wt) {
                0 -> out += Field(no, wt, varint(), ByteArray(0))
                2 -> { val n = varint().toInt(); if (n < 0 || i + n > b.size) return out; out += Field(no, wt, 0, b.copyOfRange(i, i + n)); i += n }
                1 -> { if (i + 8 > b.size) return out; out += Field(no, wt, 0, b.copyOfRange(i, i + 8)); i += 8 }
                5 -> { if (i + 4 > b.size) return out; out += Field(no, wt, 0, b.copyOfRange(i, i + 4)); i += 4 }
                else -> return out
            }
        }
        return out
    }
    fun str(fs: List<Field>, no: Int) = fs.firstOrNull { it.no == no && it.wire == 2 }?.bytes?.toString(Charsets.UTF_8).orEmpty()
    fun int(fs: List<Field>, no: Int) = fs.firstOrNull { it.no == no && it.wire == 0 }?.num?.toInt() ?: 0
    fun writeVarint(o: ByteArrayOutputStream, v: Long) { var x = v; while (x and 0x7fL.inv() != 0L) { o.write(((x and 0x7f) or 0x80).toInt()); x = x ushr 7 }; o.write(x.toInt()) }
    fun writeTag(o: ByteArrayOutputStream, no: Int, wire: Int) = writeVarint(o, ((no shl 3) or wire).toLong())
}
