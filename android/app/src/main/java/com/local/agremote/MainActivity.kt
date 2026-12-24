package com.local.agremote

import androidx.compose.foundation.layout.fillMaxSize
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalFocusManager
import com.local.agremote.ui.AgAppTheme
import com.local.agremote.ui.ChatScreen
import com.local.agremote.ui.DrawerContent
import com.local.agremote.ui.SettingsScreen
import com.local.agremote.ui.SetupScreen

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    private companion object { const val LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK" }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        val askPerms = mutableListOf<String>()
        // 推送开着就要通知权限（Android 13+）
        if (Build.VERSION.SDK_INT >= 33 && vm.prefs.notify &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            askPerms += Manifest.permission.POST_NOTIFICATIONS
        }
        // Android 17+ 的“本地网络”权限：没有它，用局域网地址（192.168.x.x 等）连电脑会直接超时
        if (Build.VERSION.SDK_INT >= 37 && checkSelfPermission(LOCAL_NETWORK) != PackageManager.PERMISSION_GRANTED) {
            askPerms += LOCAL_NETWORK
        }
        if (askPerms.isNotEmpty()) requestPermissions(askPerms.toTypedArray(), 1)
        setContent {
            val themeCfg by vm.theme.collectAsState()
            val langCode by vm.language.collectAsState()
            val resolvedLang = com.local.agremote.ui.resolveAppLang(langCode)
            com.local.agremote.ui.I18n.currentLang = resolvedLang
            androidx.compose.runtime.CompositionLocalProvider(
                com.local.agremote.ui.LocalAppLang provides resolvedLang,
                com.local.agremote.ui.LocalToastVm provides vm,
            ) {
                AgAppTheme(themeCfg) {
                    Box(androidx.compose.ui.Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                        Root(vm)
                        com.local.agremote.ui.UndoBar(vm, androidx.compose.ui.Modifier.align(androidx.compose.ui.Alignment.BottomCenter))
                        com.local.agremote.ui.UpdateDialog(vm)
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart(); AppState.foreground = true; vm.start(); WatchService.start(this)
        if (AppLock.check(this, vm.prefs)) { window.decorView.alpha = 0f; LockActivity.show(this) } // 先藏起来，免得闪一下内容
        else AppLock.onEnter()
    }
    override fun onResume() {
        super.onResume()
        if (!AppLock.check(this, vm.prefs)) window.decorView.alpha = 1f
    }
    override fun onPause() {
        super.onPause()
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(!vm.prefs.appLock) // 开了应用锁，最近任务里不显示画面
    }
    override fun onStop() { super.onStop(); AppState.foreground = false; AppLock.onLeave(); vm.stop() }

    /** 点通知打开对应的对话，或处理系统分享进来的文件与文字。 */
    private fun handleIntent(i: Intent?) {
        if (i == null) return
        i.getStringExtra(WatchService.EXTRA_CONV)?.let { vm.openChatFromNotification(it) }
        i.removeExtra(WatchService.EXTRA_CONV)

        val action = i.action
        if (action == Intent.ACTION_SEND || action == Intent.ACTION_SEND_MULTIPLE) {
            var uris = when (action) {
                Intent.ACTION_SEND -> {
                    val u = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        i.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        i.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
                    }
                    listOfNotNull(u)
                }
                Intent.ACTION_SEND_MULTIPLE -> {
                    val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        i.getParcelableArrayListExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        i.getParcelableArrayListExtra<android.net.Uri>(Intent.EXTRA_STREAM)
                    }
                    list?.filterNotNull().orEmpty()
                }
                else -> emptyList()
            }
            if (uris.isEmpty()) {
                i.clipData?.let { cd ->
                    uris = (0 until cd.itemCount).mapNotNull { idx -> cd.getItemAt(idx).uri }
                }
            }
            val subject = i.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString().orEmpty()
            val body = i.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
            val text = listOf(subject, body).filter { it.isNotBlank() }.joinToString("\n")
            if (uris.isNotEmpty() || text.isNotBlank()) {
                vm.receiveShare(uris, text)
            }
            i.removeExtra(Intent.EXTRA_STREAM)
            i.removeExtra(Intent.EXTRA_TEXT)
            i.removeExtra(Intent.EXTRA_SUBJECT)
            i.clipData = null
            i.action = null
        }
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); handleIntent(intent) }
}

