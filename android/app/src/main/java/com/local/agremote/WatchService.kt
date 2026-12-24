package com.local.agremote

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * 后台常驻：保持和电脑端服务的 SSE 连接，agent 完成或需要你确认时发通知。
 * 用前台服务（remoteMessaging 类型）保活，通知栏会有一条低优先级的常驻通知。
 */
class WatchService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loop: Job? = null
    private lateinit var prefs: Prefs
    private lateinit var api: Api

    /** 每个对话上一次看到的状态，用来判断“刚完成”“刚开始等确认”。 */
    private data class Seen(val status: String, val waiting: Boolean, val steps: Int)
    private val seen = HashMap<String, Seen>()
    private var primed = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        com.local.agremote.ui.I18n.currentLang = com.local.agremote.ui.resolveAppLang(prefs.language)
        api = Api(prefs)
        ensureChannels(this)
        val n = NotificationCompat.Builder(this, CH_SERVICE)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(com.local.agremote.ui.I18n.t("正在后台接收消息"))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setContentIntent(openApp(this, null, 0))
            .build()
        ContextCompat.registerReceiver(this, unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT), ContextCompat.RECEIVER_NOT_EXPORTED)
        if (Build.VERSION.SDK_INT >= 34) startForeground(ID_SERVICE, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING)
        else startForeground(ID_SERVICE, n)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (prefs.token.isBlank() || !prefs.notify) { stopSelf(); return START_NOT_STICKY }
        // 换了连接的电脑：断开旧电脑的连接，按新的地址/令牌重连
        if (intent?.getBooleanExtra(EXTRA_RESTART, false) == true) {
            runCatching { current?.cancel() }
            loop?.cancel(); loop = null
        }
        if (loop?.isActive != true) loop = scope.launch { run() }
        if (intent?.action == ACTION_REPLY) handleReply(intent)
        return START_STICKY
    }

    @Volatile private var current: okhttp3.Call? = null

    override fun onDestroy() {
        runCatching { current?.cancel() } // 正在等电脑推送的连接也要断开，不然线程一直挂着
        runCatching { unregisterReceiver(unlockReceiver) }
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun run() {
        var backoff = 2000L
        while (scope.isActive) {
            try {
                check() // 先拿一次当前状态做基准
                val call = api.streamClient.newCall(api.eventsRequest()).also { current = it }
                call.execute().use { resp ->
                    // 配对已失效（电脑上删了这台手机）：不再一直重试，等重新配对后 App 会再启动本服务
                    if (resp.code == 401) { stopSelf(); return }
                    if (!resp.isSuccessful) throw ApiException(resp.code, "HTTP ${resp.code}")
                    backoff = 2000L
                    val src = resp.body.source()
                    while (scope.isActive) {
                        val line = src.readUtf8Line() ?: break
                        if (!line.startsWith("data: ")) continue
                        if (JSONObject(line.removePrefix("data: ")).optString("type") == "changed") check()
                    }
                }
            } catch (_: Exception) {
            }
            delay(backoff)
            backoff = (backoff * 2).coerceAtMost(60_000L)
        }
    }

    /** 拉一次对话列表，和上次比，决定要不要通知。 */
    private suspend fun check() {
        val list = runCatching { api.conversations() }.getOrNull() ?: return
        for (c in list) {
            val now = Seen(c.status, c.waiting, c.steps)
            val before = seen[c.id]
            seen[c.id] = now
            if (!primed || before == null) continue
            val wasRunning = before.status == "running" || before.status == "busy"
            when {
                c.waiting && !before.waiting -> notifyConv(c, com.local.agremote.ui.I18n.t("需要你确认，点开处理"), important = true)
                wasRunning && c.status == "idle" -> notifyConv(c, lastReply(c), important = false)
            }
        }
        primed = true
    }

    private suspend fun lastReply(c: Conversation): String = runCatching {
        api.conversation(c.id, (c.steps - 4).coerceAtLeast(0)).steps
            .lastOrNull { (it.kind == "assistant" || it.kind == "error") && it.text.isNotBlank() }?.text
            ?.replace(Regex("[#*`>_]+"), "")?.trim()?.take(300)
    }.getOrNull() ?: com.local.agremote.ui.I18n.t("点开查看结果")

    private fun notifyConv(c: Conversation, text: String, important: Boolean) {
        if (AppState.foreground) return // App 在前台就不打扰
        if (if (important) !prefs.notifyWaiting else !prefs.notifyDone) return // 设置里关掉了这一类
        val appName = getString(R.string.app_name)
        post(Note(c.id, if (c.title.isNotBlank()) "$appName · ${c.title}" else appName, text, important, c.steps))
    }

    /** 一条对话通知的内容。 */
    private data class Note(val conv: String, val title: String, val text: String, val important: Boolean, val steps: Int)

    /** 锁屏时隐去了内容的通知，解锁后换回完整内容。 */
    private val hidden = java.util.concurrent.ConcurrentHashMap<Int, Note>()
    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val active = runCatching { getSystemService(NotificationManager::class.java).activeNotifications.map { it.id }.toSet() }.getOrDefault(emptySet())
            val notes = hidden.values.toList()
            hidden.clear()
            notes.filter { it.conv.hashCode() in active }.forEach { post(it, silent = true) } // 已经划掉的不再弹
        }
    }

    private fun post(note: Note, silent: Boolean = false) {
        val id = note.conv.hashCode()
        val hide = prefs.notifyPrivate && getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked
        if (hide) hidden[id] = note else hidden.remove(id)
        runCatching { NotificationManagerCompat.from(this).notify(id, build(note, hide, silent)) }
    }

    private fun build(note: Note, hide: Boolean, silent: Boolean): android.app.Notification {
        val id = note.conv.hashCode()
        val t = com.local.agremote.ui.I18n
        val title = if (hide) getString(R.string.app_name) else note.title
        val text = if (hide) t.t(if (note.important) "需要你确认，点开处理" else "有新回复") else note.text
        val b = NotificationCompat.Builder(this, if (note.important) CH_WAITING else CH_DONE)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(if (note.important) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (note.important) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setOnlyAlertOnce(silent)
            .setContentIntent(openApp(this, note.conv, id))
        // 解锁时弹出、之后才锁屏的通知：由系统换成这份隐去内容的版本
        if (prefs.notifyPrivate && !hide) b.setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setPublicVersion(build(note, hide = true, silent = true))
        if (prefs.notifyReply && !note.important && !hide) {
            val i = Intent(this, WatchService::class.java).setAction(ACTION_REPLY)
                .putExtra(EXTRA_CONV, note.conv).putExtra(EXTRA_TITLE, note.title).putExtra(EXTRA_STEPS, note.steps).putExtra(EXTRA_HOST, hostKey())
            val pi = PendingIntent.getForegroundService(this, id, i, PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)) // 系统要往里面填回复内容，必须可变
            b.addAction(NotificationCompat.Action.Builder(R.drawable.ic_stat, t.t("回复"), pi)
                .addRemoteInput(RemoteInput.Builder(KEY_REPLY).setLabel(t.t("回复")).build())
                .setAuthenticationRequired(true) // 锁屏上要先解锁才能回复
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .build())
        }
        return b.build()
    }

    private fun hostKey() = "${prefs.host}:${prefs.port}"

    /** 通知上输入的回复：发到原来的对话，发出去后收起通知；没发出去就把原文留在通知里。 */
    private fun handleReply(intent: Intent) {
        val conv = intent.getStringExtra(EXTRA_CONV) ?: return
        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_REPLY)?.toString()?.trim().orEmpty()
        val steps = intent.getIntExtra(EXTRA_STEPS, 0)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
        val sameHost = intent.getStringExtra(EXTRA_HOST) == hostKey() // 之后换了连接的电脑，就不能发到新电脑上
        val t = com.local.agremote.ui.I18n
        if (text.isBlank()) { post(Note(conv, title, t.t("点开查看结果"), false, steps), silent = true); return }
        post(Note(conv, title, t.t("正在发送…"), false, steps), silent = true)
        scope.launch {
            val ok = sameHost && runCatching {
                // 模型和在 App 里发一样：手机上单独选过的优先，否则沿用这个对话上次用的
                val saved = runCatching { JSONObject(prefs.convModelsJson).optJSONObject(conv) }.getOrNull()
                val model = saved?.optString("model").orEmpty()
                    .ifBlank { runCatching { api.conversation(conv, (steps - 40).coerceAtLeast(0)).model }.getOrDefault("") }
                    .ifBlank { prefs.model }
                api.send(conv, text, model, orchestratorModel = saved?.optString("orchestratorModel").orEmpty(),
                    orchestratorExecutorModel = saved?.optString("orchestratorExecutorModel").orEmpty())
            }.isSuccess
            if (ok) { hidden.remove(conv.hashCode()); NotificationManagerCompat.from(this@WatchService).cancel(conv.hashCode()) }
            else post(Note(conv, title, t.t("回复没有发出去") + "\n" + text, false, steps)) // 这条要响，免得以为发出去了
        }
    }

    companion object {
        const val CH_SERVICE = "watch"
        const val CH_DONE = "done"
        const val CH_WAITING = "waiting"
        const val ID_SERVICE = 1
        const val EXTRA_CONV = "conv"
        private const val ACTION_REPLY = "com.local.agremote.REPLY"
        private const val KEY_REPLY = "reply"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_STEPS = "steps"
        private const val EXTRA_HOST = "host"

        fun ensureChannels(ctx: Context) {
            val nm = ctx.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CH_WAITING, "需要你确认", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "agent 停下来等你批准时提醒" })
            nm.createNotificationChannel(NotificationChannel(CH_DONE, com.local.agremote.ui.I18n.t("新消息回复"), NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = com.local.agremote.ui.I18n.t("对话有新回复时提醒") })
            nm.createNotificationChannel(NotificationChannel(CH_SERVICE, "后台连接", NotificationManager.IMPORTANCE_MIN)
                .apply { description = com.local.agremote.ui.I18n.t("保持和电脑的连接（可以在系统设置里把这条通知隐藏）"); setShowBadge(false) })
        }

        fun openApp(ctx: Context, convId: String?, req: Int): PendingIntent {
            val i = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (convId != null) i.putExtra(EXTRA_CONV, convId)
            return PendingIntent.getActivity(ctx, req, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

        fun start(ctx: Context) {
            val p = Prefs(ctx)
            if (p.token.isBlank() || !p.notify) return
            runCatching { ctx.startForegroundService(Intent(ctx, WatchService::class.java)) }
        }

        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, WatchService::class.java)) }

        const val EXTRA_RESTART = "restart"

        /** 换了连接的电脑后调用：服务在跑就按新电脑重连，没在跑就启动 */
        fun restart(ctx: Context) {
            val p = Prefs(ctx)
            if (p.token.isBlank() || !p.notify) { stop(ctx); return }
            runCatching { ctx.startForegroundService(Intent(ctx, WatchService::class.java).putExtra(EXTRA_RESTART, true)) }
        }
    }
}

/** App 是否在前台（前台时不弹通知）。 */
object AppState { @Volatile var foreground = false }

/** 开机后自动连上。 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) WatchService.start(ctx)
    }
}
