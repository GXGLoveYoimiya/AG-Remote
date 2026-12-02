package com.local.agremote.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.local.agremote.AppViewModel
import com.local.agremote.Conversation
import kotlinx.coroutines.delay

/**
 * 最近记录与对话搜索页（参考 Claude 移动端）：
 * 顶部返回 + 标题 + 筛选菜单（全部 / 已置顶 / 进行中 / 需要输入 / 已归档），
 * 进入即自动展开底部搜索框并弹出键盘，点击 × 收起为左下角悬浮搜索按钮。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentsScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onOpenChat: () -> Unit,
) {
    val list by vm.list.collectAsState()
    val projects by vm.projects.collectAsState()
    val chat by vm.chat.collectAsState()
    var filter by remember { mutableStateOf("all") }
    var filterMenu by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { vm.loadAllConversations() }
    LaunchedEffect(searching) {
        if (searching) {
            delay(180)
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
    }

    BackHandler(enabled = searching) {
        keyboard?.hide()
        searching = false
        query = ""
    }

    val convProjectName = remember(projects) {
        buildMap {
            projects.filter { !it.sidecar }.forEach { p -> p.conversations.forEach { cid -> put(cid, p.name) } }
        }
    }

    val filtered = remember(list, filter, query, convProjectName) {
        val q = query.trim().lowercase()
        val tokens = if (q.isBlank()) emptyList() else q.split(Regex("\\s+"))
        list.filter { c ->
            val matchFilter = when (filter) {
                "pinned" -> c.pinned && !c.archived
                "running" -> isRunning(c.status) && !c.archived
                "waiting" -> c.waiting && !c.archived
                "archived" -> c.archived
                else -> !c.archived
            }
            if (!matchFilter) return@filter false
            if (tokens.isEmpty()) return@filter true
            val hay = "${c.title} ${convProjectName[c.id].orEmpty()}".lowercase()
            tokens.all { hay.contains(it) }
        }
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
            ) {
                IconButton(onClick = { keyboard?.hide(); onBack() }, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("返回"))
                }
                Text(
                    tr("最近记录"),
                    Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Box(Modifier.align(Alignment.CenterEnd)) {
                    IconButton(onClick = { filterMenu = true }) {
                        Icon(
                            Icons.Rounded.FilterList,
                            null,
                            tint = if (filter != "all") accentText() else iconInk(),
                        )
                    }
                    DropdownMenu(
                        expanded = filterMenu,
                        onDismissRequest = { filterMenu = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = sheetCardColor(),
                        modifier = Modifier.widthIn(min = 188.dp),
                    ) {
                        FilterMenuItem(tr("全部"), Icons.Outlined.QuestionAnswer, filter == "all") {
                            filter = "all"; filterMenu = false
                        }
                        FilterMenuItem(tr("已置顶"), Icons.Rounded.PushPin, filter == "pinned") {
                            filter = "pinned"; filterMenu = false
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        FilterMenuItem(tr("进行中"), Icons.Rounded.DonutLarge, filter == "running") {
                            filter = "running"; filterMenu = false
                        }
                        FilterMenuItem(tr("需要输入"), Icons.Rounded.WarningAmber, filter == "waiting") {
                            filter = "waiting"; filterMenu = false
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                        FilterMenuItem(tr("已归档"), Icons.Outlined.Inventory2, filter == "archived") {
                            filter = "archived"; filterMenu = false
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        if (query.isNotBlank() || filter != "all") tr("没有匹配的对话") else tr("还没有对话"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                ) {
                    items(filtered, key = { it.id }) { c ->
                        RecentsConvRow(
                            vm = vm,
                            c = c,
                            selected = c.id == chat.id,
                            showPin = filter != "pinned",
                            onClick = {
                                keyboard?.hide()
                                vm.openChat(c.id)
                                onOpenChat()
                            },
                        )
                    }
                }
            }
        }

        if (!searching) {
            Surface(
                onClick = { searching = true },
                shape = CircleShape,
                color = sheetCardColor(),
                shadowElevation = 6.dp,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, bottom = 16.dp)
                    .size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Search, tr("搜索"), Modifier.size(24.dp), tint = iconInk())
                }
            }
        } else {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = sheetCardColor(),
                    shadowElevation = 6.dp,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Search, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(accentText()),
                            modifier = Modifier.weight(1f).focusRequester(focus),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (query.isEmpty()) {
                                        Text(tr("搜索"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                }
                Surface(
                    onClick = {
                        keyboard?.hide()
                        searching = false
                        query = ""
                    },
                    shape = CircleShape,
                    color = sheetCardColor(),
                    shadowElevation = 6.dp,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(50.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, tr("关闭"), Modifier.size(22.dp), tint = iconInk())
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterMenuItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val ac = accentText()
    DropdownMenuItem(
        text = { Text(label, color = if (selected) ac else MaterialTheme.colorScheme.onSurface) },
        leadingIcon = { Icon(icon, null, Modifier.size(20.dp), tint = if (selected) ac else MaterialTheme.colorScheme.onSurfaceVariant) },
        trailingIcon = { if (selected) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
        onClick = onClick,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentsConvRow(
    vm: AppViewModel,
    c: Conversation,
    selected: Boolean,
    showPin: Boolean,
    onClick: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val running = isRunning(c.status)
    val time = relTime(c.updated)
    val prefix = when {
        c.waiting -> tr("需要输入")
        running -> tr("进行中")
        c.unread -> tr("新内容")
        else -> ""
    }
    val sub = listOf(prefix, time).filter { it.isNotBlank() }.joinToString(" · ")

    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f) else androidx.compose.ui.graphics.Color.Transparent)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); menu = true },
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    c.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (c.unread) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (sub.isNotBlank()) {
                    Text(
                        sub,
                        Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (c.waiting || running || c.unread || (c.pinned && showPin)) {
                Box(Modifier.padding(start = 12.dp)) {
                    when {
                        c.waiting -> Icon(Icons.Rounded.WarningAmber, null, Modifier.size(16.dp), tint = Amber)
                        running -> StatusDot(true)
                        c.unread -> Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                        c.pinned && showPin -> Icon(Icons.Rounded.PushPin, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
        ConvActionMenus(vm, c, expanded = menu, onDismiss = { menu = false })
    }
}
