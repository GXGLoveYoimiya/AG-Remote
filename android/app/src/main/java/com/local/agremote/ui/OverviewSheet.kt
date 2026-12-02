package com.local.agremote.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.local.agremote.AppViewModel
import com.local.agremote.Attachments
import com.local.agremote.BackgroundTaskItem
import com.local.agremote.Step
import com.local.agremote.StepAttachment
import com.local.agremote.SubagentItem
import kotlinx.coroutines.delay

private val URL_EXTRACT_RE = Regex("""https?://[^\s<>"'`\])]+""")

fun extractConversationUrls(steps: List<Step>): List<String> {
    val seen = LinkedHashSet<String>()
    for (s in steps) {
        for (src in listOf(s.text, s.detail)) {
            if (src.isBlank()) continue
            for (m in URL_EXTRACT_RE.findAll(src)) {
                val u = m.value.trimEnd('.', ',', ';', ')', ']', '。', '，', '、', '！', '？')
                if (u.length > 10) seen.add(u)
            }
        }
    }
    return seen.toList().reversed()
}

private fun formatSize(bytes: Long): String = when {
    bytes <= 0 -> ""
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format("%.1f KB", bytes / 1024.0)
    else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}

private sealed interface OverviewDetail {
    data object Review : OverviewDetail
    data object Files : OverviewDetail
    data object Terminals : OverviewDetail
    data object AllTasks : OverviewDetail
    data class TaskLog(val item: BackgroundTaskItem) : OverviewDetail
    data object Plugins : OverviewDetail
    data class Subagent(val id: String) : OverviewDetail
}

private fun detailDepth(d: OverviewDetail?): Int = when (d) {
    null -> 0
    is OverviewDetail.TaskLog -> 2
    else -> 1
}

