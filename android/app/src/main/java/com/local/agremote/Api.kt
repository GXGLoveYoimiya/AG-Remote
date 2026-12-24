package com.local.agremote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class Conversation(
    val id: String,
    val title: String,
    val status: String, // idle / running / canceling / busy
    val steps: Int,
    val updated: String,
    val workspace: String,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val unread: Boolean = false,
    val waiting: Boolean = false,
    val permissionPreset: String = "",
    val parentId: String = "",
    val isSubagent: Boolean = false,
    val lastPrompt: String = "",
    val groupId: String = "",
    val isAutomation: Boolean = false,
    val projectId: String = "",
)

/** 要随消息发给 agent 的附件（照片、文件）。大于 16MB 的非图片文件只记本地缓存文件，发送前再流式上传。 */
data class Attachment(
    val name: String,
    val mime: String,
    val base64: String,
    val size: Long,
    val thumb: android.graphics.Bitmap? = null,
    val localFile: java.io.File? = null,
    val remotePath: String = "",
)

/** 已发出消息里带的附件（文件在电脑上，图片按需再取）。 */
/** 消息里 @ 的连接器（插件），和电脑上输入框里的小标签一样。 */
/** kind：file / dir = 提及的文件或文件夹，其他是连接器 */
data class Mention(val name: String, val logo: String, val kind: String = "")

/** size = 字节数，电脑端知道时才有（0 = 不知道）。 */
data class StepAttachment(val name: String, val mime: String, val path: String, val ref: String = "", val size: Long = 0)

data class ArtifactFile(
    val name: String, val path: String, val mime: String, val size: Long,
    val updated: String, val summary: String,
    val uri: String = "", val requestFeedback: Boolean = false,
)

data class PlanArtifact(
    val uri: String, val path: String, val name: String, val summary: String, val updated: String,
)

data class ConvGroup(val id: String, val name: String, val sortOrder: Int = 0)

data class FileDiffItem(val path: String, val name: String, val dir: String, val isArtifact: Boolean, val updated: String)

/** 对话改过的一个文件；hunks 只有单独读这个文件时才有。 */
data class FileChange(
    val path: String, val name: String, val dir: String, val status: String, val additions: Int, val deletions: Int, val updated: String,
    val unsupported: Boolean = false, val truncated: Boolean = false, val hunks: List<DiffHunk> = emptyList(),
)
data class DiffHunk(val oldStart: Int, val newStart: Int, val lines: List<String>)

/** @ 提及时搜到的电脑文件 */
data class FileHit(val path: String, val name: String, val dir: String, val isDir: Boolean)

data class UsedSkillItem(val name: String, val path: String)

data class SubagentItem(
    val id: String, val role: String, val typeName: String, val status: String,
    val steps: Int, val killed: Boolean, val created: String, val updated: String,
)

data class BackgroundTaskItem(
    val id: String, val title: String, val command: String, val running: Boolean,
    val status: String, val progress: String, val logPath: String, val startTime: String,
)

data class ContextUsage(val used: Int, val max: Int)

data class OverviewData(
    val artifacts: List<ArtifactFile> = emptyList(),
    val fileDiffs: List<FileDiffItem> = emptyList(),
    val skillsUsed: List<UsedSkillItem> = emptyList(),
    val subagents: List<SubagentItem> = emptyList(),
    val backgroundTasks: List<BackgroundTaskItem> = emptyList(),
    val contextUsage: ContextUsage? = null,
)

/** pinned：手机浏览器里固定的标签页（排在最前，不能滑动关闭） */
data class BrowserTab(val id: String, val url: String, val title: String, val favicon: String, val cid: String, val convTitle: String, val pinned: Boolean = false)

data class BrowserTabsData(val activeTabId: String = "", val tabs: List<BrowserTab> = emptyList(), val otherTabs: List<BrowserTab> = emptyList())

data class BrowserAction(val title: String, val text: String, val sub: String, val status: String, val time: String, val source: String)

data class BrowserActivityData(val running: Boolean = false, val actions: List<BrowserAction> = emptyList(), val screenshots: List<StepAttachment> = emptyList())

data class PcCursor(val id: String, val xHot: Int, val yHot: Int, val w: Int, val h: Int, val bmp: android.graphics.Bitmap)

/** 技能（同电脑端 Customizations）：plugin 非空 = 插件自带；logo 是图标地址，icon 是内置技能的图标名；slash=false 的不能用斜杠调用 */
data class Skill(val name: String, val description: String, val builtin: Boolean, val slash: Boolean = true,
                 val plugin: String = "", val pluginName: String = "", val logo: String = "", val icon: String = "")

/** 规则（同电脑端 Customizations）：plugin 非空 = 插件自带 */
data class RuleItem(val name: String, val path: String, val plugin: String, val pluginName: String, val logo: String)

data class Project(val id: String, val name: String, val folders: List<String>, val conversations: List<String>, val sidecar: Boolean)

data class ProjectGrants(
    val allow: List<String> = emptyList(),
    val ask: List<String> = emptyList(),
    val deny: List<String> = emptyList(),
)

data class TokenBudgetItem(val name: String, val category: String, val scope: String, val pluginName: String, val tokens: Int)

data class TokenBudget(val used: Int = 0, val max: Int = 20000, val items: List<TokenBudgetItem> = emptyList())

data class ProjectSkillItem(val name: String, val description: String, val scope: String, val pluginName: String, val path: String)

data class ProjectPluginItem(val id: String, val name: String, val description: String, val scope: String, val enabled: Boolean, val path: String)

data class ProjectDetail(
    val id: String,
    val name: String,
    val folders: List<String> = emptyList(),
    val sidecarId: String = "",
    val sidecarName: String = "",
    val permissionPreset: String = "",
    val sandboxMode: Boolean? = null,
    val autoExecutionPolicy: String = "",
    val grants: ProjectGrants = ProjectGrants(),
    val tokenBudget: TokenBudget = TokenBudget(),
    val skills: List<ProjectSkillItem> = emptyList(),
    val plugins: List<ProjectPluginItem> = emptyList(),
)

data class AutomationRun(val time: Long, val conversationId: String, val error: String)

data class Automation(
    val id: String, val name: String, val description: String, val schedule: String, val prompt: String,
    val enabled: Boolean, val status: String, val error: String,
)

/** 连接器：已装的插件（Google Drive、Gmail…）或 MCP 服务。 */
data class Connector(val key: String, val kind: String, val name: String, val description: String, val logo: String,
                     val enabled: Boolean, val connected: Boolean?, val account: String, val needsAuth: Boolean, val error: String,
                     val prompts: List<String> = emptyList(), val skills: List<String> = emptyList())

data class Plugin(val id: String, val title: String, val description: String, val trust: String, val kind: String,
                  val installed: Boolean, val link: String = "")

/** 插件市场（和电脑上“自定义扩展”页同一份数据）。 */
data class MarketItem(val id: String, val name: String, val description: String, val logo: String, val author: String,
                      val version: String, val homepage: String)
data class MarketGroup(val id: String, val name: String, val description: String, val members: List<String>)
data class Market(val featured: List<String>, val groups: List<MarketGroup>, val items: List<MarketItem>, val installed: Set<String>,
                  /** 已装但还要在电脑上登录账号才能用的插件 */
                  val signIn: Set<String> = emptySet())

data class Customization(val type: String, val name: String, val path: String, val scope: String, val status: String, val error: String)

data class McpTool(val name: String, val description: String, val enabled: Boolean)
data class McpServer(val name: String, val status: String, val error: String, val tools: Int, val enabled: Boolean,
                     val toolList: List<McpTool> = emptyList())

/** 对话里的一次实时语音通话记录（双方说的话；和普通消息分开存，按时间插进聊天显示）。 */
/** late：电脑日志确认这句是识别漏/错后补记的（null = 读不到日志，不知道） */
data class VoiceLine(val user: Boolean, val text: String, val time: String, val late: Boolean? = null)
data class VoiceChatRec(val startedAt: String, val stoppedAt: String, val lines: List<VoiceLine>)

/**
 * 整理电脑保存的语音记录（语音界面和对话里显示语音记录共用，两边顺序一致）：
 * 1. 电脑记的是“转成文字”的时间，AI 听到就先回答了，你的话可能比回答晚几秒才记下；
 *    你的一句话在 AI 那句还没说完时就记下了，说明是在它之前说的，挪到它前面；
 *    在 AI 说完之后才记下的，是听完回答后新说的，保持在后面。
 * 2. 你连着说、中间 AI 没插话的几句，合成一个气泡。
 */
/** 估算 AI 把这句话说完要多久：中文每字约 0.23 秒，其它字符每个约 0.065 秒 */
fun voiceSpeakMs(text: String): Long = text.sumOf { c -> if (c.code in 0x3400..0x9FFF) 230L else if (c.isWhitespace()) 0L else 65L }

/** 拆成句子（保留标点） */
private fun voiceSentences(t: String): List<String> =
    Regex("[^。！？!?.]+[。！？!?.]*").findAll(t).map { it.value.trim() }.filter { it.isNotEmpty() }.toList()

