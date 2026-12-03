package com.local.agremote.ui

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.local.agremote.AppViewModel
import com.local.agremote.SideQuestion
import com.local.agremote.Step
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 侧问面板（同电脑端 Antigravity 的 Side Question）：带着主对话的上下文另问一个问题，
 * 不打断主对话、也不会混进主对话的上下文。上面一排是这个对话以前的侧问，可以点开接着问。
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SideQuestionSheet(vm: AppViewModel, parentId: String, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var sides by remember { mutableStateOf<List<SideQuestion>>(emptyList()) }
    var current by remember { mutableStateOf<String?>(null) } // null = 新的侧问
    var steps by remember { mutableStateOf<List<Step>>(emptyList()) }
    var running by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    var deleting by remember { mutableStateOf<SideQuestion?>(null) }
    var renaming by remember { mutableStateOf<SideQuestion?>(null) }
    var renameText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(parentId, tick) { sides = vm.sideQuestions(parentId) }
    // 打开某个侧问：读它的问答；还在回答时每 1.5 秒刷新
    LaunchedEffect(current, tick) {
        val sid = current ?: run { steps = emptyList(); running = false; return@LaunchedEffect }
        while (true) {
            val total = sides.firstOrNull { it.id == sid }?.steps ?: 0
            val r = vm.sideSteps(sid, total)
            if (r != null) { steps = r.first; running = r.second }
            if (!running) break
            delay(1500)
            sides = vm.sideQuestions(parentId) // 步数在涨，跟着更新，下次只读最后一段
        }
        sides = vm.sideQuestions(parentId)
    }
    // 打开侧问或问了新问题：定位到你问的那一句（问题在顶上，回答接在下面），而不是滚到最底
    val lastAsk = steps.indexOfLast { it.kind == "user" }
    LaunchedEffect(current, lastAsk) { if (lastAsk >= 0) listState.scrollToItem(lastAsk) }

    AppBottomSheet(onDismissRequest = onClose, contentWindowInsets = { WindowInsets(0, 0, 0, 0) }) { _ ->
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).navigationBarsPadding().imePadding()) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(tr("侧问"), style = MaterialTheme.typography.titleMedium)
                Text(tr("在旁边另问一个问题：会参考当前对话的内容回答，但不会打断正在进行的任务，也不会混进主对话。"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            // 以前的侧问 + 新建
            LazyRow(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                item(key = "new") {
                    val selNew = current == null
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selNew) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                        border = if (selNew) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.height(32.dp).clip(RoundedCornerShape(8.dp)).combinedClickable(onClick = { current = null; input = "" }),
                    ) {
                        Row(Modifier.padding(start = 8.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("新的侧问"), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                items(sides, key = { it.id }) { q ->
                    var menu by remember { mutableStateOf(false) }
                    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                    val sel = current == q.id
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                            border = if (sel) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.height(32.dp).clip(RoundedCornerShape(8.dp)).combinedClickable(
                                onClick = { current = q.id },
                                onLongClick = { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); menu = true },
                            ),
                        ) {
                            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(q.title.ifBlank { tr("侧问") }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelLarge, modifier = Modifier.widthIn(max = 180.dp))
                            }
                        }
                        DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                            DropdownMenuItem(text = { Text(tr("重命名")) }, leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                onClick = { menu = false; renaming = q; renameText = q.title })
                            DropdownMenuItem(text = { Text(tr("删除"), color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = MaterialTheme.colorScheme.error) },
                                onClick = { menu = false; deleting = q })
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (current == null && steps.isEmpty()) {
                    Text(tr("问点什么吧，比如“刚才这一步为什么这么做？”"), Modifier.align(Alignment.Center).padding(32.dp),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else LazyColumn(Modifier.fillMaxWidth().sheetFlingGuard(), state = listState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(steps, key = { it.i }) { st ->
                        when (st.kind) {
                            "user" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(18.dp), modifier = Modifier.widthIn(max = 300.dp)) {
                                    Text(st.text, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            "error" -> Text(st.text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            else -> Markdown(st.text, Modifier.fillMaxWidth(), sizeSp = 15f)
                        }
                    }
                    if (running) item(key = "running") { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(input, { input = it }, Modifier.weight(1f), placeholder = { Text(tr("输入侧问")) }, maxLines = 4,
                    shape = RoundedCornerShape(22.dp))
                IconButton(onClick = {
                    val q = input.trim(); if (q.isEmpty() || sending) return@IconButton
                    sending = true
                    scope.launch {
                        val sid = vm.askSide(parentId, q, current)
                        sending = false
                        if (sid != null) { input = ""; sides = vm.sideQuestions(parentId); current = sid; running = true; tick++ } // 先拿到新侧问的步数，只读最后一段
                    }
                }, enabled = !sending && !running && input.isNotBlank()) {
                    if (sending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Icon(Icons.AutoMirrored.Rounded.Send, tr("发送"))
                }
            }
        }
    }
    val del = deleting
    if (del != null) AppAlertDialog(
        onDismissRequest = { deleting = null },
        title = { Text(tr("删除这个侧问？")) },
        text = { Text(tr("删除后无法恢复，主对话不受影响。")) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = {
            deleting = null
            scope.launch { if (vm.deleteSide(parentId, del.id)) { if (current == del.id) { current = null; steps = emptyList() }; tick++ } }
        }) { Text(tr("删除"), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { deleting = null }) { Text(tr("取消")) } },
    )
    val ren = renaming
    if (ren != null) AppAlertDialog(
        onDismissRequest = { renaming = null },
        title = { Text(tr("重命名")) },
        text = { OutlinedTextField(renameText, { renameText = it }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { androidx.compose.material3.TextButton(enabled = renameText.isNotBlank(), onClick = {
            renaming = null
            scope.launch { if (vm.renameSide(parentId, ren.id, renameText.trim())) tick++ }
        }) { Text(tr("好")) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { renaming = null }) { Text(tr("取消")) } },
    )
}
