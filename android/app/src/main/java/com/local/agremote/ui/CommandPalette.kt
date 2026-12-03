package com.local.agremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.local.agremote.AppViewModel
import com.local.agremote.Attachments
import com.local.agremote.Conversation
import com.local.agremote.StepAttachment
import kotlinx.coroutines.delay

/** Antigravity 自带的斜杠指令（不在技能与规则的数据里，由 Antigravity 本身提供） */
internal data class SlashDef(val cmd: String, val desc: String, val keywords: String)

internal val SLASH_COMMANDS = listOf(
    SlashDef("/plan", "制定分步执行计划再动手", "plan 计划 规划 步骤"),
    SlashDef("/boost", "深度思考、多维方案与严格验证", "boost 深度 思考 复杂 加强"),
    SlashDef("/goal", "持续自动执行直到目标完全达成", "goal 目标 长时间 持续"),
    SlashDef("/grill-me", "通过多轮提问对齐设计细节", "grill 访谈 细节 方案"),
    SlashDef("/teamwork", "启动多个子 Agent 协同完成大任务", "teamwork 团队 多代理 子agent"),
    SlashDef("/browser", "调用浏览器浏览网页或操作 Web 应用", "browser 浏览器 网页 搜索"),
    SlashDef("/schedule", "设置定时任务或单次提醒", "schedule 定时 提醒 自动化 cron"),
    SlashDef("/learn", "把本次经验与偏好保存给后续任务", "learn 学习 记住 经验 规则"),
    SlashDef("/compact", "压缩整理当前长对话的上下文", "compact 压缩 总结 上下文"),
)

private sealed interface PaletteRow {
    val key: String
    data class Section(override val key: String, val title: String) : PaletteRow
    data class Entry(
        override val key: String,
        val icon: ImageVector,
        val title: String,
        val subtitle: String = "",
        val badge: String = "",
        val mono: Boolean = false,
        val checked: Boolean = false,
        val tint: Color? = null,
        val conv: Conversation? = null,
        val onClick: () -> Unit,
    ) : PaletteRow
}

/**
 * Antigravity 同款命令面板：左上角下拉切换「命令 / 文件列表 / 会话列表 / 项目列表」。
 */