/** cur 开头那几句如果就是 prev 结尾那几句（电脑记录偶尔会把同一句记两次），去掉重复的部分 */
fun dropVoiceOverlap(prev: String, cur: String): String {
    fun n(x: String) = x.filter { it.isLetterOrDigit() }
    val ps = voiceSentences(prev).map(::n).filter { it.isNotEmpty() }
    val cs = voiceSentences(cur)
    for (k in minOf(ps.size, cs.size) downTo 1) {
        if (ps.takeLast(k) == cs.take(k).map(::n)) return cs.drop(k).joinToString(" ")
    }
    return cur
}

/** 这句是不是补记的（应放回 AI 回答前面）：有电脑日志就按日志；没有才按“AI 那句还没说完就记下了”来猜 */
fun isLateVoiceLine(cur: VoiceLine, aiBefore: VoiceLine): Boolean {
    cur.late?.let { return it }
    fun t(l: VoiceLine) = runCatching { java.time.Instant.parse(l.time).toEpochMilli() }.getOrNull()
    val tc = t(cur) ?: return false; val tp = t(aiBefore) ?: return false
    return tc >= tp && tc < tp + voiceSpeakMs(aiBefore.text)
}

fun tidyVoiceLines(lines: List<VoiceLine>): List<VoiceLine> {
    // 电脑识别本身的错误（比如同一句被记了两次）保持原样，不替它修
    val l = lines.toMutableList()
    var i = 1
    while (i < l.size) {
        val cur = l[i]; val prev = l[i - 1]
        if (cur.user && !prev.user && isLateVoiceLine(cur, prev)) {
            l[i - 1] = cur; l[i] = prev; i += 2
        } else i++
    }
    val out = mutableListOf<VoiceLine>()
    for (x in l) {
        val last = out.lastOrNull()
        if (last != null && last.user && x.user) out[out.size - 1] = last.copy(text = last.text.trimEnd() + " " + x.text.trimStart())
        else out += x
    }
    return out
}

/** 实时语音：电脑上 Antigravity 的音色列表、语速选项、当前设置（和电脑同步）。 */
data class VoiceInfo(val name: String, val tone: String)
data class VoiceSettings(val name: String = "", val speed: Double = 1.0, val volume: Int = 100)
data class VoiceConfig(val available: Boolean = false, val state: String = "", val voices: List<VoiceInfo> = emptyList(),
                       val speeds: List<Double> = listOf(0.75, 1.0, 1.25, 1.5, 1.75, 2.0), val settings: VoiceSettings = VoiceSettings(),
                       val models: Map<String, Int> = emptyMap())

fun parseVoiceSettings(o: JSONObject?) = VoiceSettings(
    name = o?.optString("voiceName").orEmpty(), speed = o?.optDouble("voiceSpeed", 1.0) ?: 1.0,
    volume = o?.optInt("voiceVolume", 100) ?: 100,
)

data class ModelInfo(
    val model: String, // 枚举名，发消息时用
    val id: String,
    val label: String,
    val family: String,
    val level: String,
    val levelZh: String,
    val desc: String,
    val tag: String,
    val remaining: Double?,
    val reset: String,
    val grouped: Boolean = true, // Antigravity 有没有把它归进带思考强度的系列
)

data class OrchestratorRoles(
    val orchestrators: List<String> = emptyList(),
    val executors: List<String> = emptyList(),
)

data class ModelsPayload(
    val defaultModel: String,
    val models: List<ModelInfo>,
    val orchestratorRoles: OrchestratorRoles = OrchestratorRoles(),
)

data class SyncState(
    val model: String = "",
    val preset: String = "",
    val orchestratorModel: String = "",
    val orchestratorExecutorModel: String = "",
    val enableTerminalSandbox: Boolean? = null,
    val autoExecutionPolicy: String = "",
    val sandboxAvailable: Boolean = false,
    val groups: List<ConvGroup> = emptyList(),
    /** 置顶会话的排序与自定义顺序（存在电脑端，和电脑同步）；null = 电脑端没给 */
    val pinnedSort: String? = null,
    val pinnedOrder: List<String>? = null,
)

/** Antigravity 官方额度汇总里的一个限额（每周 / 5 小时）。 */
data class QuotaBucket(val name: String, val window: String, val remaining: Double, val reset: String, val desc: String)

/** 一组共用额度的模型。 */
data class QuotaGroup(val name: String, val models: List<String>, val buckets: List<QuotaBucket>)

data class Account(
    val name: String,
    val plan: String,
    val promptAvail: Int?, val promptMonthly: Int?,
    val flowAvail: Int?, val flowMonthly: Int?,
    val upgradeText: String,
    val groups: List<QuotaGroup>,
    val note: String,
    val useAiCredits: Boolean = false,
)

data class Waiting(
    val kind: String,
    val label: String,
    val action: String,
    val target: String,
    val reason: String,
    val grant: String,
    val persistBlocked: Boolean,
    val scopes: List<String>,
    val command: String,
    val path: String,
    val questions: List<Question>,
    /** MCP 工具要你填写内容（elicitation）：说明、要填的字段（JSON Schema）、或要你打开的网址 */
    val elicitMessage: String = "",
    val elicitSchema: String = "",
    val elicitUrl: String = "",
    val elicitServer: String = "",
)

data class Question(val question: String, val multi: Boolean, val options: List<Pair<String, String>>)

data class QueuedMsg(val id: String, val text: String, val time: String, val immediate: Boolean)

data class PlanStep(val title: String, val status: String)

data class Step(
    val i: Int,
    val type: String,
    val kind: String, // user / assistant / tool / file / error / ask / plan / focus / hidden
    val status: String, // running / waiting / done / error / canceled
    val title: String,
    val text: String,
    val sub: String,
    val detail: String,
    val thinking: String,
    val time: String = "",
    val trajectoryId: String,
    val waiting: Waiting?,
    val attachments: List<StepAttachment> = emptyList(),
    val mentions: List<Mention> = emptyList(),
    val startTime: String = "",
    val additions: Int = 0,
    val deletions: Int = 0,
    val plan: List<PlanStep> = emptyList(),
    val subagentId: String = "",
    /** 出错步骤：原因代码（如 VALIDATION_REQUIRED）和要用户去处理的链接 */
    val errorReason: String = "",
    val actionUrl: String = "",
    /** 这一步属于哪个对话（侧问里前面几步是从主对话继承来的） */
    val srcCid: String = "",
)

data class SideQuestion(val id: String, val title: String, val running: Boolean, val steps: Int = 0)

class ApiException(val code: Int, message: String) : IOException(message)

/** 外观与主题配置：风格（Material You / Miuix）、深色模式、配色（跟随系统 / 自定义颜色）。 */
data class ThemeConfig(
    val style: String = "default",       // default（仿 Claude）/ material / miuix
    val darkMode: String = "system",     // system / light / dark
    val colorMode: String = "custom",    // system / custom
    val seedColor: Int = 0xFFDBF1FF.toInt(),
    val customColor: Int = 0xFFDBF1FF.toInt(), // 取色器里调的颜色，单独保存，点预设色不会改它
    val savedColors: List<Int> = emptyList(),  // 我的配色（最多 7 个）
    val fontFile: String = "",                // 导入的字体文件（App 私有目录里），空 = 没导入过
    val fontName: String = "",                // 导入的字体显示名（文件名）
    val useCustomFont: Boolean = false,       // 用导入的字体（false = 系统字体）
)

/** 已保存的电脑端设备（支持多设备切换，每个设备可自定义名称和 IP/端口）。 */
data class SavedHost(
    val id: String,
    val name: String,
    val host: String,
    val port: Int = 5100,
    val token: String = "",
)

