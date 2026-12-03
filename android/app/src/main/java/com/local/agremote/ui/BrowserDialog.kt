package com.local.agremote.ui

import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.local.agremote.AppViewModel
import com.local.agremote.BrowserActivityData
import com.local.agremote.BrowserTab
import kotlinx.coroutines.delay

/** 把用户输入的网址/关键词规范化；localhost/127.0.0.1 自动转发到电脑 Tailscale 地址。 */
/** 可选的搜索引擎：key、名字、搜索网址前缀。 */
internal val SEARCH_ENGINES = listOf(
    Triple("google", "Google", "https://www.google.com/search?q="),
    Triple("bing", "Bing", "https://www.bing.com/search?q="),
    Triple("baidu", "百度", "https://www.baidu.com/s?wd="),
    Triple("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q="),
    Triple("yahoo", "Yahoo", "https://search.yahoo.com/search?p="),
    Triple("yandex", "Yandex", "https://yandex.com/search/?text="),
)
/** 当前搜索引擎的网址前缀（打开浏览器时按设置更新）。 */
private var searchPrefix = SEARCH_ENGINES[0].third

/** 地址栏里的输入是不是网址：带协议的、域名、IP、localhost 都算；别的才去搜索。 */
private val URL_SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://\\S+$")
private val URL_IP = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?([/?#]\\S*)?$")
private val URL_HOST = Regex("^(localhost|[\\p{L}\\p{N}-]+(\\.[\\p{L}\\p{N}-]+)*\\.[\\p{L}]{2,63})(:\\d+)?([/?#]\\S*)?$", RegexOption.IGNORE_CASE)

private fun normalizeUrl(raw: String, pcHost: String): String {
    // 中文输入法打出来的全角标点先换成半角（“x。com”“https：／／…”也能当网址打开）
    val s = raw.trim().replace('。', '.').replace('：', ':').replace('／', '/').replace('．', '.')
    if (s.isEmpty()) return ""
    val withScheme = when {
        URL_SCHEME.matches(s) || s.startsWith("about:") || s.startsWith("data:") -> s
        URL_IP.matches(s) || s.startsWith("localhost", true) -> "http://$s"
        URL_HOST.matches(s) -> "https://$s"
        else -> searchPrefix + java.net.URLEncoder.encode(raw.trim(), "UTF-8")
    }
    if (pcHost.isNotBlank()) {
        return withScheme.replace(Regex("^(https?://)(?:localhost|127\\.0\\.0\\.1)(?=[:/]|$)", RegexOption.IGNORE_CASE), "$1$pcHost")
    }
    return withScheme
}

/**
 * 与电脑 Antigravity 内置浏览器同步的全屏浏览器：
 * - 「电脑实况」模式（点右上角地球图标默认进入）：实时同步电脑 Antigravity 客户端内置浏览器的真实画面（含 Gemini 操作过程、登录态与页面变化），支持双指缩放，并附带 Gemini 浏览器动态与截图；
 * - 「网页浏览」模式（点消息里的网页链接默认进入，也可随时一键切换）：走电脑网络的交互式 WebView，导航栏置于上方，强制跟随 App 浅色/深色主题。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserDialog(
    vm: AppViewModel,
    chatId: String,
    explicitUrl: String?,
    quickLinks: List<String>,
    visible: Boolean = true,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val focusManager = LocalFocusManager.current
    val dialogFocusRef = remember { arrayOfNulls<androidx.compose.ui.focus.FocusManager>(1) } // 浏览器窗口自己的焦点控制（打开后才有）
    var engineKey by remember { mutableStateOf(vm.prefs.searchEngine) }
    searchPrefix = (SEARCH_ENGINES.find { it.first == engineKey } ?: SEARCH_ENGINES[0]).third
    val pcData by vm.pcBrowserTabs.collectAsState()
    val pcLoading by vm.pcBrowserLoading.collectAsState()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceArgb = surfaceColor.toArgb()
    val isDark = surfaceColor.luminance() < 0.5f
    val appLang = LocalAppLang.current
    val sysTz = remember { java.util.TimeZone.getDefault().id.ifBlank { "UTC" } }
    val (webPrimaryLang, webAcceptLang, webJsLangs) = remember(appLang) {
        when (appLang) {
            "zh-CN" -> Triple("zh-CN", "zh-CN,zh;q=0.9,en;q=0.5", "['zh-CN','zh','en']")
            "zh-TW" -> Triple("zh-TW", "zh-TW,zh-Hant;q=0.9,zh;q=0.8,en;q=0.5", "['zh-TW','zh-Hant','zh','en']")
            "zh-HK" -> Triple("zh-HK", "zh-HK,zh-Hant;q=0.9,zh;q=0.8,en;q=0.5", "['zh-HK','zh-Hant','zh','en']")
            "ja" -> Triple("ja-JP", "ja-JP,ja;q=0.9,en;q=0.5", "['ja-JP','ja','en']")
            "en" -> Triple("en-US", "en-US,en;q=0.9", "['en-US','en']")
            "ko" -> Triple("ko-KR", "ko-KR,ko;q=0.9,en;q=0.5", "['ko-KR','ko','en']")
            "es" -> Triple("es-ES", "es-ES,es;q=0.9,en;q=0.5", "['es-ES','es','en']")
            "fr" -> Triple("fr-FR", "fr-FR,fr;q=0.9,en;q=0.5", "['fr-FR','fr','en']")
            "de" -> Triple("de-DE", "de-DE,de;q=0.9,en;q=0.5", "['de-DE','de','en']")
            "ru" -> Triple("ru-RU", "ru-RU,ru;q=0.9,en;q=0.5", "['ru-RU','ru','en']")
            "pt" -> Triple("pt-BR", "pt-BR,pt;q=0.9,en;q=0.5", "['pt-BR','pt','en']")
            else -> Triple("en-US", "en-US,en;q=0.9", "['en-US','en']")
        }
    }
    val webLangHeaders = remember(webAcceptLang) { mapOf("Accept-Language" to webAcceptLang) }
    val webLangJs = remember(webPrimaryLang, webJsLangs, sysTz) {
        val tzSafe = sysTz.replace("'", "")
        "try{Object.defineProperty(Navigator.prototype,'language',{get:()=>'$webPrimaryLang',configurable:true});" +
            "Object.defineProperty(Navigator.prototype,'languages',{get:()=>$webJsLangs,configurable:true});" +
            "const _d=Intl.DateTimeFormat;if(_d&&!_d._agPatched){const P=function(l,o){return new _d(l||'$webPrimaryLang',Object.assign({timeZone:'$tzSafe'},o||{}));};" +
            "P.prototype=_d.prototype;P.supportedLocalesOf=_d.supportedLocalesOf.bind(_d);P._agPatched=true;Intl.DateTimeFormat=P;}}catch(e){}"
    }

    // explicitUrl 非空（点链接进来）→ 默认网页浏览；点右上角图标进来 → 默认电脑实况
    // 手机浏览器独立管理自己的标签页（不自动和电脑同步）；关掉再打开、重启 App 都会恢复
    val savedTabs = remember { vm.loadBrowserTabs() }
    var viewMode by remember(explicitUrl) { mutableStateOf(if (explicitUrl != null) "web" else savedTabs.third) }
    var webEverMounted by remember(explicitUrl) { mutableStateOf(explicitUrl != null || savedTabs.third == "web") }
    LaunchedEffect(viewMode) { if (viewMode == "web") webEverMounted = true }

    // 「电脑实况」状态（默认截取实时电脑屏幕 + 默认开启虚拟鼠标操控）
    val captureCrop = "screen" // 始终显示整个电脑屏幕
    var controlMode by remember { mutableStateOf("mouse") } // mouse(鼠标操控) / touch(直接触控) / view(仅查看)
    var livePaused by remember { mutableStateOf(false) }
    var liveFrame by remember { mutableStateOf<Bitmap?>(null) }
    var liveError by remember { mutableStateOf<String?>(null) }
    var liveTick by remember { mutableIntStateOf(0) }
    var activity by remember { mutableStateOf(BrowserActivityData()) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var cursorNorm by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    var lastMoveSentAt by remember { mutableStateOf(0L) }
    var leftDragging by remember { mutableStateOf(false) }
    var leftLocked by remember { mutableStateOf(false) }
    var pcCursor by remember { mutableStateOf<com.local.agremote.PcCursor?>(null) }
    var lastCursorId by remember { mutableStateOf("") }
    var cursorScale by remember { mutableFloatStateOf(vm.prefs.cursorScale) }
    var showCursorSlider by remember { mutableStateOf(false) }
    var showRemoteKeyboard by remember { mutableStateOf(false) }
    var remoteTv by remember { mutableStateOf(TextFieldValue("")) }
    var readingField by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    // 实时同步电脑当前光标样式（跟随 Windows 主题、自定义光标包以及手型/输入条/缩放等动态形状）
    LaunchedEffect(visible, viewMode, controlMode) {
        if (!visible || viewMode != "live" || controlMode != "mouse") return@LaunchedEffect // 浏览器关着就不再每 0.45 秒问一次光标
        while (true) {
            val res = vm.fetchPcCursor(lastCursorId)
            if (res != null) {
                lastCursorId = res.first
                res.second?.let { pcCursor = it }
            }
            delay(450)
        }
    }

    fun loadPcField() {
        scope.launch {
            readingField = true
            val txt = vm.readPcFieldText(captureCrop)
            readingField = false
            if (txt != null) {
                remoteTv = TextFieldValue(txt, TextRange(txt.length))
                if (txt.isEmpty()) vm.showToast("电脑输入框当前为空（可先点一下输入框再读取）")
            } else {
                vm.showToast("读取电脑输入框失败")
            }
        }
    }

    var streaming by remember { mutableStateOf(false) }
    fun refreshSoon() {
        if (streaming) return // 视频流本来就是实时的
        scope.launch {
            delay(160)
            val bmp = vm.capturePcBrowser(captureCrop)
            if (bmp != null) { liveFrame = bmp; liveError = null }
        }
    }

    // 实时电脑画面：优先用视频流（连续推帧），连不上再退回一张张截图
    var streamQ by remember { mutableStateOf(vm.prefs.streamQuality) }
    var streamCustomVer by remember { mutableIntStateOf(0) }
    var showCustomStream by remember { mutableStateOf(false) }
    // 浏览器关掉时，如果左键还处于“按住拖动”状态，松开它（不然电脑那边鼠标一直按着）
    LaunchedEffect(visible) {
        if (!visible && leftLocked) {
            leftLocked = false; leftDragging = false
            vm.sendBrowserInput("mouseup", captureCrop, cursorNorm.x, cursorNorm.y)
        }
    }
    LaunchedEffect(visible, viewMode, captureCrop, livePaused, liveTick, streamQ, streamCustomVer) {
        if (!visible || viewMode != "live") return@LaunchedEffect
        if (!livePaused) {
            var failures = 0
            while (failures < 3) {
                var got = false
                runCatching {
                    vm.pcScreenStream(vm.streamPreset()).collect { bmp -> liveFrame = bmp; liveError = null; streaming = true; got = true }
                }
                streaming = false
                if (got) failures = 0 else failures++
                delay(800)
            }
        }
        while (true) {
            val bmp = vm.capturePcBrowser(captureCrop)
            if (bmp != null) {
                liveFrame = bmp
                liveError = null
            } else if (liveFrame == null) {
                liveError = "未捕获到电脑 Antigravity 窗口（可能已最小化到托盘或锁屏）"
            }
            if (livePaused) break
            delay(650)
        }
    }
    LaunchedEffect(visible, viewMode, chatId) {
        if (!visible || viewMode != "live") return@LaunchedEffect // 浏览器关着就不再每 2.5 秒问电脑
        while (true) {
            if (chatId.isNotBlank()) activity = vm.loadBrowserActivity(chatId)
            delay(2500)
        }
    }

    // 「网页浏览」代理：走电脑网络（仅在进入网页浏览时启用，关闭时还原）
    var proxyReady by remember { mutableStateOf(false) }
    var viaPc by remember { mutableStateOf(vm.prefs.browserViaPc) } // 走电脑网络 / 手机网络
    DisposableEffect(vm.prefs.host, vm.prefs.port, viaPc) {
        if (!viaPc) {
            // 走手机自己的网络：去掉代理
            if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                runCatching { ProxyController.getInstance().clearProxyOverride({ r -> r.run() }) { proxyReady = true } }
                    .onFailure { proxyReady = true }
            } else proxyReady = true
        } else if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE) && vm.prefs.host.isNotBlank()) {
            val cfg = ProxyConfig.Builder()
                .addProxyRule("http://${vm.prefs.host}:${vm.prefs.port}")
                .build()
            runCatching {
                ProxyController.getInstance().setProxyOverride(cfg, { r -> r.run() }) { proxyReady = true }
            }.onFailure { proxyReady = true }
        } else {
            proxyReady = true
        }
        onDispose {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                runCatching { ProxyController.getInstance().clearProxyOverride({ r -> r.run() }) {} }
            }
        }
    }

    // 静音的网站：页面打开时注入脚本把视频、音频设成静音（WebView 没有自带的静音开关）
    var mutedSites by remember { mutableStateOf(vm.prefs.mutedSites) }
    // 网页一开始加载就注入的静音脚本（不然自动播放的视频在页面加载完之前会先响一下）
    var muteScript by remember { mutableStateOf<androidx.webkit.ScriptHandler?>(null) }
    fun installMuteScript(wv: WebView?) {
        if (wv == null || !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        runCatching { muteScript?.remove() }
        muteScript = null
        if (mutedSites.isEmpty()) return
        val list = org.json.JSONArray(mutedSites.toList()).toString()
        val js = "(function(){var h=location.hostname.replace(/^www\\./,'');if($list.indexOf(h)>=0)($MUTE_JS)(true);})()"
        muteScript = runCatching { androidx.webkit.WebViewCompat.addDocumentStartJavaScript(wv, js, setOf("*")) }.getOrNull()
    }
    fun applyMute(view: WebView?, url: String?) {
        val host = siteOf(url)
        if (host.isBlank()) return
        val on = host in mutedSites
        if (on || view?.getTag(R_MUTE_TAG) == true) view?.evaluateJavascript("($MUTE_JS)($on)", null)
        view?.setTag(R_MUTE_TAG, on)
    }
    val initTabs = remember {
        val tabs = savedTabs.first.toMutableList()
        var active = savedTabs.second.takeIf { id -> tabs.any { it.id == id } } ?: ""
        explicitUrl?.let { normalizeUrl(it, vm.prefs.host) }?.takeIf { it.isNotBlank() }?.let { u ->
            val hit = tabs.find { normalizeUrl(it.url, vm.prefs.host) == u }
            if (hit != null) active = hit.id
            else {
                val id = "local-${System.currentTimeMillis()}"
                tabs += BrowserTab(id, u, runCatching { android.net.Uri.parse(u).host ?: u }.getOrElse { u }, "", chatId, "")
                active = id
            }
        }
        // 主页也算一个标签页：一个都没有（或当前不在任何标签上）时，开一个主页标签
        if (tabs.isEmpty() || active.isBlank()) {
            val id = "local-${System.currentTimeMillis()}"
            tabs += BrowserTab(id, "", "", "", chatId, "")
            active = id
        }
        tabs.toList() to active
    }
    var activeUrl by remember { mutableStateOf(initTabs.first.find { it.id == initTabs.second }?.url?.let { normalizeUrl(it, vm.prefs.host) } ?: "") }
    var urlInput by remember { mutableStateOf(activeUrl) }
    var urlFocused by remember { mutableStateOf(false) } // 正在编辑地址栏
    // 地址栏光标：网址被页面跳转等自动改写时，光标放到末尾（否则会停在旧位置，出现在网址中间）
    val urlState = remember { androidx.compose.foundation.text.input.TextFieldState(urlInput, TextRange(0)) }
    // 页面跳转改了网址：没在编辑地址栏时同步过去，光标放开头（长网址显示前面）
    LaunchedEffect(urlInput) {
        if (!urlFocused && urlState.text.toString() != urlInput) {
            urlState.edit { replace(0, length, urlInput); selection = TextRange(0) }
        }
    }
    // 编辑地址栏时，把输入同步回 urlInput（清空按钮、占位文字用）
    LaunchedEffect(urlState) {
        androidx.compose.runtime.snapshotFlow { urlState.text.toString() }.collect { if (urlFocused) urlInput = it }
    }
    var pageTitle by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var pageCommitted by remember { mutableStateOf(false) }
    var webError by remember { mutableStateOf<String?>(null) }
    var webGen by remember { androidx.compose.runtime.mutableIntStateOf(0) } // 网页进程崩溃后 +1，重建 WebView
    var canBack by remember { mutableStateOf(false) }
    var canForward by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    // 网页开的弹窗（第三方账号登录等），关掉时置空，WebView 在 AndroidView 释放时销毁
    var popupView by remember { mutableStateOf<WebView?>(null) }
    var popupTitle by remember { mutableStateOf("") }
    var userNavigated by remember { mutableStateOf(explicitUrl != null) }
    var localTabs by remember { mutableStateOf(initTabs.first) }
    var activeTabId by remember { mutableStateOf(initTabs.second) }
    LaunchedEffect(localTabs, activeTabId, viewMode) { vm.saveBrowserTabs(localTabs, activeTabId, viewMode) }

    val allSyncedTabs = localTabs

    fun updateActiveLocalTab(newUrl: String? = null, newTitle: String? = null) {
        if (!activeTabId.startsWith("local-")) return
        localTabs = localTabs.map { t ->
            if (t.id != activeTabId) t
            else t.copy(
                url = newUrl?.takeIf { it.isNotBlank() } ?: t.url,
                title = newTitle?.takeIf { it.isNotBlank() } ?: t.title,
            )
        }
    }

    val hiddenLinks by vm.hiddenLinks.collectAsState()

    fun openUrl(raw: String, manual: Boolean = true, tabId: String = "") {
        val u = normalizeUrl(raw, vm.prefs.host)
        if (u.isBlank()) return
        if (tabId.isNotBlank()) {
            activeTabId = tabId
        } else {
            val matched = allSyncedTabs.firstOrNull { normalizeUrl(it.url, vm.prefs.host) == u }
            if (matched != null) {
                activeTabId = matched.id
            } else if (activeTabId.startsWith("local-") && localTabs.any { it.id == activeTabId }) {
                val hostTitle = runCatching { android.net.Uri.parse(u).host ?: u }.getOrElse { u }
                updateActiveLocalTab(newUrl = u, newTitle = hostTitle)
            } else {
                val newId = "local-${System.currentTimeMillis()}"
                val hostTitle = runCatching { android.net.Uri.parse(u).host ?: u }.getOrElse { u }
                localTabs = localTabs + BrowserTab(newId, u, hostTitle, "", chatId, "")
                activeTabId = newId
            }
        }
        if (manual) {
            userNavigated = true
            webEverMounted = true
            viewMode = "web"
            webViewRef?.visibility = android.view.View.VISIBLE
        }
        urlInput = u
        webError = null
        if (u != activeUrl) {
            pageCommitted = false
            loading = true
            progress = 10
            activeUrl = u
            webViewRef?.loadUrl(u, webLangHeaders)
        } else {
            webViewRef?.loadUrl(u, webLangHeaders)
        }
        (dialogFocusRef[0] ?: focusManager).clearFocus(force = true)
    }

    fun clearToHome() {
        activeTabId = ""
        activeUrl = ""
        urlInput = ""
        pageTitle = ""
        loading = false
        pageCommitted = true
        canBack = false
        canForward = false
        // WebView 随 activeUrl 变空离开界面，由 AndroidView 的 onRelease 销毁
        webViewRef?.stopLoading()
    }

    /** 新建标签页：回到浏览器首页，下一个打开的网址会开成新的标签页。 */
    fun newTab() {
        // 主页也是一个标签页：开一个网址为空的标签，在它里面打开网址会直接用这个标签
        val id = "local-${System.currentTimeMillis()}"
        localTabs = localTabs + BrowserTab(id, "", "", "", chatId, "")
        clearToHome()
        activeTabId = id
        webError = null
        webEverMounted = true
        viewMode = "web"
    }

    /** 切到某个标签页：主页标签直接回主页，其他的打开网址。 */
    fun switchToTab(tab: BrowserTab) {
        if (tab.url.isBlank()) { clearToHome(); activeTabId = tab.id }
        else if (viewMode == "web") openUrl(tab.url, tabId = tab.id)
        else { activeTabId = tab.id; activeUrl = normalizeUrl(tab.url, vm.prefs.host); urlInput = tab.url }
    }


    fun toggleMute(tab: BrowserTab) {
        val host = siteOf(tab.url)
        if (host.isBlank()) return
        mutedSites = if (host in mutedSites) mutedSites - host else mutedSites + host
        vm.prefs.mutedSites = mutedSites
        installMuteScript(webViewRef)
        if (siteOf(activeUrl) == host) applyMute(webViewRef, activeUrl)
        vm.showToast(if (host in mutedSites) "已将 $host 静音" else "已取消 $host 的静音")
    }

    // 关闭标签页后可以撤销（浏览器是单独的窗口，提示条放在这个窗口里）
    val tabUndoHost = remember { androidx.compose.material3.SnackbarHostState() }
    val undoLabel = tr("撤销")
    val closedMsg = tr("已关闭标签页")

    fun handleCloseTab(t: BrowserTab) {
        val closingCurrent = t.id == activeTabId
        val oldIndex = localTabs.indexOfFirst { it.id == t.id }
        scope.launch {
            tabUndoHost.currentSnackbarData?.dismiss()
            val r = tabUndoHost.showSnackbar(closedMsg, actionLabel = undoLabel, duration = androidx.compose.material3.SnackbarDuration.Short)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed && localTabs.none { it.id == t.id }) {
                // 放回原来的位置；关的是当前标签页就切回去
                localTabs = localTabs.toMutableList().apply { add(oldIndex.coerceIn(0, size), t) }
                if (closingCurrent) switchToTab(t)
            }
        }
        val next = localTabs.filterNot { it.id == t.id }
        localTabs = next
        if (next.isEmpty()) newTab() // 全关了：回到一个新的主页标签
        else if (closingCurrent) switchToTab(next.last())
    }

    /** 关闭其他标签页：只留这一个和固定的，可以撤销 */
    fun handleCloseOthers(t: BrowserTab) {
        val before = localTabs
        val keep = localTabs.filter { it.id == t.id || it.pinned }
        if (keep.size == before.size) return
        localTabs = keep
        if (keep.none { it.id == activeTabId }) switchToTab(t)
        scope.launch {
            tabUndoHost.currentSnackbarData?.dismiss()
            val r = tabUndoHost.showSnackbar(closedMsg, actionLabel = undoLabel, duration = androidx.compose.material3.SnackbarDuration.Short)
            if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                // 放回关掉的，期间新开的标签页接在后面
                localTabs = before + localTabs.filter { x -> before.none { it.id == x.id } }
            }
        }
    }

    // “同步电脑标签页”：把电脑上 Antigravity 打开的网页复制一份到手机（之后各管各的，不再自动同步）
    var importPcTabs by remember { mutableStateOf(false) }
    LaunchedEffect(pcData, importPcTabs, pcLoading) { // 加载完（pcLoading 变回 false）也要再跑一次，不然点了同步没反应
        if (!importPcTabs || pcLoading) return@LaunchedEffect
        importPcTabs = false
        val have = localTabs.map { normalizeUrl(it.url, vm.prefs.host) }.toSet()
        val add = (pcData.tabs + pcData.otherTabs).filter { it.url.isNotBlank() && normalizeUrl(it.url, vm.prefs.host) !in have }
            .distinctBy { normalizeUrl(it.url, vm.prefs.host) }
            .mapIndexed { i, pt -> BrowserTab("local-${System.currentTimeMillis()}-$i", pt.url, pt.title.ifBlank { pt.url }, "", chatId, "") }
        localTabs = localTabs + add
        vm.showToast(if (add.isEmpty()) "电脑上没有新的标签页" else "已从电脑复制 ${add.size} 个标签页")
    }

    // 标签页切换页（照 Chrome 的布局，用我们自己的样式）和每个标签页的缩略图
    var showTabs by remember { mutableStateOf(false) }
    val thumbs = remember { androidx.compose.runtime.mutableStateMapOf<String, Bitmap>() }
    fun snapThumb() {
        val wv = webViewRef ?: return
        if (activeTabId.isBlank() || wv.width <= 0 || wv.height <= 0) return
        runCatching {
            val full = Bitmap.createBitmap(wv.width, wv.height, Bitmap.Config.ARGB_8888)
            wv.draw(android.graphics.Canvas(full))
            thumbs[activeTabId] = Bitmap.createScaledBitmap(full, wv.width / 3, wv.height / 3, true)
            full.recycle()
        }
    }

    // 网页翻译：取出页面上的文字，交给电脑整批翻译，再替换回页面
    var pageTranslated by remember { mutableStateOf(false) }
    var translating by remember { mutableStateOf(false) }
    fun translatePage() {
        val wv = webViewRef ?: return
        translating = true
        vm.showToast("正在翻译…")
        wv.evaluateJavascript(PAGE_TEXT_JS) { res ->
            scope.launch {
                val arr = runCatching { org.json.JSONArray(org.json.JSONTokener(res).nextValue() as String) }.getOrNull()
                val texts = if (arr == null) emptyList() else (0 until arr.length()).map { arr.getString(it) }.distinct()
                var done = 0
                // 一批 250 段，翻好一批就换一批（长页面不会等太久，也不会超时）
                for (chunk in texts.chunked(250)) {
                    val map = vm.translatePageTexts(chunk, I18n.currentLang)
                    if (map.isEmpty()) continue
                    done += map.size
                    webViewRef?.evaluateJavascript("($APPLY_TEXT_JS)(${org.json.JSONObject(map as Map<*, *>)})", null)
                    pageTranslated = true
                }
                translating = false
                if (done == 0) vm.showToast(if (texts.isEmpty()) "这个页面没有可翻译的文字" else "翻译失败")
            }
        }
    }

    /** 显示原文：把保存的原文换回去，不刷新页面。 */
    fun showOriginal() {
        webViewRef?.evaluateJavascript(RESTORE_TEXT_JS, null)
        pageTranslated = false
    }

    val dialogSlide = remember { androidx.compose.animation.core.Animatable(1f) }
    var closingDialog by remember { mutableStateOf(false) }
    fun closeAnimated() {
        if (closingDialog || !visible) return
        closingDialog = true
        dialogFocusRef[0]?.clearFocus(force = true)
        scope.launch {
            dialogSlide.animateTo(
                1f,
                androidx.compose.animation.core.tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            )
            onClose()
            closingDialog = false
        }
    }
    LaunchedEffect(visible) {
        if (visible) {
            closingDialog = false
            dialogSlide.animateTo(
                0f,
                androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            )
        } else if (dialogSlide.value < 1f) {
            dialogSlide.animateTo(
                1f,
                androidx.compose.animation.core.tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            )
        }
    }
    LaunchedEffect(visible, explicitUrl) {
        if (visible && !explicitUrl.isNullOrBlank()) {
            openUrl(explicitUrl)
        }
    }

    val overlayActive = visible || dialogSlide.value < 0.99f
    // 直接挂在主 Activity 的根 Box 顶层常驻保活：退出不销毁 WebView、重进不刷新，且彻底消除状态栏闪烁
    Box(
        Modifier
            .fillMaxSize()
            .zIndex(if (overlayActive) 50f else -1f)
            .graphicsLayer { alpha = if (overlayActive) 1f else 0f }
            .then(
                if (overlayActive) Modifier.clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ) else Modifier
            ),
    ) {
        val dialogFocus = LocalFocusManager.current
        dialogFocusRef[0] = dialogFocus
        LaunchedEffect(visible, viewMode, showTabs) {
            if (!visible || viewMode != "web" || showTabs) dialogFocus.clearFocus(force = true) // 光标、拖动小水滴、键盘一起收起
        }
        BackHandler(enabled = visible) { closeAnimated() }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (1f - dialogSlide.value).coerceIn(0f, 1f) * 0.22f }
                .background(androidx.compose.ui.graphics.Color.Black),
        )
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = dialogSlide.value * size.width }
                .background(surfaceColor)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // 顶栏（照 Claude）：左边关闭，中间模式切换，右边“⋯”菜单收起其余操作
            var topMenu by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp)) {
                IconButton(onClick = { closeAnimated() }, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.Rounded.Close, tr("关闭"))
                }
                Row(
                    Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 左右对称预留 16dp，保证中间的「电脑实况 | 网页浏览」胶囊无论绿点显隐都严格居中不偏移
                    Box(Modifier.width(16.dp), contentAlignment = Alignment.CenterStart) {
                        if (viewMode == "live") {
                            if (!livePaused && liveError == null) {
                                StatusDot(true, color = Green)
                            } else if (livePaused) {
                                Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.outline, CircleShape))
                            }
                        }
                    }
                    val modeSlide by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (viewMode == "web") 1f else 0f,
                        animationSpec = androidx.compose.animation.core.tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                        label = "modeSlide",
                    )
                    LaunchedEffect(modeSlide <= 0.01f) {
                        webViewRef?.visibility = if (modeSlide > 0.01f) android.view.View.VISIBLE else android.view.View.INVISIBLE
                    }
                    Box(
                        modifier = Modifier
                            .width(200.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.5f)
                                .graphicsLayer { translationX = modeSlide * size.width }
                                .background(sheetCardColor(), RoundedCornerShape(50)),
                        )
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                            ModePill(tr("电脑实况"), viewMode == "live", Modifier.weight(1f)) {
                                dialogFocus.clearFocus(force = true) // 退出地址栏编辑，光标和拖动小水滴一起消失
                                viewMode = "live"
                            }
                            ModePill(tr("网页浏览"), viewMode == "web", Modifier.weight(1f)) {
                                webEverMounted = true
                                viewMode = "web"
                                webViewRef?.visibility = android.view.View.VISIBLE
                            }
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                }
            }

            // 双页面容器：WebView 一旦挂载就常驻不销毁，切换「电脑实况 ↔ 网页浏览」左右平滑滑动、不重载页面
            val pageSlide by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (viewMode == "web") 1f else 0f,
                animationSpec = androidx.compose.animation.core.tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                label = "pageSlide",
            )
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds().background(surfaceColor)) {
                androidx.compose.material3.SnackbarHost(tabUndoHost, Modifier.align(Alignment.BottomCenter).zIndex(20f)
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) { d ->
                    androidx.compose.material3.Snackbar(d, shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        actionColor = MaterialTheme.colorScheme.inversePrimary)
                }
                // 1) 网页浏览层（常驻保活，在右侧滑入/滑出）
                if (webEverMounted) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .zIndex(if (viewMode == "web") 2f else 1f)
                            .graphicsLayer {
                                translationX = (1f - pageSlide) * size.width
                                alpha = if (pageSlide > 0.01f) 1f else 0f
                            }
                            .background(surfaceColor),
                    ) {
                        if (!showTabs) Row(
                            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { snapThumb(); newTab() }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Rounded.Home, tr("主页"))
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = sheetCardColor(),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f).height(42.dp),
                            ) {
                                Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(if (activeUrl.startsWith("https://")) Icons.Rounded.Lock else Icons.Rounded.Search, null, Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(8.dp))
                                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                        if (urlInput.isEmpty()) {
                                            Text(tr("搜索或输入网址"), style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        BasicTextField(
                                            state = urlState,
                                            lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
                                            modifier = Modifier.fillMaxWidth().onFocusChanged { f ->
                                                // 编辑时光标放末尾；离开时回到开头，长网址显示前面
                                                if (f.isFocused != urlFocused) {
                                                    urlFocused = f.isFocused
                                                    urlState.edit { selection = TextRange(if (f.isFocused) length else 0) }
                                                }
                                            },
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                            onKeyboardAction = { openUrl(urlState.text.toString()) },
                                        )
                                    }
                                    if (urlInput.isNotEmpty()) {
                                        IconButton(onClick = { urlInput = ""; urlState.edit { replace(0, length, "") } }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.Close, "清空", Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                            // 翻译：点一下立刻反馈（翻译中转圈，已翻译变为强调色，无背景底色；关闭立刻恢复并轻震反馈）
                            val trActive = pageTranslated || translating
                            val trTint = if (trActive) accentText() else LocalContentColor.current
                            IconButton(
                                onClick = {
                                    if (translating) return@IconButton
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    if (pageTranslated) showOriginal() else translatePage()
                                },
                                enabled = activeUrl.isNotBlank(),
                                modifier = Modifier.size(44.dp),
                            ) {
                                if (translating) {
                                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = trTint)
                                } else {
                                    Icon(Icons.Rounded.Translate, if (pageTranslated) tr("显示原文") else tr("翻译此页"),
                                        Modifier.size(20.dp), tint = trTint)
                                }
                            }
                            // 标签页数：点开标签页切换页
                            IconButton(onClick = { snapThumb(); showTabs = true }, modifier = Modifier.size(44.dp)) {
                                Box(Modifier.size(22.dp).border(1.8.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center) {
                                    Text("${localTabs.size.coerceAtMost(99)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            // ⋮：上面一排圆形按钮（后退 / 前进 / 刷新），下面几项常用操作
                            Box {
                                var webMenu by remember { mutableStateOf(false) }
                                IconButton(onClick = { webMenu = true }, modifier = Modifier.size(44.dp)) { Icon(Icons.Rounded.MoreVert, tr("更多操作")) }
                                DropdownMenu(webMenu, { webMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        RoundAction(Icons.AutoMirrored.Rounded.ArrowBack, tr("后退"), canBack) { webMenu = false; webViewRef?.goBack() }
                                        RoundAction(Icons.AutoMirrored.Rounded.ArrowForward, tr("前进"), canForward) { webMenu = false; webViewRef?.goForward() }
                                        RoundAction(if (loading) Icons.Rounded.Close else Icons.Rounded.Refresh, if (loading) tr("停止加载") else tr("刷新"),
                                            activeUrl.isNotBlank()) { webMenu = false; if (loading) webViewRef?.stopLoading() else webViewRef?.reload() }
                                    }
                                    HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                    DropdownMenuItem(text = { Text(tr("新建标签页")) }, leadingIcon = { Icon(Icons.Rounded.Add, null) },
                                        onClick = { webMenu = false; snapThumb(); newTab() })
                                    DropdownMenuItem(text = { Text(tr("同步电脑标签页")) }, leadingIcon = { Icon(Icons.Rounded.Sync, null) },
                                        onClick = { webMenu = false; importPcTabs = true; vm.refreshBrowserTabs(chatId) })
                                    // 网络：走电脑 / 走手机（切换后重新加载当前页）
                                    Box {
                                        var netMenu by remember { mutableStateOf(false) }
                                        DropdownMenuItem(text = { Text(tr("网络") + " · " + if (viaPc) tr("电脑网络") else tr("手机网络")) },
                                            leadingIcon = { Icon(if (viaPc) Icons.Rounded.Computer else Icons.Rounded.PhoneAndroid, null) },
                                            onClick = { netMenu = true })
                                        DropdownMenu(netMenu, { netMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                                            listOf(true to tr("电脑网络"), false to tr("手机网络")).forEach { (pc, label) ->
                                                DropdownMenuItem(text = { Text(label) },
                                                    trailingIcon = { if (pc == viaPc) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                                    onClick = {
                                                        netMenu = false; webMenu = false
                                                        if (pc != viaPc) {
                                                            viaPc = pc; vm.prefs.browserViaPc = pc // 只换代理，不刷新页面；之后的请求自动走新网络
                                                        }
                                                    })
                                            }
                                        }
                                    }
                                    Box {
                                        var engineMenu by remember { mutableStateOf(false) }
                                        val cur = SEARCH_ENGINES.find { it.first == engineKey } ?: SEARCH_ENGINES[0]
                                        DropdownMenuItem(text = { Text(tr("搜索引擎") + " · " + tr(cur.second)) }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
                                            onClick = { engineMenu = true })
                                        DropdownMenu(engineMenu, { engineMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                                            SEARCH_ENGINES.forEach { (key, name, _) ->
                                                DropdownMenuItem(text = { Text(tr(name)) },
                                                    trailingIcon = { if (key == engineKey) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                                    onClick = { engineMenu = false; webMenu = false; engineKey = key; vm.prefs.searchEngine = key })
                                            }
                                        }
                                    }
                                    if (activeUrl.isNotBlank()) {
                                        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        DropdownMenuItem(text = { Text(tr("复制网址")) }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                            onClick = { webMenu = false; vm.copy(activeUrl, "已复制网址") })
                                        DropdownMenuItem(text = { Text(tr("分享")) }, leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                            onClick = {
                                                webMenu = false
                                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                                                    .putExtra(android.content.Intent.EXTRA_TEXT, activeUrl)
                                                runCatching { ctx.startActivity(android.content.Intent.createChooser(send, null)) }
                                            })
                                        DropdownMenuItem(text = { Text(tr("在外部浏览器打开")) }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null) },
                                            onClick = { webMenu = false; openWebLink(ctx, activeUrl) })
                                    }
                                }
                            }
                        }


                        if (showTabs) {
                        } else if (activeUrl.isNotBlank() && loading && progress in 1..99) {
                            LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().height(2.dp))
                        } else {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                        if (showTabs) TabSwitcher(
                            tabs = localTabs, activeId = activeTabId, thumbs = thumbs,
                            onNew = { showTabs = false; newTab() },
                            onSelect = { tab -> showTabs = false; if (tab.id != activeTabId) switchToTab(tab) },
                            onClose = { tab -> thumbs.remove(tab.id); handleCloseTab(tab) },
                            onDismiss = { showTabs = false },
                            onDuplicate = { tab ->
                                val i = localTabs.indexOfFirst { it.id == tab.id }
                                val copy = tab.copy(id = "local-${System.currentTimeMillis()}", pinned = false)
                                localTabs = localTabs.toMutableList().apply { add((i + 1).coerceIn(0, size), copy) }.sortedByDescending { it.pinned }
                                thumbs[tab.id]?.let { thumbs[copy.id] = it }
                            },
                            onPin = { tab ->
                                localTabs = localTabs.map { if (it.id == tab.id) it.copy(pinned = !it.pinned) else it }.sortedByDescending { it.pinned }
                            },
                            onCloseOthers = { tab -> handleCloseOthers(tab) },
                            onCopyUrl = { tab -> vm.copy(tab.url, "已复制网址") },
                            onShare = { tab ->
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(android.content.Intent.EXTRA_TEXT, tab.url)
                                runCatching { ctx.startActivity(android.content.Intent.createChooser(send, null)) }
                            },
                            onExternal = { tab -> openWebLink(ctx, tab.url) },
                            mutedSites = mutedSites,
                            onMute = { tab -> toggleMute(tab) },
                        )

                        Box(Modifier.weight(if (showTabs) 0.0001f else 1f).fillMaxWidth().clipToBounds().background(surfaceColor)) {
                            if (activeUrl.isBlank()) {
                                BrowserSyncHome(
                                    quickLinks = quickLinks.filter { it !in hiddenLinks },
                                    onRemoveLink = { vm.hideLink(it) },
                                    onCopyLink = { vm.copy(it, "已复制链接") },
                                    syncing = pcLoading,
                                    onOpen = { openUrl(it) },
                                    onCloseTab = { t -> vm.closeBrowserTab(t, chatId) },
                                )
                            } else if (!proxyReady) {
                                Box(Modifier.fillMaxSize().background(surfaceColor), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                }
                            } else {
                              // 网页深浅色跟随 app：WebView 按它所在 Context 的主题告诉网站 prefers-color-scheme，
                              // 而 app 的 XML 主题是深色 Theme.Material，所以这里按 app 当前主题包一层；切换主题时重建并重新加载
                              var pullOffset by remember { mutableFloatStateOf(0f) }
                              var pullRefreshing by remember { mutableStateOf(false) }
                              LaunchedEffect(loading, pullRefreshing) {
                                  if (pullRefreshing && !loading) {
                                      kotlinx.coroutines.delay(250)
                                      if (!loading) pullRefreshing = false
                                  }
                              }
                              LaunchedEffect(pullRefreshing) {
                                  if (pullRefreshing) {
                                      kotlinx.coroutines.delay(8000)
                                      pullRefreshing = false
                                  }
                              }
                              val pullDensity = androidx.compose.ui.platform.LocalDensity.current
                              val triggerPx = with(pullDensity) { 68.dp.toPx() }
                              val maxPullPx = with(pullDensity) { 104.dp.toPx() }
                              androidx.compose.runtime.key(isDark, webGen) {
                                AndroidView(
                                    factory = { c ->
                                        WebView(android.view.ContextThemeWrapper(c,
                                            if (isDark) android.R.style.Theme_Material_NoActionBar
                                            else android.R.style.Theme_Material_Light_NoActionBar)).apply {
                                            // 下拉页面刷新：先放行前一段滑动给网页，通过检测触点元素 getBoundingClientRect().top 是否随手指移动来判断页面是否真的已到顶无法再上滚
                                            val touchSlop = android.view.ViewConfiguration.get(c).scaledTouchSlop.toFloat()
                                            val probeDist = touchSlop * 2.2f
                                            var startX = 0f; var startY = 0f
                                            var tracking = false; var probeSent = false; var canPull = false; var pulling = false; var hapticFired = false
                                            setOnTouchListener { v, ev ->
                                                when (ev.actionMasked) {
                                                    android.view.MotionEvent.ACTION_DOWN -> {
                                                        val inTopZone = v.height > 0 && ev.y <= v.height * 0.25f
                                                        val nativeTop = inTopZone && v.scrollY == 0 && !v.canScrollVertically(-1) && !pullRefreshing
                                                        tracking = nativeTop
                                                        probeSent = false; canPull = false
                                                        pulling = false; hapticFired = false
                                                        startX = ev.rawX; startY = ev.rawY
                                                        if (nativeTop && v.width > 0 && v.height > 0) {
                                                            val fx = (ev.x / v.width).coerceIn(0f, 1f)
                                                            val fy = (ev.y / v.height).coerceIn(0f, 1f)
                                                            (v as? WebView)?.evaluateJavascript(
                                                                "(function(){var e=document.elementFromPoint(window.innerWidth*$fx,window.innerHeight*$fy);" +
                                                                    "window.__agPtr={e:e,y:e?e.getBoundingClientRect().top:0};})()",
                                                                null,
                                                            )
                                                        }
                                                        false
                                                    }
                                                    android.view.MotionEvent.ACTION_POINTER_DOWN -> {
                                                        if (pulling) { pullOffset = 0f; pulling = false }
                                                        tracking = false; probeSent = false; canPull = false; false
                                                    }
                                                    android.view.MotionEvent.ACTION_MOVE -> {
                                                        if (!tracking || ev.pointerCount > 1) return@setOnTouchListener false
                                                        if (!pulling && (v.scrollY > 0 || v.canScrollVertically(-1))) {
                                                            tracking = false; return@setOnTouchListener false
                                                        }
                                                        val dx = ev.rawX - startX
                                                        val dy = ev.rawY - startY
                                                        if (!pulling) {
                                                            if (kotlin.math.abs(dx) > touchSlop * 1.5f || dy < -touchSlop) {
                                                                tracking = false; return@setOnTouchListener false
                                                            }
                                                            if (!probeSent && dy > probeDist && dy > kotlin.math.abs(dx) * 1.6f) {
                                                                probeSent = true
                                                                (v as? WebView)?.evaluateJavascript(
                                                                    "(function(){var p=window.__agPtr;var se=document.scrollingElement||document.documentElement;" +
                                                                        "if((window.scrollY||se.scrollTop||document.body.scrollTop||0)>2)return '0';" +
                                                                        "if(p&&p.e){if(Math.abs(p.e.getBoundingClientRect().top-p.y)>2)return '0';" +
                                                                        "var el=p.e;while(el&&el!==document.documentElement){if(el.scrollTop>2)return '0';el=el.parentElement;}}" +
                                                                        "return '1';})()",
                                                                ) { res ->
                                                                    if (tracking) {
                                                                        if (res == "\"1\"" || res == "1") canPull = true
                                                                        else tracking = false
                                                                    }
                                                                }
                                                                return@setOnTouchListener false
                                                            }
                                                            if (canPull && dy > probeDist) {
                                                                pulling = true
                                                                startY = ev.rawY - touchSlop
                                                                val cancelEv = android.view.MotionEvent.obtain(ev).apply {
                                                                    action = android.view.MotionEvent.ACTION_CANCEL
                                                                }
                                                                v.onTouchEvent(cancelEv)
                                                                cancelEv.recycle()
                                                            } else {
                                                                return@setOnTouchListener false
                                                            }
                                                        }
                                                        val damped = ((dy - touchSlop) * 0.45f).coerceIn(0f, maxPullPx)
                                                        pullOffset = damped
                                                        if (!hapticFired && damped >= triggerPx) {
                                                            hapticFired = true
                                                            v.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                                        }
                                                        true
                                                    }
                                                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                                                        val wasPulling = pulling
                                                        val shouldReload = wasPulling && ev.actionMasked == android.view.MotionEvent.ACTION_UP && pullOffset >= triggerPx
                                                        tracking = false; pulling = false; pullOffset = 0f
                                                        if (shouldReload) {
                                                            pullRefreshing = true
                                                            loading = true
                                                            webError = null
                                                            (v as? WebView)?.reload()
                                                        }
                                                        wasPulling
                                                    }
                                                    else -> false
                                                }
                                            }
                                            // 必须是 MATCH_PARENT：AndroidView 默认给 WRAP_CONTENT，WebView 会因此把 vh/vmin 当 0，
                                            // 导致 B 站等用 vh/vmin 排版的网站标题、顶栏、图片尺寸变成 0
                                            layoutParams = android.view.ViewGroup.LayoutParams(
                                                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                            )
                                            setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                                            setBackgroundColor(surfaceArgb)
                                            isForceDarkAllowed = false
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            // 只看网页，不让网页读手机本地文件
                                            settings.allowFileAccess = false
                                            settings.allowContentAccess = false
                                            settings.loadsImagesAutomatically = true
                                            settings.blockNetworkImage = false
                                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                                            settings.textZoom = 100
                                            settings.layoutAlgorithm = WebSettings.LayoutAlgorithm.TEXT_AUTOSIZING
                                            settings.javaScriptCanOpenWindowsAutomatically = true
                                            settings.setSupportMultipleWindows(true)
                                            settings.mediaPlaybackRequiresUserGesture = false
                                            settings.builtInZoomControls = true
                                            settings.displayZoomControls = false
                                            settings.useWideViewPort = true
                                            settings.loadWithOverviewMode = true
                                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                            // 去掉 `; wv)` 标记，避免 Google / Cloudflare / 知乎 / B站 等站点屏蔽 WebView
                                            settings.userAgentString = settings.userAgentString
                                                .replace("; wv)", ")")
                                                .replace("Version/4.0 ", "")
                                            runCatching {
                                                val cm = android.webkit.CookieManager.getInstance()
                                                cm.setAcceptCookie(true)
                                                cm.setAcceptThirdPartyCookies(this, true)
                                            }
                                            if (Build.VERSION.SDK_INT >= 33) {
                                                settings.isAlgorithmicDarkeningAllowed = false
                                            }
                                            if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                                                WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, false)
                                            }
                                            var lastLangLoadedUrl = ""
                                            webViewClient = object : WebViewClient() {
                                                override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                                                    // 返回 true = 我们自己处理；否则安卓会把整个 App 一起关掉
                                                    runCatching { (view?.parent as? android.view.ViewGroup)?.removeView(view); view?.destroy() }
                                                    if (webViewRef === view) webViewRef = null
                                                    webGen++
                                                    return true
                                                }
                                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                                    val u = request?.url?.toString() ?: return false
                                                    if (u.startsWith("http://") || u.startsWith("https://")) {
                                                        // 仅对用户点击的非重定向主文档 GET 附带 Accept-Language，防止重定向死循环卡住
                                                        if (request.isForMainFrame && !request.isRedirect &&
                                                            request.hasGesture() && request.method.equals("GET", ignoreCase = true) &&
                                                            u != lastLangLoadedUrl
                                                        ) {
                                                            lastLangLoadedUrl = u
                                                            view?.loadUrl(u, webLangHeaders)
                                                            return true
                                                        }
                                                        return false
                                                    }
                                                    if (u.startsWith("about:") || u.startsWith("blob:") ||
                                                        u.startsWith("data:") || u.startsWith("javascript:")) {
                                                        return false
                                                    }
                                                    if (u.startsWith("mailto:") || u.startsWith("tel:")) {
                                                        openWebLink(ctx, u)
                                                        return true
                                                    }
                                                    // 跳 App（bilibili://、intent://…）：只放行你亲手点的；网页自己偷偷发起的跳转仍然拦截
                                                    if (request.hasGesture()) {
                                                        openAppLink(ctx, u, onToast = { vm.showToast(it) }) { fallback -> view?.loadUrl(fallback, webLangHeaders) }
                                                    }
                                                    return true
                                                }
                                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                                    // 当前是主页，或正在用 about:blank 抹掉系统默认绿机器人报错页：不要动网址和 webError
                                                    if (activeUrl.isEmpty() || url == "about:blank") return
                                                    view?.evaluateJavascript(webLangJs, null)
                                                    view?.setTag(R_MUTE_TAG, false); applyMute(view, url)
                                                    pageTranslated = false
                                                    loading = true
                                                    webError = null
                                                    url?.let { if (!urlFocused) urlInput = it; activeUrl = it }
                                                    canBack = view?.canGoBack() == true
                                                    canForward = view?.canGoForward() == true
                                                }
                                                override fun onPageCommitVisible(view: WebView?, url: String?) { pageCommitted = true }
                                                override fun onPageFinished(view: WebView?, url: String?) {
                                                    // 当前是主页，或 about:blank 占位页：不要覆盖网址和标题
                                                    if (activeUrl.isEmpty() || url == "about:blank") return
                                                    view?.evaluateJavascript(webLangJs, null)
                                                    applyMute(view, url)
                                                    loading = false
                                                    pageCommitted = true
                                                    progress = 100
                                                    url?.let { if (!urlFocused) urlInput = it; activeUrl = it }
                                                    pageTitle = view?.title.orEmpty()
                                                    updateActiveLocalTab(newUrl = url, newTitle = view?.title)
                                                    canBack = view?.canGoBack() == true
                                                    canForward = view?.canGoForward() == true
                                                }
                                                override fun onReceivedError(
                                                    view: WebView?,
                                                    request: WebResourceRequest?,
                                                    error: android.webkit.WebResourceError?,
                                                ) {
                                                    if (request?.isForMainFrame == true) {
                                                        val desc = error?.description?.toString().orEmpty()
                                                        loading = false
                                                        pageCommitted = true
                                                        // 忽略重定向取消（ERR_ABORTED），其余真正失败时立即用 about:blank 抹掉系统绿机器人报错页
                                                        if (desc.isNotBlank() && !desc.contains("ERR_ABORTED") && !desc.contains("ERR_CACHE_MISS")) {
                                                            webError = desc
                                                            view?.stopLoading()
                                                            view?.loadUrl("about:blank")
                                                        }
                                                    }
                                                }
                                            }
                                            webChromeClient = object : WebChromeClient() {
                                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                                    progress = newProgress
                                                    if (newProgress >= 30) pageCommitted = true
                                                    loading = newProgress < 100
                                                }
                                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                                    pageTitle = title.orEmpty()
                                                    updateActiveLocalTab(newTitle = title)
                                                }
                                                override fun onCreateWindow(
                                                    view: WebView?,
                                                    isDialog: Boolean,
                                                    isUserGesture: Boolean,
                                                    resultMsg: android.os.Message?,
                                                ): Boolean {
                                                    val hit = view?.hitTestResult
                                                    val href = hit?.extra
                                                    // 普通的“新标签页打开”链接：直接在当前页打开
                                                    if (hit?.type == WebView.HitTestResult.SRC_ANCHOR_TYPE && !href.isNullOrBlank() &&
                                                        (href.startsWith("http://") || href.startsWith("https://"))) {
                                                        openUrl(href)
                                                        return true
                                                    }
                                                    // 网页脚本开的弹窗（“用 Google 账号登录”等）：开一个真的子窗口，
                                                    // 保留和原网页的联系，登录完结果才能传回去（以前改成当前页打开，登录后就卡住/空白）
                                                    val child = WebView(view?.context ?: c)
                                                    child.layoutParams = android.view.ViewGroup.LayoutParams(
                                                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                                    )
                                                    child.setBackgroundColor(surfaceArgb)
                                                    child.settings.javaScriptEnabled = true
                                                    child.settings.domStorageEnabled = true
                                                    child.settings.javaScriptCanOpenWindowsAutomatically = true
                                                    child.settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                                    child.settings.useWideViewPort = true
                                                    child.settings.loadWithOverviewMode = true
                                                    view?.settings?.userAgentString?.let { child.settings.userAgentString = it }
                                                    runCatching { android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(child, true) }
                                                    child.webViewClient = object : WebViewClient() {
                                                        override fun onRenderProcessGone(v: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                                                            runCatching { (v?.parent as? android.view.ViewGroup)?.removeView(v); v?.destroy() }
                                                            if (popupView === v) popupView = null
                                                            return true
                                                        }
                                                        override fun shouldOverrideUrlLoading(v: WebView?, req: WebResourceRequest?): Boolean {
                                                            val u = req?.url?.toString() ?: return false
                                                            if (u.startsWith("http://") || u.startsWith("https://") || u.startsWith("about:") ||
                                                                u.startsWith("blob:") || u.startsWith("data:") || u.startsWith("javascript:")) return false
                                                            if (req.hasGesture()) openAppLink(ctx, u, onToast = { vm.showToast(it) }) { fb -> v?.loadUrl(fb) }
                                                            return true
                                                        }
                                                    }
                                                    child.webChromeClient = object : WebChromeClient() {
                                                        override fun onCloseWindow(window: WebView?) { if (popupView === window) popupView = null }
                                                        override fun onReceivedTitle(v: WebView?, title: String?) { popupTitle = title.orEmpty() }
                                                    }
                                                    popupTitle = ""
                                                    popupView = child
                                                    (resultMsg?.obj as? WebView.WebViewTransport)?.webView = child
                                                    resultMsg?.sendToTarget()
                                                    return true
                                                }
                                            }
                                            setDownloadListener { url, _, _, _, _ -> openWebLink(ctx, url) }
                                            webViewRef = this
                                            installMuteScript(this)
                                            loadUrl(activeUrl, webLangHeaders)
                                        }
                                    },
                                    update = { wv ->
                                        wv.setBackgroundColor(surfaceArgb)
                                        wv.visibility = if (overlayActive && pageSlide > 0.01f) android.view.View.VISIBLE else android.view.View.INVISIBLE
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    // 切深浅色重建、回到首页、关浏览器时，旧 WebView 在这里统一销毁（之前切主题会泄漏一个）
                                    onRelease = { wv -> if (webViewRef === wv) webViewRef = null; wv.stopLoading(); wv.destroy() },
                                )
                              }
                                if (pullOffset > 4f || pullRefreshing) {
                                    val progressRatio = (pullOffset / triggerPx).coerceIn(0f, 1f)
                                    val yDp = with(pullDensity) {
                                        if (pullRefreshing) 18.dp else (pullOffset - 24.dp.toPx()).coerceAtLeast(4.dp.toPx()).toDp()
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = sheetCardColor(),
                                        shadowElevation = 4.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .zIndex(5f)
                                            .padding(top = yDp)
                                            .size(38.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (pullRefreshing) {
                                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.2.dp)
                                            } else {
                                                Icon(
                                                    Icons.Rounded.Refresh,
                                                    tr("刷新"),
                                                    Modifier.size(20.dp).graphicsLayer {
                                                        rotationZ = progressRatio * 270f
                                                        alpha = (0.35f + 0.65f * progressRatio).coerceIn(0f, 1f)
                                                    },
                                                    tint = if (progressRatio >= 1f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                                if (webError != null) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .zIndex(4f)
                                            .background(surfaceColor)
                                            .padding(horizontal = 28.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Language,
                                                null,
                                                Modifier.size(44.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            )
                                            Text(
                                                tr("网页无法打开"),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            if (activeUrl.isNotBlank()) {
                                                Text(
                                                    activeUrl,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                )
                                            }
                                            Text(
                                                webError ?: "",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.error,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Button(
                                                onClick = {
                                                    webError = null
                                                    loading = true
                                                    if (activeUrl.isNotBlank()) webViewRef?.loadUrl(activeUrl, webLangHeaders)
                                                    else webViewRef?.reload()
                                                },
                                            ) { Text(tr("重试")) }
                                        }
                                    }
                                } else if (!pageCommitted) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                                        tonalElevation = 2.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 12.dp, start = 16.dp, end = 16.dp),
                                    ) {
                                        Row(
                                            Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                                            Text(tr("正在加载 ") + runCatching { android.net.Uri.parse(activeUrl).host ?: activeUrl }.getOrElse { activeUrl },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                // 网页开的弹窗（第三方账号登录等）：盖在网页上面，登录完网页会自己关掉它
                                popupView?.let { pv ->
                                    Column(Modifier.fillMaxSize().zIndex(5f).background(surfaceColor)) {
                                        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = { popupView = null }) { Icon(Icons.Rounded.Close, tr("关闭")) }
                                            Text(popupTitle.ifBlank { pv.url.orEmpty() }, Modifier.weight(1f),
                                                style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                        androidx.compose.runtime.key(pv) {
                                            AndroidView(factory = { pv }, modifier = Modifier.weight(1f).fillMaxWidth(),
                                                onRelease = { it.destroy() })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2) 电脑实况层（在左侧滑入/滑出，与右侧网页层同步过渡）
                if (viewMode == "live" || pageSlide < 0.99f) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .zIndex(if (viewMode == "live") 3f else 2f)
                            .graphicsLayer { translationX = -pageSlide * size.width }
                            .background(surfaceColor),
                    ) {
                // 「电脑实况」顶部控制条：三个固定等宽按钮（不随语言/模式伸缩，永不滚到右侧三个点下方）+ 右侧同位置三个点
                var qMenu by remember { mutableStateOf(false) }
                var qAnchorX by remember { mutableIntStateOf(0) }
                val barDensity = androidx.compose.ui.platform.LocalDensity.current
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f).padding(end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                    TogglePill(
                        selected = controlMode != "view",
                        onClick = {
                            qMenu = false
                            showCursorSlider = false
                            controlMode = when (controlMode) {
                                "mouse" -> "touch"
                                "touch" -> "view"
                                else -> "mouse"
                            }
                        },
                        modifier = Modifier.weight(1f),
                        leadingIcon = {
                            Icon(
                                when (controlMode) {
                                    "mouse" -> Icons.Rounded.Mouse
                                    "touch" -> Icons.Rounded.TouchApp
                                    else -> Icons.Rounded.Visibility
                                },
                                null,
                                Modifier.size(16.dp),
                            )
                        },
                        label = {
                            FitText(when (controlMode) { "mouse" -> tr("鼠标"); "touch" -> tr("触摸"); else -> tr("查看") })
                        },
                    )
                    // 画质档位：流畅 / 平衡 / 清晰 / 极致清晰 / 自定义（切换后按新档位重连，并记住）
                    Box(
                        Modifier
                            .weight(1f)
                            .onGloballyPositioned { coords ->
                                qAnchorX = coords.positionInParent().x.toInt() + with(barDensity) { 12.dp.roundToPx() }
                            },
                    ) {
                        val curLabel = if (streamQ == "custom") {
                            val resName = when (vm.prefs.streamCustomWidth) { 640 -> "360P"; 854 -> "480P"; 2560 -> "2K"; else -> "1080P" }
                            "$resName ${vm.prefs.streamCustomFps}Hz"
                        } else tr((vm.streamPresets.find { it.key == streamQ } ?: vm.streamPresets[1]).label)
                        TogglePill(
                            selected = qMenu,
                            onClick = {
                                showCursorSlider = false
                                qMenu = !qMenu
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { FitText(curLabel, maxSp = if (streamQ == "custom") 13f else 14f) },
                        )
                    }
                    if (controlMode == "mouse") {
                        TogglePill(
                            selected = showCursorSlider,
                            onClick = {
                                qMenu = false
                                showCursorSlider = !showCursorSlider
                            },
                            modifier = Modifier.weight(1f),
                            label = { FitText("${tr("尺寸")} ${String.format("%.1f", cursorScale)}×") },
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                    }
                    Box {
                        IconButton(onClick = { qMenu = false; showCursorSlider = false; topMenu = true }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Rounded.MoreVert, tr("更多操作"))
                        }
                        DropdownMenu(topMenu, { topMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                            DropdownMenuItem(text = { Text(if (livePaused) tr("继续实时同步") else tr("暂停同步")) },
                                leadingIcon = { Icon(if (livePaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null) },
                                onClick = { topMenu = false; livePaused = !livePaused })
                            DropdownMenuItem(text = { Text(tr("刷新画面")) }, leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                                onClick = { topMenu = false; liveTick++ })
                        }
                    }
                }

                if (showCustomStream) {
                    var pickedW by remember { mutableIntStateOf(vm.prefs.streamCustomWidth) }
                    var pickedFps by remember { mutableIntStateOf(vm.prefs.streamCustomFps) }
                    @Composable
                    fun OptionChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
                        Surface(
                            onClick = onClick,
                            shape = RoundedCornerShape(50),
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                            border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = modifier.height(40.dp),
                        ) {
                            Box(Modifier.fillMaxSize().padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                                FitText(
                                    label,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    AppAlertDialog(
                        onDismissRequest = { showCustomStream = false },
                        title = { Text(tr("自定义")) },
                        text = {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(tr("分辨率"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OptionChip("360P", pickedW == 640, Modifier.weight(1f)) { pickedW = 640 }
                                    OptionChip("480P", pickedW == 854, Modifier.weight(1f)) { pickedW = 854 }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OptionChip("1080P", pickedW == 1920, Modifier.weight(1f)) { pickedW = 1920 }
                                    OptionChip("2K", pickedW == 2560, Modifier.weight(1f)) { pickedW = 2560 }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(tr("帧率"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(10, 30, 60).forEach { f ->
                                        OptionChip("$f FPS", pickedFps == f, Modifier.weight(1f)) { pickedFps = f }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            androidx.compose.material3.Button(onClick = {
                                vm.prefs.streamCustomWidth = pickedW
                                vm.prefs.streamCustomFps = pickedFps
                                vm.prefs.streamQuality = "custom"
                                streamQ = "custom"
                                streamCustomVer++
                                showCustomStream = false
                            }) { Text(tr("确认"), maxLines = 1, softWrap = false) }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { showCustomStream = false }) { Text(tr("取消"), maxLines = 1, softWrap = false) }
                        },
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // 实时画面区域：支持单击左键、长按右键、未放大时上下滑滚轮、双指捏合缩放（放大后点击依然精准映射像素）
                var boxSize by remember { mutableStateOf(IntSize.Zero) }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .onSizeChanged { boxSize = it },
                ) {
                    // 画质菜单：浮在画面区域内（不吞掉上方三个按钮的点击，点另外两个按钮可直接切换/反馈）
                    if (qMenu) {
                        var menuW by remember { mutableIntStateOf(0) }
                        val marginPx = with(barDensity) { 12.dp.roundToPx() }
                        val topOffPx = with(barDensity) { 6.dp.roundToPx() }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .zIndex(11f)
                                .clickable(
                                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                    indication = null,
                                    onClick = { qMenu = false },
                                ),
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = sheetCardColor(),
                            shadowElevation = 6.dp,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .zIndex(12f)
                                .onSizeChanged { menuW = it.width }
                                .offset {
                                    val maxX = (boxSize.width - menuW - marginPx).coerceAtLeast(marginPx)
                                    androidx.compose.ui.unit.IntOffset(qAnchorX.coerceIn(marginPx, maxX), topOffPx)
                                },
                        ) {
                            Column(Modifier.width(androidx.compose.foundation.layout.IntrinsicSize.Max).padding(vertical = 6.dp)) {
                                @Composable
                                fun QualityMenuItem(title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onClick)
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                                            if (selected) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp))
                                        }
                                    }
                                }
                                vm.streamPresets.forEach { ps ->
                                    QualityMenuItem(tr(ps.label), tr(ps.desc), ps.key == streamQ) {
                                        qMenu = false; vm.prefs.streamQuality = ps.key; streamQ = ps.key
                                    }
                                }
                                HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                QualityMenuItem(
                                    title = tr("自定义"),
                                    desc = if (streamQ == "custom") {
                                        val resName = when (vm.prefs.streamCustomWidth) { 640 -> "360P"; 854 -> "480P"; 2560 -> "2K"; else -> "1080P" }
                                        "$resName ${vm.prefs.streamCustomFps}Hz"
                                    } else tr("自定义分辨率与帧率"),
                                    selected = streamQ == "custom",
                                ) { qMenu = false; showCustomStream = true }
                            }
                        }
                    }
                    // 光标大小：浮在画面上方的小卡片，不挤占画面（改动立即生效并保存）
                    if (controlMode == "mouse" && showCursorSlider) {
                        Surface(
                            shape = RoundedCornerShape(20.dp), color = sheetCardColor(), shadowElevation = 6.dp,
                            modifier = Modifier.align(Alignment.TopCenter).zIndex(10f).padding(top = 10.dp, start = 16.dp, end = 16.dp).fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(tr("光标大小"), style = MaterialTheme.typography.labelLarge)
                                AppSlider(value = cursorScale, onValueChange = { cursorScale = it; vm.prefs.cursorScale = it },
                                    valueRange = 0.4f..2.2f, modifier = Modifier.weight(1f))
                                Text("${String.format("%.1f", cursorScale)}×", style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                IconButton(onClick = { showCursorSlider = false }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Close, tr("关闭"), Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    val bmp = liveFrame
                    if (bmp != null) {
                        fun fitMetrics(): Pair<Float, Float>? {
                            val bw = boxSize.width.toFloat()
                            val bh = boxSize.height.toFloat()
                            if (bw <= 1f || bh <= 1f || bmp.width <= 0 || bmp.height <= 0) return null
                            val fit = minOf(bw / bmp.width, bh / bmp.height)
                            return (bmp.width * fit) to (bmp.height * fit)
                        }
                        fun toNorm(pos: Offset): Offset? {
                            val (imgW, imgH) = fitMetrics() ?: return null
                            val bw = boxSize.width.toFloat()
                            val bh = boxSize.height.toFloat()
                            val ux = (pos.x - bw / 2f - offset.x) / scale + bw / 2f
                            val uy = (pos.y - bh / 2f - offset.y) / scale + bh / 2f
                            val nx = (ux - (bw - imgW) / 2f) / imgW
                            val ny = (uy - (bh - imgH) / 2f) / imgH
                            return if (nx in 0f..1f && ny in 0f..1f) Offset(nx, ny) else null
                        }
                        fun normToScreen(n: Offset): Offset? {
                            val (imgW, imgH) = fitMetrics() ?: return null
                            val bw = boxSize.width.toFloat()
                            val bh = boxSize.height.toFloat()
                            val ux = (bw - imgW) / 2f + n.x * imgW
                            val uy = (bh - imgH) / 2f + n.y * imgH
                            return Offset((ux - bw / 2f) * scale + bw / 2f + offset.x, (uy - bh / 2f) * scale + bh / 2f + offset.y)
                        }

                        var pendingClickJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                        DisposableEffect(controlMode) {
                            onDispose {
                                pendingClickJob?.cancel()
                                pendingClickJob = null
                                if (leftLocked) {
                                    leftLocked = false
                                    leftDragging = false
                                    vm.sendBrowserInput("mouseup", captureCrop, cursorNorm.x, cursorNorm.y)
                                }
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .then(
                                    if (controlMode == "mouse") {
                                        // 完整虚拟鼠标触控板手势：
                                        // 单指滑动=移动鼠标；轻点=延迟左键（避免双击拖拽误触双击）；双击并按住=按住左键拖拽；快速双击=双击；长按=右键；双指=缩放平移
                                        Modifier.pointerInput(captureCrop, bmp.width, bmp.height) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val downPos = down.position
                                                val isSecondTap = !leftLocked && pendingClickJob?.isActive == true
                                                if (isSecondTap) {
                                                    pendingClickJob?.cancel()
                                                    pendingClickJob = null
                                                }
                                                var moved = false
                                                var multi = false
                                                var leftHeld = false
                                                var wasLeftHeld = false
                                                var rightFired = false
                                                var prevDist = 0f
                                                var prevCent = Offset.Zero

                                                // 长按计时（非双击第二次按下时，450ms 触发右键；双击第二次按下时，120ms 自动进入按住左键）
                                                val holdJob = scope.launch {
                                                    if (leftLocked) return@launch
                                                    if (isSecondTap) {
                                                        delay(120)
                                                        if (!multi && !leftHeld) {
                                                            leftHeld = true
                                                            leftDragging = true
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            vm.sendBrowserInput("mousedown", captureCrop, cursorNorm.x, cursorNorm.y)
                                                        }
                                                    } else {
                                                        delay(450)
                                                        if (!moved && !multi && !rightFired) {
                                                            rightFired = true
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            vm.sendBrowserInput("rightclick", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                                        }
                                                    }
                                                }

                                                try {
                                                    val moveSlop = if (isSecondTap) 8f else 14f
                                                    while (true) {
                                                        val ev = awaitPointerEvent()
                                                        val pressed = ev.changes.filter { it.pressed }
                                                        if (pressed.isEmpty()) break

                                                        if (pressed.size >= 2) {
                                                            if (!multi) {
                                                                multi = true
                                                                holdJob.cancel()
                                                                if (leftHeld) {
                                                                    leftHeld = false
                                                                    leftDragging = leftLocked
                                                                    vm.sendBrowserInput("mouseup", captureCrop, cursorNorm.x, cursorNorm.y)
                                                                }
                                                                val p0 = pressed[0].position
                                                                val p1 = pressed[1].position
                                                                prevDist = (p0 - p1).getDistance().coerceAtLeast(1f)
                                                                prevCent = (p0 + p1) / 2f
                                                            } else {
                                                                val p0 = pressed[0].position
                                                                val p1 = pressed[1].position
                                                                val dist = (p0 - p1).getDistance().coerceAtLeast(1f)
                                                                val cent = (p0 + p1) / 2f
                                                                val zoom = dist / prevDist
                                                                val pan = cent - prevCent
                                                                scale = (scale * zoom).coerceIn(1f, 5f)
                                                                offset = if (scale <= 1.01f) Offset.Zero else offset + pan
                                                                prevDist = dist
                                                                prevCent = cent
                                                            }
                                                            ev.changes.forEach { it.consume() }
                                                            continue
                                                        }

                                                        if (multi) {
                                                            ev.changes.forEach { it.consume() }
                                                            continue
                                                        }

                                                        val ch = pressed[0]
                                                        val delta = ch.positionChange()
                                                        if (delta != Offset.Zero) {
                                                            if (!moved && (ch.position - downPos).getDistance() > moveSlop) {
                                                                moved = true
                                                                if (!isSecondTap) holdJob.cancel()
                                                                if (isSecondTap && !leftHeld) {
                                                                    holdJob.cancel()
                                                                    leftHeld = true
                                                                    leftDragging = true
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    vm.sendBrowserInput("mousedown", captureCrop, cursorNorm.x, cursorNorm.y)
                                                                }
                                                            }
                                                            if (moved && !rightFired) {
                                                                val (imgW, imgH) = fitMetrics() ?: continue
                                                                val sens = 1.35f
                                                                val next = Offset(
                                                                    (cursorNorm.x + delta.x / (imgW * scale) * sens).coerceIn(0f, 1f),
                                                                    (cursorNorm.y + delta.y / (imgH * scale) * sens).coerceIn(0f, 1f),
                                                                )
                                                                cursorNorm = next
                                                                val now = System.currentTimeMillis()
                                                                if (now - lastMoveSentAt >= 40L) {
                                                                    lastMoveSentAt = now
                                                                    vm.sendBrowserInput("move", captureCrop, next.x, next.y)
                                                                }
                                                                ch.consume()
                                                            }
                                                        }
                                                    }
                                                } finally {
                                                    holdJob.cancel()
                                                    if (leftHeld) {
                                                        wasLeftHeld = true
                                                        leftHeld = false
                                                        leftDragging = leftLocked
                                                        if (moved) vm.sendBrowserInput("move", captureCrop, cursorNorm.x, cursorNorm.y)
                                                        if (moved || !isSecondTap) {
                                                            vm.sendBrowserInput("mouseup", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                                        } else {
                                                            // 双击第二下按久了但没拖：松开后补一下单击，电脑上仍是双击（第一下单击已被取消）
                                                            vm.sendBrowserInput("mouseup", captureCrop, cursorNorm.x, cursorNorm.y)
                                                            vm.sendBrowserInput("click", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                                        }
                                                    }
                                                }

                                                if (!wasLeftHeld && !multi && !rightFired) {
                                                    if (moved) {
                                                        // 拖动结束补发最终坐标，确保电脑鼠标和虚拟箭头完全重合
                                                        vm.sendBrowserInput("move", captureCrop, cursorNorm.x, cursorNorm.y)
                                                    } else if (leftLocked) {
                                                        // 锁定按住左键时轻点画面：释放锁定左键
                                                        leftLocked = false
                                                        leftDragging = false
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        vm.sendBrowserInput("mouseup", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                                    } else if (isSecondTap) {
                                                        // 快速双击（第二次没按住也没拖动）→ 发送纯双击
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        vm.sendBrowserInput("dblclick", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                                    } else {
                                                        // 普通轻点 → 延迟 320ms 发送左键单击，若紧接着第二下按下则取消，避免触发系统双击
                                                        val tapNorm = cursorNorm
                                                        pendingClickJob?.cancel()
                                                        pendingClickJob = scope.launch {
                                                            delay(320)
                                                            pendingClickJob = null
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            vm.sendBrowserInput("click", captureCrop, tapNorm.x, tapNorm.y) { refreshSoon() }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else if (controlMode == "touch") {
                                        // 真正 Windows 触摸屏注入模式（InjectTouchInput）：支持原生触摸点击、平滑触摸滚动与拖拽，不强行搬移鼠标光标；双指捏合缩放平移
                                        Modifier.pointerInput(captureCrop, bmp.width, bmp.height) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                var multi = false
                                                var touchStarted = false
                                                var lastNorm = toNorm(down.position)
                                                var lastTouchSentAt = 0L
                                                var prevDist = 0f
                                                var prevCent = Offset.Zero

                                                if (lastNorm != null) {
                                                    touchStarted = true
                                                    cursorNorm = lastNorm
                                                    vm.sendBrowserInput("touchdown", captureCrop, lastNorm.x, lastNorm.y)
                                                }

                                                try {
                                                    while (true) {
                                                        val ev = awaitPointerEvent()
                                                        val pressed = ev.changes.filter { it.pressed }
                                                        if (pressed.isEmpty()) break

                                                        if (pressed.size >= 2) {
                                                            if (!multi) {
                                                                multi = true
                                                                if (touchStarted) {
                                                                    touchStarted = false
                                                                    val n = lastNorm ?: cursorNorm
                                                                    vm.sendBrowserInput("touchcancel", captureCrop, n.x, n.y)
                                                                }
                                                                val p0 = pressed[0].position
                                                                val p1 = pressed[1].position
                                                                prevDist = (p0 - p1).getDistance().coerceAtLeast(1f)
                                                                prevCent = (p0 + p1) / 2f
                                                            } else {
                                                                val p0 = pressed[0].position
                                                                val p1 = pressed[1].position
                                                                val dist = (p0 - p1).getDistance().coerceAtLeast(1f)
                                                                val cent = (p0 + p1) / 2f
                                                                val zoom = dist / prevDist
                                                                val pan = cent - prevCent
                                                                scale = (scale * zoom).coerceIn(1f, 5f)
                                                                offset = if (scale <= 1.01f) Offset.Zero else offset + pan
                                                                prevDist = dist
                                                                prevCent = cent
                                                            }
                                                            ev.changes.forEach { it.consume() }
                                                            continue
                                                        }

                                                        if (multi) {
                                                            ev.changes.forEach { it.consume() }
                                                            continue
                                                        }

                                                        val ch = pressed[0]
                                                        val n = toNorm(ch.position)
                                                        if (n != null && touchStarted) {
                                                            lastNorm = n
                                                            cursorNorm = n
                                                            val now = System.currentTimeMillis()
                                                            if (now - lastTouchSentAt >= 32L) {
                                                                lastTouchSentAt = now
                                                                vm.sendBrowserInput("touchmove", captureCrop, n.x, n.y)
                                                            }
                                                            ch.consume()
                                                        }
                                                    }

                                                    if (touchStarted) {
                                                        touchStarted = false
                                                        val n = lastNorm ?: cursorNorm
                                                        vm.sendBrowserInput("touchup", captureCrop, n.x, n.y) { refreshSoon() }
                                                    }
                                                } finally {
                                                    if (touchStarted) {
                                                        touchStarted = false
                                                        val n = lastNorm ?: cursorNorm
                                                        vm.sendBrowserInput("touchcancel", captureCrop, n.x, n.y)
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        // 仅查看模式：纯双指缩放与双击放大还原
                                        Modifier
                                            .pointerInput(captureCrop, bmp.width, bmp.height) {
                                                detectTransformGestures { _, pan, zoom, _ ->
                                                    scale = (scale * zoom).coerceIn(1f, 5f)
                                                    offset = if (scale <= 1.01f) Offset.Zero else offset + pan
                                                }
                                            }
                                            .pointerInput(captureCrop, bmp.width, bmp.height) {
                                                detectTapGestures(onDoubleTap = {
                                                    if (scale > 1.05f) { scale = 1f; offset = Offset.Zero } else scale = 2.2f
                                                })
                                            }
                                    },
                                ),
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "电脑实时画面",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                            )
                            // 鼠标模式下直接绘制电脑端实时获取的真实 Windows 光标样式（按热点精准对齐，无多余触摸高亮）
                            if (controlMode == "mouse") {
                                normToScreen(cursorNorm)?.let { tip ->
                                    val cur = pcCursor
                                    if (cur != null) {
                                        val imgBmp = remember(cur.id, cur.bmp) { cur.bmp.asImageBitmap() }
                                        val imgW = fitMetrics()?.first ?: 1080f
                                        Canvas(Modifier.fillMaxSize()) {
                                            // 按画面实际比例计算自然基准尺寸，再乘以用户可调倍率 cursorScale（默认 1.0×，精致不挡内容）
                                            val base = ((imgW / 1400f) * scale).coerceIn(0.65f, 1.45f)
                                            val k = (base * cursorScale).coerceIn(0.35f, 3.0f)
                                            val dstW = (cur.w * k).roundToInt().coerceAtLeast(1)
                                            val dstH = (cur.h * k).roundToInt().coerceAtLeast(1)
                                            val left = (tip.x - cur.xHot * k).roundToInt()
                                            val top = (tip.y - cur.yHot * k).roundToInt()
                                            drawImage(
                                                image = imgBmp,
                                                dstOffset = IntOffset(left, top),
                                                dstSize = IntSize(dstW, dstH),
                                            )
                                        }
                                    } else {
                                        Canvas(Modifier.fillMaxSize()) {
                                            val s = (0.65f * cursorScale).coerceIn(0.3f, 2.0f)
                                            val p = Path().apply {
                                                moveTo(tip.x, tip.y)
                                                lineTo(tip.x, tip.y + 42f * s)
                                                lineTo(tip.x + 11f * s, tip.y + 32f * s)
                                                lineTo(tip.x + 20f * s, tip.y + 48f * s)
                                                lineTo(tip.x + 27f * s, tip.y + 44f * s)
                                                lineTo(tip.x + 18f * s, tip.y + 28f * s)
                                                lineTo(tip.x + 31f * s, tip.y + 27f * s)
                                                close()
                                            }
                                            drawPath(p, Color.White, style = Stroke(width = 4.5f * s))
                                            drawPath(p, Color(0xFF111827), style = Fill)
                                        }
                                    }
                                }
                                if (leftDragging) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
                                    ) {
                                        Text(tr("左键按住拖拽中（松手释放）"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else if (liveError != null) {
                        Column(
                            Modifier.align(Alignment.Center).padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.Computer, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.outline)
                            Text(liveError ?: "", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(tr("电脑上打开 Antigravity 窗口后这里会自动出画面；你也可以点上方「网页浏览」直接走电脑网络看网页。"),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        }
                    }
                }

                // 远程文字编辑面板：自动读取电脑当前输入框的已有文字，可自由增删改后再替换写回电脑（或追加/实时发按键）
                if (showRemoteKeyboard) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Column(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // 顶部：读取电脑已有文字 + 实时光标/编辑快捷键
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ToolPill(
                                onClick = { loadPcField() },
                                leadingIcon = {
                                    if (readingField) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 1.8.dp)
                                    else Icon(Icons.Rounded.Sync, null, Modifier.size(15.dp))
                                },
                                label = { Text(tr("读取电脑已有文字")) },
                            )
                            ToolPill(onClick = { vm.sendBrowserInput("key", captureCrop, key = "left") { refreshSoon() } }, label = { Text("←") })
                            ToolPill(onClick = { vm.sendBrowserInput("key", captureCrop, key = "right") { refreshSoon() } }, label = { Text("→") })
                            ToolPill(onClick = { vm.sendBrowserInput("key", captureCrop, key = "backspace") { refreshSoon() } }, label = { Text("⌫") })
                            ToolPill(onClick = { vm.sendBrowserInput("key", captureCrop, key = "del") { refreshSoon() } }, label = { Text("Del") })
                            ToolPill(onClick = { vm.sendBrowserInput("key", captureCrop, key = "ctrl+a") { refreshSoon() } }, label = { Text(tr("全选")) })
                            ToolPill(onClick = { vm.sendBrowserInput("key", captureCrop, key = "ctrl+z") { refreshSoon() } }, label = { Text(tr("撤销")) })
                        }
                        // 可多行自由移动光标编辑的输入框
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = sheetCardColor(),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp, max = 110.dp),
                        ) {
                            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.CenterStart) {
                                if (remoteTv.text.isEmpty()) {
                                    Text(tr("先点电脑输入框再点上方「读取电脑已有文字」即可修改原文，或直接打字…"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                BasicTextField(
                                    value = remoteTv,
                                    onValueChange = { remoteTv = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                        // 底部操作：替换电脑文字 / 替换并回车 / 仅追加
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = {
                                    vm.sendBrowserInput("replacefield", captureCrop, text = remoteTv.text) { refreshSoon() }
                                },
                                modifier = Modifier.weight(1f).height(40.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp),
                            ) { Text(tr("替换写入"), style = MaterialTheme.typography.labelLarge) }
                            OutlinedButton(
                                onClick = {
                                    vm.sendBrowserInput("replacefield", captureCrop, text = remoteTv.text) {
                                        vm.sendBrowserInput("key", captureCrop, key = "enter") { refreshSoon() }
                                    }
                                },
                                modifier = Modifier.height(36.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                            ) { Text(tr("写入+回车"), style = MaterialTheme.typography.labelLarge) }
                            OutlinedButton(
                                onClick = {
                                    val txt = remoteTv.text
                                    if (txt.isNotEmpty()) {
                                        remoteTv = TextFieldValue("")
                                        vm.sendBrowserInput("text", captureCrop, text = txt) { refreshSoon() }
                                    }
                                },
                                enabled = remoteTv.text.isNotEmpty(),
                                modifier = Modifier.height(36.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                            ) { Text(tr("追加"), style = MaterialTheme.typography.labelLarge) }
                        }
                    }
                }

                // 底部快捷操控条（鼠标左/右/双击、输入文字、滚轮上/下、回车、退格、Esc、复原缩放）
                // 底部操控条始终保留、高度固定：切到“仅查看”时只换成提示，画面不会被挤动
                run {
                    val toolScroll = rememberScrollState()
                    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    val thumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        Modifier.fillMaxWidth().height(48.dp).background(MaterialTheme.colorScheme.surface)
                            .horizontalScroll(toolScroll).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (controlMode == "view") Text(tr("仅查看：不会操控电脑"), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                        else {
                        if (controlMode == "mouse") {
                            ToolPill(
                                selected = leftLocked,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (leftLocked) {
                                        leftLocked = false
                                        leftDragging = false
                                        vm.sendBrowserInput("mouseup", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                    } else {
                                        vm.sendBrowserInput("click", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                    }
                                },
                                onLongPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (leftLocked) {
                                        leftLocked = false
                                        leftDragging = false
                                        vm.sendBrowserInput("mouseup", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                    } else {
                                        leftLocked = true
                                        leftDragging = true
                                        vm.sendBrowserInput("mousedown", captureCrop, cursorNorm.x, cursorNorm.y)
                                    }
                                },
                                label = { FitText(tr("左键"), maxSp = 13f) },
                            )
                            ToolPill(
                                repeatOnHold = true,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    vm.sendBrowserInput("rightclick", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                },
                                label = { FitText(tr("右键"), maxSp = 13f) },
                            )
                            ToolPill(
                                repeatOnHold = true,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vm.sendBrowserInput("dblclick", captureCrop, cursorNorm.x, cursorNorm.y) { refreshSoon() }
                                },
                                label = { FitText(tr("双击"), maxSp = 13f) },
                            )
                        }
                        ToolPill(
                            onClick = {
                                val next = !showRemoteKeyboard
                                showRemoteKeyboard = next
                                if (next) loadPcField()
                            },
                            leadingIcon = { Icon(Icons.Rounded.Keyboard, null, Modifier.size(15.dp)) },
                            label = { FitText(if (showRemoteKeyboard) tr("收起键盘") else tr("键盘编辑"), maxSp = 13f) },
                        )
                        ToolPill(
                            repeatOnHold = true,
                            onClick = { vm.sendBrowserInput("wheel", captureCrop, cursorNorm.x, cursorNorm.y, delta = 360) { refreshSoon() } },
                            leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, null, Modifier.size(15.dp)) },
                            label = { FitText(tr("上滚"), maxSp = 13f) },
                        )
                        ToolPill(
                            repeatOnHold = true,
                            onClick = { vm.sendBrowserInput("wheel", captureCrop, cursorNorm.x, cursorNorm.y, delta = -360) { refreshSoon() } },
                            leadingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.size(15.dp)) },
                            label = { FitText(tr("下滚"), maxSp = 13f) },
                        )
                        ToolPill(
                            repeatOnHold = true,
                            onClick = { vm.sendBrowserInput("key", captureCrop, key = "enter") { refreshSoon() } },
                            label = { FitText(tr("回车"), maxSp = 13f) },
                        )
                        ToolPill(
                            repeatOnHold = true,
                            onClick = { vm.sendBrowserInput("key", captureCrop, key = "backspace") { refreshSoon() } },
                            label = { FitText(tr("退格"), maxSp = 13f) },
                        )
                        ToolPill(
                            repeatOnHold = true,
                            onClick = { vm.sendBrowserInput("key", captureCrop, key = "esc") { refreshSoon() } },
                            label = { FitText("Esc", maxSp = 13f) },
                        )
                        if (scale > 1.05f) {
                            ToolPill(
                                onClick = { scale = 1f; offset = Offset.Zero },
                                label = { FitText("1× ${tr("复原")}", maxSp = 13f) },
                            )
                        }
                        }
                    }
                    Box(
                        Modifier.fillMaxWidth().height(12.dp).background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (controlMode != "view") {
                            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(3.dp)) {
                                val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f)
                                drawRoundRect(color = trackColor, cornerRadius = r)
                                val maxV = toolScroll.maxValue
                                val vp = toolScroll.viewportSize
                                val thumbFrac = if (maxV > 0 && vp > 0) (vp.toFloat() / (vp + maxV)).coerceIn(0.28f, 0.75f) else 0.4f
                                val thumbW = size.width * thumbFrac
                                val progress = if (maxV > 0) (toolScroll.value.toFloat() / maxV).coerceIn(0f, 1f) else 0f
                                val thumbX = (size.width - thumbW) * progress
                                drawRoundRect(
                                    color = thumbColor,
                                    topLeft = Offset(thumbX, 0f),
                                    size = androidx.compose.ui.geometry.Size(thumbW, size.height),
                                    cornerRadius = r,
                                )
                            }
                        }
                    }
                }

                // 底部紧凑条：Gemini 浏览器动态（如果有 browser_subagent / 网页操作步骤）
                if (activity.actions.isNotEmpty() || activity.screenshots.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Column(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
                            .heightIn(max = 170.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr("Gemini 浏览器动态"), style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (activity.running) StatusDot(true)
                        }
                        activity.actions.take(5).forEach { act ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(act.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
                                Text(act.text.ifBlank { act.sub }, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                    }
                }
            }
        }
    }
}

/** 自动缩字的单行文字：多语言文案在固定宽度按钮里放不下时自动微调字号，保证完整显示不截断。 */
@Composable
private fun FitText(
    text: String,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    maxSp: Float = 14f,
    minSp: Float = 9.5f,
) {
    var sizeSp by remember(text, maxSp) { mutableFloatStateOf(maxSp) }
    val base = MaterialTheme.typography.labelLarge
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = base.copy(fontSize = androidx.compose.ui.unit.TextUnit(sizeSp, androidx.compose.ui.unit.TextUnitType.Sp)),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        onTextLayout = { res ->
            if ((res.hasVisualOverflow || res.didOverflowWidth) && sizeSp > minSp) {
                sizeSp = (sizeSp - 0.5f).coerceAtLeast(minSp)
            }
        },
    )
}

@Composable
private fun ModePill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        FitText(
            label,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 开关型胶囊（实况顶部的操控方式、光标大小）：选中是浅灰底，没选中是白底细边框。 */
@Composable
private fun TogglePill(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit, modifier: Modifier = Modifier, leadingIcon: (@Composable () -> Unit)? = null) {
    Surface(
        onClick = onClick, shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else sheetCardColor(),
        contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.height(36.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(3.dp)) }
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.labelLarge) { label() }
        }
    }
}

/** 操作胶囊（左键、右键、滚动、回车…）：统一固定宽高，多语言下尺寸一致不跳动；支持长按锁定或连发。 */
@Composable
private fun ToolPill(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
    selected: Boolean = false,
    repeatOnHold: Boolean = false,
    onLongPress: (() -> Unit)? = null,
) {
    val curOnClick by androidx.compose.runtime.rememberUpdatedState(onClick)
    val curOnLongPress by androidx.compose.runtime.rememberUpdatedState(onLongPress)
    val curRepeat by androidx.compose.runtime.rememberUpdatedState(repeatOnHold)
    val pillScope = rememberCoroutineScope()
    var pressing by remember { mutableStateOf(false) }
    val active = selected || pressing

    Surface(
        shape = RoundedCornerShape(50),
        color = if (active) MaterialTheme.colorScheme.secondaryContainer else sheetCardColor(),
        contentColor = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(88.dp)
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressing = true
                    var slopped = false
                    var longTriggered = false
                    val holdJob = if (curRepeat || curOnLongPress != null) {
                        pillScope.launch {
                            kotlinx.coroutines.delay(350)
                            if (!slopped) {
                                longTriggered = true
                                val lp = curOnLongPress
                                if (lp != null) {
                                    lp()
                                } else if (curRepeat) {
                                    curOnClick()
                                    while (true) {
                                        kotlinx.coroutines.delay(100)
                                        curOnClick()
                                    }
                                }
                            }
                        }
                    } else null
                    try {
                        while (true) {
                            val ev = awaitPointerEvent()
                            val pressed = ev.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            val ch = pressed[0]
                            if (ch.isConsumed || (ch.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                slopped = true
                                holdJob?.cancel()
                                break
                            }
                        }
                    } finally {
                        holdJob?.cancel()
                        pressing = false
                    }
                    if (!slopped && !longTriggered) curOnClick()
                }
            },
    ) {
        Row(
            Modifier.padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) { leadingIcon(); Spacer(Modifier.width(3.dp)) }
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalTextStyle provides MaterialTheme.typography.labelLarge) { label() }
        }
    }
}

/** 菜单最上面那排圆形按钮。 */
@Composable
private fun RoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, enabled = enabled, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.size(46.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f))
        }
    }
}

/** 标签页切换页：上面“新建标签页”，下面两列卡片（标题 + 关闭 + 页面缩略图），当前标签页边框加粗。 */
@Composable
private fun ColumnScope.TabSwitcher(
    tabs: List<BrowserTab>, activeId: String, thumbs: Map<String, Bitmap>,
    onNew: () -> Unit, onSelect: (BrowserTab) -> Unit, onClose: (BrowserTab) -> Unit, onDismiss: () -> Unit,
    onDuplicate: (BrowserTab) -> Unit, onPin: (BrowserTab) -> Unit, onCloseOthers: (BrowserTab) -> Unit,
    onCopyUrl: (BrowserTab) -> Unit, onShare: (BrowserTab) -> Unit, onExternal: (BrowserTab) -> Unit,
    mutedSites: Set<String>, onMute: (BrowserTab) -> Unit,
) {
    Column(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onNew, modifier = Modifier.height(42.dp), contentPadding = PaddingValues(start = 14.dp, end = 18.dp)) {
                Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr("新建标签页"), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.weight(1f))
            Text(tr("{0} 个标签页", tabs.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, tr("关闭")) }
        }
        if (tabs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(tr("还没有标签页"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(2), modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(tabs.size, key = { tabs[it].id }) { i ->
                val tab = tabs[i]
                val cur = tab.id == activeId
                // 左滑或右滑关闭：卡片跟着手指走、渐渐变淡，超过卡片宽度的 40% 松手就滑走关闭，否则弹回
                val dx = remember(tab.id) { androidx.compose.animation.core.Animatable(0f) }
                val swipeScope = rememberCoroutineScope()
                var cardW by remember { mutableIntStateOf(1) }
                var menu by remember(tab.id) { mutableStateOf(false) }
                val tabSite = siteOf(tab.url)
                val muted = tabSite.isNotBlank() && tabSite in mutedSites
                val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                Box {
                Surface(shape = RoundedCornerShape(20.dp), color = sheetCardColor(),
                    border = BorderStroke(if (cur) 2.dp else 1.dp, if (cur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.onSizeChanged { cardW = it.width.coerceAtLeast(1) }
                        .graphicsLayer {
                            translationX = dx.value
                            alpha = (1f - kotlin.math.abs(dx.value) / cardW).coerceIn(0.2f, 1f)
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .combinedClickable(onClick = { onSelect(tab) }, onLongClick = {
                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); menu = true
                        })
                        .pointerInput(tab.id, tab.pinned) {
                            if (tab.pinned) return@pointerInput // 固定的标签页不能滑动关闭
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    swipeScope.launch {
                                        if (kotlin.math.abs(dx.value) > cardW * 0.4f) {
                                            dx.animateTo(if (dx.value > 0) cardW * 1.2f else -cardW * 1.2f, androidx.compose.animation.core.tween(160))
                                            onClose(tab)
                                        } else dx.animateTo(0f, androidx.compose.animation.core.spring())
                                    }
                                },
                                onDragCancel = { swipeScope.launch { dx.animateTo(0f) } },
                            ) { change, amount -> change.consume(); swipeScope.launch { dx.snapTo(dx.value + amount) } }
                        }) {
                    Column {
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (tab.pinned) Icons.Rounded.PushPin else Icons.Rounded.Language, null, Modifier.size(16.dp),
                                tint = if (tab.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Text(if (tab.url.isBlank()) tr("新标签页") else tab.title.ifBlank { tab.url }, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (muted) Icon(Icons.AutoMirrored.Rounded.VolumeOff, tr("已静音"), Modifier.padding(start = 4.dp).size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            IconButton(onClick = { onClose(tab) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, tr("关闭标签页"), Modifier.size(16.dp))
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(190.dp).padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                            .clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow),
                            contentAlignment = Alignment.Center) {
                            val th = thumbs[tab.id]
                            if (th != null) Image(th.asImageBitmap(), null, Modifier.fillMaxSize(),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop, alignment = Alignment.TopCenter)
                            else if (tab.url.isBlank()) Icon(Icons.Rounded.Home, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.outline)
                            else Text(runCatching { android.net.Uri.parse(tab.url).host ?: tab.url }.getOrElse { tab.url },
                                Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                    val hasUrl = tab.url.isNotBlank()
                    if (hasUrl) {
                        DropdownMenuItem(text = { Text(tr("复制网址")) }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                            onClick = { menu = false; onCopyUrl(tab) })
                        DropdownMenuItem(text = { Text(tr("分享")) }, leadingIcon = { Icon(Icons.Rounded.Share, null) },
                            onClick = { menu = false; onShare(tab) })
                        DropdownMenuItem(text = { Text(tr("在外部浏览器打开")) }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null) },
                            onClick = { menu = false; onExternal(tab) })
                    }
                    DropdownMenuItem(text = { Text(tr("复制标签页")) }, leadingIcon = { Icon(Icons.Rounded.FileCopy, null) },
                        onClick = { menu = false; onDuplicate(tab) })
                    DropdownMenuItem(text = { Text(if (tab.pinned) tr("取消固定") else tr("固定标签页")) }, leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                        onClick = { menu = false; onPin(tab) })
                    if (hasUrl && tabSite.isNotBlank()) DropdownMenuItem(
                        text = { Text(if (muted) tr("取消网站静音") else tr("将此网站静音")) },
                        leadingIcon = { Icon(if (muted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff, null) },
                        onClick = { menu = false; onMute(tab) })
                    if (tabs.size > 1) DropdownMenuItem(text = { Text(tr("关闭其他标签页")) }, leadingIcon = { Icon(Icons.Rounded.ClearAll, null) },
                        onClick = { menu = false; onCloseOthers(tab) })
                    DropdownMenuItem(text = { Text(tr("关闭标签页")) }, leadingIcon = { Icon(Icons.Rounded.Close, null) },
                        onClick = { menu = false; onClose(tab) })
                }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun BrowserSyncHome(
    quickLinks: List<String>,
    syncing: Boolean,
    onOpen: (String) -> Unit,
    onCloseTab: (BrowserTab) -> Unit,
    onRemoveLink: (String) -> Unit = {},
    onCopyLink: (String) -> Unit = {},
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (quickLinks.isNotEmpty()) {
            SectionLabel(tr("当前对话中的链接"))
            CardGroup {
                quickLinks.forEachIndexed { i, u ->
                    if (i > 0) CardDivider()
                    // 点开；长按弹出“复制链接 / 删除”
                    var menu by remember(u) { mutableStateOf(false) }
                    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                    Box {
                        Row(Modifier.fillMaxWidth()
                            .combinedClickable(onClick = { onOpen(u) }, onLongClick = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); menu = true
                            })
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Link, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(14.dp))
                            Text(u, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                            DropdownMenuItem(text = { Text(tr("复制链接")) }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                onClick = { menu = false; onCopyLink(u) })
                            DropdownMenuItem(text = { Text(tr("删除"), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { menu = false; onRemoveLink(u) })
                        }
                    }
                }
            }
        }
    }
}

/** 网页里点的“在 App 中打开”链接：交给手机上对应的 App；没装就走网页提供的备用网址，再不行提示。 */
private fun openAppLink(ctx: android.content.Context, url: String, onToast: (String) -> Unit, onFallback: (String) -> Unit) {
    val intent = runCatching {
        if (url.startsWith("intent:")) android.content.Intent.parseUri(url, android.content.Intent.URI_INTENT_SCHEME)
        else android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
    }.getOrNull() ?: return
    // 安全：网页不能指定具体组件，只能像普通链接一样交给系统选 App
    intent.addCategory(android.content.Intent.CATEGORY_BROWSABLE)
    intent.component = null
    intent.selector = null
    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        ctx.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        val fb = intent.getStringExtra("browser_fallback_url")
        if (fb != null && (fb.startsWith("https://") || fb.startsWith("http://"))) onFallback(fb)
        else onToast("没有可以打开这个链接的应用")
    } catch (_: SecurityException) {
        onToast("没有可以打开这个链接的应用")
    }
}

/** 取出页面上要翻译的文字（跳过脚本、样式、代码），节点存在 window.__agr 里；已翻过的取原文。返回 JSON 数组。 */
/** 网址的网站名（去掉 www.），静音按它记 */
private fun siteOf(u: String?) = runCatching { android.net.Uri.parse(u ?: "").host.orEmpty().removePrefix("www.") }.getOrDefault("")

/** WebView 上记“这个页面是否被我们静音过”的 tag key（取消静音时只在静音过的页面上跑脚本） */
private const val R_MUTE_TAG = 0x7A6E0001

/**
 * 网站静音：把页面里的视频、音频设成静音，之后新出现的、开始播放的也一样。
 * 只恢复被我们静音的那些（网页自己静音播放的视频不会被打开声音）。
 */
private const val MUTE_JS = """function(on){window.__agMuted=on;var f=function(e){try{if(on){if(!e.muted){e.muted=true;e.__agm=1;}}else if(e.__agm){e.muted=false;e.__agm=0;}}catch(_){}};document.querySelectorAll('video,audio').forEach(f);if(!window.__agMuteHook){window.__agMuteHook=1;document.addEventListener('play',function(e){var t=e.target;if(window.__agMuted&&t&&!t.muted&&'muted' in t){t.muted=true;t.__agm=1;}},true);new MutationObserver(function(){if(window.__agMuted)document.querySelectorAll('video,audio').forEach(function(e){if(!e.muted){e.muted=true;e.__agm=1;}});}).observe(document,{childList:true,subtree:true});}}"""

private const val PAGE_TEXT_JS = """(function(){var w=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT,{acceptNode:function(n){var p=n.parentElement;if(!p)return 2;var t=p.tagName;if(t==='SCRIPT'||t==='STYLE'||t==='NOSCRIPT'||t==='CODE'||t==='PRE'||t==='TEXTAREA')return 2;var v=n.__o!=null?n.__o:n.nodeValue;if(!v||v.trim().length<2)return 2;return 1;}});var a=[],n;window.__agr=[];while((n=w.nextNode())&&a.length<3000){window.__agr.push(n);a.push((n.__o!=null?n.__o:n.nodeValue).trim());}return JSON.stringify(a);})()"""

/** 按“原文 → 译文”换上译文（原文存在节点的 __o 上，保留前后空白）。 */
private const val APPLY_TEXT_JS = """function(m){var ns=window.__agr||[];for(var i=0;i<ns.length;i++){var n=ns[i];var v=n.__o!=null?n.__o:n.nodeValue;var tr=m[v.trim()];if(!tr)continue;if(n.__o==null)n.__o=v;var a=v.match(/^\s*/)[0],b=v.match(/\s*$/)[0];n.nodeValue=a+tr+b;}}"""

/** 换回原文。 */
private const val RESTORE_TEXT_JS = """(function(){var ns=window.__agr||[];for(var i=0;i<ns.length;i++){var n=ns[i];if(n.__o!=null){n.nodeValue=n.__o;n.__o=null;}}})()"""

/** 网页声明的语言 + 一段正文，用来判断要不要问“翻译网页吗？”。 */
private const val LANG_SAMPLE_JS = """(function(){var b=document.body;return JSON.stringify([document.documentElement.lang||'',(b&&b.innerText||'').slice(0,2500)]);})()"""

/**
 * 网页的大部分文字是不是“不是当前界面语言”：按文字的书写系统数（汉字、假名、韩文、西里尔字母、拉丁字母），
 * 界面语言用的那种文字不到一半才算外语；都是拉丁字母（比如英文界面看法语页面）时再看网页自己声明的语言。
 * 返回 (是否外语, 猜的语言代码)。
 */
private fun mostlyForeign(sample: String, declared: String, app: String): Pair<Boolean, String> {
    var han = 0; var kana = 0; var hangul = 0; var cyr = 0; var latin = 0
    for (ch in sample) {
        when {
            ch in '\u4e00'..'\u9fff' -> han++
            ch in '\u3040'..'\u30ff' -> kana++
            ch in '\uac00'..'\ud7af' -> hangul++
            ch in '\u0400'..'\u04ff' -> cyr++
            ch.isLetter() && ch.code < 0x250 -> latin++
        }
    }
    val total = han + kana + hangul + cyr + latin
    if (total < 60) return false to "" // 字太少，不问
    val guessed = when (maxOf(han, kana, hangul, cyr, latin)) {
        hangul -> "ko"; cyr -> "ru"; latin -> "en"
        else -> if (kana > total / 10) "ja" else "zh"
    }
    val appBase = app.lowercase().substringBefore('-')
    val mine = when (appBase) {
        "zh" -> if (kana > total / 10) 0 else han          // 假名多就是日文
        "ja" -> han + kana
        "ko" -> hangul
        "ru" -> cyr
        else -> latin
    }
    if (mine * 2 >= total) {
        // 主要文字和界面语言同一种书写系统：只有拉丁字母的语言之间才需要看网页声明的语言
        val latinApp = appBase !in setOf("zh", "ja", "ko", "ru")
        return (latinApp && declared.isNotBlank() && declared != appBase) to declared
    }
    return true to guessed
}