/**
 * 与电脑 Antigravity 同步的「概览 / 子代理 / 后台任务」统一弹出菜单：
 * - 概览：Review、Files、终端、插件扩展 >
 * - 子代理（带计数）：列出本对话挂接的所有子代理，点击直接进入与正常对话一致的完整聊天视图
 * - 后台任务（带计数）：实时同步运行中与历史后台任务，点击看日志，底部「查看全部」
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewSheet(
    vm: AppViewModel,
    onOpenCustomizations: () -> Unit,
    onClose: () -> Unit,
) {
    val liveChat by vm.chat.collectAsState()
    // 概览始终显示发起它的对话：子代理打开/返回期间不切成子代理的数据（避免一级页面闪成子代理的内容）
    val ownerId = remember { liveChat.id }
    val ownerSnap = remember { arrayOf(liveChat) }
    if (liveChat.id == ownerId) ownerSnap[0] = liveChat
    val chat = ownerSnap[0]
    val ov by vm.overview.collectAsState()
    val level1Scroll = rememberScrollState() // 一级页面滚动位置：从二级返回时回到原处
    val chatId = chat.id ?: return

    var detail by remember { mutableStateOf<OverviewDetail?>(null) }
    var backToAllTasks by remember { mutableStateOf(false) }

    // 子代理在概览面板内打开（不关面板，避免闪烁）；回到发起概览的对话时自动退回一级
    var subOwner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(liveChat.id) {
        if (detail is OverviewDetail.Subagent && liveChat.id == subOwner) { detail = null; subOwner = null; vm.unfreezeMain() }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { subOwner?.let { vm.returnToChat(it) } }
    }
    val onDetailBack: () -> Unit = {
        if (detail is OverviewDetail.Subagent) {
            vm.backToParent()
        } else if (detail is OverviewDetail.TaskLog && backToAllTasks) {
            backToAllTasks = false
            detail = OverviewDetail.AllTasks
        } else {
            backToAllTasks = false
            detail = null
        }
    }

    // 打开时立刻拉取最新同步数据；如果当前对话或后台任务正在运行，每 3 秒自动同步
    LaunchedEffect(chatId) {
        vm.loadOverview(chatId)
        while (true) {
            delay(3000)
            if (isRunning(chat.conv?.status) || ov.backgroundTasks.any { it.running } || ov.subagents.any { isRunning(it.status) }) {
                vm.loadOverview(chatId)
            }
        }
    }

    val commands = remember(chat.steps) {
        chat.steps.filter { it.type == "run_command" && it.text.isNotBlank() }.reversed()
    }
    val reviewCount = remember(ov.fileDiffs, chat.steps) {
        if (ov.fileDiffs.isNotEmpty()) ov.fileDiffs.size
        else chat.steps.filter { it.kind == "file" && it.text.isNotBlank() }.map { it.text.replace('\\', '/').lowercase() }.distinct().size
    }

    // 单个底部弹窗内使用水平滑动切换一级概览与二级详情，避免切页时重开弹窗造成上下弹跳
    AppBottomSheet(
        onDismissRequest = onClose,
        containerColor = MaterialTheme.colorScheme.surface,
        onBack = if (detail != null) onDetailBack else null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) { dismiss ->
        // 固定高度（同代码/用量面板）：一级二级切换时面板不随内容上下弹跳，上方留白
        AnimatedContent(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f),
            targetState = detail,
            transitionSpec = {
                val forward = detailDepth(targetState) >= detailDepth(initialState)
                val slideSpec = tween<IntOffset>(220, easing = FastOutSlowInEasing)
                val fadeSpec = tween<Float>(180)
                val sizeSpec = tween<IntSize>(220, easing = FastOutSlowInEasing)
                if (forward) {
                    (slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec))
                        .togetherWith(slideOutHorizontally(slideSpec) { -it / 3 } + fadeOut(fadeSpec))
                        .using(SizeTransform(clip = true) { _, _ -> sizeSpec })
                } else {
                    (slideInHorizontally(slideSpec) { -it / 3 } + fadeIn(fadeSpec))
                        .togetherWith(slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec))
                        .using(SizeTransform(clip = true) { _, _ -> sizeSpec })
                }
            },
            label = "overviewNav",
        ) { d ->
            if (d == null) {
                Column(
                    Modifier.fillMaxSize().navigationBarsPadding().noSheetOverscroll().verticalScroll(level1Scroll)
                        .padding(horizontal = 16.dp).padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Text(tr("概览"), Modifier.align(Alignment.Center), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { vm.loadOverview(chatId) }) {
                                Icon(Icons.Rounded.Refresh, tr("刷新"), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    CardGroup {
                        ListRow("Review", Icons.Rounded.Difference, value = reviewCount.takeIf { it > 0 }?.toString()) {
                            backToAllTasks = false
                            detail = OverviewDetail.Review
                        }
                        CardDivider()
                        ListRow("Files", Icons.Rounded.Description, value = ov.artifacts.size.takeIf { it > 0 }?.toString()) {
                            backToAllTasks = false
                            detail = OverviewDetail.Files
                        }
                        CardDivider()
                        ListRow(tr("终端"), Icons.Rounded.Terminal, value = commands.size.takeIf { it > 0 }?.toString()) {
                            backToAllTasks = false
                            detail = OverviewDetail.Terminals
                        }
                        CardDivider()
                        ListRow(tr("插件扩展"), Icons.Rounded.Extension) { detail = OverviewDetail.Plugins }
                    }

                    // 子代理（有运行中子代理时，标题行右侧显示一键停止全部子代理按钮）
                    val hasRunningSub = ov.subagents.any { isRunning(it.status) && !it.killed }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            SectionLabel(tr("子代理") + " · ${ov.subagents.size}")
                        }
                        if (hasRunningSub) {
                            IconButton(onClick = { vm.stopAllSubagents(chatId) }, modifier = Modifier.size(32.dp)) {
                                Icon(androidx.compose.material.icons.Icons.Outlined.StopCircle, tr("停止全部子代理"), tint = iconInk())
                            }
                        }
                    }
                    if (ov.subagents.isEmpty()) {
                        CardBox { Text(tr("暂无子代理"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else CardGroup {
                        ov.subagents.forEachIndexed { i, sa ->
                            if (i > 0) CardDivider()
                            val sub = listOfNotNull(
                                sa.typeName.takeIf { it.isNotBlank() && it != sa.role },
                                "${sa.steps} ${tr("步")}",
                                if (sa.killed) tr("已中止") else if (isRunning(sa.status)) tr("运行中") else tr("已完成"),
                            ).joinToString(" · ")
                            ListRow(sa.role, desc = sub, end = RowEnd.Chevron,
                                trailing = if (isRunning(sa.status) && !sa.killed) ({
                                    // 运行中的子代理可以单独停止（同电脑端 Antigravity 的 “Stop subagent”）
                                    androidx.compose.material3.IconButton(onClick = { vm.stopSubagent(sa.id, chatId) }, modifier = Modifier.size(36.dp)) {
                                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.StopCircle, tr("停止子代理"),
                                            tint = iconInk()) // 黑色线条（深色模式自动反白）
                                    }
                                }) else null) {
                                subOwner = chatId
                                vm.freezeMain()
                                vm.openSubagent(sa.id, sa.role, fromOverview = false)
                                detail = OverviewDetail.Subagent(sa.id)
                            }
                        }
                    }

                    // 后台任务（和电脑同步，先显示 3 条 + 查看全部）
                    SectionLabel(tr("后台任务") + " · ${ov.backgroundTasks.size}")
                    if (ov.backgroundTasks.isEmpty()) {
                        CardBox { Text(tr("暂无后台任务"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else CardGroup {
                        val runningFirst = ov.backgroundTasks.filter { it.running }
                        val previewList = if (runningFirst.isNotEmpty()) runningFirst.take(3) else ov.backgroundTasks.take(3)
                        previewList.forEachIndexed { i, task ->
                            if (i > 0) CardDivider()
                            ListRow(task.title, Icons.Rounded.Terminal, end = RowEnd.None,
                                trailing = { if (task.running) StatusDot(true) }) {
                                backToAllTasks = false
                                detail = OverviewDetail.TaskLog(task)
                            }
                        }
                        CardDivider()
                        ListRow(tr("查看全部"), value = "${ov.backgroundTasks.size}") {
                            backToAllTasks = false
                            detail = OverviewDetail.AllTasks
                        }
                    }
                }
            } else if (d is OverviewDetail.Plugins) {
                Box(Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.statusBars).sheetFlingGuard()) {
                    CustomizationsScreen(vm, onBack = onDetailBack)
                }
            } else if (d is OverviewDetail.Subagent) {
                Box(Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.statusBars).sheetFlingGuard()) {
                    // 返回时对话已切回原对话：滑出过程中仍显示子代理最后的内容，不闪成原对话
                    val subSnap = remember { arrayOf(liveChat) }
                    if (liveChat.id == d.id) subSnap[0] = liveChat
                    ChatScreen(vm, onMenu = {}, nested = true, frozenState = if (liveChat.id == d.id) null else subSnap[0], onOpenCustomizations = { detail = OverviewDetail.Plugins })
                }
            } else {
                OverviewDetailContent(
                    vm = vm,
                    chatId = chatId,
                    detail = d,
                    onBack = onDetailBack,
                    onOpenTask = {
                        backToAllTasks = true
                        detail = OverviewDetail.TaskLog(it)
                    },
                    onDismiss = dismiss,
                )
            }
        }
    }
}

@Composable
private fun OverviewDetailContent(
    vm: AppViewModel,
    chatId: String,
    detail: OverviewDetail,
    onBack: () -> Unit,
    onOpenTask: (BackgroundTaskItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val chat by vm.chat.collectAsState()
    val ov by vm.overview.collectAsState()
    val expandedFiles = remember { mutableStateMapOf<String, Boolean>() }
    val expandedCmds = remember { mutableStateMapOf<Int, Boolean>() }

    val title = when (detail) {
        OverviewDetail.Review -> tr("文件变更")
        OverviewDetail.Files -> tr("产物与文件")
        OverviewDetail.Terminals -> tr("终端命令")
        OverviewDetail.AllTasks -> "${tr("后台任务")} (${ov.backgroundTasks.size})"
        is OverviewDetail.TaskLog -> detail.item.title
        else -> ""
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") }
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.width(48.dp)) // 右上角不放关闭按钮，标题保持居中
        }
            when (detail) {
                OverviewDetail.Review -> {
                    val stepDiffs = remember(chat.steps) {
                        val map = HashMap<String, Pair<String, String>>() // pathLower -> (sub, diff)
                        chat.steps.filter { it.kind == "file" && it.text.isNotBlank() }.forEach { s ->
                            val k = s.text.replace('\\', '/').lowercase()
                            val prev = map[k]
                            map[k] = (s.sub.ifBlank { prev?.first ?: "" }) to (s.detail.ifBlank { prev?.second ?: "" })
                        }
                        map
                    }
                    val list = remember(ov.fileDiffs, chat.steps) {
                        if (ov.fileDiffs.isNotEmpty()) ov.fileDiffs
                        else chat.steps.filter { it.kind == "file" && it.text.isNotBlank() }
                            .map { it.text.replace('\\', '/') }.distinct().reversed()
                            .map { p -> com.local.agremote.FileDiffItem(p, p.substringAfterLast('/'), p.substringBeforeLast('/', ""), false, "") }
                    }
                    if (list.isEmpty()) {
                        EmptyBox(tr("本次对话还没有修改文件"))
                    } else {
                        LazyColumn(
                            Modifier.weight(1f).noSheetOverscroll(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(list, key = { it.path }) { f ->
                                val open = expandedFiles[f.path] == true
                                val (sub, diff) = stepDiffs[f.path.lowercase()] ?: ("" to "")
                                Surface(shape = RoundedCornerShape(20.dp), color = sheetCardColor(), modifier = Modifier.fillMaxWidth()) {
                                    Column {
                                        Row(
                                            Modifier.fillMaxWidth().clickable { expandedFiles[f.path] = !open }.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.Code, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(f.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    listOfNotNull(sub.takeIf { it.isNotBlank() }, f.dir.takeIf { it.isNotBlank() }).joinToString(" · "),
                                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (open) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.End) {
                                                TextButton(onClick = {
                                                    vm.openPreview(vm.previewOf(StepAttachment(f.name, Attachments.mimeOf(f.name), f.path)))
                                                }) { Text(tr("查看完整文件")) }
                                            }
                                            if (diff.isNotBlank()) {
                                                Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                                                    Column {
                                                        diff.lines().take(100).forEach { line ->
                                                            val c = when {
                                                                line.startsWith("+") -> Green
                                                                line.startsWith("-") -> MaterialTheme.colorScheme.error
                                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                            }
                                                            Text(line, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp, color = c)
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
                }

                OverviewDetail.Files -> {
                    if (ov.artifacts.isEmpty()) {
                        EmptyBox(tr("本次对话还没有产物或文件"))
                    } else {
                        LazyColumn(
                            Modifier.weight(1f).noSheetOverscroll(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(ov.artifacts, key = { it.path }) { a ->
                                val icon = when {
                                    a.mime.startsWith("image/") -> Icons.Rounded.Image
                                    a.mime.startsWith("video/") -> Icons.Rounded.Videocam
                                    else -> Icons.Rounded.Description
                                }
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = sheetCardColor(),
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable {
                                        vm.openPreview(vm.previewOf(StepAttachment(a.name, a.mime, a.path)))
                                    },
                                ) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(icon, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(a.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            val meta = listOfNotNull(formatSize(a.size).takeIf { it.isNotBlank() }, relTime(a.updated).takeIf { it.isNotBlank() }).joinToString(" · ")
                                            if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (a.summary.isNotBlank()) Text(a.summary, style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (a.requestFeedback && a.uri.isNotBlank()) {
                                            Spacer(Modifier.width(8.dp))
                                            androidx.compose.material3.Button(
                                                onClick = { vm.proceedPlan(a.uri, chatId) },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Text(tr("继续执行"), style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OverviewDetail.Terminals -> {
                    val commands = remember(chat.steps) { chat.steps.filter { it.type == "run_command" && it.text.isNotBlank() }.reversed() }
                    if (commands.isEmpty()) {
                        EmptyBox(tr("本次对话还没有执行终端命令"))
                    } else {
                        LazyColumn(
                            Modifier.weight(1f).noSheetOverscroll(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(commands, key = { it.i }) { cmd ->
                                val open = expandedCmds[cmd.i] == true
                                Surface(shape = RoundedCornerShape(20.dp), color = sheetCardColor(), modifier = Modifier.fillMaxWidth()) {
                                    Column {
                                        Row(
                                            Modifier.fillMaxWidth().clickable { expandedCmds[cmd.i] = !open }.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Rounded.Terminal, null, Modifier.size(20.dp),
                                                tint = if (cmd.status == "error") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(cmd.text, fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                                                    maxLines = if (open) 6 else 1, overflow = TextOverflow.Ellipsis)
                                                if (cmd.sub.isNotBlank()) Text(cmd.sub, style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (open) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.End) {
                                                TextButton(onClick = { vm.copy(cmd.text, "已复制命令") }) { Text(tr("复制命令")) }
                                                if (cmd.detail.isNotBlank()) TextButton(onClick = { vm.copy(cmd.detail, "已复制输出") }) { Text(tr("复制输出")) }
                                            }
                                            if (cmd.detail.isNotBlank()) {
                                                Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                                                    Text(cmd.detail, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OverviewDetail.AllTasks -> {
                    if (ov.backgroundTasks.isEmpty()) {
                        EmptyBox(tr("暂无后台任务"))
                    } else {
                        LazyColumn(
                            Modifier.weight(1f).noSheetOverscroll(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(ov.backgroundTasks, key = { it.id }) { task ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = sheetCardColor(),
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable { onOpenTask(task) },
                                ) {
                                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Terminal, null, Modifier.size(20.dp),
                                            tint = if (task.running) accent() else MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(task.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            if (task.command.isNotBlank()) {
                                                Text(task.command, fontFamily = FontFamily.Monospace, fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        if (task.running) {
                                            Spacer(Modifier.width(8.dp))
                                            StatusDot(true)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is OverviewDetail.TaskLog -> {
                    // 用概览里最新的任务状态（进来时的快照会一直是“运行中”）
                    val task = ov.backgroundTasks.firstOrNull { it.id == detail.item.id } ?: detail.item
                    val running by androidx.compose.runtime.rememberUpdatedState(task.running)
                    val logText by produceState<String?>(null, task.id) {
                        while (true) { // 运行中每 2 秒刷新一次日志，结束后再取最后一次就停
                            value = vm.loadTaskLog(chatId, task.id)
                            if (!running) break
                            kotlinx.coroutines.delay(2000)
                            if (!running) { value = vm.loadTaskLog(chatId, task.id); break }
                        }
                    }
                    Column(Modifier.weight(1f).noSheetOverscroll().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (task.command.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(20.dp), color = sheetCardColor()) {
                                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(tr("命令"), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        TextButton(onClick = { vm.copy(task.command, "已复制命令") }) {
                                            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(tr("复制"))
                                        }
                                    }
                                    Text(task.command, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp)
                                }
                            }
                        }
                        Surface(shape = RoundedCornerShape(20.dp), color = sheetCardColor()) {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (task.running) tr("实时日志（运行中）") else tr("任务日志"), Modifier.weight(1f),
                                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    val body = logText ?: ""
                                    if (body.isNotBlank()) {
                                        TextButton(onClick = { vm.copy(body, "已复制日志") }) { Text(tr("复制日志")) }
                                    }
                                }
                                when (val body = logText) {
                                    null -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                                    }
                                    "" -> Text(task.progress.ifBlank { tr("暂无输出日志") }, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    else -> Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                                        Text(body, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {}
            }
    }
}

@Composable
private fun EmptyBox(msg: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