@Composable
fun CommandPaletteDialog(
    vm: AppViewModel,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit,
    onOpenOverview: () -> Unit,
    onToggleSidebar: () -> Unit = {},
    onRenameConv: (Conversation) -> Unit = {},
) {
    val list by vm.list.collectAsState()
    val chat by vm.chat.collectAsState()
    val projects by vm.projects.collectAsState()
    val theme by vm.theme.collectAsState()
    val overview by vm.overview.collectAsState()

    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("cmd") } // cmd / files / conv / proj
    var modeMenu by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        vm.loadExtras()
        delay(80)
        runCatching { focus.requestFocus() }
    }
    LaunchedEffect(tab, chat.id) {
        if (tab == "files") chat.id?.let { vm.loadOverview(it) }
        if (tab == "conv") vm.loadAllConversations()
    }

    val q = query.trim().lowercase()
    fun matches(vararg fields: String): Boolean {
        if (q.isBlank()) return true
        val hay = fields.joinToString(" ").lowercase()
        return q.split(Regex("\\s+")).all { tok -> hay.contains(tok) }
    }

    val convProjectName = remember(projects) {
        buildMap<String, String> {
            projects.filter { !it.sidecar }.forEach { p -> p.conversations.forEach { cid -> put(cid, p.name) } }
        }
    }

    val lang = LocalAppLang.current
    val rows = remember(q, tab, lang, list, chat.id, chat.conv, chat.steps, projects, theme, overview) {
        val t = { k: String -> I18n.t(lang, k) }
        val out = mutableListOf<PaletteRow>()
        val curConv = chat.conv
        val hasChat = chat.id != null
        val curRunning = isRunning(curConv?.status)

        when (tab) {
            "cmd" -> {
                val visibleList = list.filter { !it.archived }
                val curIdx = visibleList.indexOfFirst { it.id == chat.id }
                val commands = buildList<Pair<PaletteRow.Entry, String>> {
                    if (curIdx in 0 until visibleList.lastIndex) {
                        add(
                            PaletteRow.Entry("act_next", Icons.Rounded.ArrowDownward, t("选择下一会话")) {
                                vm.openChat(visibleList[curIdx + 1].id); onNavigate("chat"); onDismiss()
                            } to "select next conversation 选择下一会话",
                        )
                    }
                    if (curIdx > 0) {
                        add(
                            PaletteRow.Entry("act_prev", Icons.Rounded.ArrowUpward, t("选择上一会话")) {
                                vm.openChat(visibleList[curIdx - 1].id); onNavigate("chat"); onDismiss()
                            } to "select previous conversation 选择上一会话",
                        )
                    }
                    if (curConv != null) {
                        add(
                            PaletteRow.Entry(
                                "act_pin",
                                Icons.Rounded.PushPin,
                                if (curConv.pinned) t("取消置顶此会话") else t("置顶此会话"),
                            ) {
                                vm.setPinned(curConv.id, !curConv.pinned); onDismiss()
                            } to "pin unpin conversation 置顶此会话 取消置顶此会话",
                        )
                        add(
                            PaletteRow.Entry(
                                "act_unread",
                                if (curConv.unread) Icons.Rounded.MarkChatRead else Icons.Rounded.MarkChatUnread,
                                if (curConv.unread) t("将此会话标为已读") else t("将此会话标为未读"),
                            ) {
                                vm.setUnread(curConv.id, !curConv.unread); onDismiss()
                            } to "mark read unread conversation 未读 已读",
                        )
                        add(
                            PaletteRow.Entry("act_rename", Icons.Rounded.Edit, t("重命名此会话")) {
                                onDismiss(); onRenameConv(curConv)
                            } to "rename conversation 重命名此会话",
                        )
                        add(
                            PaletteRow.Entry("act_archive", Icons.Rounded.Archive, t("归档此会话")) {
                                vm.setArchived(curConv.id, true); onDismiss()
                            } to "archive conversation 归档此会话",
                        )
                        add(
                            PaletteRow.Entry("act_copy_md", Icons.Rounded.ContentCopy, t("复制会话 Markdown")) {
                                vm.copyConversation(curConv.id); onDismiss()
                            } to "copy conversation markdown 复制会话",
                        )
                    }
                    add(
                        PaletteRow.Entry("act_model", Icons.Rounded.AutoAwesome, t("切换模型选择器")) {
                            onNavigate("chat"); onDismiss(); vm.emitPaletteAction("model")
                        } to "toggle model selector 切换模型选择器",
                    )
                    add(
                        PaletteRow.Entry("act_voice", Icons.Rounded.Mic, t("切换语音录音")) {
                            onNavigate("chat"); onDismiss(); vm.emitPaletteAction("voice")
                        } to "toggle voice recording 切换语音录音",
                    )
                    if (hasChat) {
                        add(
                            PaletteRow.Entry("act_overview", Icons.Rounded.SpaceDashboard, t("切换概览面板")) {
                                onNavigate("chat"); onDismiss(); onOpenOverview()
                            } to "toggle overview panel 切换概览面板",
                        )
                    }
                    if (hasChat && curRunning) {
                        add(
                            PaletteRow.Entry("act_stop", Icons.Rounded.Stop, t("停止生成")) {
                                vm.cancel(); onDismiss()
                            } to "cancel generation 停止生成",
                        )
                    }
                    add(
                        PaletteRow.Entry(
                            "act_theme",
                            if (theme.darkMode == "dark") Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            t("切换浅色/深色主题"),
                        ) {
                            val next = if (theme.darkMode == "dark") "light" else "dark"
                            vm.updateTheme(theme.copy(darkMode = next))
                            onDismiss()
                        } to "toggle light dark themes 切换浅色深色主题",
                    )
                    add(
                        PaletteRow.Entry("act_read_all", Icons.Rounded.MarkChatRead, t("全部标为已读")) {
                            vm.markAllAsRead(); onDismiss()
                        } to "mark all as read 全部标为已读",
                    )
                    add(
                        PaletteRow.Entry("act_sidebar", Icons.Rounded.Menu, t("切换侧边栏")) {
                            onDismiss(); onToggleSidebar()
                        } to "toggle sidebar 切换侧边栏",
                    )
                    add(
                        PaletteRow.Entry("act_settings", Icons.Rounded.Settings, t("打开设置")) {
                            onNavigate("settings"); onDismiss()
                        } to "open settings 打开设置",
                    )
                    add(
                        PaletteRow.Entry("act_new", Icons.Rounded.EditNote, t("新建会话")) {
                            vm.newChat(); onNavigate("chat"); onDismiss()
                        } to "new conversation 新建会话",
                    )
                    add(
                        PaletteRow.Entry("act_auto", Icons.Rounded.Schedule, t("自动化")) {
                            onNavigate("automations"); onDismiss()
                        } to "automations 自动化",
                    )
                    add(
                        PaletteRow.Entry("pick_files", Icons.Rounded.Search, t("文件选择器")) {
                            tab = "files"; query = ""
                        } to "file picker 文件选择器",
                    )
                    add(
                        PaletteRow.Entry("pick_conv", Icons.Rounded.ChatBubbleOutline, t("打开会话选择器")) {
                            tab = "conv"; query = ""
                        } to "open conversation picker 打开会话选择器",
                    )
                    add(
                        PaletteRow.Entry("pick_proj", Icons.Rounded.Folder, t("打开项目选择器")) {
                            tab = "proj"; query = ""
                        } to "open project picker 打开项目选择器",
                    )
                }.filter { (entry, kw) -> matches(entry.title, kw) }.map { it.first }

                out.addAll(commands)
            }

            "files" -> {
                val arts = overview.artifacts.filter { a -> matches(a.name, a.path, a.summary) }
                if (arts.isNotEmpty()) {
                    out.add(PaletteRow.Section("sec_art", t("产物与文件")))
                    arts.forEach { a ->
                        out.add(PaletteRow.Entry(
                            key = "art_${a.path}",
                            icon = Icons.Rounded.Description,
                            title = a.name,
                            subtitle = a.summary.ifBlank { shortPath(a.path) },
                            onClick = {
                                vm.openPreview(vm.previewOf(StepAttachment(a.name, a.mime.ifBlank { Attachments.mimeOf(a.name) }, a.path)))
                                onDismiss()
                            },
                        ))
                    }
                }
                val diffs = if (overview.fileDiffs.isNotEmpty()) {
                    overview.fileDiffs.filter { f -> matches(f.name, f.path, f.dir) }.map { Triple(it.name, it.path, it.dir.ifBlank { shortPath(it.path) }) }
                } else {
                    chat.steps.filter { it.kind == "file" && it.text.isNotBlank() }
                        .map { it.text.replace('\\', '/') }.distinct().reversed()
                        .map { p -> val n = p.substringAfterLast('/'); Triple(n, p, shortPath(p)) }
                        .filter { (n, p, d) -> matches(n, p, d) }
                }
                if (diffs.isNotEmpty()) {
                    out.add(PaletteRow.Section("sec_diff", t("文件变更")))
                    diffs.forEach { (name, path, sub) ->
                        out.add(PaletteRow.Entry(
                            key = "diff_$path",
                            icon = Icons.Rounded.Description,
                            title = name,
                            subtitle = sub,
                            onClick = {
                                vm.openPreview(vm.previewOf(StepAttachment(name, Attachments.mimeOf(name), path)))
                                onDismiss()
                            },
                        ))
                    }
                }
            }

            "conv" -> {
                val matched = list.filter { c ->
                    matches(c.title, c.workspace, convProjectName[c.id] ?: "", if (c.archived) "归档 archived" else "")
                }
                matched.forEach { c ->
                    val proj = convProjectName[c.id]
                    val sub = listOfNotNull(proj, relTime(c.updated).takeIf { it.isNotBlank() }).joinToString(" · ")
                    out.add(PaletteRow.Entry(
                        key = "conv_${c.id}",
                        icon = Icons.Rounded.ChatBubbleOutline,
                        title = c.title,
                        subtitle = sub,
                        badge = if (c.archived) t("已归档") else "",
                        checked = c.id == chat.id,
                        conv = c,
                        onClick = { vm.openChat(c.id); onNavigate("chat"); onDismiss() },
                    ))
                }
            }

            "proj" -> {
                val matched = projects.filter { !it.sidecar }.filter { p ->
                    matches(p.name, p.folders.joinToString(" "), "项目 project")
                }
                matched.forEach { p ->
                    out.add(PaletteRow.Entry(
                        key = "proj_${p.id}",
                        icon = Icons.Rounded.Folder,
                        title = p.name,
                        subtitle = p.folders.firstOrNull() ?: "${p.conversations.size}",
                        onClick = { vm.newChatInProject(p.id); onNavigate("chat"); onDismiss() },
                    ))
                }
            }
        }

        out
    }

    val modes = listOf(
        "cmd" to tr("命令"),
        "files" to tr("文件列表"),
        "conv" to tr("会话列表"),
        "proj" to tr("项目列表"),
    )
    val curModeLabel = modes.find { it.first == tab }?.second ?: tr("命令")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClick = onDismiss)
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 18.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = sheetCardColor(),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 580.dp)
                    .clickable(enabled = false) {},
            ) {
                Column(Modifier.fillMaxWidth()) {
                    // 顶部：左侧模式下拉胶囊（命令 / 文件列表 / 会话列表 / 项目列表）+ 搜索输入框 + 清空/关闭
                    Row(
                        Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box {
                            Surface(
                                onClick = { modeMenu = true },
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Row(
                                    Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(curModeLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                                    Spacer(Modifier.width(2.dp))
                                    Icon(Icons.Rounded.ExpandMore, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            DropdownMenu(
                                expanded = modeMenu,
                                onDismissRequest = { modeMenu = false },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = sheetCardColor(),
                            ) {
                                modes.forEach { (id, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        trailingIcon = {
                                            if (tab == id) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk())
                                        },
                                        onClick = { tab = id; modeMenu = false },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    "${tr("搜索")} $curModeLabel…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(accentText(MaterialTheme.colorScheme.primary)),
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, "清空", Modifier.size(18.dp))
                            }
                        } else {
                            IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, "关闭", Modifier.size(20.dp))
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    if (rows.isEmpty()) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                            Text(tr("没有匹配项"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            Modifier.fillMaxWidth().weight(1f, fill = false),
                            contentPadding = PaddingValues(vertical = 6.dp, horizontal = 8.dp),
                        ) {
                            items(rows, key = { it.key }) { row ->
                                when (row) {
                                    is PaletteRow.Section -> {
                                        Text(
                                            row.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = accentText(MaterialTheme.colorScheme.primary),
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 4.dp),
                                        )
                                    }
                                    is PaletteRow.Entry -> {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(onClick = row.onClick)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                row.icon, null, Modifier.size(20.dp),
                                                tint = row.tint ?: if (row.checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        row.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontFamily = if (row.mono) FontFamily.Monospace else FontFamily.Default,
                                                        fontWeight = if (row.checked || row.mono) FontWeight.SemiBold else FontWeight.Normal,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false),
                                                    )
                                                    if (row.badge.isNotBlank()) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                        ) {
                                                            Text(row.badge, style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                                        }
                                                    }
                                                }
                                                if (row.subtitle.isNotBlank()) {
                                                    Text(
                                                        row.subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            val c = row.conv
                                            if (c != null) {
                                                Spacer(Modifier.width(8.dp))
                                                when {
                                                    c.waiting -> Icon(Icons.Rounded.TouchApp, "等待确认", Modifier.size(16.dp), tint = Amber)
                                                    isRunning(c.status) -> StatusDot(true)
                                                    c.unread -> Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                                                    row.checked -> Icon(Icons.Rounded.Check, "当前", Modifier.size(18.dp), tint = iconInk())
                                                }
                                            } else if (row.checked) {
                                                Spacer(Modifier.width(8.dp))
                                                Icon(Icons.Rounded.Check, "当前", Modifier.size(18.dp), tint = iconInk())
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "pad_bottom") { Spacer(Modifier.height(4.dp)) }
                        }
                    }
                }
            }
        }
    }
}
