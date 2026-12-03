package com.local.agremote.ui

import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.KeyboardCommandKey
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.IconButton
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.asImageBitmap
import com.local.agremote.AppViewModel
import com.local.agremote.Conversation

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerContent(vm: AppViewModel, onClose: () -> Unit, onOpen: (String) -> Unit) {
    val list by vm.list.collectAsState()
    val link by vm.link.collectAsState()
    val chat by vm.chat.collectAsState()
    val projects by vm.projects.collectAsState()
    val convSort by vm.convSort.collectAsState()
    val convFilterUnread by vm.convFilterUnread.collectAsState()
    val groups by vm.groups.collectAsState()
    val groupNameMap = remember(groups) { groups.associate { it.id to it.name } }
    val active = list.filter { !it.archived }
    // 自动化开的对话：在自动化项目的对话记录里，或者对话自己记的项目是自动化项目
    val sidecarConvIds = remember(projects, list) {
        val sidecarIds = projects.filter { it.sidecar }.mapTo(HashSet()) { it.id }
        projects.filter { it.sidecar }.flatMapTo(HashSet()) { it.conversations } + list.filter { it.projectId in sidecarIds }.map { it.id }
    }
    fun convsOf(p: com.local.agremote.Project) = active.filter { it.id in p.conversations || (it.projectId.isNotBlank() && it.projectId == p.id) }
    // 同电脑端：普通项目都显示；自动化项目只在里面有对话时显示
    val shownProjects = remember(projects, active) { projects.filter { !it.sidecar || convsOf(it).isNotEmpty() } }
    val projectConvIds = remember(shownProjects, active) { shownProjects.flatMapTo(HashSet()) { p -> convsOf(p).map { it.id } } }
    var projectsOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.refreshProjects() }
    val filteredSorted = remember(active, convSort, convFilterUnread) {
        val f = if (convFilterUnread) active.filter { it.unread } else active
        if (convSort == "last_user_prompt") {
            f.sortedByDescending { it.lastPrompt.ifBlank { it.updated } }
        } else {
            f.sortedByDescending { it.updated }
        }
    }
    val pinnedSort by vm.pinnedSort.collectAsState()
    val pinnedOrder by vm.pinnedOrder.collectAsState()
    // 置顶会话按自己的排序方式；自定义顺序里没有的（新置顶的）排在最前面
    val pinnedConvs = remember(filteredSorted, pinnedSort, pinnedOrder) {
        val p = filteredSorted.filter { it.pinned }
        when (pinnedSort) {
            "custom" -> { val idx = pinnedOrder.withIndex().associate { it.value to it.index }; p.sortedBy { idx[it.id] ?: -1 } }
            "last_user_prompt" -> p.sortedByDescending { it.lastPrompt.ifBlank { it.updated } }
            else -> p.sortedByDescending { it.updated }
        }
    }
    var pinnedOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    var convsOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    var pinnedMenu by remember { mutableStateOf(false) }
    val standaloneConvs = remember(filteredSorted, projectConvIds) {
        filteredSorted.filter { !it.pinned && it.id !in projectConvIds }
    }
    val expandedProjects = remember { mutableStateMapOf<String, Boolean>() }
    var sortMenu by remember { mutableStateOf(false) }
    var creatingProject by remember { mutableStateOf(false) }

    val hosts by vm.hosts.collectAsState()
    val activeHostId by vm.activeHostId.collectAsState()
    val activeHost = hosts.find { it.id == activeHostId } ?: hosts.firstOrNull()
    var pickHostMenu by remember { mutableStateOf(false) }
    val avatar by vm.avatar.collectAsState()
    androidx.compose.runtime.LaunchedEffect(link) { if (avatar == null && link == com.local.agremote.Link.Online) vm.loadAvatar() }

    ModalDrawerSheet(Modifier.fillMaxHeight().width(316.dp), drawerContainerColor = MaterialTheme.colorScheme.surface) {
        // 顶部：标题 + 搜索；下面一行是连接状态和当前电脑
        Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Antigravity", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = { onOpen("recents") }) { Icon(Icons.Rounded.Search, tr("搜索")) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 左边是当前电脑，右边紧跟连接状态（绿点）
                if (activeHost != null) Box(Modifier.padding(end = 10.dp)) {
                    Surface(
                        onClick = { onOpen("hosts") },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Computer, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Text(activeHost.name.ifBlank { activeHost.host }, style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 110.dp))
                            if (hosts.size > 1) Icon(Icons.Rounded.ExpandMore, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    DropdownMenu(pickHostMenu, { pickHostMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                        hosts.forEach { h ->
                            DropdownMenuItem(
                                text = { Text(h.name.ifBlank { h.host }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                trailingIcon = {
                                    if (h.id == activeHostId) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk())
                                },
                                onClick = { pickHostMenu = false; vm.switchHost(h.id); onClose() },
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f)) { LinkLine(link) }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
        val listLoading by vm.listLoading.collectAsState()
        val listHasMore by vm.listHasMore.collectAsState()
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 80.dp)) {
            item(key = "drawer_nav") {
                DrawerRow(Icons.Rounded.Schedule, tr("自动化")) { onOpen("automations") }
                DrawerRow(Icons.Rounded.Extension, tr("自定义扩展")) { onOpen("customizations") }
            }
            // 置顶会话
            if (pinnedConvs.isNotEmpty()) {
                item(key = "sec_pinned") {
                    HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        SectionToggle(tr("置顶会话"), pinnedOpen, Modifier.weight(1f)) { pinnedOpen = !pinnedOpen }
                        Box {
                            IconButton(onClick = { pinnedMenu = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.MoreVert, tr("排序方式"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            DropdownMenu(pinnedMenu, { pinnedMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                                Text(tr("排序方式"), Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                listOf("last_updated" to tr("最近更新"), "last_user_prompt" to tr("最近提问"), "custom" to tr("自定义顺序")).forEach { (k, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        trailingIcon = { if (pinnedSort == k) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                        onClick = { pinnedMenu = false; vm.setPinnedSort(k, pinnedConvs.map { it.id }) },
                                    )
                                }
                                if (pinnedSort == "custom") Text(tr("长按置顶的对话，可以上移或下移"), Modifier.padding(horizontal = 14.dp, vertical = 6.dp).widthIn(max = 220.dp),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (pinnedOpen) items(pinnedConvs, key = { "pin_${it.id}" }) { c ->
                    val ids = pinnedConvs.map { it.id }
                    val i = ids.indexOf(c.id)
                    ConvItem(
                        vm = vm, c = c, selected = c.id == chat.id,
                        isAuto = c.isAutomation || c.id in sidecarConvIds,
                        timeIso = if (pinnedSort == "last_user_prompt") c.lastPrompt.ifBlank { c.updated } else c.updated,
                        groupTag = groupNameMap[c.groupId],
                        // 自定义顺序：长按菜单里可以上移/下移（同电脑端右键菜单的 Move Up / Move Down）
                        onMoveUp = if (pinnedSort == "custom" && i > 0) ({ vm.movePinned(c.id, true, ids) }) else null,
                        onMoveDown = if (pinnedSort == "custom" && i < ids.size - 1) ({ vm.movePinned(c.id, false, ids) }) else null,
                        onDragReorder = { steps -> vm.movePinnedBy(c.id, steps, ids) },
                    ) { vm.openChat(c.id); onClose() }
                }
            }
            // 项目列表（带排序/筛选与新建项目按钮，可展开查看项目下对话）
            item(key = "sec_projects") {
                HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 点标题折叠/展开整个项目列表（同电脑端）
                    SectionToggle(tr("项目列表"), projectsOpen, Modifier.weight(1f)) { projectsOpen = !projectsOpen }
                    Box {
                        val filterActive = convFilterUnread || convSort != "last_updated"
                        IconButton(onClick = { sortMenu = true }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Rounded.Tune, tr("排序与筛选"), Modifier.size(18.dp),
                                tint = if (filterActive) accentText() else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(sortMenu, { sortMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                            Text(tr("排序方式"), Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            DropdownMenuItem(
                                text = { Text(tr("最近更新")) },
                                trailingIcon = { if (convSort == "last_updated") Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                onClick = { sortMenu = false; vm.setConvSort("last_updated") },
                            )
                            DropdownMenuItem(
                                text = { Text(tr("最近提问")) },
                                trailingIcon = { if (convSort == "last_user_prompt") Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                onClick = { sortMenu = false; vm.setConvSort("last_user_prompt") },
                            )
                            HorizontalDivider()
                            Text(tr("筛选"), Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            DropdownMenuItem(
                                text = { Text(tr("仅看未读")) },
                                trailingIcon = { if (convFilterUnread) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                onClick = { sortMenu = false; vm.setConvFilterUnread(!convFilterUnread) },
                            )
                        }
                    }
                    IconButton(onClick = { creatingProject = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.CreateNewFolder, tr("新建项目"), Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (projectsOpen) shownProjects.forEach { proj ->
                val projConvs = filteredSorted.filter { it.id in proj.conversations || (it.projectId.isNotBlank() && it.projectId == proj.id) }
                val expanded = expandedProjects[proj.id] == true
                item(key = "proj_hdr_${proj.id}") {
                    var projMenu by remember { mutableStateOf(false) }
                    val haptic = LocalHapticFeedback.current
                    Box {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = { expandedProjects[proj.id] = !expanded }, onLongClick = {
                                // 长按：重命名、删除、在项目中新建对话（自动化项目由自动化管理，不在这里改）
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress); projMenu = true
                            })
                            .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (expanded) Icons.Rounded.ExpandMore else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(4.dp))
                        Box {
                            Icon(
                                if (expanded) Icons.Rounded.FolderOpen else Icons.Rounded.Folder,
                                null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            // 自动化项目：文件夹右下角带个小时钟（同电脑端）
                            if (proj.sidecar) Icon(Icons.Rounded.Schedule, null,
                                Modifier.align(Alignment.BottomEnd).offset(x = 3.dp, y = 3.dp).size(10.dp)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(proj.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (projConvs.isNotEmpty()) {
                            Text("${projConvs.size}", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(end = 2.dp))
                        }
                        IconButton(
                            onClick = { vm.newChatInProject(proj.id); onClose() },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Rounded.Add, tr("在项目中新建对话"), Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    ProjectMenus(vm, proj, projMenu, onDismiss = { projMenu = false }, onNewChat = { vm.newChatInProject(proj.id); onClose() }, onEditProject = { onOpen("project:${proj.id}") })
                    }
                }
                if (expanded) {
                    if (projConvs.isEmpty()) {
                        item(key = "proj_empty_${proj.id}") {
                            Text(
                                tr("还没有对话"),
                                Modifier.padding(start = 36.dp, top = 4.dp, bottom = 6.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(projConvs, key = { "proj_${proj.id}_${it.id}" }) { c ->
                            ConvItem(
                                vm = vm, c = c, selected = c.id == chat.id,
                                isAuto = c.isAutomation || c.id in sidecarConvIds,
                                timeIso = if (convSort == "last_user_prompt") c.lastPrompt.ifBlank { c.updated } else c.updated,
                                groupTag = groupNameMap[c.groupId],
                                indent = 16.dp,
                            ) { vm.openChat(c.id); onClose() }
                        }
                    }
                }
            }
            // 会话列表（不属于任何项目的对话）
            item(key = "sec_convs") {
                HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionToggle(tr("会话列表"), convsOpen, Modifier.weight(1f)) { convsOpen = !convsOpen }
                    IconButton(onClick = { vm.newChat(); onClose() }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Add, tr("新建对话"), Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (convsOpen) items(standaloneConvs, key = { it.id }) { c ->
                ConvItem(
                    vm = vm, c = c, selected = c.id == chat.id,
                    isAuto = c.isAutomation || c.id in sidecarConvIds,
                    timeIso = if (convSort == "last_user_prompt") c.lastPrompt.ifBlank { c.updated } else c.updated,
                    groupTag = groupNameMap[c.groupId],
                ) { vm.openChat(c.id); onClose() }
            }
            if (active.isEmpty() && listLoading) {
                item(key = "drawer_loading") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.2.dp)
                    }
                }
            } else if (listHasMore && convsOpen) { // 先看还有没有下一页：这一页可能全是归档的，显示出来的为 0 也要继续加载
                item(key = "drawer_more") {
                    androidx.compose.runtime.LaunchedEffect(list.size) { vm.loadMoreConversations() }
                    Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.material3.CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.2.dp)
                    }
                }
            } else if (convsOpen && standaloneConvs.isEmpty() && pinnedConvs.isEmpty()) {
                item(key = "drawer_empty") {
                    Text(
                        if (convFilterUnread) tr("没有未读对话") else tr("还没有对话"),
                        Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        // 底部：头像（设置）+ 新建对话，压在一层渐变上，列表滑到下面时慢慢淡出（照 Claude）
        val bg = MaterialTheme.colorScheme.surface
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(96.dp)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(
                0f to bg.copy(alpha = 0f), 0.45f to bg.copy(alpha = 0.92f), 1f to bg)))
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Surface(onClick = { onOpen("settings") }, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(46.dp)) {
                val av = avatar
                if (av != null) androidx.compose.foundation.Image(av.asImageBitmap(), tr("设置"),
                    Modifier.fillMaxSize().clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                else Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Settings, tr("设置")) }
            }
            Spacer(Modifier.weight(1f))
            // 新建对话：右下角一颗小胶囊（Material You 下 primary 已在 Theme.kt 映射为中间色 primaryContainer）
            Button(onClick = { vm.newChat(); onClose() }, modifier = Modifier.height(46.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )) {
                Icon(Icons.Rounded.Add, null, Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr("新建对话"), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        }
    }
    if (creatingProject) {
        ProjectDialog(
            title = tr("新建项目"),
            initName = "",
            showFolder = true,
            onDismiss = { creatingProject = false },
            onOk = { n, f -> creatingProject = false; vm.createProject(n, f) },
        )
    }
}

/** 侧边栏分区标题：点一下折叠/展开，右边的小箭头表示当前状态 */
@Composable
private fun SectionToggle(label: String, open: Boolean, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggle).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(if (open) Icons.Rounded.ExpandMore else Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
            Modifier.padding(start = 2.dp).size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 侧边栏里的一行：图标 + 文字，选中时灰色圆角底。 */
@Composable
private fun DrawerRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean = false, onClick: () -> Unit) {
    val s = MaterialTheme.colorScheme.surface
    val isLight = (s.red * 0.299f + s.green * 0.587f + s.blue * 0.114f) > 0.5f
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .background(if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else androidx.compose.ui.graphics.Color.Transparent)
        .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(22.dp), tint = if (isLight) androidx.compose.ui.graphics.Color.Black else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ProjectDialog(title: String, initName: String, showFolder: Boolean, onDismiss: () -> Unit, onOk: (String, String) -> Unit) {
    var name by remember { mutableStateOf(initName) }
    var folder by remember { mutableStateOf("") }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(tr("名称")) })
                if (showFolder) OutlinedTextField(folder, { folder = it }, singleLine = true, label = { Text(tr("电脑上的文件夹（可不填）")) },
                    placeholder = { Text("D:/Projects/xxx") })
            }
        },
        confirmButton = { TextButton(onClick = { onOk(name.trim(), folder.trim()) }, enabled = name.isNotBlank()) { Text(tr("好")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("取消")) } },
    )
}

private fun shortRelTime(iso: String): String {
    val t = runCatching { java.time.Instant.parse(iso).toEpochMilli() }.getOrNull() ?: return ""
    val d = ((System.currentTimeMillis() - t) / 1000).coerceAtLeast(0)
    return when {
        d < 60 -> "1m"
        d < 3600 -> "${d / 60}m"
        d < 86400 -> "${d / 3600}h"
        d < 86400 * 30 -> "${d / 86400}d"
        else -> "${d / (86400 * 30)}mo"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConvItem(
    vm: AppViewModel,
    c: Conversation,
    selected: Boolean,
    isAuto: Boolean = false,
    timeIso: String = c.updated,
    groupTag: String? = null,
    indent: androidx.compose.ui.unit.Dp = 0.dp,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onDragReorder: ((Int) -> Unit)? = null,
    onClick: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val running = isRunning(c.status)
    val hasStatusDot = c.waiting || running || c.unread
    // 可拖动排序时：长按先弹菜单；手指不松开继续拖，菜单收起、这一行跟着手指走，松手按移动的行数换位置
    var dragY by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var rowH by remember { androidx.compose.runtime.mutableIntStateOf(1) }
    val startDragPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.toPx() }
    val press = if (onDragReorder == null)
        Modifier.combinedClickable(onClick = onClick, onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); menu = true })
    else Modifier.clickable(onClick = onClick).pointerInput(c.id) {
        detectDragGesturesAfterLongPress(
            // 长按震一下：松手时没拖动就弹菜单；按住接着拖就是调整顺序（不弹菜单，免得菜单抢走手势）
            onDragStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); dragY = 0f; dragging = false },
            onDrag = { change, amount ->
                change.consume()
                dragY += amount.y
                if (!dragging && kotlin.math.abs(dragY) > startDragPx) dragging = true
            },
            onDragEnd = {
                if (dragging) { val steps = kotlin.math.round(dragY / rowH).toInt(); if (steps != 0) onDragReorder(steps) }
                else menu = true
                dragging = false; dragY = 0f
            },
            onDragCancel = { dragging = false; dragY = 0f },
        )
    }

    Box(Modifier.zIndex(if (dragging) 1f else 0f).graphicsLayer {
        translationY = if (dragging) dragY else 0f
        shadowElevation = if (dragging) 6.dp.toPx() else 0f
        shape = RoundedCornerShape(12.dp); clip = dragging // 阴影和底色都按行的圆角走，不再多出一圈方框
    }
        .onSizeChanged { rowH = it.height.coerceAtLeast(1) }) {
        Row(Modifier.fillMaxWidth().padding(start = indent).clip(RoundedCornerShape(12.dp))
            .background(if (selected || dragging) MaterialTheme.colorScheme.surfaceContainerHighest else androidx.compose.ui.graphics.Color.Transparent)
            .then(press)
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(c.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (c.unread) FontWeight.SemiBold else FontWeight.Normal)
                if (!groupTag.isNullOrBlank()) {
                    Text(groupTag, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(8.dp))
            // 自动化/定时任务开的对话：时钟图标放在右侧时间（圆点）的左边（同电脑端）
            if (isAuto) {
                Icon(Icons.Rounded.Schedule, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
            }
            // 右侧：有未读/运行中/待确认时显示主题强调色圆点，否则显示紧凑相对时间（如 2h、5d、3d）
            if (hasStatusDot) {
                Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            } else {
                Text(shortRelTime(timeIso), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        ConvActionMenus(vm, c, expanded = menu, onDismiss = { menu = false }, onMoveUp = onMoveUp, onMoveDown = onMoveDown)
    }
}

/** 对话操作菜单（侧边栏长按和聊天页右上角「⋮」共用）：重命名、置顶、已读/未读、复制、移到项目、归档、删除。 */
@Composable
fun ConvActionMenus(
    vm: AppViewModel,
    c: Conversation,
    expanded: Boolean,
    onDismiss: () -> Unit,
    showNewChat: Boolean = false,
    onCommandPalette: (() -> Unit)? = null,
    onOverview: (() -> Unit)? = null,
    onSideQuestion: (() -> Unit)? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
) {
    var subMenu by remember(c.id) { mutableStateOf<String?>(null) }
    var renaming by remember(c.id) { mutableStateOf(false) }
    var deleting by remember(c.id) { mutableStateOf(false) }
    var creatingGroup by remember(c.id) { mutableStateOf(false) }
    val projects by vm.projects.collectAsState()
    val groups by vm.groups.collectAsState()

    // 每次打开菜单时从一级菜单开始（关闭时不立即重置，避免淡出期间画面回滑）
    LaunchedEffect(expanded) { if (expanded) subMenu = null }

    DropdownMenu(expanded, onDismiss, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
        val slideSpec = tween<IntOffset>(220, easing = FastOutSlowInEasing)
        val fadeSpec = tween<Float>(220, easing = FastOutSlowInEasing)
        val sizeSpec = tween<IntSize>(220, easing = FastOutSlowInEasing)
        AnimatedContent(
            targetState = subMenu,
            transitionSpec = {
                val forward = targetState != null && initialState == null
                ((slideInHorizontally(slideSpec) { if (forward) it else -it } + fadeIn(fadeSpec)) togetherWith
                    (slideOutHorizontally(slideSpec) { if (forward) -it else it } + fadeOut(fadeSpec)))
                    .using(SizeTransform(clip = true) { _, _ -> sizeSpec })
            },
            label = "conv_action_submenu",
        ) { page ->
            Column(Modifier.widthIn(min = 200.dp)) {
                when (page) {
                    null -> {
                        if (showNewChat) {
                            DropdownMenuItem(text = { Text(tr("新建对话")) }, leadingIcon = { Icon(Icons.Rounded.EditNote, null) },
                                onClick = { onDismiss(); vm.newChat() })
                            if (onCommandPalette != null) DropdownMenuItem(text = { Text(tr("命令面板")) }, leadingIcon = { Icon(Icons.Rounded.KeyboardCommandKey, null) },
                                onClick = { onDismiss(); onCommandPalette() })
                            if (onOverview != null) DropdownMenuItem(text = { Text(tr("概览")) }, leadingIcon = { Icon(Icons.Rounded.SpaceDashboard, null) },
                                onClick = { onDismiss(); onOverview() })
                            // 侧问：在旁边问点别的，不打断主对话（同电脑端 Side Question）
                            if (onSideQuestion != null) DropdownMenuItem(text = { Text(tr("侧问")) }, leadingIcon = { Icon(Icons.Rounded.QuestionAnswer, null) },
                                onClick = { onDismiss(); onSideQuestion() })
                            HorizontalDivider()
                        }
                        DropdownMenuItem(text = { Text(tr("重命名")) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = { onDismiss(); renaming = true })
                        DropdownMenuItem(text = { Text(if (c.pinned) tr("取消置顶") else tr("置顶")) },
                            leadingIcon = { Icon(if (c.pinned) Icons.Outlined.PushPin else Icons.Rounded.PushPin, null) },
                            onClick = { onDismiss(); vm.setPinned(c.id, !c.pinned) })
                        if (onMoveUp != null) DropdownMenuItem(text = { Text(tr("上移")) }, leadingIcon = { Icon(Icons.Rounded.ArrowUpward, null) },
                            onClick = { onDismiss(); onMoveUp() })
                        if (onMoveDown != null) DropdownMenuItem(text = { Text(tr("下移")) }, leadingIcon = { Icon(Icons.Rounded.ArrowDownward, null) },
                            onClick = { onDismiss(); onMoveDown() })
                        DropdownMenuItem(text = { Text(if (c.unread) tr("标为已读") else tr("标为未读")) },
                            leadingIcon = { Icon(if (c.unread) Icons.Rounded.MarkChatRead else Icons.Rounded.MarkChatUnread, null) },
                            onClick = { onDismiss(); vm.setUnread(c.id, !c.unread) })
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text(tr("复制")) }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                            trailingIcon = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                            onClick = { subMenu = "copy" })
                        DropdownMenuItem(text = { Text(tr("移动到项目")) }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null) },
                            trailingIcon = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                            onClick = { subMenu = "move" })
                        DropdownMenuItem(text = { Text(tr("移动到分组")) }, leadingIcon = { Icon(Icons.Rounded.Widgets, null) },
                            trailingIcon = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                            onClick = { subMenu = "group" })
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text(tr("归档")) }, leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                            onClick = { onDismiss(); vm.setArchived(c.id, true) })
                        DropdownMenuItem(text = { Text(tr("删除"), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                            onClick = { onDismiss(); deleting = true })
                    }
                    "copy" -> {
                        DropdownMenuItem(
                            text = { Text(tr("复制"), fontWeight = FontWeight.Medium) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) },
                            onClick = { subMenu = null },
                        )
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text(tr("复制")) }, onClick = { onDismiss(); vm.copyConversation(c.id) })
                        DropdownMenuItem(text = { Text(tr("复制") + " · Title") }, onClick = { onDismiss(); vm.copy(c.title) })
                        DropdownMenuItem(text = { Text(tr("复制") + " · ID") }, onClick = { onDismiss(); vm.copy(c.id) })
                    }
                    "move" -> {
                        DropdownMenuItem(
                            text = { Text(tr("移动到项目"), fontWeight = FontWeight.Medium) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) },
                            onClick = { subMenu = null },
                        )
                        HorizontalDivider()
                        val cur = projects.find { c.id in it.conversations }
                        projects.filter { !it.sidecar }.forEach { p ->
                            DropdownMenuItem(text = { Text(p.name) }, leadingIcon = { Icon(Icons.Rounded.Folder, null) },
                                trailingIcon = { if (p.id == cur?.id) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                onClick = { onDismiss(); if (p.id != cur?.id) vm.moveConversation(c.id, p.id) })
                        }
                        if (projects.none { !it.sidecar }) DropdownMenuItem(text = { Text(tr("还没有项目")) }, enabled = false, onClick = {})
                        if (cur != null) DropdownMenuItem(text = { Text(tr("移出项目")) }, onClick = { onDismiss(); vm.moveConversation(c.id, "") })
                    }
                    "group" -> {
                        DropdownMenuItem(
                            text = { Text(tr("移动到分组"), fontWeight = FontWeight.Medium) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) },
                            onClick = { subMenu = null },
                        )
                        HorizontalDivider()
                        groups.forEach { g ->
                            val isCur = c.groupId == g.id
                            DropdownMenuItem(
                                text = { Text(g.name) },
                                leadingIcon = { Icon(Icons.Rounded.Folder, null) },
                                trailingIcon = { if (isCur) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                onClick = { onDismiss(); vm.moveToGroup(c.id, if (isCur) "" else g.id) },
                            )
                        }
                        if (groups.isNotEmpty()) HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(tr("新建分组")) },
                            leadingIcon = { Icon(Icons.Rounded.Add, null) },
                            onClick = { onDismiss(); creatingGroup = true },
                        )
                        if (c.groupId.isNotBlank()) {
                            DropdownMenuItem(
                                text = { Text(tr("移出分组")) },
                                onClick = { onDismiss(); vm.moveToGroup(c.id, "") },
                            )
                        }
                    }
                }
            }
        }
    }

    if (creatingGroup) {
        var gn by remember { mutableStateOf("") }
        AppAlertDialog(
            onDismissRequest = { creatingGroup = false },
            title = { Text(tr("新建分组")) },
            text = { OutlinedTextField(gn, { gn = it }, singleLine = true, label = { Text(tr("名称")) }) },
            confirmButton = {
                TextButton(onClick = { creatingGroup = false; vm.createGroup(gn.trim(), moveCid = c.id) }, enabled = gn.isNotBlank()) {
                    Text(tr("创建"))
                }
            },
            dismissButton = { TextButton(onClick = { creatingGroup = false }) { Text(tr("取消")) } },
        )
    }

    if (renaming) {
        var t by remember { mutableStateOf(c.title) }
        AppAlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text(tr("重命名")) },
            text = { OutlinedTextField(t, { t = it }, singleLine = true) },
            confirmButton = { TextButton(onClick = { renaming = false; vm.rename(c.id, t) }, enabled = t.isNotBlank()) { Text(tr("保存")) } },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text(tr("取消")) } },
        )
    }
    if (deleting) DeleteDialog(c.title, onDismiss = { deleting = false }) { deleting = false; vm.delete(c.id) }
}

@Composable
fun DeleteDialog(title: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("删除对话")) },
        text = { Text("「$title」") },
        confirmButton = { TextButton(onClick = onConfirm) { Text(tr("删除"), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("取消")) } },
    )
}
