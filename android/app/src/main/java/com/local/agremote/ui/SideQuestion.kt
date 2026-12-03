package com.local.agremote.ui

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
    var confirmDelete by remember { mutableStateOf(false) }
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
    LaunchedEffect(steps.size, steps.lastOrNull()?.text?.length) { if (steps.isNotEmpty()) listState.animateScrollToItem(steps.size - 1) }

    AppBottomSheet(onDismissRequest = onClose, contentWindowInsets = { WindowInsets(0, 0, 0, 0) }) { _ ->
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).navigationBarsPadding().imePadding()) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("侧问"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    // 正在看以前的某个侧问时，可以删掉它
                    if (current != null) IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Rounded.Delete, tr("删除侧问"), tint = MaterialTheme.colorScheme.error)
                    }
                }
                Text(tr("在旁边另问一个问题：会参考当前对话的内容回答，但不会打断正在进行的任务，也不会混进主对话。"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            // 以前的侧问 + 新建
            LazyRow(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "new") {
                    FilterChip(selected = current == null, onClick = { current = null; input = "" },
                        leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) }, label = { Text(tr("新的侧问")) })
                }
                items(sides, key = { it.id }) { q ->
                    FilterChip(selected = current == q.id, onClick = { current = q.id },
                        label = { Text(q.title.ifBlank { tr("侧问") }, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 180.dp)) })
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
    val delId = current
    if (confirmDelete && delId != null) AppAlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(tr("删除这个侧问？")) },
        text = { Text(tr("删除后无法恢复，主对话不受影响。")) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = {
            confirmDelete = false
            scope.launch { if (vm.deleteSide(parentId, delId)) { current = null; steps = emptyList(); tick++ } }
        }) { Text(tr("删除"), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmDelete = false }) { Text(tr("取消")) } },
    )
}