@Composable
private fun Root(vm: AppViewModel) {
    val paired by vm.paired.collectAsState()
    if (!paired) {
        SetupScreen(vm)
        return
    }
    // 当前页面：chat / settings / automations / customizations
    var screen by rememberSaveable { mutableStateOf("chat") }
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.goChat.collect { screen = "chat" } } // 点通知：回到对话页
    var showPalette by rememberSaveable { mutableStateOf(false) }
    var showOverview by rememberSaveable { mutableStateOf(false) }
    var usageSheet by remember { mutableStateOf(false) }
    var renameConv by remember { mutableStateOf<com.local.agremote.Conversation?>(null) }
    val settings = screen != "chat"
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val browserOpen by vm.browserOpen.collectAsState()
    val browserExplicitUrl by vm.browserExplicitUrl.collectAsState()
    val chatState by vm.chat.collectAsState()
    val parentStack by vm.parentStack.collectAsState()
    // 侧边栏一打开（点按钮或右滑）就收起键盘
    LaunchedEffect(drawer.targetValue) { if (drawer.targetValue == DrawerValue.Open) focusManager.clearFocus(force = true) }

    BackHandler(enabled = drawer.isOpen && !settings) { scope.launch { drawer.close() } }
    BackHandler(enabled = settings) { screen = "chat" }
    BackHandler(enabled = !settings && !drawer.isOpen && (parentStack.isNotEmpty() || chatState.conv?.isSubagent == true)) {
        vm.backToParent { showOverview = true }
    }

    val secondaryTransition = updateTransition(targetState = screen.takeIf { it != "chat" }, label = "secondaryNav")
    // 等二级页面完全滑入盖住抽屉后再静默收起抽屉，避免抽屉关闭动画与页面切换打架闪烁
    LaunchedEffect(secondaryTransition.currentState, secondaryTransition.targetState) {
        if (secondaryTransition.currentState != null && secondaryTransition.currentState == secondaryTransition.targetState && drawer.isOpen) {
            drawer.snapTo(DrawerValue.Closed)
        }
    }

    Box(androidx.compose.ui.Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawer,
            gesturesEnabled = !settings,
            drawerContent = {
                DrawerContent(
                    vm,
                    onClose = { scope.launch { drawer.close() } },
                    onOpen = { screen = it },
                )
            },
        ) {
            ChatScreen(
                vm,
                onMenu = { scope.launch { drawer.open() } },
                showOverview = showOverview,
                onShowOverview = { showOverview = it },
                onCommandPalette = { showPalette = true },
                onOpenCustomizations = { screen = "customizations" },
                onOpenUsage = { usageSheet = true },
                mainView = true,
            )
            if (usageSheet) com.local.agremote.ui.UsageSheet(vm) { usageSheet = false }
        }

        secondaryTransition.AnimatedContent(
            modifier = androidx.compose.ui.Modifier.fillMaxSize(),
            transitionSpec = {
                val enterSpec = tween<IntOffset>(280, easing = FastOutSlowInEasing)
                val exitSpec = tween<IntOffset>(260, easing = FastOutSlowInEasing)
                when {
                    targetState != null && initialState == null ->
                        (slideInHorizontally(enterSpec) { it } togetherWith ExitTransition.None)
                            .using(null)
                            .apply { targetContentZIndex = 1f }
                    targetState == null && initialState != null ->
                        (EnterTransition.None togetherWith slideOutHorizontally(exitSpec) { it })
                            .using(null)
                            .apply { targetContentZIndex = -1f }
                    else ->
                        (fadeIn(tween(180)) togetherWith fadeOut(tween(180))).using(null)
                }
            },
        ) { s ->
            if (s != null) {
                Surface(androidx.compose.ui.Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                    when (s) {
                        "recents" -> com.local.agremote.ui.RecentsScreen(vm, onBack = { screen = "chat" }, onOpenChat = { screen = "chat" })
                        "settings" -> SettingsScreen(vm, onBack = { screen = "chat" })
                        "usage" -> SettingsScreen(vm, onBack = { screen = "chat" }, startPage = "usage")
                        "hosts" -> SettingsScreen(vm, onBack = { screen = "chat" }, startPage = "hosts")
                        "automations" -> com.local.agremote.ui.AutomationsScreen(vm, onBack = { screen = "chat" }, onOpenChat = { id -> vm.openChat(id); screen = "chat" })
                        "customizations" -> com.local.agremote.ui.CustomizationsScreen(vm, onBack = { screen = "chat" })
                        "projects" -> com.local.agremote.ui.ProjectsScreen(vm, onBack = { screen = "chat" }, onOpenChat = { screen = "chat" }, onEditProject = { screen = "project:$it" })
                        else -> if (s.startsWith("project:")) com.local.agremote.ui.ProjectSettingsScreen(vm, projectId = s.removePrefix("project:"), onBack = { screen = "chat" })
                    }
                }
            } else {
                Box(androidx.compose.ui.Modifier.fillMaxSize())
            }
        }
        var browserMounted by remember { mutableStateOf(false) }
        LaunchedEffect(browserOpen) { if (browserOpen) browserMounted = true }
        if (browserMounted) {
            com.local.agremote.ui.BrowserDialog(
                vm = vm,
                chatId = chatState.id ?: "",
                explicitUrl = browserExplicitUrl,
                quickLinks = com.local.agremote.ui.extractConversationUrls(chatState.steps),
                visible = browserOpen,
                onClose = { vm.closeBrowser() },
            )
        }
    }

    if (showPalette) {
        com.local.agremote.ui.CommandPaletteDialog(
            vm = vm,
            onDismiss = { showPalette = false },
            onNavigate = { screen = it },
            onOpenOverview = { showOverview = true },
            onToggleSidebar = { scope.launch { if (drawer.isOpen) drawer.close() else drawer.open() } },
            onRenameConv = { renameConv = it },
        )
    }

    renameConv?.let { c ->
        var titleText by remember(c.id) { mutableStateOf(c.title) }
        com.local.agremote.ui.AppAlertDialog(
            onDismissRequest = { renameConv = null },
            title = { androidx.compose.material3.Text(com.local.agremote.ui.tr("重命名")) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = { vm.rename(c.id, titleText.trim()); renameConv = null },
                    enabled = titleText.isNotBlank(),
                ) { androidx.compose.material3.Text(com.local.agremote.ui.tr("保存")) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { renameConv = null }) {
                    androidx.compose.material3.Text(com.local.agremote.ui.tr("取消"))
                }
            },
        )
    }

    val pendingLink by vm.pendingLinkUrl.collectAsState()
    pendingLink?.let { url ->
        var chosenMode by remember(url) { mutableStateOf("system") }
        var rememberChoice by remember(url) { mutableStateOf(false) }
        com.local.agremote.ui.AppAlertDialog(
            onDismissRequest = { vm.dismissPendingLink() },
            title = { androidx.compose.material3.Text(com.local.agremote.ui.tr("是否打开链接")) },
            text = {
                androidx.compose.foundation.layout.Column(
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                ) {
                    androidx.compose.material3.Text(
                        url,
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(4.dp))
                    listOf(
                        "system" to com.local.agremote.ui.tr("通过默认浏览器"),
                        "builtin" to com.local.agremote.ui.tr("通过内置浏览器"),
                        "chooser" to com.local.agremote.ui.tr("选择打开应用"),
                    ).forEach { (mode, label) ->
                        val sel = chosenMode == mode
                        androidx.compose.foundation.layout.Row(
                            androidx.compose.ui.Modifier
                                .fillMaxWidth()
                                .clickable { chosenMode = mode }
                                .padding(vertical = 4.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            androidx.compose.material3.RadioButton(
                                selected = sel,
                                onClick = { chosenMode = mode },
                            )
                            androidx.compose.material3.Text(
                                label,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                    androidx.compose.foundation.layout.Row(
                        androidx.compose.ui.Modifier
                            .fillMaxWidth()
                            .clickable { rememberChoice = !rememberChoice }
                            .padding(top = 4.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = rememberChoice,
                            onCheckedChange = { rememberChoice = it },
                        )
                        androidx.compose.material3.Text(
                            com.local.agremote.ui.tr("记住本次决定"),
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = { vm.confirmOpenLink(url, chosenMode, rememberChoice) },
                ) {
                    androidx.compose.material3.Text(com.local.agremote.ui.tr("确认"))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    onClick = { vm.dismissPendingLink() },
                ) {
                    androidx.compose.material3.Text(com.local.agremote.ui.tr("取消"))
                }
            },
        )
    }

    com.local.agremote.ui.ShareDialog(vm) {
        showPalette = false
        showOverview = false
        scope.launch { if (drawer.isOpen) drawer.close() }
    }
}