/** 保存连接设置（地址、配对令牌、多设备列表）。 */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("agremote", Context.MODE_PRIVATE)
    var host: String
        get() = sp.getString("host", "") ?: ""
        set(v) = sp.edit().putString("host", v).apply()
    var port: Int
        get() = sp.getInt("port", 5100)
        set(v) = sp.edit().putInt("port", v).apply()
    var token: String
        get() = sp.getString("token", "") ?: ""
        set(v) = sp.edit().putString("token", v).apply()
    var model: String
        get() = sp.getString("model", "") ?: ""
        set(v) = sp.edit().putString("model", v).apply()
    /** 每个对话在手机上单独选过的模型（JSON：cid -> model / orchestratorModel / orchestratorExecutorModel）。 */
    var convModelsJson: String
        get() = sp.getString("conv_models_json", "{}") ?: "{}"
        set(v) = sp.edit().putString("conv_models_json", v).apply()
    /** 后台消息推送开关（默认开）。 */
    /** 启动时自动检查更新（以前一直是开的，默认保持开） */
    var autoUpdateCheck: Boolean
        get() = sp.getBoolean("auto_update_check", true)
        set(v) = sp.edit().putBoolean("auto_update_check", v).apply()
    var notify: Boolean
        get() = sp.getBoolean("notify", true)
        set(v) = sp.edit().putBoolean("notify", v).apply()
    /** 通知上直接回复 / 锁屏时隐藏通知内容 / 应用锁 / 审查页显示完整改动 / @ 提及文件（都默认关）。 */
    var notifyReply: Boolean
        get() = sp.getBoolean("notify_reply", false)
        set(v) = sp.edit().putBoolean("notify_reply", v).apply()
    var notifyPrivate: Boolean
        get() = sp.getBoolean("notify_private", false)
        set(v) = sp.edit().putBoolean("notify_private", v).apply()
    var appLock: Boolean
        get() = sp.getBoolean("app_lock", false)
        set(v) = sp.edit().putBoolean("app_lock", v).apply()
    var fullDiff: Boolean
        get() = sp.getBoolean("full_diff", false)
        set(v) = sp.edit().putBoolean("full_diff", v).apply()
    var mentionFiles: Boolean
        get() = sp.getBoolean("mention_files", false)
        set(v) = sp.edit().putBoolean("mention_files", v).apply()
    /** 分项推送：需要你确认 / agent 完成（默认都开）。 */
    var notifyWaiting: Boolean
        get() = sp.getBoolean("notify_waiting", true)
        set(v) = sp.edit().putBoolean("notify_waiting", v).apply()
    var notifyDone: Boolean
        get() = sp.getBoolean("notify_done", true)
        set(v) = sp.edit().putBoolean("notify_done", v).apply()
    var i18nJson: String
        get() = sp.getString("i18n_json", "{}") ?: "{}"
        set(v) = sp.edit().putString("i18n_json", v).apply()
    var modelsJson: String
        get() = sp.getString("models_json", "{}") ?: "{}"
        set(v) = sp.edit().putString("models_json", v).apply()
    var votesJson: String
        get() = sp.getString("votes_json", "{}") ?: "{}"
        set(v) = sp.edit().putString("votes_json", v).apply()
    /** 浏览器走电脑网络（true）还是手机自己的网络（false）。 */
    var browserViaPc: Boolean
        get() = sp.getBoolean("browser_via_pc", true)
        set(v) = sp.edit().putBoolean("browser_via_pc", v).apply()
    /** 浏览器的搜索引擎（SEARCH_ENGINES 里的 key）。 */
    var searchEngine: String
        get() = sp.getString("search_engine", "google") ?: "google"
        set(v) = sp.edit().putString("search_engine", v).apply()
    /** 手机浏览器自己的标签页（JSON：tabs、active、mode），关掉浏览器或重启 App 都能恢复。 */
    var browserTabs: String
        get() = sp.getString("browser_tabs", "") ?: ""
        set(v) = sp.edit().putString("browser_tabs", v).apply()
    /** 手机浏览器里静音的网站（域名） */
    var mutedSites: Set<String>
        get() = sp.getStringSet("muted_sites", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("muted_sites", v).apply()
    /** 电脑实况画质档位：smooth / balanced / clear / ultra / custom。 */
    var streamQuality: String
        get() = sp.getString("stream_quality", "balanced") ?: "balanced"
        set(v) = sp.edit().putString("stream_quality", v).apply()
    /** 电脑实况自定义分辨率（宽度像素：640=360P, 854=480P, 1920=1080P, 2560=2K）。 */
    var streamCustomWidth: Int
        get() = sp.getInt("stream_custom_width", 1920)
        set(v) = sp.edit().putInt("stream_custom_width", v).apply()
    /** 电脑实况自定义帧率（10 / 30 / 60）。 */
    var streamCustomFps: Int
        get() = sp.getInt("stream_custom_fps", 30)
        set(v) = sp.edit().putInt("stream_custom_fps", v).apply()
    /** 远程电脑虚拟光标缩放倍率（默认 1.0，范围 0.4..2.2）。 */
    var cursorScale: Float
        get() = sp.getFloat("cursor_scale", 1.0f).coerceIn(0.4f, 2.2f)
        set(v) = sp.edit().putFloat("cursor_scale", v.coerceIn(0.4f, 2.2f)).apply()
    /** 界面语言：system / zh-CN / zh-TW / zh-HK / ja / en / ko / es / fr / de / ru / pt */
    var language: String
        get() = sp.getString("app_language", "system") ?: "system"
        set(v) = sp.edit().putString("app_language", v).apply()
    /** 点击网页链接的打开方式：ask（每次询问）/ system（默认浏览器）/ builtin（内置浏览器） */
    var linkOpenMode: String
        get() = sp.getString("link_open_mode", "ask") ?: "ask"
        set(v) = sp.edit().putString("link_open_mode", v).apply()
    /** 侧边栏会话排序：last_updated（最近更新）/ last_user_prompt（最近提问） */
    /** 置顶会话的排序：last_updated / last_user_prompt / custom（自定义顺序） */
    var pinnedSort: String
        get() = sp.getString("pinned_sort", "last_updated") ?: "last_updated"
        set(v) = sp.edit().putString("pinned_sort", v).apply()
    /** 置顶会话的自定义顺序（对话 ID，逗号分隔） */
    var pinnedOrder: List<String>
        get() = (sp.getString("pinned_order", "") ?: "").split(',').filter { it.isNotBlank() }
        set(v) = sp.edit().putString("pinned_order", v.joinToString(",")).apply()
    var convSort: String
        get() = sp.getString("conv_sort", "last_updated") ?: "last_updated"
        set(v) = sp.edit().putString("conv_sort", v).apply()
    /** 侧边栏是否仅显示未读对话 */
    var convFilterUnread: Boolean
        get() = sp.getBoolean("conv_filter_unread", false)
        set(v) = sp.edit().putBoolean("conv_filter_unread", v).apply()
    var activeHostId: String
        get() = sp.getString("active_host_id", "") ?: ""
        set(v) = sp.edit().putString("active_host_id", v).apply()
    var savedHosts: List<SavedHost>
        get() {
            val raw = sp.getString("saved_hosts_json", "") ?: ""
            val list = runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    SavedHost(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        host = o.optString("host"),
                        port = o.optInt("port", 5100),
                        token = o.optString("token"),
                    )
                }.filter { it.id.isNotBlank() && it.host.isNotBlank() }
            }.getOrElse { emptyList() }
            if (list.isEmpty() && host.isNotBlank() && token.isNotBlank()) {
                val migrated = listOf(SavedHost("default", host, host, port, token))
                savedHosts = migrated
                if (activeHostId.isBlank()) activeHostId = "default"
                return migrated
            }
            return list
        }
        set(v) {
            val arr = JSONArray()
            v.forEach { h ->
                arr.put(JSONObject()
                    .put("id", h.id)
                    .put("name", h.name)
                    .put("host", h.host)
                    .put("port", h.port)
                    .put("token", h.token))
            }
            sp.edit().putString("saved_hosts_json", arr.toString()).apply()
        }
    var themeConfig: ThemeConfig
        get() = ThemeConfig(
            style = sp.getString("theme_style", "default") ?: "default",
            darkMode = sp.getString("theme_dark", "system") ?: "system",
            colorMode = sp.getString("theme_color_mode", "custom") ?: "custom",
            seedColor = sp.getInt("theme_seed", 0xFFDBF1FF.toInt()),
            customColor = sp.getInt("theme_custom", sp.getInt("theme_seed", 0xFFDBF1FF.toInt())),
            savedColors = (sp.getString("theme_saved", "") ?: "").split(',').mapNotNull { it.trim().toLongOrNull()?.toInt() },
            fontFile = sp.getString("theme_font_file", "") ?: "",
            fontName = sp.getString("theme_font_name", "") ?: "",
            useCustomFont = sp.getBoolean("theme_font_custom", false),
        )
        set(v) = sp.edit()
            .putString("theme_style", v.style)
            .putString("theme_dark", v.darkMode)
            .putString("theme_color_mode", v.colorMode)
            .putInt("theme_seed", v.seedColor)
            .putInt("theme_custom", v.customColor)
            .putString("theme_saved", v.savedColors.joinToString(",") { (it.toLong() and 0xFFFFFFFFL).toString() })
            .putString("theme_font_file", v.fontFile)
            .putString("theme_font_name", v.fontName)
            .putBoolean("theme_font_custom", v.useCustomFont)
            .apply()
    val base get() = "http://$host:$port"
}

