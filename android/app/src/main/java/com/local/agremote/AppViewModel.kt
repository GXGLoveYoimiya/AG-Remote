package com.local.agremote

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class Link { Connecting, Online, NoAntigravity, Offline }

/** id == null 表示还没发第一条消息的新对话。 */
data class ChatState(
    val id: String?,
    val conv: Conversation? = null,
    val steps: List<Step> = emptyList(),
    val queued: List<QueuedMsg> = emptyList(),
    val loading: Boolean = false,
    val hasMoreHistory: Boolean = false,
    val error: String? = null,
    val model: String = "", // 这个对话最近一次回复用的模型
    val pending: String? = null, // 刚发出、电脑那边还没出现的消息
    val pendingFiles: List<Attachment> = emptyList(),
    val pendingMentions: List<Mention> = emptyList(),
    val pendingBase: Int = 0, // 发送时已有的用户消息条数
    val voiceChats: List<VoiceChatRec> = emptyList(), // 这个对话里的实时语音记录
    val bgTasks: List<BackgroundTaskItem> = emptyList(), // 运行中的后台任务
    val planArtifacts: List<PlanArtifact> = emptyList(), // 待用户确认执行的计划产物（requestFeedback == true）
)

data class ParentEntry(val id: String, val reopenOverview: Boolean = false)

