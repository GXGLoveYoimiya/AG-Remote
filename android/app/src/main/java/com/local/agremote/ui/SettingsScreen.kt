package com.local.agremote.ui

import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.rounded.Person
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.local.agremote.SavedHost
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.imePadding
import com.local.agremote.AppViewModel
import com.local.agremote.Conversation
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.automirrored.rounded.Logout

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit, startPage: String = "main") {
    val account by vm.account.collectAsState()
    val list by vm.list.collectAsState()
    val link by vm.link.collectAsState()
    val themeCfg by vm.theme.collectAsState()
    val langCode by vm.language.collectAsState()
    val linkMode by vm.linkOpenMode.collectAsState()
    val hosts by vm.hosts.collectAsState()
    val activeHostId by vm.activeHostId.collectAsState()
    val currentLang = LocalAppLang.current
    var addingHost by remember { mutableStateOf(false) }
    var editingHost by remember { mutableStateOf<SavedHost?>(null) }
    val scope = rememberCoroutineScope()
    val archived = list.filter { it.archived }
    LaunchedEffect(Unit) { vm.loadAccount(); vm.loadAvatar() }

    // 一级页面是分组列表（参照 Claude 移动端），具体设置都放在二级页面里
    var page by rememberSaveable { mutableStateOf(startPage) }
    var confirmUnpair by remember { mutableStateOf(false) }
    val voiceCfg by vm.voiceCfg.collectAsState()
    val sandboxAvailable by vm.sandboxAvailable.collectAsState()
    val sandboxMode by vm.sandboxMode.collectAsState()
    val autoExecPolicy by vm.autoExecPolicy.collectAsState()
    androidx.activity.compose.BackHandler(enabled = page != startPage) { page = startPage }
    val linkModes = listOf(
        "ask" to tr("每次询问"),
        "system" to tr("通过默认浏览器"),
        "builtin" to tr("通过内置浏览器"),
        "chooser" to tr("选择打开应用"),
    )
    val activeHost = hosts.find { it.id == activeHostId }
    val title = when (page) {
        "usage" -> tr("用量"); "language" -> tr("语言"); "archived" -> tr("已归档的对话"); "hosts" -> tr("连接的电脑"); "voice" -> tr("实时语音")
        "notify" -> tr("消息推送"); "link" -> tr("链接打开方式"); "sandbox" -> tr("沙盒模式"); "theme" -> tr("主题风格与配色"); "font" -> tr("字体"); "about" -> tr("关于"); else -> tr("设置")
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.surface, topBar = {
        AppTopBar(title, onBack = { if (page == startPage) onBack() else page = startPage }) {
            if (page == "usage") IconButton(onClick = { vm.loadAccount() }) { Icon(Icons.Rounded.Refresh, tr("刷新")) }
        }
    }) { pad ->
        val startListState = androidx.compose.foundation.lazy.rememberLazyListState()
        // 进出二级页面：左右滑动过渡
        androidx.compose.animation.AnimatedContent(page, Modifier.padding(pad).fillMaxSize(), transitionSpec = {
            val fwd = targetState != startPage
            val spec = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)
            (androidx.compose.animation.slideInHorizontally(spec) { w -> if (fwd) w else -w / 3 } +
                androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(300))) togetherWith
                (androidx.compose.animation.slideOutHorizontally(spec) { w -> if (fwd) -w / 3 else w } +
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(300)))
        }, label = "settingsPage") { shownPage ->
        // 一级页面的滚动位置放在外面保存：从二级页面返回时回到进入前的位置，而不是回到顶部
        val pageListState = if (shownPage == startPage) startListState else androidx.compose.foundation.lazy.rememberLazyListState()
        LazyColumn(Modifier.fillMaxSize().imePadding(), state = pageListState, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (shownPage) {
                "main" -> {
                    // 顶部：Antigravity 账户 + 套餐
                    item {
                        Surface(color = sheetCardColor(), shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                val av by vm.avatar.collectAsState()
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(40.dp)) {
                                    val b = av
                                    if (b != null) androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.fillMaxSize(),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                                    else Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Person, null) }
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(account?.name?.ifBlank { null } ?: "Antigravity", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                shortPlan(account?.plan).takeIf { it.isNotBlank() }?.let { plan ->
                                    Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(50)) {
                                        Text(plan, Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    item { SectionLabel(tr("账户")) }
                    item {
                        CardGroup {
                            ListRow(tr("用量"), Icons.Rounded.DataUsage, value = shortPlan(account?.plan)) { page = "usage" }
                            CardDivider()
                            ListRow(tr("已归档的对话"), Icons.Rounded.Archive, value = "${archived.size}") { page = "archived" }
                        }
                    }
                    item { SectionLabel(tr("应用")) }
                    item {
                        CardGroup {
                            ListRow(tr("连接的电脑"), Icons.Rounded.Computer,
                                value = activeHost?.name?.ifBlank { activeHost.host } ?: "${vm.prefs.host}:${vm.prefs.port}") { page = "hosts" }
                            CardDivider()
                            ListRow(tr("实时语音"), Icons.Rounded.GraphicEq,
                                value = if (voiceCfg.available) voiceCfg.settings.name else tr("不可用")) { page = "voice" }
                            CardDivider()
                            ListRow(tr("消息推送"), Icons.Rounded.Notifications, value = if (vm.prefs.notify) tr("开") else tr("关")) { page = "notify" }
                            CardDivider()
                            ListRow(tr("链接打开方式"), Icons.Rounded.Link, value = linkModes.find { it.first == linkMode }?.second) { page = "link" }
                            CardDivider()
                            val sandboxSummary = when {
                                !sandboxAvailable -> tr("不支持")
                                sandboxMode == true -> tr("已开启")
                                sandboxMode == false -> tr("已关闭")
                                else -> tr("跟随全局")
                            }
                            ListRow(tr("沙盒模式"), Icons.Rounded.Security, value = sandboxSummary) { page = "sandbox" }
                            CardDivider()
                            val ctx = androidx.compose.ui.platform.LocalContext.current
                            var lock by remember { mutableStateOf(vm.prefs.appLock) }
                            ListRow(tr("应用锁"), Icons.Rounded.Lock, desc = tr("离开超过 1 分钟后，再打开要验证指纹或锁屏密码"),
                                end = RowEnd.Toggle(lock) {
                                    if (it && !com.local.agremote.AppLock.deviceSecure(ctx)) vm.showToast("请先在系统设置里设好锁屏密码")
                                    else { com.local.agremote.AppLock.unlock(); lock = it; vm.prefs.appLock = it }
                                })
                        }
                    }
                    item { SectionLabel(tr("对话")) }
                    item {
                        CardGroup {
                            var files by remember { mutableStateOf(vm.prefs.mentionFiles) }
                            ListRow(tr("@ 提及文件"), Icons.Rounded.AlternateEmail, desc = tr("输入 @ 时可以搜索并选择电脑上的文件"),
                                end = RowEnd.Toggle(files) { files = it; vm.prefs.mentionFiles = it })
                            CardDivider()
                            var full by remember { mutableStateOf(vm.prefs.fullDiff) }
                            ListRow(tr("显示完整改动"), Icons.Rounded.Difference, desc = tr("审查时逐行对比每个文件改动前后的内容"),
                                end = RowEnd.Toggle(full) { full = it; vm.prefs.fullDiff = it })
                        }
                    }
                    item { SectionLabel(tr("外观")) }
                    item {
                        CardGroup {
                            ColorModeRow(themeCfg.darkMode) { vm.updateTheme(themeCfg.copy(darkMode = it)) }
                            CardDivider()
                            ListRow(tr("主题风格与配色"), Icons.Rounded.Palette, value = when (themeCfg.style) {
                                "material" -> "Material You"; "miuix" -> "Miuix"; else -> tr("默认") }) { page = "theme" }
                            CardDivider()
                            ListRow(tr("字体"), Icons.Rounded.TextFields,
                                value = if (themeCfg.useCustomFont && themeCfg.fontName.isNotBlank()) themeCfg.fontName else tr("系统字体")) { page = "font" }
                            CardDivider()
                            ListRow(tr("语言"), Icons.Rounded.Language, value = appLanguageDisplayName(langCode, currentLang)) { page = "language" }
                        }
                    }
                    item {
                        CardGroup {
                            ListRow(tr("关于"), Icons.Outlined.Info, value = appVersionName()) { page = "about" }
                        }
                    }
                    item {
                        CardGroup {
                            ListRow(tr("取消配对"), Icons.AutoMirrored.Rounded.Logout, end = RowEnd.None,
                                titleColor = MaterialTheme.colorScheme.error) { confirmUnpair = true }
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }

                "usage" -> {
                    usageItems(vm, account)
                }

                "about" -> aboutItems(vm)

                "language" -> item {
                    // 语言选择：二级页面（不再用弹出面板），选中后返回上一级
                    CardGroup {
                        APP_LANGUAGES.forEachIndexed { idx, item ->
                            if (idx > 0) CardDivider(indent = false)
                            val selected = langCode == item.code
                            val label = if (item.code == "system") appLanguageDisplayName("system", currentLang) else item.label
                            Row(
                                Modifier.fillMaxWidth().clickable { vm.updateLanguage(item.code); page = startPage }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) accentText(MaterialTheme.colorScheme.primary) else MaterialTheme.colorScheme.onSurface)
                                if (selected) Icon(Icons.Rounded.Check, null, tint = iconInk())
                            }
                        }
                    }
                }

                "archived" -> {
                    item { LaunchedEffect(Unit) { vm.loadAllConversations() } } // 侧边栏只加载了前几十个，归档的可能在后面
                    if (archived.isEmpty()) item { Text(tr("没有归档的对话"), Modifier.padding(6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    else item {
                        CardGroup {
                            archived.forEachIndexed { i, c ->
                                if (i > 0) CardDivider(indent = false)
                                ArchivedRow(vm, c)
                            }
                        }
                    }
                }

                "voice" -> item { VoiceSettingsCard(vm) }
                "notify" -> item { NotifySettings(vm) }
                "theme" -> item { ThemeSettingsCard(themeCfg) { vm.updateTheme(it) } }
                "font" -> item { FontSettings(vm, themeCfg) }

                "link" -> item {
                    CardGroup {
                        linkModes.forEachIndexed { idx, (mode, label) ->
                            if (idx > 0) CardDivider(indent = false)
                            ListRow(label, end = RowEnd.Checked(linkMode == mode)) { vm.updateLinkOpenMode(mode) }
                        }
                    }
                }

                "sandbox" -> {
                    if (!sandboxAvailable) {
                        item {
                            CardBox {
                                Text(tr("当前电脑环境不支持终端沙盒"), style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    // 先说明这一页是干什么的
                    item {
                        Text(tr("开启后，agent 在你电脑上运行的终端命令会放在隔离环境里执行：只能访问工作目录，碰不到电脑上的其他文件和系统设置，可以防止误删文件或改坏系统。"), Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    item { SectionLabel(tr("沙盒模式")) }
                    item {
                        val disabledColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        val sbOptions = listOf(
                            null to tr("跟随全局"),
                            true to tr("已开启"),
                            false to tr("已关闭"),
                        )
                        val sbDesc = mapOf<Boolean?, String>(null to tr("使用电脑端 Antigravity 的全局设置"), true to tr("命令都在沙盒里运行"), false to tr("命令直接在电脑上运行，不做隔离"))
                        CardGroup {
                            sbOptions.forEachIndexed { idx, (opt, label) ->
                                if (idx > 0) CardDivider(indent = false)
                                val selected = if (sandboxAvailable) sandboxMode == opt else opt == false
                                ListRow(
                                    title = label,
                                    desc = sbDesc[opt],
                                    end = RowEnd.Checked(selected),
                                    titleColor = if (sandboxAvailable) MaterialTheme.colorScheme.onSurface else disabledColor,
                                    onClick = if (sandboxAvailable) ({ vm.setSandboxMode(opt) }) else null,
                                )
                            }
                        }
                    }
                    item { SectionLabel(tr("终端命令自动执行")) }
                    item {
                        Text(tr("agent 要运行终端命令时怎么处理"), Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    item {
                        val disabledColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        val execOptions = listOf(
                            Triple("CASCADE_COMMANDS_AUTO_EXECUTION_OFF", tr("需要确认"), false),
                            Triple("CASCADE_COMMANDS_AUTO_EXECUTION_PROCEED_IN_SANDBOX", tr("在沙盒中自动执行"), true),
                            Triple("CASCADE_COMMANDS_AUTO_EXECUTION_AUTO", tr("自动"), false),
                            Triple("CASCADE_COMMANDS_AUTO_EXECUTION_EAGER", tr("始终执行"), false),
                        )
                        val execDesc = mapOf(
                            "CASCADE_COMMANDS_AUTO_EXECUTION_OFF" to tr("每条命令都要你批准后才运行"),
                            "CASCADE_COMMANDS_AUTO_EXECUTION_PROCEED_IN_SANDBOX" to tr("不用批准，自动放进沙盒里运行"),
                            "CASCADE_COMMANDS_AUTO_EXECUTION_AUTO" to tr("由 agent 判断：安全的直接运行，有风险的等你批准"),
                            "CASCADE_COMMANDS_AUTO_EXECUTION_EAGER" to tr("不用批准，直接在电脑上运行"),
                        )
                        CardGroup {
                            execOptions.forEachIndexed { idx, (policy, label, needsSandbox) ->
                                if (idx > 0) CardDivider(indent = false)
                                val enabled = !needsSandbox || sandboxAvailable
                                ListRow(
                                    title = label,
                                    desc = if (!enabled) tr("当前电脑环境不支持终端沙盒") else execDesc[policy],
                                    end = RowEnd.Checked(autoExecPolicy == policy),
                                    titleColor = if (enabled) MaterialTheme.colorScheme.onSurface else disabledColor,
                                    onClick = if (enabled) ({ vm.setAutoExecPolicy(policy) }) else null,
                                )
                            }
                        }
                    }
                }

                "hosts" -> {
                    item { CardBox { LinkLine(link) } }
                    item { SectionLabel(tr("电脑")) }
                    item {
                        CardGroup {
                            hosts.forEachIndexed { idx, h ->
                                if (idx > 0) CardDivider()
                                val isActive = h.id == activeHostId
                                ListRow(h.name.ifBlank { h.host }, Icons.Rounded.Computer, desc = "${h.host}:${h.port}", end = RowEnd.Checked(isActive),
                                    trailing = {
                                        IconButton(onClick = { editingHost = h }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Rounded.Edit, tr("编辑设备"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { vm.removeHost(h.id) }, modifier = Modifier.size(36.dp)) {
                                            Icon(Icons.Rounded.Delete, tr("删除"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }) { if (!isActive) vm.switchHost(h.id) }
                            }
                            if (hosts.isEmpty()) ListRow("${vm.prefs.host}:${vm.prefs.port}", Icons.Rounded.Computer, end = RowEnd.Checked(true))
                        }
                    }
                    item { CardGroup { ListRow(tr("添加设备"), Icons.Rounded.Add) { addingHost = true } } }
                }
            }
        }
        }
    }

    if (confirmUnpair) {
        AppAlertDialog(
            onDismissRequest = { confirmUnpair = false },
            title = { Text(tr("取消配对")) },
            text = { Text(tr("断开和这台电脑的配对？之后需要重新输入配对码才能再连接。")) },
            confirmButton = { TextButton(onClick = { confirmUnpair = false; vm.unpair() }) { Text(tr("取消配对"), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmUnpair = false }) { Text(tr("取消")) } },
        )
    }

    if (addingHost) {
        var devName by remember { mutableStateOf("") }
        var devHost by remember { mutableStateOf("") }
        var devPort by remember { mutableStateOf("5100") }
        var devCode by remember { mutableStateOf("") }
        var devBusy by remember { mutableStateOf(false) }
        var devErr by remember { mutableStateOf<String?>(null) }
        AppAlertDialog(
            onDismissRequest = { if (!devBusy) addingHost = false },
            title = { Text(tr("添加设备")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(devName, { devName = it }, Modifier.fillMaxWidth(), label = { Text(tr("设备名称")) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(devHost, { devHost = it.trim() }, Modifier.weight(1f), label = { Text("IP") },
                            placeholder = { Text("100.x.x.x") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                        OutlinedTextField(devPort, { devPort = it.filter(Char::isDigit) }, Modifier.weight(0.5f), label = { Text("Port") },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                    OutlinedTextField(devCode, { devCode = it.filter(Char::isDigit).take(6) }, Modifier.fillMaxWidth(),
                        label = { Text(tr("配对码")) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                    devErr?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        devBusy = true; devErr = null
                        scope.launch {
                            val err = vm.pair(devHost, devPort.toIntOrNull() ?: 5100, devCode, devName)
                            devBusy = false
                            if (err == null) addingHost = false else devErr = err
                        }
                    },
                    enabled = !devBusy && devHost.isNotBlank() && devCode.length == 6,
                ) {
                    if (devBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp) else Text(tr("配对"))
                }
            },
            dismissButton = {
                TextButton(onClick = { addingHost = false }, enabled = !devBusy) { Text(tr("取消")) }
            },
        )
    }

    editingHost?.let { target ->
        var devName by remember(target.id) { mutableStateOf(target.name) }
        var devHost by remember(target.id) { mutableStateOf(target.host) }
        var devPort by remember(target.id) { mutableStateOf(target.port.toString()) }
        AppAlertDialog(
            onDismissRequest = { editingHost = null },
            title = { Text(tr("编辑设备")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(devName, { devName = it }, Modifier.fillMaxWidth(), label = { Text(tr("设备名称")) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(devHost, { devHost = it.trim() }, Modifier.weight(1f), label = { Text("IP") },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                        OutlinedTextField(devPort, { devPort = it.filter(Char::isDigit) }, Modifier.weight(0.5f), label = { Text("Port") },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.updateHost(target.id, devName, devHost, devPort.toIntOrNull() ?: 5100)
                        editingHost = null
                    },
                    enabled = devHost.isNotBlank(),
                ) { Text(tr("保存")) }
            },
            dismissButton = {
                TextButton(onClick = { editingHost = null }) { Text(tr("取消")) }
            },
        )
    }
}

/** 颜色模式：浅色 / 深色 / 跟随系统三个小预览块，直接点选。 */
@Composable
private fun ColorModeRow(mode: String, onPick: (String) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.DarkMode, null, Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(tr("颜色模式"), style = MaterialTheme.typography.bodyLarge)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("light" to tr("浅色"), "dark" to tr("深色"), "system" to tr("跟随系统")).forEach { (k, label) ->
                val sel = mode == k
                Column(Modifier.weight(1f).clickable { onPick(k) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    androidx.compose.foundation.Canvas(
                        Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(12.dp))
                            .border(if (sel) 2.dp else 1.dp, if (sel) accent else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    ) {
                        val light = Color(0xFFF8F7F5); val dark = Color(0xFF262624)
                        when (k) {
                            "light" -> drawRect(light)
                            "dark" -> drawRect(dark)
                            else -> {
                                drawRect(light)
                                val p = androidx.compose.ui.graphics.Path().apply { moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
                                drawPath(p, dark)
                            }
                        }
                        val line = if (k == "dark") Color(0xFF6B6A65) else Color(0xFFB9B8B3)
                        drawRoundRect(line, androidx.compose.ui.geometry.Offset(size.width * 0.14f, size.height * 0.22f),
                            androidx.compose.ui.geometry.Size(size.width * 0.42f, 4.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                        drawRoundRect(line, androidx.compose.ui.geometry.Offset(size.width * 0.14f, size.height * 0.36f),
                            androidx.compose.ui.geometry.Size(size.width * 0.28f, 4.dp.toPx()), androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
                        drawCircle(accent, 6.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width * 0.8f, size.height * 0.72f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(label, style = MaterialTheme.typography.labelMedium,
                        color = if (sel) accentText(accent) else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** 额度数字：有月度上限时显示“剩余 / 上限”。 */
private fun creditText(avail: Int, monthly: Int?) = if (monthly != null && monthly > 0) "$avail / $monthly" else "$avail"

@Composable
private fun ArchivedRow(vm: AppViewModel, c: Conversation) {
    var deleting by remember { mutableStateOf(false) }
    ListRow(c.title, desc = relTime(c.updated), end = RowEnd.None, trailing = {
        IconButton(onClick = { vm.setArchived(c.id, false) }, modifier = Modifier.size(40.dp)) { Icon(Icons.Rounded.Unarchive, tr("取消归档")) }
        IconButton(onClick = { deleting = true }, modifier = Modifier.size(40.dp)) { Icon(Icons.Rounded.Delete, tr("删除"), tint = MaterialTheme.colorScheme.error) }
    })
    if (deleting) DeleteDialog(c.title, onDismiss = { deleting = false }) { deleting = false; vm.delete(c.id) }
}


/** 消息推送：开关 + 系统设置入口 + 说明（和其他设置页同一套行样式）。 */
@Composable
private fun NotifySettings(vm: AppViewModel) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var on by remember { mutableStateOf(vm.prefs.notify) }
    val askPerm = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CardGroup {
            ListRow(tr("后台推送"), Icons.Rounded.Notifications, desc = tr("App 不在前台时，agent 完成或需要你确认会发通知"),
                end = RowEnd.Toggle(on) {
                    on = it; vm.prefs.notify = it
                    if (it) {
                        if (android.os.Build.VERSION.SDK_INT >= 33) askPerm.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        com.local.agremote.WatchService.start(ctx)
                    } else com.local.agremote.WatchService.stop(ctx)
                })
            CardDivider()
            ListRow(tr("打开应用设置"), Icons.Rounded.Settings) {
                runCatching {
                    ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.parse("package:" + ctx.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }
        // 具体推送哪些内容：直接在 App 里开关，不用进系统设置
        if (on) {
            var waiting by remember { mutableStateOf(vm.prefs.notifyWaiting) }
            var done by remember { mutableStateOf(vm.prefs.notifyDone) }
            SectionLabel(tr("通知内容"))
            CardGroup {
                ListRow(tr("需要你确认"), desc = tr("agent 停下来等你批准时提醒"),
                    end = RowEnd.Toggle(waiting) { waiting = it; vm.prefs.notifyWaiting = it })
                CardDivider(indent = false)
                ListRow(tr("agent 完成"), desc = tr("对话运行结束时推送最后的回复"),
                    end = RowEnd.Toggle(done) { done = it; vm.prefs.notifyDone = it })
                CardDivider(indent = false)
                var reply by remember { mutableStateOf(vm.prefs.notifyReply) }
                ListRow(tr("在通知里回复"), desc = tr("agent 完成的通知上可以直接输入回复"),
                    end = RowEnd.Toggle(reply) { reply = it; vm.prefs.notifyReply = it })
                CardDivider(indent = false)
                var hide by remember { mutableStateOf(vm.prefs.notifyPrivate) }
                ListRow(tr("锁屏时隐藏内容"), desc = tr("锁屏上的通知不显示对话标题和回复内容"),
                    end = RowEnd.Toggle(hide) { hide = it; vm.prefs.notifyPrivate = it })
                CardDivider(indent = false)
                ListRow(tr("后台连接"), desc = tr("保持和电脑连接的常驻通知，点此在系统设置里隐藏")) {
                    runCatching {
                        ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                            .putExtra(android.provider.Settings.EXTRA_CHANNEL_ID, com.local.agremote.WatchService.CH_SERVICE)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }
        Text(tr("为了锁屏后也能收到，请在系统设置里把本 App 的省电策略设为“无限制”，并允许自启动。"), Modifier.padding(horizontal = 6.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private const val REPO = "https://github.com/GXGLoveYoimiya/AG-Remote"

/** 本机安装的版本号（versionName） */
@Composable
private fun appVersionName(): String {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    return remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty() }
}

/** 关于页（照作者其他软件的关于页）：顶部自动检查更新开关和检查更新，下面是软件信息、项目主页、问题反馈、作者、博客、捐赠、开源许可。 */
private fun androidx.compose.foundation.lazy.LazyListScope.aboutItems(vm: AppViewModel) {
    item {
        val status by vm.updateStatus.collectAsState()
        val ver = appVersionName()
        CardGroup {
            var auto by remember { mutableStateOf(vm.prefs.autoUpdateCheck) }
            ListRow(tr("自动检查更新"), Icons.Rounded.Update, desc = tr("打开应用时检查有没有新版本"),
                end = RowEnd.Toggle(auto) { auto = it; vm.prefs.autoUpdateCheck = it })
            CardDivider()
            ListRow(
                if (status == "available") tr("发现新版本 {0}").replace("{0}", vm.latestUpdateVersion) else tr("检查更新"),
                Icons.Rounded.SystemUpdate,
                desc = when (status) {
                    "checking" -> tr("正在检查更新…")
                    "latest" -> tr("已是最新版本")
                    "failed" -> tr("检查更新失败")
                    "available" -> tr("点击查看更新说明")
                    else -> tr("当前版本 {0}").replace("{0}", ver)
                },
                end = if (status == "checking") RowEnd.None else RowEnd.Chevron,
                trailing = if (status == "checking") ({
                    androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }) else null,
                onClick = {
                    when (status) {
                        "checking" -> {}
                        "available" -> vm.reopenUpdate()
                        else -> vm.checkUpdate(manual = true)
                    }
                },
            )
        }
    }
    item { SectionLabel(tr("关于")) }
    item {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val ver = appVersionName()
        val icon = remember {
            runCatching {
                val d = ctx.packageManager.getApplicationIcon(ctx.packageName)
                val px = (48 * ctx.resources.displayMetrics.density).toInt()
                val bmp = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
                d.setBounds(0, 0, px, px); d.draw(android.graphics.Canvas(bmp))
                bmp.asImageBitmap()
            }.getOrNull()
        }
        val label = remember { ctx.applicationInfo.loadLabel(ctx.packageManager).toString() }
        CardGroup {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) androidx.compose.foundation.Image(icon, null, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.titleMedium)
                    Text(tr("版本") + " " + ver, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // 说明文字直接显示链接（去掉 https://）
            listOf(
                Triple(Icons.Rounded.Code, tr("项目主页"), REPO),
                Triple(Icons.Rounded.BugReport, tr("问题反馈"), "$REPO/issues"),
                Triple(Icons.Rounded.Person, tr("作者"), "https://github.com/GXGLoveYoimiya"),
                Triple(Icons.Rounded.Public, tr("博客"), "https://gxgloveyoimiya.github.io"),
                Triple(Icons.Rounded.Favorite, tr("捐赠"), "https://gxgloveyoimiya.github.io/donate"),
            ).forEach { (ic, title, url) ->
                CardDivider()
                ListRow(title, ic, desc = url.removePrefix("https://"), end = RowEnd.None,
                    trailing = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) }) {
                    openWebLink(ctx, url)
                }
            }
            CardDivider()
            // 只显示许可名称，不可点击
            ListRow(tr("开源许可"), Icons.Rounded.Description, desc = "GPL-3.0", end = RowEnd.None)
        }
    }
    item { Spacer(Modifier.height(24.dp)) }
}

/** 套餐名只留 Pro / Ultra 这样的档位（去掉“Google AI”）。 */
internal fun shortPlan(plan: String?): String = (plan ?: "").replace(Regex("(?i)^\\s*google\\s+ai\\s*"), "").trim()

/** 字体：系统字体，或导入的 TTF / OTF 字体（全 App 生效）。 */
@Composable
private fun FontSettings(vm: AppViewModel, cfg: com.local.agremote.ThemeConfig) {
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importFont(uri) }
    val hasCustom = cfg.fontFile.isNotBlank() && java.io.File(cfg.fontFile).exists()
    androidx.compose.foundation.layout.Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CardBox {
            Text(tr("预览"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("敏捷的棕色狐狸跳过了懒狗", style = MaterialTheme.typography.titleLarge)
            Text("The quick brown fox jumps over the lazy dog. 0123456789", style = MaterialTheme.typography.bodyLarge)
        }
        CardGroup {
            ListRow(tr("系统字体"), end = RowEnd.Checked(!cfg.useCustomFont || !hasCustom)) { vm.updateTheme(cfg.copy(useCustomFont = false)) }
            if (hasCustom) {
                CardDivider(indent = false)
                ListRow(cfg.fontName.ifBlank { tr("导入的字体") }, end = RowEnd.Checked(cfg.useCustomFont)) { vm.updateTheme(cfg.copy(useCustomFont = true)) }
            }
        }
        CardGroup {
            ListRow(if (hasCustom) tr("更换字体文件") else tr("导入字体文件"), Icons.Rounded.Add, desc = tr("支持 TTF / OTF"), end = RowEnd.None) {
                pick.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/vnd.ms-opentype", "application/octet-stream"))
            }
        }
    }
}

/** 用量内容：设置里的用量页和对话页弹出的用量面板共用。 */
fun androidx.compose.foundation.lazy.LazyListScope.usageItems(vm: com.local.agremote.AppViewModel, account: com.local.agremote.Account?) {
    val a = account
    if (a == null) item { Text(tr("读取中…"), Modifier.padding(6.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
    else {
        a.groups.forEach { g ->
            item { SectionLabel(g.name) }
            if (g.models.isNotEmpty()) item {
                Text(g.models.joinToString("、"), Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(g.buckets) { b ->
                val sp = if (LocalAppLang.current.startsWith("zh") || LocalAppLang.current == "ja") "" else " "
                UsageCard(b.name, 1.0 - b.remaining, if (b.reset.isNotBlank()) "${untilText(b.reset)}$sp${tr("重置")}" else "", b.desc)
            }
        }
        // 允许 AI 额度超限使用：基础额度用完后用 AI Credits 继续（和电脑上的同一个设置）
        item { SectionLabel(tr("额度超限")) }
        item {
            CardGroup {
                ListRow(tr("允许 AI 额度超限使用"), desc = tr("基础额度用完后，用 AI Credits 继续使用模型"),
                    end = RowEnd.Toggle(a.useAiCredits) { vm.setUseAiCredits(it) })
            }
        }
        if (a.promptAvail != null || a.flowAvail != null) {
            item { SectionLabel("AI Credits") }
            item {
                CardGroup {
                    a.promptAvail?.let { ListRow("Prompt credits", value = creditText(it, a.promptMonthly), end = RowEnd.None) }
                    if (a.promptAvail != null && a.flowAvail != null) CardDivider(indent = false)
                    a.flowAvail?.let { ListRow("Flow credits", value = creditText(it, a.flowMonthly), end = RowEnd.None) }
                }
            }
        }
    }
}

/** 对话页点额度圈：从底部弹出的用量面板，高度随内容，上方留空（同语言选择）。 */
@Composable
fun UsageSheet(vm: com.local.agremote.AppViewModel, onClose: () -> Unit) {
    val account by vm.account.collectAsState()
    LaunchedEffect(Unit) { vm.loadAccount() }
    AppBottomSheet(
        onDismissRequest = onClose,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentWindowInsets = { androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0) },
    ) { dismiss ->
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            IconButton(onClick = dismiss, Modifier.align(Alignment.CenterStart)) { Icon(Icons.Rounded.Close, tr("关闭")) }
            Text(tr("用量"), Modifier.align(Alignment.Center), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { vm.loadAccount() }, Modifier.align(Alignment.CenterEnd)) { Icon(Icons.Rounded.Refresh, tr("刷新")) }
        }
        LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.88f).sheetFlingGuard().navigationBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            usageItems(vm, account)
        }
    }
}