class Api(private val prefs: Prefs) {
    private val json = "application/json; charset=utf-8".toMediaType()
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .build()
    /** SSE 用：读取超时 20 秒，服务端每 1.2 秒推一次心跳，超时即说明断线。 */
    val streamClient: OkHttpClient = client.newBuilder().readTimeout(20, TimeUnit.SECONDS).build()
    /** 配对、启动后首次连接用：Tailscale 隧道刚建立时握手可能要十几秒，连接超时放宽到 15 秒。 */
    private val firstConnectClient: OkHttpClient = client.newBuilder().connectTimeout(15, TimeUnit.SECONDS).build()
    val firstStreamClient: OkHttpClient = streamClient.newBuilder().connectTimeout(15, TimeUnit.SECONDS).build()
    /** 操控请求专用快速超时客户端：防止单个丢包卡住串行队列 40 秒。 */
    private val inputClient: OkHttpClient = client.newBuilder().connectTimeout(2, TimeUnit.SECONDS).readTimeout(3, TimeUnit.SECONDS).build()
    /** 发消息/带附件上传专用：放宽写入与读取超时，防止弱网传图或电脑忙碌时超时失败。 */
    private val sendClient: OkHttpClient = client.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()
    /** 大文件流式上传专用：读写超时放宽到 30 分钟，防止大文件在弱网或 Tailscale 下传到一半超时。 */
    private val uploadClient: OkHttpClient = client.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.MINUTES)
        .readTimeout(30, TimeUnit.MINUTES)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private fun req(path: String) = Request.Builder().url(prefs.base + path)
        .header("Authorization", "Bearer ${prefs.token}")

    private suspend fun callWith(c: OkHttpClient, r: Request): JSONObject = withContext(Dispatchers.IO) {
        c.newCall(r).execute().use { resp ->
            val body = resp.body.string()
            val o = runCatching { JSONObject(body) }.getOrElse { JSONObject() }
            if (!resp.isSuccessful) throw ApiException(resp.code, o.optString("error").ifBlank { "HTTP ${resp.code}" })
            o
        }
    }

    private suspend fun call(r: Request): JSONObject = callWith(client, r)

    private suspend fun post(path: String, body: JSONObject) =
        call(req(path).post(body.toString().toRequestBody(json)).build())

    private suspend fun postSend(path: String, body: JSONObject) =
        callWith(sendClient, req(path).post(body.toString().toRequestBody(json)).build())

    suspend fun pair(code: String, name: String): String = pairAt(prefs.host, prefs.port, code, name)

    suspend fun pairAt(host: String, port: Int, code: String, name: String): String {
        val r = Request.Builder().url("http://${host.trim()}:$port/api/pair")
            .post(JSONObject().put("code", code).put("name", name).toString().toRequestBody(json)).build()
        // 连不上（超时等）自动再试一次；电脑明确回了错误（配对码不对、被锁定）就不重试，免得多算一次失败
        val o = try { callWith(firstConnectClient, r) } catch (e: IOException) {
            if (e is ApiException) throw e
            callWith(firstConnectClient, r)
        }
        return o.getString("token")
    }

    data class ConvListPage(val items: List<Conversation>, val total: Int)

    suspend fun conversationsPage(limit: Int = 0): ConvListPage {
        val path = if (limit > 0) "/api/conversations?limit=$limit" else "/api/conversations"
        val o = call(req(path).build())
        val a = o.optJSONArray("conversations") ?: JSONArray()
        val items = (0 until a.length()).map { parseConv(a.getJSONObject(it)) }
        return ConvListPage(items, o.optInt("total", items.size))
    }

    suspend fun conversations(): List<Conversation> = conversationsPage(0).items

    data class ConvDetail(val conv: Conversation?, val steps: List<Step>, val model: String, val queued: List<QueuedMsg> = emptyList(),
                          val voiceChats: List<VoiceChatRec> = emptyList(), val bgTasks: List<BackgroundTaskItem> = emptyList(),
                          val planArtifacts: List<PlanArtifact> = emptyList())

    /** 只取这个对话的实时语音记录（电脑上实际保存的内容）。 */
    suspend fun voiceLastConv(): String = call(req("/api/voice/lastconv").build()).optString("conversationId")

    suspend fun voiceChats(id: String): List<VoiceChatRec> {
        val vc = call(req("/api/conversations/$id/voicechats").build()).optJSONArray("voiceChats") ?: JSONArray()
        return (0 until vc.length()).map { k ->
            val x = vc.getJSONObject(k); val ls = x.optJSONArray("lines") ?: JSONArray()
            VoiceChatRec(x.optString("startedAt"), x.optString("stoppedAt"),
                (0 until ls.length()).map { j -> ls.getJSONObject(j).let { l -> VoiceLine(l.optBoolean("user"), l.optString("text"), l.optString("time"),
                    if (l.has("late")) l.optBoolean("late") else null) } })
        }
    }

    /** 侧问：sideId 为空时新开一个，有值时在这个侧问里接着问；返回侧问 ID */
    suspend fun askSide(
        parentId: String,
        text: String,
        model: String,
        sideId: String? = null,
        orchestratorModel: String = "",
        orchestratorExecutorModel: String = "",
    ): String =
        post(
            "/api/conversations/$parentId/side",
            JSONObject().put("text", text).put("model", model).put("sideId", sideId ?: "")
                .put("orchestratorModel", orchestratorModel)
                .put("orchestratorExecutorModel", orchestratorExecutorModel),
        ).optString("sideId")

    /** 主对话下的侧问（新的在前）：ID、标题、是否还在回答 */
    suspend fun sideQuestions(parentId: String): List<SideQuestion> {
        val a = post("/api/conversations/$parentId/sides", JSONObject()).optJSONArray("sides") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it) }.map { SideQuestion(it.optString("id"), it.optString("title"), it.optBoolean("running"), it.optInt("steps")) }
    }

    suspend fun renameSide(parentId: String, sideId: String, title: String) { post("/api/conversations/$parentId/renameSide", JSONObject().put("sideId", sideId).put("title", title)) }
    suspend fun deleteSide(parentId: String, sideId: String) { post("/api/conversations/$parentId/deleteSide", JSONObject().put("sideId", sideId)) }

    suspend fun conversation(id: String, offset: Int, limit: Int = 0): ConvDetail {
        val qs = if (limit > 0) "offset=$offset&limit=$limit" else "offset=$offset"
        val o = call(req("/api/conversations/$id?$qs").build())
        val c = o.optJSONObject("conversation")?.let { parseConv(it) }
        val a = o.optJSONArray("steps") ?: JSONArray()
        val q = o.optJSONArray("queued") ?: JSONArray()
        val queued = (0 until q.length()).map {
            val x = q.getJSONObject(it)
            QueuedMsg(x.optString("id"), x.optString("text"), x.optString("time"), x.optBoolean("immediate"))
        }
        val vc = o.optJSONArray("voiceChats") ?: JSONArray()
        val voiceChats = (0 until vc.length()).map { k ->
            val x = vc.getJSONObject(k); val ls = x.optJSONArray("lines") ?: JSONArray()
            VoiceChatRec(x.optString("startedAt"), x.optString("stoppedAt"),
                (0 until ls.length()).map { j -> ls.getJSONObject(j).let { l -> VoiceLine(l.optBoolean("user"), l.optString("text"), l.optString("time"), if (l.has("late")) l.optBoolean("late") else null) } })
        }
        val pa = o.optJSONArray("planArtifacts") ?: JSONArray()
        val planArtifacts = (0 until pa.length()).mapNotNull { k ->
            val x = pa.getJSONObject(k)
            val uri = x.optString("uri")
            if (uri.isBlank()) null else PlanArtifact(uri, x.optString("path"), x.optString("name"), x.optString("summary"), x.optString("updated"))
        }
        return ConvDetail(c, (0 until a.length()).map { parseStep(a.getJSONObject(it)) }, o.optString("model"), queued, voiceChats,
            parseBgTasks(o.optJSONArray("bgTasks")), planArtifacts)
    }

    suspend fun send(id: String, text: String, model: String, attachments: List<Attachment> = emptyList(),
                     mentions: List<Connector> = emptyList(),
                     orchestratorModel: String = "", orchestratorExecutorModel: String = "") {
        postSend("/api/conversations/$id/send", JSONObject().put("text", text).put("model", model)
            .put("orchestratorModel", orchestratorModel).put("orchestratorExecutorModel", orchestratorExecutorModel)
            .put("attachments", attachmentsJson(attachments)).put("mentions", mentionsJson(mentions)))
    }
    private fun mentionsJson(l: List<Connector>) = JSONArray().also { a ->
        l.forEach { a.put(JSONObject().put("key", it.key).put("kind", it.kind).put("name", it.name)) }
    }

    /** 流式上传大文件到电脑，返回电脑端保存后的绝对路径。 */
    suspend fun uploadFile(file: java.io.File, name: String, mime: String): String = withContext(Dispatchers.IO) {
        if (!file.exists()) throw IOException("本地缓存文件不存在")
        fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
        val safeMime = mime.ifBlank { "application/octet-stream" }
        val mediaType = runCatching { safeMime.toMediaType() }.getOrNull() ?: "application/octet-stream".toMediaType()
        val body = object : RequestBody() {
            override fun contentType() = mediaType
            override fun contentLength() = file.length()
            override fun writeTo(sink: BufferedSink) {
                val buf = ByteArray(64 * 1024)
                file.inputStream().use { ins ->
                    while (true) {
                        val n = ins.read(buf)
                        if (n < 0) break
                        sink.write(buf, 0, n)
                    }
                }
            }
        }
        val r = req("/api/upload?name=${enc(name)}&mime=${enc(safeMime)}").post(body).build()
        callWith(uploadClient, r).getString("path")
    }

    private fun attachmentsJson(list: List<Attachment>) = JSONArray().apply {
        list.forEach {
            val o = JSONObject().put("mime", it.mime).put("name", it.name).put("size", it.size)
            if (it.remotePath.isNotBlank()) o.put("path", it.remotePath)
            else o.put("data", it.base64)
            put(o)
        }
    }

    // ---------- Skills / MCP 连接器 / 官方中文词条 ----------
    suspend fun skills(): List<Skill> = skillsAndRules().first

    suspend fun skillsAndRules(): Pair<List<Skill>, List<RuleItem>> {
        val j = call(req("/api/skills").build())
        val a = j.optJSONArray("skills") ?: JSONArray()
        val r = j.optJSONArray("rules") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it).let { o ->
            Skill(o.optString("name"), o.optString("description"), o.optBoolean("builtin"), o.optBoolean("slash", true),
                o.optString("plugin"), o.optString("pluginName"), o.optString("logo"), o.optString("icon"))
        } } to (0 until r.length()).map { r.getJSONObject(it).let { o ->
            RuleItem(o.optString("name"), o.optString("path"), o.optString("plugin"), o.optString("pluginName"), o.optString("logo"))
        } }
    }

    suspend fun mcpServers(): List<McpServer> {
        val a = call(req("/api/mcp").build()).optJSONArray("servers") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it).let { o ->
            val tl = o.optJSONArray("toolList") ?: JSONArray()
            McpServer(o.optString("name"), o.optString("status"), o.optString("error"), o.optInt("tools"), o.optBoolean("enabled"),
                (0 until tl.length()).map { i -> tl.getJSONObject(i).let { t -> McpTool(t.optString("name"), t.optString("description"), t.optBoolean("enabled", true)) } })
        } }
    }

    suspend fun mcpToggle(name: String, enabled: Boolean) {
        post("/api/mcp/toggle", JSONObject().put("name", name).put("enabled", enabled))
    }

    suspend fun i18n(): Map<String, String> {
        val o = call(req("/api/i18n").build()).optJSONObject("zh") ?: JSONObject()
        prefs.i18nJson = o.toString()
        return o.keys().asSequence().associateWith { o.optString(it) }
    }

    suspend fun annotate(id: String, body: JSONObject) { post("/api/conversations/$id/annotate", body) }
    suspend fun delete(id: String) { post("/api/conversations/$id/delete", JSONObject()) }
    suspend fun revert(id: String, stepIndex: Int, revertFiles: Boolean = true, expectedText: String = "") {
        val body = JSONObject().put("stepIndex", stepIndex).put("revertFiles", revertFiles)
        if (expectedText.isNotBlank()) body.put("expectedText", expectedText)
        post("/api/conversations/$id/revert", body)
    }

    suspend fun models(): ModelsPayload {
        val o = call(req("/api/models").build())
        prefs.modelsJson = o.toString()
        return parseModels(o)
    }

    companion object {
        fun parseModels(o: JSONObject): ModelsPayload {
        val a = o.optJSONArray("models") ?: JSONArray()
        val list = (0 until a.length()).map {
            val m = a.getJSONObject(it)
            val rawFamily = m.optString("family")
            val rawLevel = m.optString("level")
            val label = m.optString("label")
            val grouped = m.optBoolean("grouped")
            val orchMatch = if (!grouped && rawLevel.isBlank()) Regex("^Orchestrator\\s*\\(([^)]+)\\)$", RegexOption.IGNORE_CASE).matchEntire(label.trim()) else null
            val family = if (orchMatch != null) "Orchestrator" else rawFamily
            val level = orchMatch?.groupValues?.get(1)?.trim() ?: rawLevel
            ModelInfo(m.optString("model"), m.optString("id"), label, family,
                level, level, m.optString("desc"), m.optString("tag"),
                if (m.isNull("remaining")) null else m.optDouble("remaining"), m.optString("reset"), grouped)
        }
        val ro = o.optJSONObject("orchestratorRoles")
        fun strArr(k: String): List<String> {
            val arr = ro?.optJSONArray(k) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }
        return ModelsPayload(
            defaultModel = o.optString("defaultModel"),
            models = list,
            orchestratorRoles = OrchestratorRoles(strArr("orchestrators"), strArr("executors")),
        )
        }
    }

    suspend fun account(): Account {
        val o = call(req("/api/account").build())
        fun n(obj: JSONObject?, k: String) = obj?.takeIf { !it.isNull(k) }?.optInt(k)
        val pc = o.optJSONObject("promptCredits"); val fc = o.optJSONObject("flowCredits")
        val q = o.optJSONArray("quotaGroups") ?: JSONArray()
        return Account(
            o.optString("name"), o.optString("plan"), n(pc, "available"), n(pc, "monthly"), n(fc, "available"), n(fc, "monthly"),
            o.optString("upgradeText"),
            (0 until q.length()).map { k ->
                val g = q.getJSONObject(k)
                val ms = g.optJSONArray("models") ?: JSONArray()
                val bs = g.optJSONArray("buckets") ?: JSONArray()
                QuotaGroup(
                    g.optString("name"),
                    (0 until ms.length()).map { ms.getString(it) },
                    (0 until bs.length()).map { i ->
                        val b = bs.getJSONObject(i)
                        QuotaBucket(b.optString("name"), b.optString("window"), b.optDouble("remaining", 0.0),
                            b.optString("reset"), b.optString("desc"))
                    },
                )
            },
            o.optString("quotaNote"),
            o.optBoolean("useAiCredits"),
        )
    }

    suspend fun setUseAiCredits(on: Boolean) { post("/api/credits", JSONObject().put("on", on)) }
    suspend fun mcpTool(server: String, tool: String, enabled: Boolean) {
        post("/api/mcp/tool", JSONObject().put("server", server).put("tool", tool).put("enabled", enabled))
    }
    suspend fun cancel(id: String, killBackgroundTasks: Boolean = false) {
        post("/api/conversations/$id/cancel" + if (killBackgroundTasks) "?kill=1" else "", JSONObject())
    }
    suspend fun forceStopTree(id: String) {
        post("/api/conversations/$id/forceStop", JSONObject())
    }
    suspend fun proceedPlan(id: String, artifactUri: String) {
        post("/api/conversations/$id/proceed", JSONObject().put("artifactUri", artifactUri))
    }
    suspend fun manageGroup(action: String, id: String = "", name: String = ""): String {
        val b = JSONObject().put("action", action)
        if (id.isNotBlank()) b.put("id", id)
        if (name.isNotBlank()) b.put("name", name)
        return post("/api/groups", b).optString("id")
    }
    suspend fun sendQueued(id: String, messageId: String, text: String, model: String = "",
                           orchestratorModel: String = "", orchestratorExecutorModel: String = "") {
        post("/api/conversations/$id/sendQueued", JSONObject().put("messageId", messageId).put("text", text).put("model", model)
            .put("orchestratorModel", orchestratorModel).put("orchestratorExecutorModel", orchestratorExecutorModel))
    }
    suspend fun deleteQueued(id: String, messageId: String) {
        post("/api/conversations/$id/deleteQueued", JSONObject().put("messageId", messageId))
    }
    /** 对话改过的文件；path 不为空时只取那个文件的完整差异。 */
    suspend fun fileChanges(id: String, path: String = ""): List<FileChange> {
        val a = call(req("/api/conversations/$id/diffs?path=" + java.net.URLEncoder.encode(path, "UTF-8")).build()).getJSONArray("files")
        return (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
            val hs = o.optJSONArray("hunks") ?: JSONArray()
            FileChange(o.optString("path"), o.optString("name"), o.optString("dir"), o.optString("status"),
                o.optInt("additions"), o.optInt("deletions"), o.optString("updated"), o.optBoolean("unsupported"), o.optBoolean("truncated"),
                (0 until hs.length()).map { hs.getJSONObject(it) }.map { h ->
                    val ls = h.getJSONArray("lines")
                    DiffHunk(h.optInt("oldStart"), h.optInt("newStart"), (0 until ls.length()).map { ls.getString(it) })
                })
        }
    }

    suspend fun searchFiles(query: String, cid: String, projectId: String): List<FileHit> {
        fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
        val a = call(req("/api/files/search?q=${enc(query)}&cid=${enc(cid)}&project=${enc(projectId)}").build()).optJSONArray("files") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it) }.map { FileHit(it.optString("path"), it.optString("name"), it.optString("dir"), it.optBoolean("isDir")) }
    }

    suspend fun overview(id: String): OverviewData {
        val root = call(req("/api/conversations/$id/overview").build())
        val arts = root.optJSONArray("artifacts") ?: JSONArray()
        val diffs = root.optJSONArray("fileDiffs") ?: JSONArray()
        val sks = root.optJSONArray("skillsUsed") ?: JSONArray()
        val subs = root.optJSONArray("subagents") ?: JSONArray()
        val bgs = root.optJSONArray("backgroundTasks") ?: JSONArray()
        val cw = root.optJSONObject("contextUsage")?.let { ContextUsage(it.optInt("used"), it.optInt("max")) }
        return OverviewData(
            artifacts = (0 until arts.length()).map {
                val o = arts.getJSONObject(it)
                ArtifactFile(o.optString("name"), o.optString("path"), o.optString("mime"),
                    o.optLong("size"), o.optString("updated"), o.optString("summary"),
                    o.optString("uri"), o.optBoolean("requestFeedback"))
            },
            fileDiffs = (0 until diffs.length()).map {
                val o = diffs.getJSONObject(it)
                FileDiffItem(o.optString("path"), o.optString("name"), o.optString("dir"),
                    o.optBoolean("isArtifact"), o.optString("updated"))
            },
            skillsUsed = (0 until sks.length()).map {
                val o = sks.getJSONObject(it)
                UsedSkillItem(o.optString("name"), o.optString("path"))
            },
            subagents = (0 until subs.length()).map {
                val o = subs.getJSONObject(it)
                SubagentItem(o.optString("id"), o.optString("role"), o.optString("typeName"),
                    o.optString("status"), o.optInt("steps"), o.optBoolean("killed"),
                    o.optString("created"), o.optString("updated"))
            },
            backgroundTasks = parseBgTasks(bgs),
            contextUsage = cw,
        )
    }

    private fun parseBgTasks(a: JSONArray?): List<BackgroundTaskItem> {
        if (a == null) return emptyList()
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            BackgroundTaskItem(o.optString("id"), o.optString("title"), o.optString("command"),
                o.optBoolean("running"), o.optString("status"), o.optString("progress"),
                o.optString("logPath"), o.optString("startTime"))
        }
    }

    suspend fun taskLog(cid: String, taskId: String): String =
        call(req("/api/conversations/$cid/taskLog?taskId=" + java.net.URLEncoder.encode(taskId, "UTF-8")).build()).optString("log")

    suspend fun browserTabs(cid: String): BrowserTabsData {
        val o = call(req("/api/browser/tabs?cid=" + java.net.URLEncoder.encode(cid, "UTF-8")).build())
        return parseBrowserTabs(o)
    }

    suspend fun closeBrowserTab(tabCid: String, tabId: String, curCid: String): BrowserTabsData {
        val o = post("/api/browser/tabs/close", JSONObject()
            .put("tabCid", tabCid)
            .put("tabId", tabId)
            .put("curCid", curCid))
        return parseBrowserTabs(o)
    }

    private fun parseBrowserTabs(o: JSONObject): BrowserTabsData {
        fun parse(a: JSONArray?) = (0 until (a?.length() ?: 0)).map {
            val t = a!!.getJSONObject(it)
            BrowserTab(t.optString("id"), t.optString("url"), t.optString("title"),
                t.optString("favicon"), t.optString("cid"), t.optString("convTitle"))
        }
        return BrowserTabsData(o.optString("activeTabId"), parse(o.optJSONArray("tabs")), parse(o.optJSONArray("otherTabs")))
    }

    /** 电脑实况视频流：每帧“4 字节长度 + JPEG”。 */
    fun browserStreamCall(width: Int, fps: Int, quality: Int, sid: String): okhttp3.Call =
        streamClient.newCall(req("/api/browser/stream?w=$width&fps=$fps&q=$quality&sid=$sid").build())

    /** 每收到一帧回一次确认：电脑端据此限制在途帧数，网慢时丢旧帧，画面和操控不被积压拖慢。 */
    fun browserStreamAck(sid: String) {
        inputClient.newCall(req("/api/browser/stream/ack?sid=$sid").post(ByteArray(0).toRequestBody(null)).build())
            .enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {}
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) { response.close() }
            })
    }

    suspend fun browserScreen(mode: String): ByteArray? = withContext(Dispatchers.IO) {
        client.newCall(req("/api/browser/screen?mode=$mode").build()).execute().use { r ->
            if (!r.isSuccessful) null else r.body.bytes()
        }
    }

    suspend fun browserActivity(cid: String): BrowserActivityData {
        val o = call(req("/api/browser/activity?cid=" + java.net.URLEncoder.encode(cid, "UTF-8")).build())
        val acts = o.optJSONArray("actions") ?: JSONArray()
        val shots = o.optJSONArray("screenshots") ?: JSONArray()
        return BrowserActivityData(
            running = o.optBoolean("running"),
            actions = (0 until acts.length()).map {
                val a = acts.getJSONObject(it)
                BrowserAction(a.optString("title"), a.optString("text"), a.optString("sub"),
                    a.optString("status"), a.optString("time"), a.optString("source"))
            },
            screenshots = (0 until shots.length()).map {
                val s = shots.getJSONObject(it)
                StepAttachment(s.optString("name"), s.optString("mime"), s.optString("path"), s.optString("ref"))
            },
        )
    }

    suspend fun browserInput(
        action: String,
        mode: String = "screen",
        nx: Float = 0.5f,
        ny: Float = 0.5f,
        delta: Int = 0,
        text: String = "",
        key: String = "",
    ): JSONObject = callWith(
        inputClient,
        req("/api/browser/input").post(
            JSONObject()
                .put("action", action)
                .put("mode", mode)
                .put("nx", nx.toDouble())
                .put("ny", ny.toDouble())
                .put("delta", delta)
                .put("text", text)
                .put("key", key)
                .toString()
                .toRequestBody(json)
        ).build(),
    )

    suspend fun browserCursor(lastId: String): Pair<String, PcCursor?> {
        val o = call(req("/api/browser/cursor?last=" + java.net.URLEncoder.encode(lastId, "UTF-8")).build())
        val id = o.optString("id")
        if (o.optBoolean("same")) return id to null
        val b64 = o.optString("png")
        if (b64.isBlank()) return id to null
        val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
        val bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return id to null
        return id to PcCursor(id, o.optInt("xHot"), o.optInt("yHot"), o.optInt("w", bmp.width), o.optInt("h", bmp.height), bmp)
    }
    suspend fun newConversation(text: String, model: String, attachments: List<Attachment> = emptyList(), preset: String = "",
                                projectId: String = "", mentions: List<Connector> = emptyList(),
                                orchestratorModel: String = "", orchestratorExecutorModel: String = ""): String =
        postSend("/api/conversations", JSONObject().put("text", text).put("model", model)
            .put("orchestratorModel", orchestratorModel).put("orchestratorExecutorModel", orchestratorExecutorModel)
            .put("attachments", attachmentsJson(attachments)).put("permissionPreset", preset).put("projectId", projectId)
            .put("mentions", mentionsJson(mentions))).getString("id")

    // ---------- 项目 ----------
    private fun strs(a: JSONArray?) = (0 until (a?.length() ?: 0)).map { a!!.getString(it) }

    private fun parseProjectDetail(o: JSONObject): ProjectDetail {
        val g = o.optJSONObject("grants") ?: JSONObject()
        val tb = o.optJSONObject("tokenBudget") ?: JSONObject()
        val tbItems = tb.optJSONArray("items") ?: JSONArray()
        val sks = o.optJSONArray("skills") ?: JSONArray()
        val pls = o.optJSONArray("plugins") ?: JSONArray()
        val sb = if (o.has("sandboxMode") && !o.isNull("sandboxMode")) o.optBoolean("sandboxMode") else null
        return ProjectDetail(
            id = o.optString("id"),
            name = o.optString("name"),
            folders = strs(o.optJSONArray("folders")),
            sidecarId = o.optString("sidecarId"),
            sidecarName = o.optString("sidecarName"),
            permissionPreset = o.optString("permissionPreset"),
            sandboxMode = sb,
            autoExecutionPolicy = o.optString("autoExecutionPolicy"),
            grants = ProjectGrants(strs(g.optJSONArray("allow")), strs(g.optJSONArray("ask")), strs(g.optJSONArray("deny"))),
            tokenBudget = TokenBudget(
                used = tb.optInt("used", 0),
                max = tb.optInt("max", 20000),
                items = (0 until tbItems.length()).map { i ->
                    val x = tbItems.getJSONObject(i)
                    TokenBudgetItem(x.optString("name"), x.optString("category"), x.optString("scope"), x.optString("pluginName"), x.optInt("tokens"))
                },
            ),
            skills = (0 until sks.length()).map { i ->
                val x = sks.getJSONObject(i)
                ProjectSkillItem(x.optString("name"), x.optString("description"), x.optString("scope"), x.optString("pluginName"), x.optString("path"))
            },
            plugins = (0 until pls.length()).map { i ->
                val x = pls.getJSONObject(i)
                ProjectPluginItem(x.optString("id"), x.optString("name"), x.optString("description"), x.optString("scope"), x.optBoolean("enabled", true), x.optString("path"))
            },
        )
    }

    suspend fun projectDetail(id: String): ProjectDetail = parseProjectDetail(call(req("/api/projects/$id/detail").build()))

    suspend fun updateProjectSettings(
        id: String,
        name: String? = null,
        folders: List<String>? = null,
        permissionPreset: String? = null,
        grants: ProjectGrants? = null,
        sandboxMode: String? = null, // inherit / on / off
    ): ProjectDetail {
        val b = JSONObject()
        when (sandboxMode) { "on" -> b.put("sandboxMode", true); "off" -> b.put("sandboxMode", false); "inherit" -> b.put("sandboxMode", "inherit") }
        name?.let { b.put("name", it) }
        folders?.let { f -> b.put("folders", JSONArray().also { a -> f.forEach { a.put(it) } }) }
        permissionPreset?.let { b.put("permissionPreset", it) }
        grants?.let { g ->
            b.put("grants", JSONObject()
                .put("allow", JSONArray().also { a -> g.allow.forEach { a.put(it) } })
                .put("ask", JSONArray().also { a -> g.ask.forEach { a.put(it) } })
                .put("deny", JSONArray().also { a -> g.deny.forEach { a.put(it) } }))
        }
        return parseProjectDetail(post("/api/projects/$id/settings", b))
    }

    suspend fun togglePluginEnabled(id: String, enabled: Boolean) {
        post("/api/plugins/toggle", JSONObject().put("id", id).put("enabled", enabled))
    }

    suspend fun projects(): List<Project> {
        val a = call(req("/api/projects").build()).optJSONArray("projects") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it).let { o ->
            Project(o.optString("id"), o.optString("name"), strs(o.optJSONArray("folders")), strs(o.optJSONArray("conversations")), o.optBoolean("sidecar"))
        } }
    }
    suspend fun createProject(name: String, folder: String): String =
        post("/api/projects", JSONObject().put("name", name).put("folder", folder)).getString("id")
    suspend fun deleteProject(id: String) { post("/api/projects/$id/delete", JSONObject()) }
    suspend fun renameProject(id: String, name: String) { post("/api/projects/$id/rename", JSONObject().put("name", name)) }
    suspend fun moveConversation(cid: String, projectId: String) { post("/api/move", JSONObject().put("cid", cid).put("projectId", projectId)) }

    // ---------- 自动化 ----------
    suspend fun automations(): List<Automation> {
        val a = call(req("/api/automations").build()).optJSONArray("automations") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it).let { o ->
            Automation(o.optString("id"), o.optString("name"), o.optString("description"), o.optString("schedule"), o.optString("prompt"),
                o.optBoolean("enabled"), o.optString("status"), o.optString("error"))
        } }
    }
    suspend fun saveAutomation(id: String?, name: String, schedule: String, prompt: String, model: String): String =
        post("/api/automations", JSONObject().put("id", id ?: "").put("name", name).put("schedule", schedule)
            .put("prompt", prompt).put("model", model)).getString("id")
    suspend fun automationAction(id: String, action: String) { post("/api/automations/$id/$action", JSONObject()) }

    /** 自动化的运行记录（新的在前）：时间、开出的对话、出错信息 */
    suspend fun automationRuns(id: String): List<AutomationRun> {
        val a = call(req("/api/automations/$id/runs").build()).optJSONArray("runs") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it) }.map { AutomationRun(it.optLong("time"), it.optString("conversationId"), it.optString("error")) }
    }

    // ---------- 插件 ----------
    suspend fun plugins(): Pair<List<Plugin>, List<Plugin>> {
        val o = call(req("/api/plugins").build())
        fun list(a: JSONArray?, inst: Boolean) = (0 until (a?.length() ?: 0)).map { a!!.getJSONObject(it).let { x ->
            Plugin(x.optString("id"), x.optString("title"), x.optString("description"), x.optString("trust"), x.optString("kind"),
                inst || x.optBoolean("installed"), x.optString("link"))
        } }
        return list(o.optJSONArray("installed"), true) to list(o.optJSONArray("market"), false)
    }
    suspend fun pluginAction(id: String, action: String) { post("/api/plugins/$action", JSONObject().put("id", id)) }

    private fun strList(a: JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }

    suspend fun connectors(): List<Connector> {
        val a = call(req("/api/connectors").build()).optJSONArray("connectors") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it).let { o ->
            Connector(o.optString("key"), o.optString("kind"), o.optString("name"), o.optString("description"), o.optString("logo"),
                o.optBoolean("enabled"), if (o.isNull("connected")) null else o.optBoolean("connected"),
                o.optString("account"), o.optBoolean("needsAuth"), o.optString("error"),
                strList(o.optJSONArray("prompts")), strList(o.optJSONArray("skills")))
        } }
    }
    suspend fun toggleConnector(c: Connector, enabled: Boolean) {
        post("/api/connectors/toggle", JSONObject().put("key", c.key).put("kind", c.kind).put("enabled", enabled))
    }

    // ---------- 和电脑同步：当前模型、权限、沙盒、分组 ----------
    suspend fun sync(): SyncState = parseSync(call(req("/api/sync").build()))
    /** 置顶会话的排序/自定义顺序写回电脑 */
    suspend fun setPinned(sort: String? = null, order: List<String>? = null) {
        val b = JSONObject(); sort?.let { b.put("sort", it) }; order?.let { b.put("order", JSONArray(it)) }
        post("/api/pinned", b)
    }
    suspend fun setSync(
        model: String? = null,
        preset: String? = null,
        orchestratorModel: String? = null,
        orchestratorExecutorModel: String? = null,
        enableTerminalSandboxSet: Boolean = false,
        enableTerminalSandbox: Boolean? = null,
        autoExecutionPolicy: String? = null,
    ) {
        val b = JSONObject()
        model?.let { b.put("model", it) }
        preset?.let { b.put("permissionPreset", it) }
        orchestratorModel?.let { b.put("orchestratorModel", it) }
        orchestratorExecutorModel?.let { b.put("orchestratorExecutorModel", it) }
        if (enableTerminalSandboxSet) {
            b.put("enableTerminalSandbox", enableTerminalSandbox ?: JSONObject.NULL)
        }
        autoExecutionPolicy?.let { b.put("autoExecutionPolicy", it) }
        post("/api/sync", b)
    }

    suspend fun drafts(): Map<String, String> {
        val o = call(req("/api/drafts").build()).optJSONObject("drafts") ?: return emptyMap()
        val out = mutableMapOf<String, String>()
        val it = o.keys()
        while (it.hasNext()) {
            val k = it.next()
            val v = o.optString(k)
            if (v.isNotEmpty()) out[k] = v
        }
        return out
    }

    suspend fun saveDraft(cid: String, text: String) {
        post("/api/drafts", JSONObject().put("cid", cid).put("text", text))
    }

    // ---------- 插件市场 ----------
    suspend fun market(q: String = ""): Market {
        val o = call(req("/api/market?q=" + java.net.URLEncoder.encode(q, "UTF-8")).build())
        val its = o.optJSONArray("items") ?: JSONArray()
        val gs = o.optJSONArray("groups") ?: JSONArray()
        return Market(
            strs(o.optJSONArray("featured")),
            (0 until gs.length()).map { gs.getJSONObject(it).let { g -> MarketGroup(g.optString("id"), g.optString("name"), g.optString("description"), strs(g.optJSONArray("members"))) } },
            (0 until its.length()).map { its.getJSONObject(it).let { x ->
                MarketItem(x.optString("id"), x.optString("name"), x.optString("description"), x.optString("logo"), x.optString("author"),
                    x.optString("version"), x.optString("homepage"))
            } },
            strs(o.optJSONArray("installed")).toSet(),
            strs(o.optJSONArray("signIn")).toSet(),
        )
    }
    suspend fun marketAction(id: String, action: String) { post("/api/market/$action", JSONObject().put("id", id)) }
    suspend fun logo(url: String): ByteArray = withContext(Dispatchers.IO) {
        client.newCall(req("/api/logo?u=" + java.net.URLEncoder.encode(url, "UTF-8")).build()).execute().use { r ->
            if (!r.isSuccessful) throw ApiException(r.code, "HTTP ${r.code}")
            r.body.bytes()
        }
    }

    /** Antigravity 账号头像（没有时返回 null）。 */
    suspend fun avatar(): ByteArray? = withContext(Dispatchers.IO) {
        client.newCall(req("/api/avatar").build()).execute().use { r -> if (r.isSuccessful) r.body.bytes() else null }
    }

    // ---------- 自定义扩展 ----------
    suspend fun customizations(): List<Customization> {
        val a = call(req("/api/customizations").build()).optJSONArray("items") ?: JSONArray()
        return (0 until a.length()).map { a.getJSONObject(it).let { o ->
            Customization(o.optString("type"), o.optString("name"), o.optString("path"), o.optString("scope"), o.optString("status"), o.optString("error"))
        } }
    }

    suspend fun respond(id: String, step: Step, accept: Boolean, scope: String? = null,
                        answers: JSONArray? = null, text: String? = null) {
        val w = step.waiting ?: return
        val b = JSONObject().put("kind", w.kind).put("accept", accept)
            .put("stepIndex", step.i).put("trajectoryId", step.trajectoryId)
            .put("command", w.command).put("path", w.path)
        if (w.grant.isNotBlank()) b.put("grant", w.grant)
        scope?.let { b.put("scope", it) }
        answers?.let { b.put("answers", it) }
        text?.let { b.put("text", it) }
        post("/api/conversations/$id/respond", b)
    }

    /** GitHub 上的最新版本（电脑代查）：版本号、更新说明 */
    suspend fun latestUpdate(fresh: Boolean = false): Pair<String, String>? = runCatching {
        val o = call(req("/api/update" + if (fresh) "?fresh=1" else "").build())
        o.optString("version").takeIf { it.isNotBlank() && o.optBoolean("hasApk") }?.let { it to o.optString("notes") }
    }.getOrNull()

    /** 下载最新安装包（电脑代下）到 dest，边下边写文件（不整个放进内存），onProgress 给出 0..1 */
    suspend fun updateApk(dest: java.io.File, onProgress: (Float) -> Unit): java.io.File = withContext(Dispatchers.IO) {
        val c = client.newBuilder().readTimeout(5, java.util.concurrent.TimeUnit.MINUTES).callTimeout(10, java.util.concurrent.TimeUnit.MINUTES).build()
        c.newCall(req("/api/update/apk").build()).execute().use { resp ->
            if (!resp.isSuccessful) throw ApiException(resp.code, "HTTP ${resp.code}")
            val total = resp.body.contentLength()
            dest.parentFile?.mkdirs()
            var done = 0L
            val buf = ByteArray(64 * 1024)
            resp.body.byteStream().use { ins ->
                dest.outputStream().use { out ->
                    while (true) {
                        val n = ins.read(buf); if (n < 0) break
                        out.write(buf, 0, n); done += n
                        if (total > 0) onProgress(done.toFloat() / total)
                    }
                }
            }
            dest
        }
    }

    /** 取电脑上 Antigravity 存的附件文件。 */
    suspend fun media(path: String, cid: String = "", ref: String = ""): ByteArray = withContext(Dispatchers.IO) {
        fun e(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
        val r = req("/api/media?path=${e(path)}&cid=${e(cid)}&ref=${e(ref)}").build()
        client.newCall(r).execute().use { resp ->
            if (!resp.isSuccessful) throw ApiException(resp.code, "HTTP ${resp.code}")
            resp.body.bytes()
        }
    }

    suspend fun translate(text: String, to: String): String =
        post("/api/translate", JSONObject().put("text", text).put("to", to)).optString("text")

    /** 批量翻译（电脑会把译文存到硬盘），返回 原文 -> 译文。 */
    suspend fun translateMany(texts: List<String>, to: String, keep: Boolean = true): Map<String, String> {
        val m = post("/api/translate/many", JSONObject().put("texts", JSONArray(texts)).put("to", to).put("keep", keep)).optJSONObject("map") ?: return emptyMap()
        return m.keys().asSequence().associateWith { m.optString(it) }
    }

    suspend fun feedback(id: String, stepIndex: Int, vote: Int) {
        post("/api/conversations/$id/feedback", JSONObject().put("stepIndex", stepIndex).put("vote", vote))
    }

    // ---------- 语音转写（电脑上的 Antigravity 识别） ----------
    suspend fun sttStart(): String = post("/api/stt/start", JSONObject()).getString("sid")

    suspend fun sttChunk(sid: String, seq: Int, pcm: ByteArray, len: Int) {
        call(req("/api/stt/chunk?sid=$sid&seq=$seq")
            .post(pcm.toRequestBody("application/octet-stream".toMediaType(), 0, len)).build())
    }

    suspend fun sttEnd(sid: String, last: Int): String =
        post("/api/stt/end", JSONObject().put("sid", sid).put("last", last)).optString("text")

    fun eventsRequest(): Request = req("/api/events").build()

    // ---------- 实时语音通话（Antigravity 2.35+） ----------
    /** 语音通话用：不设读取超时（长时间没说话也不断），每 20 秒 ping 一次保活。 */
    private val voiceClient: OkHttpClient by lazy {
        client.newBuilder().readTimeout(0, TimeUnit.MILLISECONDS).pingInterval(20, TimeUnit.SECONDS).build()
    }

    fun voiceSocket(convId: String, model: String, voice: String, listener: okhttp3.WebSocketListener): okhttp3.WebSocket {
        fun e(s: String) = java.net.URLEncoder.encode(s, "UTF-8")
        val r = req("/api/voice/ws?conversation_id=${e(convId)}&model=${e(model)}&voice=${e(voice)}&sample_rate=16000")
            .header("Sec-WebSocket-Protocol", "jetski-voice-proto").build()
        return voiceClient.newWebSocket(r, listener)
    }

    suspend fun voiceConfig(): VoiceConfig {
        val o = call(req("/api/voice/config").build())
        val vs = o.optJSONArray("voices") ?: JSONArray()
        val sp = o.optJSONArray("speeds") ?: JSONArray()
        return VoiceConfig(
            available = o.optBoolean("available"), state = o.optString("state"),
            voices = (0 until vs.length()).map { vs.getJSONObject(it).let { v -> VoiceInfo(v.optString("name"), v.optString("tone")) } },
            speeds = (0 until sp.length()).map { sp.getDouble(it) },
            settings = parseVoiceSettings(o.optJSONObject("settings")),
            models = o.optJSONObject("models")?.let { m -> m.keys().asSequence().associateWith { m.optInt(it) } } ?: emptyMap(),
        )
    }

    suspend fun saveVoiceSettings(name: String? = null, speed: Double? = null, volume: Int? = null): VoiceSettings {
        val b = JSONObject()
        name?.let { b.put("voiceName", it) }; speed?.let { b.put("voiceSpeed", it) }; volume?.let { b.put("voiceVolume", it) }
        return parseVoiceSettings(post("/api/voice/settings", b))
    }

    suspend fun voiceSample(name: String, n: Int): ByteArray = withContext(Dispatchers.IO) {
        client.newCall(req("/api/voice/sample?name=${java.net.URLEncoder.encode(name, "UTF-8")}&n=$n").build()).execute().use { r ->
            if (!r.isSuccessful) throw ApiException(r.code, "HTTP ${r.code}")
            r.body.bytes()
        }
    }


    private fun parseConv(o: JSONObject) = Conversation(
        id = o.optString("id"), title = o.optString("title"), status = o.optString("status"),
        steps = o.optInt("steps"), updated = o.optString("updated"), workspace = o.optString("workspace"),
        pinned = o.optBoolean("pinned"), archived = o.optBoolean("archived"), unread = o.optBoolean("unread"),
        waiting = o.optBoolean("waiting"),
        permissionPreset = o.optString("permissionPreset"),
        parentId = o.optString("parentId"),
        isSubagent = o.optBoolean("isSubagent"),
        lastPrompt = o.optString("lastPrompt"),
        groupId = o.optString("groupId"),
        isAutomation = o.optBoolean("isAutomation"),
        projectId = o.optString("projectId"),
    )

    internal fun parseSync(o: JSONObject): SyncState {
        val gs = o.optJSONArray("groups") ?: JSONArray()
        val groups = (0 until gs.length()).mapNotNull { i ->
            val g = gs.optJSONObject(i) ?: return@mapNotNull null
            val gid = g.optString("id")
            if (gid.isBlank()) null else ConvGroup(gid, g.optString("name", gid), g.optInt("sortOrder", 0))
        }
        val sb = if (o.has("enableTerminalSandbox") && !o.isNull("enableTerminalSandbox")) o.optBoolean("enableTerminalSandbox") else null
        return SyncState(
            model = o.optString("model"),
            preset = o.optString("permissionPreset"),
            orchestratorModel = o.optString("orchestratorModel"),
            orchestratorExecutorModel = o.optString("orchestratorExecutorModel"),
            enableTerminalSandbox = sb,
            autoExecutionPolicy = o.optString("autoExecutionPolicy"),
            sandboxAvailable = o.optBoolean("sandboxAvailable"),
            groups = groups,
            pinnedSort = o.optString("pinnedSort").takeIf { it.isNotBlank() },
            pinnedOrder = o.optJSONArray("pinnedOrder")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } },
        )
    }

    internal fun parseStep(o: JSONObject): Step {
        val w = o.optJSONObject("waiting")?.let { wj ->
            val spec = wj.optJSONObject("spec") ?: JSONObject()
            val qs = wj.optJSONArray("questions") ?: JSONArray()
            val sc = wj.optJSONArray("scopes") ?: JSONArray()
            Waiting(
                kind = wj.optString("kind"),
                label = wj.optString("label"),
                action = wj.optString("action"),
                target = wj.optString("target"),
                reason = wj.optString("reason"),
                grant = wj.optString("grant"),
                persistBlocked = wj.optBoolean("persistBlocked"),
                scopes = (0 until sc.length()).mapNotNull { sc.optString(it).takeIf { s -> s.isNotBlank() } },
                command = o.optString("text"),
                path = spec.optString("absolutePathUri"),
                elicitMessage = spec.optString("message"),
                elicitSchema = spec.optString("requestedSchemaJson"),
                elicitUrl = spec.optString("url"),
                elicitServer = spec.optString("serverName"),
                questions = (0 until qs.length()).map { k ->
                    val q = qs.getJSONObject(k)
                    val opts = q.optJSONArray("options") ?: JSONArray()
                    Question(q.optString("question"), q.optBoolean("multi"),
                        (0 until opts.length()).map { j -> opts.getJSONObject(j).let { it.optString("id") to it.optString("label") } })
                },
            )
        }
        return Step(
            i = o.optInt("i"), type = o.optString("type"), kind = o.optString("kind"), status = o.optString("status"),
            title = o.optString("title"), text = o.optString("text"), sub = o.optString("sub"),
            detail = o.optString("detail"), thinking = o.optString("thinking"),
            time = o.optString("time"),
            trajectoryId = o.optString("trajectoryId"), waiting = w,
            attachments = (o.optJSONArray("attachments") ?: JSONArray()).let { a ->
                (0 until a.length()).map { a.getJSONObject(it).let { x -> StepAttachment(x.optString("name"), x.optString("mime"), x.optString("path"), x.optString("ref"), x.optLong("size")) } }
            },
            mentions = (o.optJSONArray("mentions") ?: JSONArray()).let { a ->
                (0 until a.length()).map { a.getJSONObject(it).let { x -> Mention(x.optString("name"), x.optString("logo"), x.optString("kind")) } }
            },
            startTime = o.optString("startTime"),
            additions = o.optInt("additions"),
            deletions = o.optInt("deletions"),
            plan = (o.optJSONArray("plan") ?: JSONArray()).let { a ->
                (0 until a.length()).mapNotNull { k ->
                    val x = a.getJSONObject(k)
                    val title = x.optString("title")
                    if (title.isBlank()) null else PlanStep(title, x.optString("status", "pending"))
                }
            },
            subagentId = o.optString("subagentId"),
            errorReason = o.optString("errorReason"),
            actionUrl = o.optString("actionUrl"),
            srcCid = o.optString("srcCid"),
        )
    }
}