/** 从其他应用系统分享进来的待处理内容。 */
data class PendingShare(
    val uris: List<android.net.Uri>,
    val names: List<String>,
    val text: String,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val prefs = Prefs(app)
    private val api = Api(prefs).also { Translator.api = it }
    private val chatCache = ChatCache(app)

    init {
        viewModelScope.launch(Dispatchers.IO) { Attachments.cleanOldUploads(app) }
    }

    private val _paired = MutableStateFlow(prefs.token.isNotBlank())
    val paired = _paired.asStateFlow()

    private val _link = MutableStateFlow(Link.Connecting)
    val link = _link.asStateFlow()

    private val _list = MutableStateFlow<List<Conversation>>(emptyList())
    val list = _list.asStateFlow()

    private val _chat = MutableStateFlow(ChatState(id = null))
    val chat = _chat.asStateFlow()
    /** 概览里弹出子代理时，主界面背景定格在原对话（不跟着变成子代理）。 */
    private val _frozenMain = MutableStateFlow<ChatState?>(null)
    val frozenMain = _frozenMain.asStateFlow()
    fun freezeMain() { if (_frozenMain.value == null) _frozenMain.value = _chat.value }
    fun unfreezeMain() { _frozenMain.value = null }
    /** 关掉概览面板时直接回到发起的对话。 */
    fun returnToChat(id: String) {
        val stack = _parentStack.value
        val idx = stack.indexOfFirst { it.id == id }
        if (idx >= 0) _parentStack.value = stack.take(idx)
        if (_chat.value.id != id) openChat(id, keepStack = true)
        _frozenMain.value = null
    }

    /** 子代理层级的父对话返回栈（点击子代理进入完整聊天，点返回逐层退回父对话）。 */
    private val _parentStack = MutableStateFlow<List<ParentEntry>>(emptyList())
    val parentStack = _parentStack.asStateFlow()

    // 先用上次存下的模型列表，打开 App 就能显示具体模型
    private val cachedModels = runCatching { Api.parseModels(JSONObject(prefs.modelsJson)) }.getOrNull()
    private val _models = MutableStateFlow(cachedModels?.models ?: emptyList())
    val models = _models.asStateFlow()
    private var defaultModel = cachedModels?.defaultModel ?: ""

    private val _orchestratorRoles = MutableStateFlow(cachedModels?.orchestratorRoles ?: OrchestratorRoles())
    val orchestratorRoles = _orchestratorRoles.asStateFlow()
    private val _orchestratorModel = MutableStateFlow("")
    val orchestratorModel = _orchestratorModel.asStateFlow()
    private val _orchestratorExecutorModel = MutableStateFlow("")
    val orchestratorExecutorModel = _orchestratorExecutorModel.asStateFlow()

    /** 当前聊天里选中的模型（枚举名）。 */
    private val _selected = MutableStateFlow(prefs.model.ifBlank { defaultModel })
    val selected = _selected.asStateFlow()

    /** 每个对话在手机上单独选过的模型（model、orchestratorModel、orchestratorExecutorModel）。 */
    private data class ConvModelChoice(
        val model: String = "",
        val orchestratorModel: String = "",
        val orchestratorExecutorModel: String = "",
    )
    private val convModels = loadConvModels()
    /** 新对话页（还没有对话 ID）里手机上临时改过的模型选择；发出第一条消息建好对话后转存到新 ID 名下。 */
    private var newChatChoice: ConvModelChoice? = null

    private fun loadConvModels(): MutableMap<String, ConvModelChoice> = runCatching {
        val o = JSONObject(prefs.convModelsJson)
        val out = mutableMapOf<String, ConvModelChoice>()
        val it = o.keys()
        while (it.hasNext()) {
            val k = it.next()
            val v = o.optJSONObject(k) ?: continue
            val c = ConvModelChoice(
                model = v.optString("model"),
                orchestratorModel = v.optString("orchestratorModel"),
                orchestratorExecutorModel = v.optString("orchestratorExecutorModel"),
            )
            if (c.model.isNotBlank() || c.orchestratorModel.isNotBlank() || c.orchestratorExecutorModel.isNotBlank()) {
                out[k] = c
            }
        }
        out
    }.getOrDefault(mutableMapOf())

    private fun persistConvModels() {
        val root = JSONObject()
        convModels.forEach { (cid, c) ->
            root.put(
                cid,
                JSONObject()
                    .put("model", c.model)
                    .put("orchestratorModel", c.orchestratorModel)
                    .put("orchestratorExecutorModel", c.orchestratorExecutorModel),
            )
        }
        prefs.convModelsJson = root.toString()
    }

    private fun currentConvChoice(): ConvModelChoice? {
        val cid = _chat.value.id
        return if (cid != null) convModels[cid] else newChatChoice
    }

    private fun isKnownModel(m: String): Boolean =
        m.isNotBlank() && (_models.value.isEmpty() || _models.value.any { it.model == m })

    /**
     * 计算并刷新当前界面生效的模型三项（主模型 + Orchestrator 规划/执行模型）：
     * 当前对话在手机上单独选过则优先用它，否则跟随电脑当前模型；仅在电脑模型尚未同步到时兜底用历史记录或缓存。
     */
    private fun applyEffectiveModel(chatModelHint: String = _chat.value.model) {
        val choice = currentConvChoice()
        val pickedModel = choice?.model?.takeIf { isKnownModel(it) }
        val resolvedModel = pickedModel
            ?: pcModel.takeIf { isKnownModel(it) }
            ?: (if (choice == null && pcModel.isBlank()) chatModelHint.takeIf { isKnownModel(it) } else null)
            ?: prefs.model.takeIf { isKnownModel(it) }
            ?: defaultModel.takeIf { it.isNotBlank() }
            ?: _selected.value
        if (resolvedModel.isNotBlank()) _selected.value = resolvedModel

        _orchestratorModel.value = choice?.orchestratorModel?.takeIf { it.isNotBlank() }
            ?: pcOrchestratorModel
        _orchestratorExecutorModel.value = choice?.orchestratorExecutorModel?.takeIf { it.isNotBlank() }
            ?: pcOrchestratorExecutorModel
    }

    /** 保存当前对话（或新对话草稿态）的模型选择，只作用于本地当前对话，不写回电脑。 */
    private fun saveCurrentChoice(transform: (ConvModelChoice) -> ConvModelChoice) {
        val cid = _chat.value.id
        if (cid == null) {
            newChatChoice = transform(newChatChoice ?: ConvModelChoice())
        } else {
            convModels[cid] = transform(convModels[cid] ?: ConvModelChoice())
            persistConvModels()
        }
        applyEffectiveModel()
    }

    private val _account = MutableStateFlow<Account?>(null)
    val account = _account.asStateFlow()

    /** 检查更新：有新版本时 = (版本号, 更新说明)；下载进度 null=没在下 */
    data class UpdateInfo(val version: String, val notes: String)
    private val _update = MutableStateFlow<UpdateInfo?>(null); val update = _update.asStateFlow()
    private val _updateProgress = MutableStateFlow<Float?>(null); val updateProgress = _updateProgress.asStateFlow()
    private var updateChecked = false
    /** 关于页“检查更新”那一行的状态：idle / checking / latest / failed / available（有新版本，见 latestUpdateInfo） */
    private val _updateStatus = MutableStateFlow("idle"); val updateStatus = _updateStatus.asStateFlow()
    private var latestUpdateInfo: UpdateInfo? = null
    val latestUpdateVersion: String get() = latestUpdateInfo?.version.orEmpty()
    /** 关掉更新弹窗后，在关于页再点一次重新打开 */
    fun reopenUpdate() { latestUpdateInfo?.let { _update.value = it } }

    /** 每次启动查一次（App 进程活着时回到前台不重复查） */
    fun checkUpdate(manual: Boolean = false) {
        if (!manual && updateChecked) return
        if (!manual && !prefs.autoUpdateCheck) return
        if (!manual && !_paired.value) return // 还没配对查不了，配对后再查
        updateChecked = true
        if (manual) _updateStatus.value = "checking"
        viewModelScope.launch {
            var r: Pair<String, String>? = null
            for (k in 0 until if (manual) 1 else 5) { // 刚启动可能还没连上电脑：隔几秒再试
                r = api.latestUpdate(fresh = manual)
                if (r != null) break
                kotlinx.coroutines.delay(4000)
            }
            val (ver, notes) = r ?: run { if (manual) _updateStatus.value = "failed"; return@launch }
            val cur = runCatching { getApplication<Application>().packageManager.getPackageInfo(getApplication<Application>().packageName, 0).versionName }.getOrNull().orEmpty()
            if (newerVersion(ver, cur)) {
                latestUpdateInfo = UpdateInfo(ver, notes)
                _updateStatus.value = "available"
                _update.value = latestUpdateInfo
            } else if (manual) _updateStatus.value = "latest"
        }
    }

    fun dismissUpdate() { _update.value = null }

    fun installUpdate() {
        val u = _update.value ?: return
        if (_updateProgress.value != null) return
        _updateProgress.value = 0f
        viewModelScope.launch {
            val dest = java.io.File(getApplication<Application>().cacheDir, "preview/AGRemote-${u.version}.apk")
            runCatching { api.updateApk(dest) { p -> _updateProgress.value = p } }
                .onSuccess { f ->
                    _update.value = null
                    // 调起系统安装（和打开附件里的 APK 一样走 FileProvider）
                    runCatching {
                        val ctx = getApplication<Application>()
                        val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
                        ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                            .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure { _toast.tryEmit("下载更新失败：" + err(it)) }
                }
                .onFailure { _toast.tryEmit("下载更新失败：" + err(it)) }
            _updateProgress.value = null
        }
    }

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast = _toast.asSharedFlow()
    fun showToast(msg: String) { _toast.tryEmit(msg) }

    /** 编辑排队消息或从命令面板插入草稿时，把内容放回底部输入框（跨页面切换也不丢失）。 */
    private val _pendingDraft = MutableStateFlow<String?>(null)
    val pendingDraft = _pendingDraft.asStateFlow()
    fun insertDraft(text: String) { _pendingDraft.value = text }

    // ---------- 侧问 ----------
    suspend fun renameSide(parentId: String, sideId: String, title: String): Boolean =
        runCatching { api.renameSide(parentId, sideId, title) }.onFailure { _toast.tryEmit("重命名失败：" + err(it)) }.isSuccess
    suspend fun deleteSide(parentId: String, sideId: String): Boolean =
        runCatching { api.deleteSide(parentId, sideId) }.onSuccess { _toast.tryEmit("已删除侧问") }.onFailure { _toast.tryEmit("删除失败：" + err(it)) }.isSuccess
    suspend fun sideQuestions(parentId: String): List<SideQuestion> = runCatching { api.sideQuestions(parentId) }.getOrDefault(emptyList())
    suspend fun askSide(parentId: String, text: String, sideId: String?): String? =
        runCatching {
            api.askSide(parentId, text, _selected.value, sideId, _orchestratorModel.value, _orchestratorExecutorModel.value)
        }.onFailure { _toast.tryEmit("侧问发送失败：" + err(it)) }.getOrNull()
    /** 侧问里的对话（只取你问的和它答的） */
    suspend fun sideSteps(sideId: String, totalSteps: Int = 0): Pair<List<Step>, Boolean>? = runCatching {
        // 侧问带着主对话的全部历史：只读最后一段（长对话整段读会很慢，界面就一直空着）
        val d = api.conversation(sideId, (totalSteps - 80).coerceAtLeast(0))
        // 只要侧问自己的问答：从主对话继承来的那几步不显示
        d.steps.filter { (it.kind == "user" || it.kind == "assistant" || it.kind == "error") && (it.srcCid.isBlank() || it.srcCid == sideId) && (it.kind != "assistant" || it.text.isNotBlank()) } to (d.conv?.status in setOf("running", "queued"))
    }.getOrNull()

    /** 点通知打开对话时，界面要从设置等二级页面回到对话页 */
    private val _goChat = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val goChat = _goChat.asSharedFlow()
    fun openChatFromNotification(id: String) { openChat(id); _goChat.tryEmit(Unit) }
    fun clearPendingDraft() { _pendingDraft.value = null }

    /** 系统分享入口收到的待确认内容：弹窗让用户决定发到新对话还是当前会话。 */
    private val _pendingShare = MutableStateFlow<PendingShare?>(null)
    val pendingShare = _pendingShare.asStateFlow()

    fun receiveShare(uris: List<android.net.Uri>, text: String) {
        val ctx = getApplication<Application>()
        val names = uris.map { Attachments.displayName(ctx, it) }
        val cleanText = if (uris.isNotEmpty()) filterShareText(text, uris, names) else text.trim()
        if (uris.isEmpty() && cleanText.isEmpty()) return
        _pendingShare.value = PendingShare(uris, names, cleanText)
    }

    /** 有文件 Uri 时，去掉文件管理器顺带塞进分享文字里的文件名、路径、content/file 链接及 Uri 字符串。 */
    private fun filterShareText(text: String, uris: List<android.net.Uri>, names: List<String>): String {
        val nameSet = names.toSet()
        val stemSet = names.mapNotNull { n ->
            val idx = n.lastIndexOf('.')
            if (idx > 0) n.substring(0, idx) else null
        }.toSet()
        val uriSet = buildSet {
            uris.forEach { u ->
                val s = u.toString()
                add(s)
                runCatching { android.net.Uri.decode(s) }.getOrNull()?.let { add(it) }
            }
        }
        return text.lines().filterNot { line ->
            val s = line.trim()
            s.isNotEmpty() && (
                s in nameSet ||
                s in stemSet ||
                s in uriSet ||
                s.startsWith("/") ||
                (s.length >= 3 && s[0].isLetter() && s[1] == ':' && (s[2] == '\\' || s[2] == '/')) ||
                s.startsWith("content://", ignoreCase = true) ||
                s.startsWith("file://", ignoreCase = true)
            )
        }.joinToString("\n").trim()
    }

    fun dismissPendingShare() { _pendingShare.value = null }

    /** 用户确认分享目标后立刻读取 Uri 并把文字放进输入框（不自动发送）。 */
    fun acceptPendingShare(newChat: Boolean) {
        val share = _pendingShare.value ?: return
        _pendingShare.value = null
        unfreezeMain()
        if (newChat) newChat()
        if (_browserOpen.value) closeBrowser()
        _goChat.tryEmit(Unit)
        if (share.uris.isNotEmpty()) addFromUris(share.uris)
        if (share.text.isNotBlank()) {
            // 直接写进目标对话的草稿，再让输入框整段换成它：冷启动时输入框会重建一次，
            // 只靠“往输入框里插一段”会被冲掉；整段替换也不会重复插两遍
            val target = _chat.value.id
            val cur = getDraft(target)
            val merged = if (cur.isBlank()) share.text else cur.trimEnd() + "\n" + share.text
            updateDraft(target, merged)
            _replaceDraft.value = draftKey(target) to merged
        }
    }

    /** 让输入框整段换成这段文字（key = 草稿键，只对对应的对话生效） */
    private val _replaceDraft = MutableStateFlow<Pair<String, String>?>(null)
    val replaceDraft = _replaceDraft.asStateFlow()
    fun clearReplaceDraft() { _replaceDraft.value = null }

    /** 每个对话的输入框草稿：常驻 ViewModel 并同步保存到电脑端，切页面/切对话/重开 App 都不丢失。 */
    private val _drafts = MutableStateFlow<Map<String, String>>(emptyMap())
    val drafts = _drafts.asStateFlow()
    private val draftSaveJobs = mutableMapOf<String, Job>()
    fun draftKey(cid: String?) = cid?.takeIf { it.isNotBlank() } ?: "__new__"
    fun getDraft(cid: String?): String = _drafts.value[draftKey(cid)].orEmpty()
    fun updateDraft(cid: String?, text: String) {
        val key = draftKey(cid)
        if (_drafts.value[key].orEmpty() == text) return
        _drafts.value = if (text.isEmpty()) _drafts.value - key else _drafts.value + (key to text)
        draftSaveJobs.remove(key)?.cancel()
        draftSaveJobs[key] = viewModelScope.launch {
            delay(450)
            runCatching { api.saveDraft(key, text) }
        }
    }
    fun clearDraft(cid: String?) {
        val key = draftKey(cid)
        draftSaveJobs.remove(key)?.cancel()
        if (key in _drafts.value) _drafts.value = _drafts.value - key
        viewModelScope.launch { runCatching { api.saveDraft(key, "") } }
    }
    fun loadDrafts() {
        viewModelScope.launch {
            runCatching { api.drafts() }.onSuccess { remote ->
                if (remote.isEmpty()) return@onSuccess
                val cur = _drafts.value.toMutableMap()
                remote.forEach { (k, v) -> if (cur[k].isNullOrEmpty()) cur[k] = v }
                _drafts.value = cur
            }
        }
    }

    /** 当前对话概览 / 子代理 / 后台任务（与电脑 Antigravity 同步）。 */
    private val _overview = MutableStateFlow(OverviewData())
    val overview = _overview.asStateFlow()
    private val _overviewLoading = MutableStateFlow(false)
    val overviewLoading = _overviewLoading.asStateFlow()
    fun loadOverview(id: String) {
        _overviewLoading.value = true
        viewModelScope.launch {
            runCatching { api.overview(id) }
                .onSuccess { if (_chat.value.id == id) _overview.value = it }
                .onFailure { _toast.tryEmit("读取概览失败：" + err(it)) }
            _overviewLoading.value = false
        }
    }
    /** 读失败（比如电脑端还是旧版本）返回 null。 */
    suspend fun fileChanges(id: String, path: String = ""): List<FileChange>? = runCatching { api.fileChanges(id, path) }.getOrNull()
    suspend fun searchFiles(query: String): List<FileHit> =
        runCatching { api.searchFiles(query, _chat.value.id.orEmpty(), if (_chat.value.id == null) newChatProject else "") }.getOrDefault(emptyList())
    suspend fun loadTaskLog(cid: String, taskId: String): String =
        runCatching { api.taskLog(cid, taskId) }.getOrElse { "读取日志失败：" + err(it) }

    /** 内置浏览器状态：与电脑 Antigravity 内置浏览器标签页同步。 */
    private val _browserOpen = MutableStateFlow(false)
    val browserOpen = _browserOpen.asStateFlow()
    private val _browserExplicitUrl = MutableStateFlow<String?>(null)
    val browserExplicitUrl = _browserExplicitUrl.asStateFlow()
    private val _pcBrowserTabs = MutableStateFlow(BrowserTabsData())
    val pcBrowserTabs = _pcBrowserTabs.asStateFlow()
    private val _pcBrowserLoading = MutableStateFlow(false)
    val pcBrowserLoading = _pcBrowserLoading.asStateFlow()

    fun openBrowser(url: String? = null) {
        _browserExplicitUrl.value = url?.trim()?.takeIf { it.isNotBlank() }
        _browserOpen.value = true
        refreshBrowserTabs()
    }
    fun closeBrowser() { _browserOpen.value = false; _browserExplicitUrl.value = null }
    fun refreshBrowserTabs(cid: String = _chat.value.id ?: "") {
        _pcBrowserLoading.value = true
        viewModelScope.launch {
            runCatching { api.browserTabs(cid) }
                .onSuccess { _pcBrowserTabs.value = it }
            _pcBrowserLoading.value = false
        }
    }
    fun closeBrowserTab(tab: BrowserTab, curCid: String = _chat.value.id ?: "", onDone: (BrowserTabsData) -> Unit = {}) {
        val cur = _pcBrowserTabs.value
        val optimistic = cur.copy(
            tabs = cur.tabs.filterNot { it.id == tab.id && it.cid == tab.cid },
            otherTabs = cur.otherTabs.filterNot { it.id == tab.id && it.cid == tab.cid },
        )
        _pcBrowserTabs.value = optimistic
        onDone(optimistic)
        viewModelScope.launch {
            runCatching { api.closeBrowserTab(tab.cid, tab.id, curCid) }
                .onSuccess { _pcBrowserTabs.value = it; onDone(it) }
                .onFailure {
                    _pcBrowserTabs.value = cur
                    showToast("关闭标签页失败：${it.message ?: "请重试"}")
                }
        }
    }
    /** 电脑实况视频流：连续收帧；断开或出错时结束（调用方再决定重连或退回截图）。 */
    /** 电脑实况的画质档位：宽度、每秒帧数、JPEG 质量。 */
    data class StreamPreset(val key: String, val label: String, val desc: String, val width: Int, val fps: Int, val quality: Int)
    val streamPresets = listOf(
        StreamPreset("smooth", "流畅", "省流量，网差时用", 640, 10, 55),
        StreamPreset("balanced", "平衡", "清晰和流畅兼顾", 854, 30, 68),
        StreamPreset("clear", "清晰", "画面更细，流畅观感", 1920, 30, 80),
        StreamPreset("ultra", "极致清晰", "原画细节，看小字用", 2560, 30, 90),
    )
    fun streamPreset(): StreamPreset {
        if (prefs.streamQuality == "custom") {
            val w = prefs.streamCustomWidth.coerceIn(480, 3840)
            val f = prefs.streamCustomFps.coerceIn(2, 60)
            val q = when { w >= 2560 -> 88; w >= 1920 -> 80; w >= 854 -> 68; else -> 55 }
            return StreamPreset("custom", "自定义", "", w, f, q)
        }
        return streamPresets.find { it.key == prefs.streamQuality } ?: streamPresets[1]
    }

    fun pcScreenStream(preset: StreamPreset = streamPreset()): kotlinx.coroutines.flow.Flow<android.graphics.Bitmap> = kotlinx.coroutines.flow.flow {
        val sid = java.util.UUID.randomUUID().toString().replace("-", "")
        val call = api.browserStreamCall(preset.width, preset.fps, preset.quality, sid)
        currentCoroutineContext()[Job]?.invokeOnCompletion { call.cancel() } // 离开页面时立刻断开
        call.execute().use { r ->
            if (!r.isSuccessful) return@use
            val input = java.io.DataInputStream(java.io.BufferedInputStream(r.body.byteStream(), 1 shl 16))
            while (true) {
                val n = input.readInt()
                if (n <= 0 || n > (16 shl 20)) break
                val bytes = ByteArray(n)
                input.readFully(bytes)
                api.browserStreamAck(sid)
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, n)?.let { emit(it) }
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun capturePcBrowser(mode: String): android.graphics.Bitmap? = withContext(Dispatchers.IO) {
        val bytes = runCatching { api.browserScreen(mode) }.getOrNull() ?: return@withContext null
        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }
    suspend fun loadBrowserActivity(cid: String): BrowserActivityData =
        runCatching { api.browserActivity(cid) }.getOrElse { BrowserActivityData() }
    private data class BrowserInputCmd(
        val action: String, val mode: String, val nx: Float, val ny: Float,
        val delta: Int, val text: String, val key: String, val onDone: () -> Unit,
    )
    private val inputQueueLock = Any()
    private val inputQueue = ArrayDeque<BrowserInputCmd>()
    private val inputQueueWake = kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
    private var inputWorkerStarted = false

    private fun startInputWorker() {
        viewModelScope.launch {
            while (true) {
                val cmd = synchronized(inputQueueLock) { inputQueue.removeFirstOrNull() }
                if (cmd == null) {
                    inputQueueWake.receive()
                    continue
                }
                val isRelease = cmd.action == "mouseup" || cmd.action == "touchup" || cmd.action == "touchcancel"
                val isMove = cmd.action == "move" || cmd.action == "touchmove"
                var errRes: Throwable? = null
                val attempts = if (isRelease) 3 else 1
                for (attempt in 0 until attempts) {
                    val res = runCatching { api.browserInput(cmd.action, cmd.mode, cmd.nx, cmd.ny, cmd.delta, cmd.text, cmd.key) }
                    if (res.isSuccess) {
                        errRes = null
                        cmd.onDone()
                        break
                    }
                    errRes = res.exceptionOrNull()
                    if (attempt + 1 < attempts) delay(150)
                }
                if (errRes != null && !isMove) _toast.tryEmit("操控失败：" + err(errRes))
            }
        }
    }

    fun sendBrowserInput(
        action: String,
        mode: String = "screen",
        nx: Float = 0.5f,
        ny: Float = 0.5f,
        delta: Int = 0,
        text: String = "",
        key: String = "",
        onDone: () -> Unit = {},
    ) {
        val cmd = BrowserInputCmd(action, mode, nx, ny, delta, text, key, onDone)
        val needStart = synchronized(inputQueueLock) {
            when (action) {
                "move", "touchmove" -> {
                    val tail = inputQueue.lastOrNull()
                    if (tail != null && tail.action == action && tail.mode == mode) inputQueue.removeLast()
                }
                "touchcancel" -> while (inputQueue.lastOrNull()?.action == "touchmove") inputQueue.removeLast()
            }
            inputQueue.addLast(cmd)
            if (!inputWorkerStarted) { inputWorkerStarted = true; true } else false
        }
        if (needStart) startInputWorker()
        inputQueueWake.trySend(Unit)
    }
    suspend fun readPcFieldText(mode: String = "screen"): String? =
        runCatching { api.browserInput("readfield", mode).optString("text") }.getOrNull()
    suspend fun fetchPcCursor(lastId: String): Pair<String, PcCursor?>? =
        runCatching { api.browserCursor(lastId) }.getOrNull()

    /** 外观与主题配置（即时生效并持久化）。 */
    private val _theme = MutableStateFlow(prefs.themeConfig)
    val theme = _theme.asStateFlow()
    /** 导入字体文件（TTF / OTF）：复制进 App 私有目录并检查能不能用，成功后切到这个字体。 */
    fun importFont(uri: android.net.Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val name = ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "font.ttf"
                    val ext = name.substringAfterLast('.', "ttf").lowercase().take(5)
                    val dir = java.io.File(ctx.filesDir, "fonts").apply { mkdirs() }
                    val out = java.io.File(dir, "custom_${System.currentTimeMillis()}.$ext")
                    val stream = ctx.contentResolver.openInputStream(uri) ?: return@runCatching null
                    stream.use { i -> out.outputStream().use { i.copyTo(it) } }
                    val ok = runCatching { android.graphics.Typeface.createFromFile(out) }.getOrNull()
                        ?.let { it != android.graphics.Typeface.DEFAULT } == true
                    if (!ok) { out.delete(); null } else out.absolutePath to name.substringBeforeLast('.')
                }.getOrNull()
            }
            if (result == null) { _toast.tryEmit("这个文件不是可用的字体（支持 TTF / OTF）"); return@launch }
            val old = _theme.value.fontFile
            if (old.isNotBlank() && old != result.first) runCatching { java.io.File(old).delete() }
            updateTheme(_theme.value.copy(fontFile = result.first, fontName = result.second, useCustomFont = true))
            _toast.tryEmit("已导入字体")
        }
    }

    fun updateTheme(cfg: ThemeConfig) {
        _theme.value = cfg
        prefs.themeConfig = cfg
    }

    private val _language = MutableStateFlow(prefs.language)
    val language = _language.asStateFlow()
    fun updateLanguage(code: String) {
        _language.value = code
        prefs.language = code
    }

    private val _linkOpenMode = MutableStateFlow(prefs.linkOpenMode)
    val linkOpenMode = _linkOpenMode.asStateFlow()
    fun updateLinkOpenMode(mode: String) {
        _linkOpenMode.value = mode
        prefs.linkOpenMode = mode
    }

    private val _pendingLinkUrl = MutableStateFlow<String?>(null)
    val pendingLinkUrl = _pendingLinkUrl.asStateFlow()
    fun dismissPendingLink() { _pendingLinkUrl.value = null }
    fun confirmOpenLink(url: String, mode: String, remember: Boolean) {
        _pendingLinkUrl.value = null
        if (remember) updateLinkOpenMode(mode)
        when (mode) {
            "system" -> com.local.agremote.ui.openWebLink(getApplication(), url)
            "chooser" -> com.local.agremote.ui.openWebLinkChooser(getApplication(), url)
            else -> openBrowser(url)
        }
    }

    /** 已切换为中文翻译的思考过程（key: "$convId:$stepIndex"），滚出屏幕或折叠后不丢失。 */
    private val _showZh = MutableStateFlow<Set<String>>(emptySet())
    val showZh = _showZh.asStateFlow()

    fun setThinkingZh(convId: String, stepIndex: Int, zh: Boolean) {
        val k = "$convId:$stepIndex"
        _showZh.value = if (zh) _showZh.value + k else _showZh.value - k
    }

    /** 回复的点赞(1)/点踩(-1)状态（key: "$convId:$stepIndex"），本地持久化并同步上报。 */
    private val _votes = MutableStateFlow(runCatching {
        val o = JSONObject(prefs.votesJson)
        o.keys().asSequence().associateWith { o.optInt(it, 0) }.filterValues { it != 0 }
    }.getOrElse { emptyMap() })
    val votes = _votes.asStateFlow()

    fun vote(stepIndex: Int, v: Int) {
        val id = _chat.value.id ?: return
        val k = "$id:$stepIndex"
        val next = _votes.value.toMutableMap()
        if (v == 0) next.remove(k) else next[k] = v
        _votes.value = next
        prefs.votesJson = JSONObject().apply { next.forEach { (key, value) -> put(key, value) } }.toString()
        viewModelScope.launch { runCatching { api.feedback(id, stepIndex, v) } }
    }

    private var events: Job? = null

    // ---------- 项目 ----------
    private var newChatProject = ""
    private val _newChatProjectName = MutableStateFlow("")
    val newChatProjectName = _newChatProjectName.asStateFlow()
    private val _projects = MutableStateFlow<List<Project>>(emptyList())
    val projects = _projects.asStateFlow()
    fun refreshProjects() {
        viewModelScope.launch { runCatching { api.projects() }.onSuccess { _projects.value = it } }
    }
    private fun projectOp(ok: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onSuccess { ok?.let { _toast.tryEmit(it) }; refreshProjects(); refreshList() }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)) }
        }
    }
    fun createProject(name: String, folder: String) = projectOp("已新建项目") { api.createProject(name, folder) }
    fun renameProject(id: String, name: String) = projectOp { api.renameProject(id, name) }
    fun deleteProject(id: String) = projectOp("已删除项目（对话还在）") { api.deleteProject(id) }
    fun moveConversation(cid: String, projectId: String) = projectOp(if (projectId.isBlank()) "已移出项目" else "已移到项目") {
        api.moveConversation(cid, projectId)
    }

    private val _projectDetail = MutableStateFlow<ProjectDetail?>(null)
    val projectDetail = _projectDetail.asStateFlow()
    private val _projectDetailLoading = MutableStateFlow(false)
    val projectDetailLoading = _projectDetailLoading.asStateFlow()

    fun loadProjectDetail(id: String) {
        viewModelScope.launch {
            _projectDetailLoading.value = true
            runCatching { api.projectDetail(id) }
                .onSuccess { _projectDetail.value = it }
                .onFailure { _toast.tryEmit("读取项目设置失败：" + err(it)) }
            _projectDetailLoading.value = false
        }
    }

    fun updateProjectSettings(
        id: String,
        name: String? = null,
        folders: List<String>? = null,
        permissionPreset: String? = null,
        grants: ProjectGrants? = null,
        sandboxMode: String? = null,
    ) {
        viewModelScope.launch {
            runCatching { api.updateProjectSettings(id, name, folders, permissionPreset, grants, sandboxMode) }
                .onSuccess {
                    _projectDetail.value = it
                    refreshProjects()
                    _toast.tryEmit("已保存")
                }
                .onFailure { _toast.tryEmit("保存失败：" + err(it)) }
        }
    }

    fun toggleProjectPlugin(projectId: String, pluginId: String, enabled: Boolean) {
        viewModelScope.launch {
            runCatching { api.togglePluginEnabled(pluginId, enabled) }
                .onSuccess { loadProjectDetail(projectId); loadExtras() }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)) }
        }
    }

    fun deleteProjectPlugin(projectId: String, pluginId: String) {
        viewModelScope.launch {
            runCatching { api.pluginAction(pluginId, "delete") }
                .onSuccess { _toast.tryEmit("已删除"); loadProjectDetail(projectId); loadExtras() }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)) }
        }
    }

    // ---------- 自动化 ----------
    private val _automations = MutableStateFlow<List<Automation>?>(null)
    val automations = _automations.asStateFlow()
    fun loadAutomations() {
        viewModelScope.launch { runCatching { api.automations() }.onSuccess { _automations.value = it }.onFailure { _toast.tryEmit("读取自动化失败：" + err(it)); _automations.value = emptyList() } }
    }
    fun saveAutomation(id: String?, name: String, schedule: String, prompt: String, model: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            runCatching { api.saveAutomation(id, name, schedule, prompt, model) }
                .onSuccess { _toast.tryEmit(if (id == null) "已新建自动化" else "已保存"); loadAutomations(); onDone(true) }
                .onFailure { _toast.tryEmit("保存失败：" + err(it)); onDone(false) }
        }
    }
    /** 立即运行一次自动化（不用等到设定的时间） */
    fun runAutomationNow(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { api.automationAction(id, "run") }
                .onSuccess { _toast.tryEmit("已开始运行"); kotlinx.coroutines.delay(2500); onDone() }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)) }
        }
    }

    suspend fun automationRuns(id: String): List<AutomationRun>? = runCatching { api.automationRuns(id) }.getOrNull()

    /** 停止某个子代理（连它的后台任务一起停），然后刷新概览 */
    fun stopSubagent(subId: String, ownerId: String) {
        viewModelScope.launch {
            runCatching { api.cancel(subId, killBackgroundTasks = true) }
                .onSuccess { _toast.tryEmit("已停止子代理") }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)) }
            kotlinx.coroutines.delay(800)
            loadOverview(ownerId)
        }
    }

    /** 一键停止整棵对话树（含全部子代理，对应电脑端 Stop All Subagents） */
    fun stopAllSubagents(ownerId: String) {
        viewModelScope.launch {
            runCatching { api.forceStopTree(ownerId) }
                .onSuccess { _toast.tryEmit("已停止全部子代理") }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)) }
            kotlinx.coroutines.delay(800)
            loadOverview(ownerId)
            refreshList()
        }
    }

    /** 计划产物一键“继续执行”（对应电脑端 Proceed with Plan） */
    fun proceedPlan(artifactUri: String, convId: String? = null) {
        val id = convId ?: _chat.value.id ?: return
        viewModelScope.launch {
            runCatching { api.proceedPlan(id, artifactUri) }
                .onSuccess {
                    if (_chat.value.id == id) {
                        _chat.value = _chat.value.copy(planArtifacts = _chat.value.planArtifacts.filterNot { it.uri == artifactUri })
                    }
                    _toast.tryEmit("已继续执行计划")
                    reloadChat(id, full = false)
                    loadOverview(id)
                }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)) }
        }
    }

    fun automationAction(id: String, action: String) {
        viewModelScope.launch {
            runCatching { api.automationAction(id, action) }.onFailure { _toast.tryEmit("操作失败：" + err(it)) }
            loadAutomations()
        }
    }

    // ---------- 插件 ----------
    private val _plugins = MutableStateFlow<Pair<List<Plugin>, List<Plugin>>?>(null)
    val plugins = _plugins.asStateFlow()
    fun loadPlugins() {
        viewModelScope.launch { runCatching { api.plugins() }.onSuccess { _plugins.value = it }.onFailure { _toast.tryEmit("读取插件失败：" + err(it)); _plugins.value = emptyList<Plugin>() to emptyList() } }
    }
    fun pluginAction(id: String, action: String) {
        viewModelScope.launch {
            runCatching { api.pluginAction(id, action) }
                .onSuccess { _toast.tryEmit(if (action == "install") "已安装，可能需要在电脑上登录对应账号" else "已删除") }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)) }
            loadPlugins(); loadExtras()
        }
    }

    // ---------- 插件市场 ----------
    private val _market = MutableStateFlow<Market?>(null)
    val market = _market.asStateFlow()
    private var marketAll: Market? = null
    /** 不受搜索影响的全部插件（“已安装”页用它） */
    private val _marketAll = MutableStateFlow<Market?>(null)
    val marketFull = _marketAll.asStateFlow()
    private var searchJob: Job? = null
    fun loadMarket(q: String = "") {
        searchJob?.cancel()
        if (q.isBlank()) marketAll?.let { _market.value = it } // 清空搜索：先立刻恢复完整列表
        searchJob = viewModelScope.launch {
            if (q.isNotBlank()) delay(350) // 输入时稍等再搜
            runCatching { api.market(q) }
                .onSuccess { m -> if (q.isBlank()) { marketAll = m; _marketAll.value = m }; _market.value = if (q.isBlank()) m else m.copy(featured = emptyList(), groups = emptyList()) }
                .onFailure {
                    if (it is kotlinx.coroutines.CancellationException || it.message?.contains("cancel", true) == true) return@launch // 被新的搜索取消，不是出错
                    _toast.tryEmit("读取插件市场失败：" + err(it)); if (_market.value == null) _market.value = Market(emptyList(), emptyList(), emptyList(), emptySet()) }
        }
    }
    private val _installing = MutableStateFlow<Set<String>>(emptySet())
    val installing = _installing.asStateFlow()
    fun marketAction(id: String, action: String) {
        _installing.value = _installing.value + id
        viewModelScope.launch {
            runCatching { api.marketAction(id, action) }
                .onSuccess { _toast.tryEmit(if (action == "install") "已添加。有的插件需要在电脑上登录对应账号后才能用" else "已移除") }
                .onFailure { _toast.tryEmit((if (action == "install") "添加" else "移除") + "失败：" + err(it)) }
            _installing.value = _installing.value - id
            loadMarket(); loadCustomizations(); loadExtras()
        }
    }
    /**
     * AndroidSVG 不认 mask-type:alpha，一律按亮度当蒙版：蒙版用深色填充时整个图标会变得很淡（如新版 Google Drive 图标）。
     * 按透明度裁剪只看不透明度，所以把这类蒙版里的颜色换成白色，结果就和按透明度裁剪一样。
     */
    private fun alphaMasksToWhite(svg: String): String =
        Regex("""<mask\b[^>]*mask-type\s*:\s*alpha[^>]*>.*?</mask>""", RegexOption.DOT_MATCHES_ALL).replace(svg) { m ->
            m.value.replace(Regex("""(fill|stroke)="(?!none)[^"]*""""), "$1=\"#fff\"")
                .replace(Regex("""(fill|stroke)\s*:\s*(?!none)[^;"]+"""), "$1:#fff")
        }

    /** 插件图标（电脑代取；SVG 用 AndroidSVG 画成位图）。 */
    private val logoCache = android.util.LruCache<String, android.graphics.Bitmap>(160)
    suspend fun logoBitmap(url: String): android.graphics.Bitmap? {
        if (url.isBlank()) return null
        logoCache.get(url)?.let { return it }
        return runCatching {
            val bytes = api.logo(url)
            withContext(Dispatchers.Default) {
                val head = String(bytes, 0, minOf(bytes.size, 200)).trimStart()
                if (head.startsWith("<svg") || head.startsWith("<?xml")) {
                    val svg = com.caverock.androidsvg.SVG.getFromString(alphaMasksToWhite(String(bytes)))
                    val px = 144
                    if (svg.documentViewBox == null) svg.setDocumentViewBox(0f, 0f, svg.documentWidth.takeIf { it > 0 } ?: 24f, svg.documentHeight.takeIf { it > 0 } ?: 24f)
                    svg.setDocumentWidth(px.toFloat()); svg.setDocumentHeight(px.toFloat())
                    val bmp = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
                    svg.renderToCanvas(android.graphics.Canvas(bmp))
                    bmp
                } else android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()?.also { logoCache.put(url, it) }
    }

    // ---------- 自定义扩展 ----------
    private val _customizations = MutableStateFlow<List<Customization>?>(null)
    val customizations = _customizations.asStateFlow()
    fun loadCustomizations() {
        viewModelScope.launch { runCatching { api.customizations() }.onSuccess { _customizations.value = it }.onFailure { _toast.tryEmit("读取失败：" + err(it)); _customizations.value = emptyList() } }
    }

    // ---------- 附件 / 权限 / Skills / 连接器 ----------
    private val _attachments = MutableStateFlow<List<Attachment>>(emptyList())
    val attachments = _attachments.asStateFlow()
    fun addAttachment(a: Attachment) {
        if (_attachments.value.size >= 10) { _toast.tryEmit("最多 10 个附件"); return }
        _attachments.value = _attachments.value + a
    }
    fun removeAttachment(a: Attachment) {
        _attachments.value = _attachments.value - a
        a.localFile?.let { f -> viewModelScope.launch(Dispatchers.IO) { runCatching { f.delete() } } }
    }

    /** 输入框上方 @ 的连接器（和电脑上一样，发送时作为上下文带过去）。 */
    private val _mentions = MutableStateFlow<List<Connector>>(emptyList())
    val mentions = _mentions.asStateFlow()
    fun addMention(c: Connector) {
        if (_mentions.value.none { it.key == c.key && it.kind == c.kind }) _mentions.value = _mentions.value + c
    }
    fun removeMention(c: Connector) { _mentions.value = _mentions.value.filterNot { it.key == c.key && it.kind == c.kind } }

    /** 输入框上方的斜杠命令胶囊（与连接器胶囊同排显示，发送时自动拼在正文前）。 */
    private val _slashChips = MutableStateFlow<List<String>>(emptyList())
    val slashChips = _slashChips.asStateFlow()
    fun addSlashChip(cmd: String) {
        val c = cmd.trim()
        if (c.isNotBlank() && c !in _slashChips.value) _slashChips.value = _slashChips.value + c
    }
    fun removeSlashChip(cmd: String) { _slashChips.value = _slashChips.value.filterNot { it == cmd } }

    /** 读取相机/相册/文件选出的内容（在 ViewModel 里做，菜单关了也不会中断）。 */
    fun addFromUris(uris: List<android.net.Uri>) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            uris.forEach { u ->
                runCatching { Attachments.load(ctx, u) }
                    .onSuccess { addAttachment(it) }
                    .onFailure { _toast.tryEmit("附件读取失败：" + (it.message ?: it.javaClass.simpleName)) }
            }
        }
    }

    /** 把从剪贴板或输入法粘贴进来的图片字节转成附件。 */
    fun addPastedBytes(name: String, mime: String, bytes: ByteArray) {
        viewModelScope.launch {
            runCatching { Attachments.loadBytes(name, mime, bytes) }
                .onSuccess { addAttachment(it) }
                .onFailure { _toast.tryEmit("粘贴图片失败：" + (it.message ?: it.javaClass.simpleName)) }
        }
    }

    /** 权限 = 电脑上 Antigravity 的全局权限设置，两边同步。 */
    private val _preset = MutableStateFlow("")
    val preset = _preset.asStateFlow()
    private val _sandboxAvailable = MutableStateFlow(false)
    val sandboxAvailable = _sandboxAvailable.asStateFlow()
    /** 沙盒模式三态：null = 跟随全局 / 未显式指定，true = 开启，false = 关闭 */
    private val _sandboxMode = MutableStateFlow<Boolean?>(null)
    val sandboxMode = _sandboxMode.asStateFlow()
    /** 终端命令自动执行策略（OFF / AUTO / EAGER / PROCEED_IN_SANDBOX） */
    private val _autoExecPolicy = MutableStateFlow("")
    val autoExecPolicy = _autoExecPolicy.asStateFlow()
    /** 与电脑同步的对话分组列表 */
    private val _groups = MutableStateFlow<List<ConvGroup>>(emptyList())
    val groups = _groups.asStateFlow()
    /** 侧边栏排序（last_updated / last_user_prompt）与未读筛选（本地持久化） */
    private val _convSort = MutableStateFlow(prefs.convSort)
    val convSort = _convSort.asStateFlow()
    private val _convFilterUnread = MutableStateFlow(prefs.convFilterUnread)
    val convFilterUnread = _convFilterUnread.asStateFlow()
    fun setConvSort(mode: String) { prefs.convSort = mode; _convSort.value = mode }

    // 置顶会话自己的排序（同电脑端：最近更新 / 最近提问 / 自定义顺序）。电脑端的自定义顺序也只存在本机，这里存手机上
    private val _pinnedSort = MutableStateFlow(prefs.pinnedSort); val pinnedSort = _pinnedSort.asStateFlow()
    private val _pinnedOrder = MutableStateFlow(prefs.pinnedOrder); val pinnedOrder = _pinnedOrder.asStateFlow()
    /** 切到“自定义顺序”时，以当前看到的顺序作为起点 */
    fun setPinnedSort(mode: String, currentIds: List<String>) {
        if (mode == "custom" && _pinnedSort.value != "custom") setPinnedOrder(currentIds)
        prefs.pinnedSort = mode; _pinnedSort.value = mode
        viewModelScope.launch { runCatching { api.setPinned(sort = mode) } } // 同步到电脑
    }
    private fun setPinnedOrder(ids: List<String>) {
        prefs.pinnedOrder = ids; _pinnedOrder.value = ids
        viewModelScope.launch { runCatching { api.setPinned(order = ids) } } // 同步到电脑
    }
    /** 拖动置顶对话换位置（steps 为正往下、为负往上）；拖动后自动切到“自定义顺序”（同电脑端） */
    fun movePinnedBy(id: String, steps: Int, shownIds: List<String>) {
        val l = shownIds.toMutableList(); val i = l.indexOf(id)
        if (i < 0 || steps == 0) return
        l.removeAt(i); l.add((i + steps).coerceIn(0, l.size), id)
        setPinnedOrder(l)
        if (_pinnedSort.value != "custom") { prefs.pinnedSort = "custom"; _pinnedSort.value = "custom"; viewModelScope.launch { runCatching { api.setPinned(sort = "custom") } } }
    }

    /** 自定义顺序下把某个置顶对话上移/下移一位（shownIds = 当前显示的顺序） */
    fun movePinned(id: String, up: Boolean, shownIds: List<String>) {
        val l = shownIds.toMutableList(); val i = l.indexOf(id); val j = if (up) i - 1 else i + 1
        if (i < 0 || j !in l.indices) return
        l[i] = l[j]; l[j] = id
        setPinnedOrder(l)
    }
    fun setConvFilterUnread(on: Boolean) { prefs.convFilterUnread = on; _convFilterUnread.value = on }
    /** 电脑上当前选的模型（未单独选过的对话和新对话默认跟随它）。 */
    private var pcModel = ""
    private var pcOrchestratorModel = ""
    private var pcOrchestratorExecutorModel = ""

    fun setPreset(p: String) {
        val old = _preset.value
        _preset.value = p
        viewModelScope.launch {
            runCatching { api.setSync(preset = p) }.onFailure { _preset.value = old; _toast.tryEmit("设置权限失败：" + err(it)) }
        }
    }

    fun setSandboxMode(v: Boolean?) {
        val old = _sandboxMode.value
        _sandboxMode.value = v
        viewModelScope.launch {
            runCatching { api.setSync(enableTerminalSandboxSet = true, enableTerminalSandbox = v) }
                .onFailure { _sandboxMode.value = old; _toast.tryEmit("设置沙盒模式失败：" + err(it)) }
        }
    }

    fun setAutoExecPolicy(p: String) {
        val old = _autoExecPolicy.value
        _autoExecPolicy.value = p
        viewModelScope.launch {
            runCatching { api.setSync(autoExecutionPolicy = p) }
                .onFailure { _autoExecPolicy.value = old; _toast.tryEmit("设置权限失败：" + err(it)) }
        }
    }

    fun createGroup(name: String, moveCid: String? = null) {
        viewModelScope.launch {
            runCatching {
                val gid = api.manageGroup("create", name = name)
                if (gid.isNotBlank() && !moveCid.isNullOrBlank()) {
                    api.annotate(moveCid, JSONObject().put("groupId", gid))
                }
                gid
            }.onSuccess {
                _toast.tryEmit("已新建分组")
                loadSync()
                if (!moveCid.isNullOrBlank()) refreshList()
            }.onFailure { _toast.tryEmit("操作失败：" + err(it)) }
        }
    }

    fun moveToGroup(cid: String, groupId: String) = annotate(
        cid,
        JSONObject().put("groupId", groupId),
        if (groupId.isBlank()) "已移出分组" else "已移到分组",
    )

    fun loadSync() {
        viewModelScope.launch {
            runCatching { api.sync() }.onSuccess { applySync(it) }
        }
    }

    /** 电脑那边的选择变了：权限、沙盒、分组实时跟随电脑；模型只更新未在手机上单独选过的对话和新对话。 */
    private fun applySync(st: SyncState) {
        if (st.preset.isNotBlank()) _preset.value = st.preset
        if (st.model.isNotBlank()) {
            pcModel = st.model
            prefs.model = st.model
        }
        pcOrchestratorModel = st.orchestratorModel
        pcOrchestratorExecutorModel = st.orchestratorExecutorModel
        applyEffectiveModel()
        _sandboxAvailable.value = st.sandboxAvailable
        _sandboxMode.value = st.enableTerminalSandbox
        _autoExecPolicy.value = st.autoExecutionPolicy
        _groups.value = st.groups
        // 置顶会话的排序和自定义顺序以电脑为准
        st.pinnedSort?.let { if (it != _pinnedSort.value) { prefs.pinnedSort = it; _pinnedSort.value = it } }
        st.pinnedOrder?.let { if (it != _pinnedOrder.value) { prefs.pinnedOrder = it; _pinnedOrder.value = it } }
    }

    private val _skills = MutableStateFlow<List<Skill>>(emptyList())
    val skills = _skills.asStateFlow()
    private val _rules = MutableStateFlow<List<RuleItem>>(emptyList())
    val rules = _rules.asStateFlow()
    private val _mcp = MutableStateFlow<List<McpServer>?>(null)
    val mcp = _mcp.asStateFlow()
    private val _connectors = MutableStateFlow<List<Connector>?>(null)
    val connectors = _connectors.asStateFlow()
    fun loadConnectors() {
        viewModelScope.launch { runCatching { api.connectors() }.onSuccess { _connectors.value = it }.onFailure { _connectors.value = emptyList(); _toast.tryEmit("读取连接器失败：" + err(it)) } }
    }
    fun toggleConnector(c: Connector, on: Boolean) {
        _connectors.value = _connectors.value?.map { if (it.key == c.key && it.kind == c.kind) it.copy(enabled = on) else it }
        viewModelScope.launch {
            runCatching { api.toggleConnector(c, on) }.onFailure { _toast.tryEmit("操作失败：" + err(it)) }
            loadConnectors()
        }
    }

    fun loadExtras() {
        loadConnectors()
        viewModelScope.launch { runCatching { api.skillsAndRules() }.onSuccess { _skills.value = it.first; _rules.value = it.second } }
        viewModelScope.launch { runCatching { api.mcpServers() }.onSuccess { _mcp.value = it }.onFailure { _mcp.value = emptyList() } }
    }
    /**
     * 提前把插件简介、分类、技能说明这些基本不变的内容翻译好并存下来（思考过程除外），
     * 打开“自定义”页、点翻译时直接显示，不用现等谷歌翻译。
     */
    private suspend fun prefetchTranslations() {
        val lang = com.local.agremote.ui.I18n.currentLang
        val m = marketAll ?: runCatching { api.market("") }.getOrNull()?.also { marketAll = it; if (_market.value == null) _market.value = it }
        val sk = _skills.value.ifEmpty { runCatching { api.skills() }.getOrNull()?.also { _skills.value = it } ?: emptyList() }
        val texts = buildList {
            m?.items?.forEach { add(zh(it.description)) }
            m?.groups?.forEach { add(zh(it.name)); add(zh(it.description)) }
            sk.forEach { add(zh(it.description)) }
        }.filter { t ->
            // 和页面上的判断一致：目标是英文时翻非英文的，其他语言时翻英文的
            t.isNotBlank() && (if (lang == "en") !com.local.agremote.ui.needsGoogleTranslate(t) else com.local.agremote.ui.needsGoogleTranslate(t))
        }
        runCatching { Translator.prefetch(texts, lang) }
    }

    /** 单个 MCP 工具的开关（先在界面上改，再写回电脑）。 */
    fun toggleMcpTool(server: String, tool: String, enabled: Boolean) {
        _mcp.value = _mcp.value?.map { s -> if (s.name != server) s else s.copy(toolList = s.toolList.map { if (it.name == tool) it.copy(enabled = enabled) else it }) }
        viewModelScope.launch {
            runCatching { api.mcpTool(server, tool, enabled) }.onFailure { _toast.tryEmit("操作失败：" + err(it)) }
            runCatching { api.mcpServers() }.onSuccess { _mcp.value = it }
        }
    }

    /** 允许 AI 额度超限使用。 */
    fun setUseAiCredits(on: Boolean) {
        _account.value = _account.value?.copy(useAiCredits = on)
        viewModelScope.launch {
            runCatching { api.setUseAiCredits(on) }.onFailure { _toast.tryEmit("操作失败：" + err(it)); _account.value = _account.value?.copy(useAiCredits = !on) }
        }
    }

    /** 用一句推荐提示词开新对话（填进输入框，不直接发送）。 */
    fun startWithPrompt(prompt: String) {
        newChat()
        updateDraft(null, prompt)
    }

    fun toggleMcp(name: String, enabled: Boolean) {
        viewModelScope.launch {
            runCatching { api.mcpToggle(name, enabled) }.onFailure { _toast.tryEmit("操作失败：" + err(it)) }
            runCatching { api.mcpServers() }.onSuccess { _mcp.value = it }
        }
    }

    /** 消息里附件图片的缓存。 */
    private val mediaCache = android.util.LruCache<String, android.graphics.Bitmap>(24)
    /** 取消息附件的原始内容（图片、文件）。 */
    suspend fun mediaBytes(a: StepAttachment): ByteArray = api.media(a.path, _chat.value.id ?: "", a.ref)

    private val _preview = MutableStateFlow<com.local.agremote.ui.PreviewItem?>(null)
    val preview = _preview.asStateFlow()
    fun openPreview(item: com.local.agremote.ui.PreviewItem?) { _preview.value = item }
    fun previewOf(a: StepAttachment) = com.local.agremote.ui.PreviewItem(a.name, a.mime) {
        runCatching { mediaBytes(a) }.onFailure { _toast.tryEmit("读取附件失败：" + err(it)) }.getOrNull()
    }

    /** 回复里的链接：电脑上的文件（file:///C:/… 或 C:/…）从电脑取回来预览；APK 下载用系统浏览器，其他网页走内置浏览器（电脑网络）。 */
    fun openLink(url: String) {
        val trimmed = url.trim()
        val m = Regex("^(?:file:///?)?([A-Za-z]:[\\\\/].+)$").find(trimmed)
        if (m != null) {
            val path = runCatching { java.net.URLDecoder.decode(m.groupValues[1].replace("+", "%2B"), "UTF-8") }
                .getOrElse { m.groupValues[1] }.substringBefore('#').replace('\\', '/')
            val name = path.substringAfterLast('/')
            openPreview(previewOf(StepAttachment(name, Attachments.mimeOf(name), path)))
        } else if ((trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) &&
            !trimmed.endsWith("/apk", true) && !trimmed.endsWith(".apk", true)) {
            when (_linkOpenMode.value) {
                "system" -> com.local.agremote.ui.openWebLink(getApplication(), trimmed)
                "chooser" -> com.local.agremote.ui.openWebLinkChooser(getApplication(), trimmed)
                "builtin" -> openBrowser(trimmed)
                else -> _pendingLinkUrl.value = trimmed
            }
        } else {
            com.local.agremote.ui.openWebLink(getApplication(), trimmed)
        }
    }

    suspend fun mediaBitmap(a: StepAttachment): android.graphics.Bitmap? {
        val key = a.path.ifBlank { (_chat.value.id ?: "") + "#" + a.ref }
        mediaCache.get(key)?.let { return it }
        return runCatching {
            val bytes = mediaBytes(a)
            withContext(Dispatchers.Default) {
                val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                var k = 1
                while (maxOf(o.outWidth, o.outHeight) / (k * 2) >= 720) k *= 2
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, android.graphics.BitmapFactory.Options().apply { inSampleSize = k })
            }
        }.getOrNull()?.also { mediaCache.put(key, it) }
    }

    suspend fun videoThumbBitmap(a: StepAttachment): android.graphics.Bitmap? {
        val key = "v:" + a.path.ifBlank { (_chat.value.id ?: "") + "#" + a.ref }
        mediaCache.get(key)?.let { return it }
        // 大视频不为了一张缩略图整个下载（经 Tailscale 中继可能要好几分钟），只显示播放图标
        if (a.size > 20L * 1024 * 1024) return null
        return runCatching {
            val bytes = mediaBytes(a)
            withContext(Dispatchers.IO) {
                val dir = java.io.File(getApplication<Application>().cacheDir, "vthumb").apply { mkdirs() }
                val ext = a.name.substringAfterLast('.', "mp4").take(6)
                val f = java.io.File(dir, "${key.hashCode().toUInt()}.$ext")
                f.writeBytes(bytes)
                Attachments.videoThumbFromFile(f)
            }
        }.getOrNull()?.also { mediaCache.put(key, it) }
    }

    /** Antigravity 自带的中文词条：有官方译名就用。 */
    private val _i18n = MutableStateFlow(runCatching {
        JSONObject(prefs.i18nJson).let { o -> o.keys().asSequence().associateWith { o.optString(it) } }
    }.getOrElse { emptyMap() })
    val i18n = _i18n.asStateFlow()
    /** Antigravity 官方中文译文：只在简体中文界面用；其他语言保持英文原文，再由谷歌翻译成对应语言。 */
    fun zh(s: String): String = if (com.local.agremote.ui.I18n.currentLang == "zh-CN") _i18n.value[s] ?: s else s

    // ---------- 语音输入状态 ----------
    private val _recording = MutableStateFlow(false)
    val recording = _recording.asStateFlow()
    private val _sttFinalizing = MutableStateFlow(false)
    val sttFinalizing = _sttFinalizing.asStateFlow()
    private val _sttText = MutableStateFlow("")
    val sttText = _sttText.asStateFlow()
    /** 识别结果里已经确认的前半段（其余是还会变的临时结果）。 */
    private val _sttStable = MutableStateFlow("")
    val sttStable = _sttStable.asStateFlow()
    /** 识别结果：text + 是否直接发送。 */
    private val _sttResult = MutableSharedFlow<Pair<String, Boolean>>(extraBufferCapacity = 4)
    val sttResult = _sttResult.asSharedFlow()
    /** 声纹：最近若干个 50ms 片段的音量（0..1）。 */
    private val _levels = MutableStateFlow<List<Float>>(emptyList())
    val levels = _levels.asStateFlow()
    @Volatile private var stopMode = "keep" // keep / send / cancel
    @Volatile private var sttSid: String? = null
    private var recJob: Job? = null
    @Volatile private var recGen = 0 // 第几次录音：旧的那次收尾时不碰新这次的状态

    // ---------- 配对 ----------
    private val _hosts = MutableStateFlow(prefs.savedHosts)
    val hosts = _hosts.asStateFlow()
    private val _activeHostId = MutableStateFlow(prefs.activeHostId.ifBlank { prefs.savedHosts.firstOrNull()?.id ?: "" })
    val activeHostId = _activeHostId.asStateFlow()

    private fun applyHost(h: SavedHost, reconnect: Boolean = true) {
        prefs.activeHostId = h.id
        prefs.host = h.host
        prefs.port = h.port
        prefs.token = h.token
        _activeHostId.value = h.id
        _paired.value = h.token.isNotBlank()
        if (reconnect) {
            if (_attachments.value.any { it.remotePath.isNotBlank() }) {
                _attachments.value = _attachments.value.map { it.copy(remotePath = "") }
            }
            WatchService.restart(getApplication()) // 后台通知也改连新电脑
            stop()
            _link.value = Link.Connecting
            _list.value = emptyList()
            _chat.value = ChatState(id = null)
            _models.value = emptyList()
            _account.value = null
            _projects.value = emptyList()
            _overview.value = OverviewData()
            _drafts.value = emptyMap()
            _pcBrowserTabs.value = BrowserTabsData()
            // 这些也都是上一台电脑的：头像、权限、Orchestrator 设置、新对话要进的项目、电脑上的模型、插件/自动化/扩展/连接器
            _avatar.value = null; _preset.value = ""; _orchestratorModel.value = ""; _orchestratorExecutorModel.value = ""
            newChatProject = ""; pcModel = ""; pcOrchestratorModel = ""; pcOrchestratorExecutorModel = ""; newChatChoice = null
            applyEffectiveModel()
            _automations.value = null; _plugins.value = null; _market.value = null; marketAll = null; _marketAll.value = null
            _customizations.value = null; _connectors.value = null
            start()
        }
    }

    suspend fun pair(host: String, port: Int, code: String, deviceName: String = ""): String? {
        val cleanHost = host.trim()
        val cleanName = deviceName.trim().ifBlank { cleanHost }
        return runCatching {
            val tok = api.pairAt(cleanHost, port, code.trim(), Build.MODEL ?: "手机")
            val cur = prefs.savedHosts.toMutableList()
            val existIdx = cur.indexOfFirst { it.host.equals(cleanHost, true) && it.port == port }
            val entry = if (existIdx >= 0) {
                cur[existIdx].copy(name = cleanName, token = tok).also { cur[existIdx] = it }
            } else {
                SavedHost(java.util.UUID.randomUUID().toString(), cleanName, cleanHost, port, tok).also { cur.add(it) }
            }
            prefs.savedHosts = cur
            _hosts.value = cur
            applyHost(entry, reconnect = true)
            null
        }.getOrElse { it.message ?: "连接失败" }
    }

    fun switchHost(id: String) {
        val target = _hosts.value.find { it.id == id } ?: return
        if (target.id == _activeHostId.value && _paired.value) return
        applyHost(target, reconnect = true)
        _toast.tryEmit(target.name)
    }

    fun updateHost(id: String, name: String, host: String, port: Int) {
        val cleanHost = host.trim()
        if (cleanHost.isBlank()) return
        val cleanName = name.trim().ifBlank { cleanHost }
        val cur = _hosts.value.map {
            if (it.id == id) it.copy(name = cleanName, host = cleanHost, port = port) else it
        }
        prefs.savedHosts = cur
        _hosts.value = cur
        if (id == _activeHostId.value) {
            val active = cur.find { it.id == id } ?: return
            val addrChanged = prefs.host != active.host || prefs.port != active.port
            applyHost(active, reconnect = addrChanged)
        }
        _toast.tryEmit("已保存")
    }

    fun removeHost(id: String) {
        val cur = _hosts.value.filterNot { it.id == id }
        prefs.savedHosts = cur
        _hosts.value = cur
        if (id == _activeHostId.value) {
            val next = cur.firstOrNull()
            if (next != null) {
                applyHost(next, reconnect = true)
            } else {
                prefs.activeHostId = ""
                prefs.token = ""
                _activeHostId.value = ""
                _paired.value = false
                stop()
            }
        }
    }

    fun unpair() {
        val curId = _activeHostId.value
        if (curId.isNotBlank() && _hosts.value.any { it.id == curId }) {
            removeHost(curId)
        } else {
            prefs.token = ""
            _paired.value = false
            stop()
        }
    }

    // ---------- 前后台 ----------
    fun start() {
        if (!_paired.value || events?.isActive == true) return
        refreshList()
        loadModels()
        loadSync()
        Translator.init(getApplication<Application>().filesDir)
        viewModelScope.launch {
            if (_i18n.value.isEmpty()) runCatching { api.i18n() }.onSuccess { _i18n.value = it }
            prefetchTranslations()
        }
        if (_account.value == null) viewModelScope.launch { runCatching { api.account() }.onSuccess { _account.value = it } }
        loadVoiceConfig()
        _chat.value.id?.let { reloadChat(it, full = false) }
        events = viewModelScope.launch(Dispatchers.IO) { eventLoop() }
    }

    fun stop() {
        events?.cancel(); events = null
    }

    private suspend fun eventLoop() {
        var backoff = 1000L
        // 启动（或换电脑）后还没连上过：连接超时放宽，第一次失败不报离线、马上再试一次（Tailscale 隧道冷启动慢）
        var everConnected = false
        var firstTries = 0
        while (currentCoroutineContext().isActive) {
            try {
                val call = (if (everConnected) api.streamClient else api.firstStreamClient).newCall(api.eventsRequest())
                // 换电脑/退到后台取消时立刻断开这条连接（不然它还挂着，收尾时会把新电脑的状态改坏）
                val h = currentCoroutineContext()[Job]?.invokeOnCompletion { call.cancel() }
                try { call.execute().use { resp ->
                    if (resp.code == 401) { if (currentCoroutineContext().isActive) withContext(Dispatchers.Main) { unpair() }; return }
                    if (!resp.isSuccessful) throw ApiException(resp.code, "HTTP ${resp.code}")
                    backoff = 1000L
                    everConnected = true
                    val src = resp.body.source()
                    while (currentCoroutineContext().isActive) {
                        val line = src.readUtf8Line() ?: break
                        if (!line.startsWith("data: ")) continue
                        val ev = JSONObject(line.removePrefix("data: "))
                        when (ev.optString("type")) {
                            "alive" -> withContext(Dispatchers.Main) {
                                val wasOffline = _link.value != Link.Online
                                _link.value = if (ev.optBoolean("ls")) Link.Online else Link.NoAntigravity
                                // 连上或重连时补拉模型列表、电脑当前同步状态，以及断线期间漏掉的会话与当前对话
                                if (_link.value == Link.Online) {
                                    if (_models.value.isEmpty() && !modelsLoading) loadModels()
                                    if (wasOffline) {
                                        loadSync()
                                        loadDrafts()
                                        refreshList()
                                        _chat.value.id?.let { reloadChat(it, full = false) }
                                    }
                                }
                            }
                            "stt" -> if (ev.optString("sid") == sttSid) { _sttText.value = ev.optString("text"); _sttStable.value = ev.optString("stable") }
                            "draft" -> withContext(Dispatchers.Main) {
                                val k = ev.optString("cid")
                                val txt = ev.optString("text")
                                // 本机正在保存这条草稿时不让电脑端的旧值覆盖（保存完的任务不算）
                                if (k.isNotBlank() && draftSaveJobs[k]?.isActive != true) {
                                    _drafts.value = if (txt.isEmpty()) _drafts.value - k else _drafts.value + (k to txt)
                                }
                            }
                            "sync" -> withContext(Dispatchers.Main) {
                                applySync(api.parseSync(ev))
                                ev.optJSONObject("voice")?.let { v -> _voiceCfg.value = _voiceCfg.value.copy(settings = parseVoiceSettings(v)) }
                                if (_market.value != null) loadMarket()
                            }
                            "changed" -> withContext(Dispatchers.Main) {
                                val ids = ev.optJSONArray("ids") ?: JSONArray()
                                refreshList()
                                val cur = _chat.value.id
                                if (cur != null && (0 until ids.length()).any { ids.getString(it) == cur }) reloadChat(cur, full = false)
                            }
                            "streaming" -> withContext(Dispatchers.Main) {
                                val ids = ev.optJSONArray("ids") ?: JSONArray()
                                val cur = _chat.value.id
                                if (cur != null && (0 until ids.length()).any { ids.getString(it) == cur }) reloadChat(cur, full = false)
                            }
                        }
                    }
                }
                } finally { h?.dispose() }
            } catch (e: Exception) {
                if (!currentCoroutineContext().isActive) return
            }
            if (!currentCoroutineContext().isActive) return // 已经换了电脑：不碰新电脑的连接状态
            if (!everConnected && firstTries++ == 0) continue
            _link.value = Link.Offline
            delay(backoff)
            backoff = (backoff * 2).coerceAtMost(15000L)
        }
    }

    // ---------- 列表 ----------
    /** 用户手动在菜单里标为未读的对话，避免自动已读立刻覆盖。 */
    private val manuallyUnread = mutableSetOf<String>()
    private var lastViewedId = ""
    private var lastViewedAt = 0L

    private fun markViewed(id: String, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && id == lastViewedId && now - lastViewedAt < 1500L) return
        lastViewedId = id
        lastViewedAt = now
        _list.value = _list.value.map { if (it.id == id && it.unread) it.copy(unread = false) else it }
        _chat.value.let { st -> if (st.id == id && st.conv?.unread == true) _chat.value = st.copy(conv = st.conv.copy(unread = false)) }
        viewModelScope.launch { runCatching { api.annotate(id, JSONObject().put("viewed", true)) } }
    }

    private val _listLoading = MutableStateFlow(true)
    val listLoading = _listLoading.asStateFlow()
    private val _listHasMore = MutableStateFlow(false)
    val listHasMore = _listHasMore.asStateFlow()
    private var listLimit = 25
    private var loadingMoreList = false

    private fun applyConvList(raw: List<Conversation>) {
        val cur = _chat.value.id
        val autoRead = cur != null && AppState.foreground && cur !in manuallyUnread
        val list = if (autoRead && raw.any { it.id == cur && it.unread }) {
            markViewed(cur)
            raw.map { if (it.id == cur) it.copy(unread = false) else it }
        } else raw
        _list.value = list
        if (_link.value == Link.Connecting) _link.value = Link.Online
        cur?.let { id -> list.find { c -> c.id == id }?.let { c -> _chat.value = _chat.value.copy(conv = c) } }
    }

    /** 默认只拉前 listLimit 条（首屏 25 条），不一次性拉全量历史；往下滑到底部时再按需加载更多。 */
    fun refreshList() {
        refreshProjects()
        viewModelScope.launch {
            if (_list.value.isEmpty()) _listLoading.value = true
            runCatching { api.conversationsPage(listLimit) }
                .onSuccess { page ->
                    applyConvList(page.items)
                    _listLoading.value = false
                    _listHasMore.value = page.total > page.items.size
                }
                .onFailure {
                    _listLoading.value = false
                    if (it is ApiException && it.code == 401) unpair()
                }
        }
    }

    fun loadMoreConversations() {
        if (loadingMoreList || !_listHasMore.value) return
        loadingMoreList = true
        listLimit += 30
        viewModelScope.launch {
            runCatching { api.conversationsPage(listLimit) }
                .onSuccess { page ->
                    applyConvList(page.items)
                    _listHasMore.value = page.total > page.items.size
                }
            loadingMoreList = false
        }
    }

    fun loadAllConversations() {
        if (!_listHasMore.value && _list.value.isNotEmpty()) return
        viewModelScope.launch {
            runCatching { api.conversationsPage(0) }
                .onSuccess { page ->
                    listLimit = maxOf(listLimit, page.items.size)
                    applyConvList(page.items)
                    _listHasMore.value = false
                }
        }
    }

    // ---------- 模型 / 账户 ----------
    @Volatile private var modelsLoading = false

    fun loadModels() {
        if (modelsLoading) return
        modelsLoading = true
        viewModelScope.launch {
            runCatching { api.models() }.also { modelsLoading = false }.onSuccess { (def, list, roles) ->
                defaultModel = def
                _models.value = list
                _orchestratorRoles.value = roles
                applyEffectiveModel()
            }
        }
    }

    fun isOrchestratorModel(m: ModelInfo?): Boolean =
        m != null && (m.id == "gemini-pro-coordinator" || m.id == "gemini-pro-orchestrator" || m.id.startsWith("gemini-pro-orchestrator-"))

    private fun orchestratorEntryModel(): String? = _models.value.firstOrNull { isOrchestratorModel(it) }?.model

    fun pickModel(model: String) {
        saveCurrentChoice { it.copy(model = model) }
    }

    fun pickOrchestratorModel(model: String) {
        val oldSel = _selected.value
        val cur = _models.value.find { it.model == oldSel }
        val switchTo = if (!isOrchestratorModel(cur)) orchestratorEntryModel() else null
        saveCurrentChoice { curChoice ->
            val nextModel = switchTo ?: curChoice.model.takeIf { it.isNotBlank() } ?: oldSel
            curChoice.copy(model = nextModel, orchestratorModel = model)
        }
    }

    fun pickOrchestratorExecutorModel(model: String) {
        val oldSel = _selected.value
        val cur = _models.value.find { it.model == oldSel }
        val switchTo = if (!isOrchestratorModel(cur)) orchestratorEntryModel() else null
        saveCurrentChoice { curChoice ->
            val nextModel = switchTo ?: curChoice.model.takeIf { it.isNotBlank() } ?: oldSel
            curChoice.copy(model = nextModel, orchestratorExecutorModel = model)
        }
    }

    fun loadAccount() {
        viewModelScope.launch {
            runCatching { api.account() }.onSuccess { _account.value = it }.onFailure { _toast.tryEmit("读取额度失败：" + err(it)) }
            loadModels()
        }
    }

    /** 账号头像（侧边栏左下角，点开是设置）。 */
    private val _avatar = MutableStateFlow<android.graphics.Bitmap?>(null)
    val avatar = _avatar.asStateFlow()
    fun loadAvatar() {
        viewModelScope.launch {
            runCatching { api.avatar() }.getOrNull()?.let { b ->
                withContext(Dispatchers.Default) { android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size) }?.let { _avatar.value = it }
            }
        }
    }

    /** 读回手机浏览器的标签页：(标签页, 当前标签 id, 上次的模式 live/web)。 */
    fun loadBrowserTabs(): Triple<List<BrowserTab>, String, String> = runCatching {
        val o = JSONObject(prefs.browserTabs)
        val a = o.optJSONArray("tabs") ?: JSONArray()
        val tabs = (0 until a.length()).map { i -> a.getJSONObject(i).let { BrowserTab(it.optString("id"), it.optString("url"), it.optString("title"), "", "", "", it.optBoolean("pinned")) } }
            .filter { it.id.isNotBlank() } // 网址为空的是主页标签
        Triple(tabs, o.optString("active"), o.optString("mode", "live"))
    }.getOrDefault(Triple(emptyList(), "", "live"))

    fun saveBrowserTabs(tabs: List<BrowserTab>, active: String, mode: String) {
        val a = JSONArray()
        tabs.forEach { a.put(JSONObject().put("id", it.id).put("url", it.url).put("title", it.title).put("pinned", it.pinned)) }
        prefs.browserTabs = JSONObject().put("tabs", a).put("active", active).put("mode", mode).toString()
    }

    /** 网页翻译：把页面上的文字整批交给电脑翻译（不存盘）。 */
    suspend fun translatePageTexts(texts: List<String>, lang: String): Map<String, String> {
        val target = when (lang) { "zh-HK" -> "zh-TW"; "" -> "zh-CN"; else -> lang }
        val out = HashMap<String, String>()
        for (chunk in texts.chunked(1000)) runCatching { out.putAll(api.translateMany(chunk, target, keep = false)) }
        return out
    }

    /** 浏览器首页里删掉的“当前对话中的链接”（这次打开 App 期间不再显示）。 */
    private val _hiddenLinks = MutableStateFlow<Set<String>>(emptySet())
    val hiddenLinks = _hiddenLinks.asStateFlow()
    fun hideLink(url: String) { _hiddenLinks.value = _hiddenLinks.value + url }

    /** 静默刷新额度（顶栏的 5 小时额度圆环用），失败不提示。 */
    fun refreshQuota() {
        viewModelScope.launch { runCatching { api.account() }.onSuccess { _account.value = it } }
    }

    /** 当前模型所在额度组的 5 小时限额（比如 Opus 5.5 属于“Claude and GPT models”）。 */
    fun fiveHourBucket(model: String): QuotaBucket? {
        val a = _account.value ?: return null
        val m = _models.value.find { it.model == model } ?: return null
        val names = listOf(m.label, m.family).filter { it.isNotBlank() }
        val g = a.groups.find { g -> g.models.any { gm -> names.any { n -> n.startsWith(gm, true) || gm.startsWith(n, true) } } } ?: return null
        return g.buckets.find { it.window == "5h" } ?: g.buckets.find { it.name.contains("Five", true) }
    }

    // ---------- 对话 ----------
    /** 在某个项目里开新对话。 */
    fun newChatInProject(projectId: String) {
        newChat()
        newChatProject = projectId
        _newChatProjectName.value = _projects.value.find { it.id == projectId }?.name ?: ""
    }

    fun newChat() {
        _parentStack.value = emptyList()
        chatJob?.cancel()
        backfillJob?.cancel()
        chatLoadedFrom = 0
        newChatProject = ""
        _newChatProjectName.value = ""
        _chat.value = ChatState(id = null)
        newChatChoice = null
        applyEffectiveModel()
    }

    private fun persistChatCache(id: String, conv: Conversation?, steps: List<Step>, loadedFrom: Int, model: String) {
        if (steps.isEmpty()) return
        val updated = conv?.updated ?: _list.value.find { it.id == id }?.updated ?: ""
        val maxStep = steps.lastOrNull()?.i?.plus(1) ?: (loadedFrom + steps.size)
        val total = maxOf(conv?.steps ?: 0, maxStep)
        viewModelScope.launch {
            chatCache.save(CachedChat(id, updated, total, loadedFrom, model, steps))
        }
    }

    fun openSubagent(subagentId: String, titleHint: String = "", fromOverview: Boolean = false) {
        val curId = _chat.value.id
        if (curId != null && curId != subagentId) {
            _parentStack.value = _parentStack.value + ParentEntry(curId, reopenOverview = fromOverview)
        }
        val placeholder = Conversation(
            id = subagentId,
            title = titleHint.ifBlank { "子代理" },
            status = "idle",
            steps = 0,
            updated = "",
            workspace = "",
            parentId = curId ?: "",
            isSubagent = true,
        )
        openChat(subagentId, keepStack = true, placeholderConv = placeholder)
    }

    fun backToParent(onReopenOverview: () -> Unit = {}): Boolean {
        val stack = _parentStack.value
        val curId = _chat.value.id
        val entry = stack.lastOrNull()
            ?: _chat.value.conv?.parentId?.takeIf { it.isNotBlank() && it != curId }?.let { ParentEntry(it, false) }
            ?: return false
        if (entry.id == curId) return false
        if (stack.isNotEmpty()) _parentStack.value = stack.dropLast(1)
        openChat(entry.id, keepStack = true)
        if (entry.reopenOverview) onReopenOverview()
        return true
    }

    fun openChat(id: String, keepStack: Boolean = false, placeholderConv: Conversation? = null) {
        if (!keepStack) _parentStack.value = emptyList()
        manuallyUnread.remove(id)
        if (_chat.value.id == id) {
            if (_list.value.find { it.id == id }?.unread == true) markViewed(id, force = true)
            return
        }
        chatJob?.cancel()
        chatJobId = id
        chatPending = false; chatPendingFull = false
        backfillJob?.cancel()
        backfillJob = null
        chatLoadedFrom = 0
        val knownConv = _list.value.find { it.id == id } ?: placeholderConv
        val isSub = knownConv?.isSubagent == true
        val memHit = chatCache.getMemory(id)
        if (memHit != null) {
            val actualFrom = memHit.steps.firstOrNull()?.i ?: memHit.loadedFrom
            chatLoadedFrom = actualFrom
            _chat.value = ChatState(
                id = id,
                conv = knownConv?.copy(unread = false),
                steps = memHit.steps,
                loading = false,
                hasMoreHistory = actualFrom > 0,
                model = memHit.model,
            )
            applyEffectiveModel(memHit.model)
            val unchanged = knownConv != null && knownConv.status == "idle" &&
                knownConv.updated.isNotBlank() && knownConv.updated == memHit.updated &&
                knownConv.steps == memHit.totalSteps
            if (!unchanged) {
                if (knownConv != null && knownConv.steps > 0 && knownConv.steps < actualFrom) {
                    loadChatTailFirst(id, (knownConv.steps - 60).coerceAtLeast(0))
                } else {
                    reloadChat(id, full = false)
                }
            }
            if (!isSub) markViewed(id, force = true)
            return
        }
        _chat.value = ChatState(id, conv = knownConv?.copy(unread = false), loading = true)
        applyEffectiveModel()
        chatJob = viewModelScope.launch {
            val diskHit = chatCache.load(id, api)
            if (_chat.value.id != id) return@launch
            if (diskHit != null) {
                val actualFrom = diskHit.steps.firstOrNull()?.i ?: diskHit.loadedFrom
                chatLoadedFrom = actualFrom
                _chat.value = _chat.value.copy(
                    steps = diskHit.steps,
                    loading = false,
                    hasMoreHistory = actualFrom > 0,
                    model = diskHit.model,
                )
                applyEffectiveModel(diskHit.model)
                val latestConv = _list.value.find { it.id == id } ?: knownConv
                val unchanged = latestConv != null && latestConv.status == "idle" &&
                    latestConv.updated.isNotBlank() && latestConv.updated == diskHit.updated &&
                    latestConv.steps == diskHit.totalSteps
                chatJob = null
                if (!unchanged || chatPending) {
                    val needFull = chatPendingFull
                    chatPending = false; chatPendingFull = false
                    if (latestConv != null && latestConv.steps > 0 && latestConv.steps < actualFrom) {
                        loadChatTailFirst(id, (latestConv.steps - 60).coerceAtLeast(0))
                    } else {
                        reloadChat(id, full = needFull)
                    }
                }
            } else {
                chatJob = null
                chatPending = false; chatPendingFull = false
                val totalSteps = knownConv?.steps ?: 0
                if (totalSteps > 80) {
                    loadChatTailFirst(id, (totalSteps - 60).coerceAtLeast(0))
                } else {
                    reloadChat(id, full = true)
                }
            }
        }
        if (!isSub) markViewed(id, force = true)
    }

    private var chatJob: Job? = null
    private var chatJobId: String? = null
    private var chatPending = false
    private var chatPendingFull = false
    private var backfillJob: Job? = null
    private var chatLoadedFrom: Int = 0

    private fun loadChatTailFirst(id: String, tailOffset: Int) {
        chatJob?.cancel()
        chatJobId = id
        chatPending = false; chatPendingFull = false
        chatJob = viewModelScope.launch {
            runCatching { api.conversation(id, tailOffset) }
                .onSuccess { d ->
                    val now = _chat.value
                    if (now.id != id) return@launch
                    val actualFrom = d.steps.firstOrNull()?.i ?: tailOffset
                    chatLoadedFrom = actualFrom
                    val model = d.model.ifBlank { now.model }
                    val conv = d.conv ?: now.conv
                    val autoRead = AppState.foreground && id !in manuallyUnread && conv?.isSubagent != true
                    val finalConv = if (autoRead && conv?.unread == true) {
                        markViewed(id, force = conv.status == "idle")
                        conv.copy(unread = false)
                    } else conv
                    val filteredQueued = d.queued.filterNot { it.id in deletingQueuedIds }
                    _chat.value = now.copy(
                        conv = finalConv, steps = d.steps, queued = filteredQueued, voiceChats = d.voiceChats, bgTasks = d.bgTasks,
                        planArtifacts = d.planArtifacts,
                        loading = false, hasMoreHistory = actualFrom > 0, error = null, model = model,
                    )
                    persistChatCache(id, finalConv, d.steps, actualFrom, model)
                    applyEffectiveModel(model)
                }
                .onFailure { e ->
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    // 尾部拉取异常时回退到全量加载（先清掉自己这个任务，不然回退会被“正在加载”挡住，界面一直转圈）
                    if (chatJobId == id) chatJob = null
                    reloadChat(id, full = true)
                }
        }
    }

    /** 上滑到顶部未加载区域时分页向前补全历史消息（每次 150 步，秒回不超时，可一直滑到最开头第 0 步）。 */
    fun loadMoreHistory(id: String) {
        if (_chat.value.id != id || chatLoadedFrom <= 0) return
        if (backfillJob?.isActive == true) return
        val endOffset = chatLoadedFrom
        val startOffset = (endOffset - 150).coerceAtLeast(0)
        val pageSize = endOffset - startOffset
        backfillJob = viewModelScope.launch {
            runCatching { api.conversation(id, startOffset, pageSize) }
                .onSuccess { older ->
                    val cur = _chat.value
                    if (cur.id != id || chatLoadedFrom != endOffset) return@onSuccess
                    val chunk = older.steps.filter { it.i < endOffset }
                    // Antigravity 服务端会对超长对话极早期的步骤做裁剪（连续整页全是空占位 hidden），遇到时仅停止继续加载，绝不能把 chatLoadedFrom 归零以免步骤号错位
                    if (chunk.isEmpty() || chunk.all { it.kind == "hidden" }) {
                        val keepFrom = cur.steps.firstOrNull()?.i ?: chatLoadedFrom
                        chatLoadedFrom = keepFrom
                        _chat.value = cur.copy(hasMoreHistory = false)
                        persistChatCache(id, cur.conv, cur.steps, keepFrom, cur.model)
                        return@onSuccess
                    }
                    val merged = (chunk + cur.steps).distinctBy { it.i }.sortedBy { it.i }
                    val actualFrom = merged.firstOrNull()?.i ?: startOffset
                    chatLoadedFrom = actualFrom
                    _chat.value = cur.copy(
                        steps = merged,
                        hasMoreHistory = actualFrom > 0,
                    )
                    persistChatCache(id, cur.conv, merged, actualFrom, cur.model)
                }
        }
    }

    /** 增量刷新：从第一个还没结束的步骤开始重新拉，前面已完成的保留。 */
    fun reloadChat(id: String, full: Boolean) {
        // 旧对话的发送/排队等回调晚到时，别把当前对话正在进行的加载取消掉
        if (_chat.value.id != id) return
        // 同一个对话正在拉：记下来，拉完再补一次；换了对话：直接取消旧的（否则新对话会一直卡在加载中）
        if (chatJob?.isActive == true && chatJobId == id) { chatPending = true; chatPendingFull = chatPendingFull || full; return }
        chatJob?.cancel()
        chatJobId = id
        chatPending = false; chatPendingFull = false
        chatJob = viewModelScope.launch {
            var useFull = full
            do {
                chatPending = false
                // 上一轮请求期间有人要求全量刷新，这一轮就全量
                val isFull = useFull || chatPendingFull
                useFull = false; chatPendingFull = false
                val cur = _chat.value
                if (cur.id != id) return@launch
                val firstOpen = if (isFull) 0 else cur.steps.indexOfFirst { it.status == "running" || it.status == "waiting" || it.status == "queued" }
                    .let { if (it < 0) (cur.steps.size - 1).coerceAtLeast(0) else it }
                val reqOffset = if (isFull || cur.steps.isEmpty()) 0 else cur.steps[firstOpen].i
                runCatching { api.conversation(id, reqOffset) }
                    .onSuccess { d ->
                        val now = _chat.value
                        if (now.id != id) return@launch
                        val serverTotal = d.conv?.steps ?: -1
                        val localMax = now.steps.lastOrNull()?.i?.plus(1) ?: 0
                        if (!isFull && serverTotal in 0 until localMax) {
                            chatCache.remove(id)
                            backfillJob?.cancel()
                            val newOffset = if (serverTotal > 80) (serverTotal - 60).coerceAtLeast(0) else 0
                            val fresh = runCatching { api.conversation(id, newOffset) }.getOrNull()
                            if (fresh != null && _chat.value.id == id) {
                                val actualFrom = fresh.steps.firstOrNull()?.i ?: newOffset
                                chatLoadedFrom = actualFrom
                                val cur2 = _chat.value
                                val model2 = fresh.model.ifBlank { cur2.model }
                                val conv2 = fresh.conv ?: cur2.conv
                                val autoRead2 = AppState.foreground && id !in manuallyUnread && conv2?.isSubagent != true
                                val finalConv2 = if (autoRead2 && conv2?.unread == true) {
                                    markViewed(id, force = conv2.status == "idle")
                                    conv2.copy(unread = false)
                                } else conv2
                                val filteredQueued2 = fresh.queued.filterNot { it.id in deletingQueuedIds }
                                val next2 = cur2.copy(
                                    conv = finalConv2, steps = fresh.steps, queued = filteredQueued2,
                                    voiceChats = fresh.voiceChats, bgTasks = fresh.bgTasks, planArtifacts = fresh.planArtifacts,
                                    loading = false, hasMoreHistory = actualFrom > 0, error = null,
                                    model = model2, pending = null, pendingFiles = emptyList(),
                                )
                                if (next2 != cur2) _chat.value = next2
                                persistChatCache(id, finalConv2, fresh.steps, actualFrom, model2)
                                applyEffectiveModel(model2)
                            }
                            return@onSuccess
                        }
                        if (isFull) {
                            backfillJob?.cancel()
                        }
                        val model = d.model.ifBlank { now.model }
                        val steps = if (isFull) d.steps else (now.steps.filter { it.i < reqOffset } + d.steps).distinctBy { it.i }
                        chatLoadedFrom = steps.firstOrNull()?.i ?: 0
                        val totalUsers = steps.count { it.kind == "user" } + d.queued.size
                        val pending = now.pending?.takeIf { totalUsers <= now.pendingBase }
                        val conv = d.conv ?: now.conv
                        val autoRead = AppState.foreground && id !in manuallyUnread && conv?.isSubagent != true
                        val finalConv = if (autoRead && conv?.unread == true) {
                            markViewed(id, force = conv.status == "idle")
                            conv.copy(unread = false)
                        } else conv
                        val filteredQueued = d.queued.filterNot { it.id in deletingQueuedIds }
                        val nextState = now.copy(conv = finalConv, steps = steps, queued = filteredQueued, voiceChats = d.voiceChats,
                            bgTasks = d.bgTasks, planArtifacts = d.planArtifacts, pendingFiles = if (pending == null) emptyList() else now.pendingFiles,
                            loading = false, hasMoreHistory = if (isFull) false else chatLoadedFrom > 0, error = null, model = model, pending = pending)
                        if (nextState != now) _chat.value = nextState
                        persistChatCache(id, finalConv, steps, chatLoadedFrom, model)
                        // 模型默认始终跟随电脑端同步；手机上单独选过的保持不变，仅在还没拿到电脑端模型时兜底用本对话历史模型
                        applyEffectiveModel(model)
                    }
                    .onFailure { e ->
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        if (_chat.value.id == id)
                            _chat.value = _chat.value.copy(loading = false, error = if (isFull) err(e) else _chat.value.error)
                    }
            } while (chatPending)
        }
    }

    fun send(text: String, onDone: (Boolean) -> Unit) {
        val cur = _chat.value
        val id = cur.id
        val model = _selected.value
        val orchModel = _orchestratorModel.value
        val orchExecModel = _orchestratorExecutorModel.value
        val pendingNewChoice = if (id == null) newChatChoice else null
        val files = _attachments.value
        _attachments.value = emptyList()
        val ms = _mentions.value
        _mentions.value = emptyList()
        val scs = _slashChips.value
        _slashChips.value = emptyList()
        val fullText = if (scs.isEmpty()) text else (scs.joinToString(" ") + if (text.isNotBlank()) " $text" else "")
        val shownMs = ms.map { Mention(it.name, it.logo, it.kind) }
        // 先把消息显示出来，下面接“正在运行”
        val shown = fullText
        _chat.value = cur.copy(pending = shown, pendingFiles = files, pendingMentions = shownMs,
            pendingBase = cur.steps.count { it.kind == "user" } + cur.queued.size)
        onDone(true)
        viewModelScope.launch {
            // 先把大于 16MB 的本地缓存文件逐个流式上传到电脑，拿到电脑端路径后再发消息
            val prepared = files.toMutableList()
            val uploadErr = runCatching {
                for (idx in prepared.indices) {
                    val a = prepared[idx]
                    val f = a.localFile
                    if (f != null && a.remotePath.isBlank()) {
                        val path = api.uploadFile(f, a.name, a.mime)
                        prepared[idx] = a.copy(remotePath = path)
                    }
                }
            }.exceptionOrNull()
            if (uploadErr != null) {
                _toast.tryEmit("上传失败：" + err(uploadErr))
                if (_chat.value.id == id) {
                    _chat.value = _chat.value.copy(pending = null, pendingFiles = emptyList(), pendingMentions = emptyList())
                    _attachments.value = prepared
                    _mentions.value = ms
                    _slashChips.value = scs
                    if (text.isNotBlank()) insertDraft(text)
                }
                return@launch
            }
            fun cleanLocalUploads() {
                viewModelScope.launch(Dispatchers.IO) {
                    prepared.forEach { a -> a.localFile?.let { f -> runCatching { f.delete() } } }
                }
            }
            if (id == null) {
                val proj = newChatProject
                runCatching {
                    api.newConversation(
                        fullText, model, prepared, projectId = proj, mentions = ms,
                        orchestratorModel = orchModel, orchestratorExecutorModel = orchExecModel,
                    )
                }
                    .onSuccess { newId ->
                        cleanLocalUploads()
                        if (pendingNewChoice != null) {
                            convModels[newId] = pendingNewChoice
                            persistConvModels()
                        }
                        if (newChatChoice == pendingNewChoice) newChatChoice = null
                        refreshList()
                        newChatProject = ""
                        refreshProjects()
                        _chat.value = ChatState(newId, loading = true, model = model, pending = shown, pendingFiles = prepared, pendingMentions = shownMs, pendingBase = 0)
                        applyEffectiveModel()
                        reloadChat(newId, full = true)
                    }
                    .onFailure {
                        _toast.tryEmit("新建失败：" + err(it))
                        if (_chat.value.id == null) {
                            _chat.value = _chat.value.copy(pending = null, pendingFiles = emptyList(), pendingMentions = emptyList())
                            _attachments.value = prepared; _mentions.value = ms; _slashChips.value = scs
                            if (text.isNotBlank()) insertDraft(text) // 打的字放回输入框，不丢
                        }
                    }
            } else {
                runCatching { api.send(id, fullText, model, prepared, ms, orchModel, orchExecModel) }
                    .onSuccess { cleanLocalUploads(); reloadChat(id, full = false) }
                    .onFailure {
                        _toast.tryEmit("发送失败：" + err(it))
                        if (_chat.value.id == id) {
                            _chat.value = _chat.value.copy(pending = null, pendingFiles = emptyList(), pendingMentions = emptyList())
                            _attachments.value = prepared; _mentions.value = ms; _slashChips.value = scs
                            if (text.isNotBlank()) insertDraft(text) // 打的字放回输入框，不丢
                        }
                    }
            }
        }
    }

    /** 开始录音：16kHz 单声道 PCM 分段发给电脑，由 Antigravity 自己的模型识别。 */
    @android.annotation.SuppressLint("MissingPermission")
    fun startVoice() {
        if (_recording.value) return
        _recording.value = true
        _sttText.value = ""
        _sttStable.value = ""
        _levels.value = emptyList()
        stopMode = "keep"
        val gen = ++recGen
        fun mine() = recGen == gen
        recJob = viewModelScope.launch(Dispatchers.IO) {
            val sid = runCatching { api.sttStart() }.getOrElse {
                _toast.tryEmit("语音识别启动失败：" + err(it)); if (mine()) _recording.value = false; return@launch
            }
            if (!mine()) { runCatching { api.sttEnd(sid, -1) }; return@launch } // 还没开始就被新的一次顶掉了
            sttSid = sid
            val rate = 16000
            val min = android.media.AudioRecord.getMinBufferSize(rate, android.media.AudioFormat.CHANNEL_IN_MONO,
                android.media.AudioFormat.ENCODING_PCM_16BIT)
            val rec = runCatching {
                android.media.AudioRecord(android.media.MediaRecorder.AudioSource.VOICE_RECOGNITION, rate,
                    android.media.AudioFormat.CHANNEL_IN_MONO, android.media.AudioFormat.ENCODING_PCM_16BIT, maxOf(min, rate * 2))
            }.getOrElse {
                // 没麦克风权限或被占用时构造会抛异常，不能让它把 App 弄崩
                _toast.tryEmit("无法打开麦克风：" + err(it)); runCatching { api.sttEnd(sid, -1) }
                if (mine()) { sttSid = null; _recording.value = false }; return@launch
            }
            val frame = ByteArray(rate / 10)      // 50ms，用来算声纹
            val batch = java.io.ByteArrayOutputStream()
            var seq = 0
            try {
                rec.startRecording()
                val t0 = System.currentTimeMillis()
                while (_recording.value && mine() && System.currentTimeMillis() - t0 < 120_000) {
                    val n = rec.read(frame, 0, frame.size)
                    if (n <= 0) break
                    _levels.value = (_levels.value + level(frame, n)).takeLast(48)
                    batch.write(frame, 0, n)
                    if (batch.size() >= rate / 2) { // 每 0.25 秒发一段
                        val bytes = batch.toByteArray(); batch.reset()
                        api.sttChunk(sid, seq++, bytes, bytes.size)
                    }
                }
                if (batch.size() > 0 && stopMode != "cancel") {
                    val bytes = batch.toByteArray()
                    api.sttChunk(sid, seq++, bytes, bytes.size)
                }
            } catch (e: Exception) {
                _toast.tryEmit("录音出错：" + err(e))
            } finally {
                runCatching { rec.stop() }
                rec.release()
            }
            val mode = stopMode // 这次是怎么停的（先记下，新的一次会重置它）
            if (mine()) _recording.value = false
            val partial = _sttText.value
            val finalizing = mode != "cancel"
            if (finalizing && mine()) _sttFinalizing.value = true
            val text = runCatching { api.sttEnd(sid, seq - 1) }.getOrElse { partial }.ifBlank { partial }
            if (mine()) {
                sttSid = null
                _sttFinalizing.value = false
                _sttText.value = ""
                _sttStable.value = ""
                _levels.value = emptyList()
            }
            if (mode != "cancel" && text.isNotBlank()) _sttResult.tryEmit(text to (mode == "send"))
        }
    }

    /** 50ms 片段的响度，换算成 0..1 方便画声纹。 */
    private fun level(buf: ByteArray, n: Int): Float {
        var sum = 0.0
        var i = 0
        while (i + 1 < n) {
            val v = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xff)).toShort().toDouble()
            sum += v * v
            i += 2
        }
        val rms = kotlin.math.sqrt(sum / (n / 2).coerceAtLeast(1))
        val db = 20 * kotlin.math.log10(rms.coerceAtLeast(1.0))  // 安静 ~30dB，大声 ~80dB
        return ((db - 35) / 40).toFloat().coerceIn(0.04f, 1f)
    }

    /** 结束录音。mode：keep=填进输入框，send=识别完直接发，cancel=不要了。 */
    fun stopVoice(mode: String = "keep") {
        stopMode = mode
        _recording.value = false
    }

    fun cancel() {
        val id = _chat.value.id ?: return
        viewModelScope.launch {
            runCatching { api.cancel(id) }.onFailure { _toast.tryEmit("停止失败：" + err(it)) }
        }
    }

    private val _sendingQueuedIds = MutableStateFlow<Set<String>>(emptySet())
    val sendingQueuedIds = _sendingQueuedIds.asStateFlow()
    private val deletingQueuedIds = mutableSetOf<String>()

    fun sendQueuedNow(m: QueuedMsg) {
        val id = _chat.value.id ?: return
        if (m.id in _sendingQueuedIds.value) return
        val model = _selected.value
        val orchModel = _orchestratorModel.value
        val orchExecModel = _orchestratorExecutorModel.value
        _sendingQueuedIds.value = _sendingQueuedIds.value + m.id
        // 立刻乐观切换为「发送中…」，避免请求期间和返回后按钮反复显隐闪烁
        _chat.value = _chat.value.copy(
            queued = _chat.value.queued.map { q -> if (q.id == m.id) q.copy(immediate = true) else q }
        )
        viewModelScope.launch {
            try {
                val res = runCatching {
                    kotlinx.coroutines.withTimeout(10_000L) {
                        api.sendQueued(id, m.id, m.text, model, orchModel, orchExecModel)
                    }
                }
                res.onSuccess {
                    reloadChat(id, full = false)
                }.onFailure {
                    if (_chat.value.id == id) {
                        _chat.value = _chat.value.copy(
                            queued = _chat.value.queued.map { q -> if (q.id == m.id) q.copy(immediate = false) else q }
                        )
                    }
                    _toast.tryEmit("立刻发送失败：" + err(it))
                    reloadChat(id, full = false)
                }
            } finally {
                _sendingQueuedIds.value = _sendingQueuedIds.value - m.id
            }
        }
    }

    fun deleteQueued(m: QueuedMsg) {
        val id = _chat.value.id ?: return
        if (!deletingQueuedIds.add(m.id)) return
        _chat.value = _chat.value.copy(queued = _chat.value.queued.filterNot { it.id == m.id })
        viewModelScope.launch {
            try {
                runCatching { kotlinx.coroutines.withTimeout(10_000L) { api.deleteQueued(id, m.id) } }
                    .onSuccess { reloadChat(id, full = false) }
                    .onFailure {
                        deletingQueuedIds.remove(m.id)
                        reloadChat(id, full = false)
                        val msg = it.message ?: ""
                        _toast.tryEmit(if (msg.contains("already been delivered")) "这条消息已经发出去了" else "取消排队失败：" + err(it))
                    }
            } finally {
                deletingQueuedIds.remove(m.id)
            }
        }
    }

    fun editQueued(m: QueuedMsg) {
        val id = _chat.value.id ?: return
        if (!deletingQueuedIds.add(m.id)) return
        _chat.value = _chat.value.copy(queued = _chat.value.queued.filterNot { it.id == m.id })
        viewModelScope.launch {
            try {
                runCatching { kotlinx.coroutines.withTimeout(10_000L) { api.deleteQueued(id, m.id) } }
                    .onSuccess {
                        insertDraft(m.text)
                        reloadChat(id, full = false)
                    }
                    .onFailure {
                        deletingQueuedIds.remove(m.id)
                        reloadChat(id, full = false)
                        val msg = it.message ?: ""
                        _toast.tryEmit(if (msg.contains("already been delivered")) "这条消息已经发出去了，无法再编辑" else "编辑失败：" + err(it))
                    }
            } finally {
                deletingQueuedIds.remove(m.id)
            }
        }
    }

    fun respond(step: Step, accept: Boolean, scope: String? = null, answers: JSONArray? = null,
                text: String? = null, onError: (() -> Unit)? = null) {
        val id = _chat.value.id ?: return
        viewModelScope.launch {
            runCatching { api.respond(id, step, accept, scope, answers, text) }
                .onSuccess { reloadChat(id, full = false) }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)); onError?.invoke() }
        }
    }

    fun revertToStep(id: String, stepIndex: Int, originalText: String, revertFiles: Boolean = true) {
        viewModelScope.launch {
            runCatching { api.revert(id, stepIndex, revertFiles, expectedText = originalText) }
                .onSuccess {
                    backfillJob?.cancel()
                    chatJob?.cancel()
                    chatCache.remove(id)
                    val cur = _chat.value
                    if (cur.id == id) {
                        val kept = cur.steps.filter { it.i < stepIndex }
                        _chat.value = cur.copy(
                            steps = kept,
                            queued = emptyList(),
                            bgTasks = emptyList(),
                            pending = null,
                            pendingFiles = emptyList(),
                        )
                    }
                    if (originalText.isNotBlank()) insertDraft(originalText)
                    if (stepIndex > 80) {
                        loadChatTailFirst(id, (stepIndex - 60).coerceAtLeast(0))
                    } else {
                        reloadChat(id, full = true)
                    }
                    refreshList()
                    _toast.tryEmit("已撤回")
                }
                .onFailure {
                    _toast.tryEmit("撤回失败：" + err(it))
                    if (_chat.value.id == id) {
                        chatCache.remove(id)
                        val total = _chat.value.conv?.steps ?: 0
                        if (total > 80) loadChatTailFirst(id, (total - 60).coerceAtLeast(0))
                        else reloadChat(id, full = true)
                    }
                }
        }
    }

    // ---------- 对话管理（长按菜单） ----------
    private fun annotate(id: String, body: JSONObject, ok: String? = null) {
        viewModelScope.launch {
            runCatching { api.annotate(id, body) }
                .onSuccess { ok?.let { _toast.tryEmit(it) }; refreshList() }
                .onFailure { _toast.tryEmit("操作失败：" + err(it)) }
        }
    }

    fun rename(id: String, title: String) = annotate(id, JSONObject().put("title", title))
    fun setPinned(id: String, v: Boolean) = annotate(id, JSONObject().put("pinned", v))
    fun setUnread(id: String, v: Boolean) {
        if (v) manuallyUnread.add(id) else manuallyUnread.remove(id)
        annotate(id, JSONObject().put("unread", v))
    }
    fun markAllAsRead() {
        val unreadIds = _list.value.filter { it.unread }.map { it.id }
        manuallyUnread.clear()
        if (unreadIds.isEmpty()) { _toast.tryEmit("全部已读"); return }
        _list.value = _list.value.map { if (it.unread) it.copy(unread = false) else it }
        _chat.value.let { st -> if (st.conv?.unread == true) _chat.value = st.copy(conv = st.conv.copy(unread = false)) }
        viewModelScope.launch {
            unreadIds.forEach { id -> runCatching { api.annotate(id, JSONObject().put("unread", false)) } }
        }
    }
    /** 命令面板动作事件（触发模型选择器 / 语音录音等 ChatScreen 内状态）。 */
    private val _paletteAction = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val paletteAction = _paletteAction.asSharedFlow()
    fun emitPaletteAction(action: String) { _paletteAction.tryEmit(action) }

    /** 底部带“撤销”的提示（归档对话后用）。 */
    class Undo(val message: String, val undo: () -> Unit)
    private val _undo = MutableSharedFlow<Undo>(extraBufferCapacity = 4)
    val undo = _undo.asSharedFlow()

    fun setArchived(id: String, v: Boolean) {
        val wasOpen = _chat.value.id == id
        annotate(id, JSONObject().put("archived", v), if (v) null else "已取消归档")
        if (v && wasOpen) newChat()
        // 归档后立刻提示，可以撤销（撤销后正在看的对话重新打开）
        if (v) _undo.tryEmit(Undo("对话已归档") {
            annotate(id, JSONObject().put("archived", false))
            if (wasOpen) openChat(id)
        })
    }

    fun delete(id: String) {
        viewModelScope.launch {
            runCatching { api.delete(id) }
                .onSuccess {
                    chatCache.remove(id)
                    if (convModels.remove(id) != null) persistConvModels()
                    _toast.tryEmit("已删除"); if (_chat.value.id == id) newChat(); refreshList()
                }
                .onFailure { _toast.tryEmit("删除失败：" + err(it)) }
        }
    }

    fun copy(text: String, label: String = "已复制") {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Antigravity", text))
        if (Build.VERSION.SDK_INT < 33) _toast.tryEmit(label)
    }

    /** 把整个对话整理成文本复制。 */
    fun copyConversation(id: String) {
        viewModelScope.launch {
            runCatching { api.conversation(id, 0) }.onSuccess { d ->
                val title = d.conv?.title ?: _list.value.find { it.id == id }?.title ?: ""
                val sb = StringBuilder("# $title\n\n")
                d.steps.forEach { s ->
                    when (s.kind) {
                        "user" -> sb.append("**我：**\n").append(s.text).append("\n\n")
                        "assistant" -> sb.append("**Agent：**\n").append(s.text).append("\n\n")
                        "tool", "file" -> if (s.text.isNotBlank()) sb.append("> ${s.title}：`${s.text.lineSequence().first()}`\n\n")
                    }
                }
                copy(sb.toString().trim(), "已复制全部内容")
            }.onFailure { _toast.tryEmit("复制失败：" + err(it)) }
        }
    }

    // ---------- 实时语音通话（Antigravity 2.35+） ----------
    private val _voiceCfg = MutableStateFlow(VoiceConfig())
    val voiceCfg = _voiceCfg.asStateFlow()
    private val _voiceCall = MutableStateFlow<VoiceCall?>(null)
    val voiceCall = _voiceCall.asStateFlow()
    private var previewPlayer: android.media.MediaPlayer? = null
    private val _previewing = MutableStateFlow<String?>(null)

    fun loadVoiceConfig() {
        viewModelScope.launch { runCatching { api.voiceConfig() }.onSuccess { _voiceCfg.value = it } }
    }

    /** 改音色/语速/音量：先改界面，再写回电脑（电脑上的 Antigravity 设置同步变化）；通话中的语速和音量立即生效。 */
    fun saveVoice(name: String? = null, speed: Double? = null, volume: Int? = null) {
        val cur = _voiceCfg.value.settings
        _voiceCfg.value = _voiceCfg.value.copy(settings = cur.copy(name = name ?: cur.name, speed = speed ?: cur.speed, volume = volume ?: cur.volume))
        _voiceCall.value?.let { c -> speed?.let { c.setSpeed(it) }; volume?.let { c.setVolume(it) } }
        viewModelScope.launch {
            runCatching { api.saveVoiceSettings(name, speed, volume) }
                .onSuccess { _voiceCfg.value = _voiceCfg.value.copy(settings = it) }
                .onFailure { _toast.tryEmit("保存语音设置失败：" + err(it)) }
        }
    }

    /** 试听音色（电脑上的 Antigravity 自带的样音，每个音色 3 段随机一段）。再点一次停止。 */
    fun previewVoice(name: String) {
        previewPlayer?.release(); previewPlayer = null
        if (_previewing.value == name) { _previewing.value = null; return }
        _previewing.value = name
        viewModelScope.launch {
            runCatching {
                val bytes = api.voiceSample(name, (1..3).random())
                val f = java.io.File(getApplication<Application>().cacheDir, "voice_preview.mp3").apply { writeBytes(bytes) }
                withContext(Dispatchers.Main) {
                    if (_previewing.value != name) return@withContext
                    previewPlayer = android.media.MediaPlayer().apply {
                        setDataSource(f.absolutePath)
                        setVolume(_voiceCfg.value.settings.volume / 100f, _voiceCfg.value.settings.volume / 100f)
                        setOnCompletionListener { if (_previewing.value == name) _previewing.value = null; it.release(); if (previewPlayer === it) previewPlayer = null }
                        prepare(); start()
                    }
                }
            }.onFailure { _previewing.value = null; _toast.tryEmit("试听失败：" + err(it)) }
        }
    }

    /** 停止试听（离开语音设置时调用）。 */
    fun stopPreview() { previewPlayer?.release(); previewPlayer = null; _previewing.value = null }

    /** 开始实时语音：在当前对话里说；新对话时电脑会先建一个，通话里会告诉我们对话 ID。 */
    suspend fun voiceLastConv(): String? = runCatching { api.voiceLastConv() }.getOrNull()?.takeIf { it.isNotBlank() }
    suspend fun loadVoiceChats(id: String): List<VoiceChatRec>? = runCatching { api.voiceChats(id) }.getOrNull()

    private var voiceStartedBusy = false

    fun startVoiceCall() {
        if (_voiceCall.value != null) return
        previewPlayer?.release(); previewPlayer = null; _previewing.value = null
        val s = _voiceCfg.value.settings
        val call = VoiceCall(getApplication(), api)
        voiceStartedBusy = _chat.value.id != null && _chat.value.conv?.status.let { it != null && it != "idle" }
        _voiceCall.value = call
        call.start(_chat.value.id, _selected.value, s.name, s.speed, s.volume)
    }

    /** 通话中换模型：只记在当前对话本地，同时告诉正在进行的通话。 */
    fun pickVoiceModel(model: String) {
        pickModel(model)
        _voiceCfg.value.models[model]?.let { _voiceCall.value?.setModel(it) }
    }

    /** 通话中把照片/文件发进当前对话（和电脑上 Antigravity 语音模式里加附件一样）。 */
    fun sendVoiceAttachments(uris: List<android.net.Uri>) {
        val call = _voiceCall.value ?: return
        val cid = call.convId.value ?: run { _toast.tryEmit("对话还没建好，稍等一下再加附件"); return }
        val ctx = getApplication<Application>()
        val model = _selected.value
        val orchModel = _orchestratorModel.value
        val orchExecModel = _orchestratorExecutorModel.value
        viewModelScope.launch {
            val files = uris.mapNotNull { u -> runCatching { Attachments.load(ctx, u) }.onFailure { _toast.tryEmit("附件读取失败：" + err(it)) }.getOrNull() }
            if (files.isEmpty()) return@launch
            val prepared = files.toMutableList()
            val uploadErr = runCatching {
                for (idx in prepared.indices) {
                    val a = prepared[idx]
                    val f = a.localFile
                    if (f != null && a.remotePath.isBlank()) {
                        prepared[idx] = a.copy(remotePath = api.uploadFile(f, a.name, a.mime))
                    }
                }
            }.exceptionOrNull()
            fun cleanFiles() {
                viewModelScope.launch(Dispatchers.IO) {
                    prepared.forEach { a -> a.localFile?.let { f -> runCatching { f.delete() } } }
                }
            }
            if (uploadErr != null) {
                cleanFiles()
                _toast.tryEmit("上传失败：" + err(uploadErr))
                return@launch
            }
            runCatching { api.send(cid, "", model, prepared, orchestratorModel = orchModel, orchestratorExecutorModel = orchExecModel) }
                .onSuccess { cleanFiles(); _toast.tryEmit("已发送附件") }
                .onFailure { cleanFiles(); _toast.tryEmit("发送失败：" + err(it)) }
        }
    }

    /** 结束通话并关掉通话界面；新建的对话会出现在列表里并自动打开。 */
    fun endVoiceCall() {
        val call = _voiceCall.value ?: return
        call.stop()
        _voiceCall.value = null
        refreshList()
        viewModelScope.launch {
            // 没打开对话时发起的通话：电脑新建了对话，结束后直接打开它（否则看起来像对话消失了）
            val cid = call.convId.value ?: if (_chat.value.id == null) voiceLastConv() else null
            // 挂断就停：通话里交给主代理的活一并停掉（通话前它本来就在跑的不动）
            if (cid != null && !voiceStartedBusy) runCatching { api.cancel(cid) }
            if (cid != null && _chat.value.id == null && newChatChoice != null) {
                convModels[cid] = newChatChoice!!
                persistConvModels()
                newChatChoice = null
            }
            if (cid != null && cid != _chat.value.id) openChat(cid) else cid?.let { reloadChat(it, full = false) }
        }
    }

    private fun effectiveOrchestratorPlanner(): ModelInfo? {
        val list = _models.value
        val bases = _orchestratorRoles.value.orchestrators
        if (bases.isEmpty()) return null
        val suffix = Regex("-(low|medium|high|xhigh|max)$")
        val order = listOf("low", "medium", "high", "xhigh", "max")
        val candidates = list.filter { !isOrchestratorModel(it) && it.id.isNotBlank() && bases.contains(it.id.replace(suffix, "")) }
        val explicit = _orchestratorModel.value.takeIf { it.isNotBlank() }?.let { m -> candidates.find { it.model == m } }
        if (explicit != null) return explicit
        for (b in bases) {
            val fam = candidates.filter { it.id.replace(suffix, "") == b }
            if (fam.isNotEmpty()) {
                return fam.find { suffix.find(it.id)?.groupValues?.get(1) == "high" }
                    ?: fam.maxByOrNull { order.indexOf(suffix.find(it.id)?.groupValues?.get(1) ?: "") }
            }
        }
        return null
    }

    /** 输入栏上的短名字：去掉品牌前缀，比如“Hydrogen Medium”“Opus 5.5”；Orchestrator 用两行展示。 */
    fun modelChipLabel(model: String): String = _models.value.find { it.model == model }?.let {
        if (isOrchestratorModel(it)) {
            val planner = effectiveOrchestratorPlanner()
            val short = planner?.family?.replace(Regex("^(Gemini\\s+[\\d.]+|Gemini|Claude)\\s+", RegexOption.IGNORE_CASE), "")?.ifBlank { planner.family }
            val detail = listOfNotNull(short?.takeIf { s -> s.isNotBlank() }, planner?.level?.takeIf { l -> l.isNotBlank() }).joinToString(" ")
            return@let if (detail.isNotBlank()) "Orchestrator\n$detail" else "Orchestrator"
        }
        val full = if (it.level.isNotBlank()) "${it.family} ${it.level}" else it.family
        full.replace(Regex("^(Gemini\\s+[\\d.]+|Gemini|Claude)\\s+", RegexOption.IGNORE_CASE), "").ifBlank { full }
    } ?: "模型"

    fun modelLabel(model: String): String = _models.value.find { it.model == model }?.let {
        if (isOrchestratorModel(it)) {
            val planner = effectiveOrchestratorPlanner()
            return@let when {
                planner != null && planner.levelZh.isNotBlank() -> "Orchestrator · ${planner.family} · ${planner.levelZh}"
                planner != null -> "Orchestrator · ${planner.family}"
                else -> "Orchestrator"
            }
        }
        if (it.levelZh.isNotBlank()) "${it.family} · ${it.levelZh}" else it.family
    } ?: "选择模型"

    private fun err(e: Throwable): String = when (e) {
        is ApiException -> e.message ?: "出错了"
        is java.net.ConnectException, is java.net.SocketTimeoutException, is java.net.UnknownHostException ->
            "连不上电脑（${prefs.host}:${prefs.port}），检查电脑端服务和 Tailscale"
        else -> e.message ?: e.javaClass.simpleName
    }
}

/** a 比 b 新（按点分的数字逐段比，1.3 > 1.2.9，1.3 == 1.3.0） */
internal fun newerVersion(a: String, b: String): Boolean {
    fun parts(v: String) = v.trim().removePrefix("v").split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    val x = parts(a); val y = parts(b)
    for (i in 0 until maxOf(x.size, y.size)) { val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }; if (d != 0) return d > 0 }
    return false
}
