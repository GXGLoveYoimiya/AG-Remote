package com.local.agremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.agremote.AppViewModel
import com.local.agremote.Attachments
import com.local.agremote.FileChange
import com.local.agremote.StepAttachment

private val AddColor = Color(0xFF2E9E5B)

/** 一行差异：行号（旧或新）、标记、内容；mark 为 '@' 表示两段之间的分隔。 */
private data class DiffRow(val no: Int, val mark: Char, val text: String)

private fun rowsOf(f: FileChange): List<DiffRow> = buildList {
    f.hunks.forEachIndexed { i, h ->
        if (i > 0) add(DiffRow(0, '@', ""))
        var o = h.oldStart; var n = h.newStart
        h.lines.forEach { l ->
            val m = l.firstOrNull() ?: ' '
            add(DiffRow(if (m == '-') o else n, m, l.drop(1)))
            if (m != '+') o++
            if (m != '-') n++
        }
    }
}

/**
 * 审查页（完整改动）：每个文件改动前后的全部差异，点文件展开。
 * version 变化时重新读取；电脑端是旧版本、没有这个接口时显示 fallback。
 */
@Composable
fun FullReview(vm: AppViewModel, chatId: String, version: Any?, modifier: Modifier, empty: @Composable () -> Unit, fallback: @Composable () -> Unit) {
    var files by remember(chatId) { mutableStateOf<List<FileChange>?>(null) }
    var failed by remember(chatId) { mutableStateOf(false) }
    val opened = remember(chatId) { mutableStateMapOf<String, Boolean>() }
    val details = remember(chatId) { mutableStateMapOf<String, FileChange>() }
    LaunchedEffect(chatId, version) {
        val r = vm.fileChanges(chatId)
        if (r == null) { if (files == null) failed = true } else {
            // 内容又变了的文件，展开着的重新读，收着的下次展开再读
            r.forEach { f -> if (details[f.path]?.updated != f.updated) details.remove(f.path) }
            files = r; failed = false
        }
    }
    val list = files
    when {
        list == null && failed -> fallback()
        list == null -> Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) }
        list.isEmpty() -> empty()
        else -> LazyColumn(modifier.noSheetOverscroll(), contentPadding = PaddingValues(16.dp)) {
            list.forEach { f -> fileItems(vm, chatId, f, opened, details) }
        }
    }
}

private fun LazyListScope.fileItems(vm: AppViewModel, chatId: String, f: FileChange,
                                    opened: MutableMap<String, Boolean>, details: MutableMap<String, FileChange>) {
    val open = opened[f.path] == true
    val detail = details[f.path]
    item(key = "h:${f.path}") {
        if (open && detail == null) LaunchedEffect(f.path, f.updated) {
            details[f.path] = vm.fileChanges(chatId, f.path)?.firstOrNull() ?: f.copy(unsupported = true)
        }
        val shape = if (open) RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp) else RoundedCornerShape(20.dp)
        Row(Modifier.fillMaxWidth().clip(shape).background(sheetCardColor()).clickable { opened[f.path] = !open }.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Code, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val state = when (f.status) { "added" -> tr("新文件"); "deleted" -> tr("已删除"); else -> null }
                Row { // 状态单独放，路径太长时只省略路径
                    if (state != null) Text("$state · ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    Text(f.dir, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.StartEllipsis)
                }
            }
            Spacer(Modifier.width(8.dp))
            if (f.additions > 0) Text("+${f.additions}", style = MaterialTheme.typography.labelMedium, color = AddColor)
            if (f.deletions > 0) Text(" -${f.deletions}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.width(4.dp))
            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (open) {
        if (detail != null && !detail.unsupported) {
            val rows = rowsOf(detail)
            items(rows.size, key = { "l:${f.path}:$it" }, contentType = { "line" }) { DiffLine(rows[it]) }
        }
        item(key = "f:${f.path}") {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)).background(sheetCardColor())
                .padding(horizontal = 12.dp, vertical = 4.dp)) {
                val note = when {
                    detail == null -> null
                    detail.unsupported -> tr("文件太大或不是文本，无法对比")
                    detail.truncated -> tr("改动太长，后面的没有显示")
                    detail.hunks.isEmpty() -> tr("内容没有变化")
                    else -> null
                }
                if (detail == null) CircularProgressIndicator(Modifier.padding(8.dp).size(20.dp), strokeWidth = 2.dp)
                if (note != null) Text(note, Modifier.padding(4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (f.status != "deleted") TextButton(onClick = {
                    vm.openPreview(vm.previewOf(StepAttachment(f.name, Attachments.mimeOf(f.name), f.path)))
                }, modifier = Modifier.align(Alignment.End)) { Text(tr("查看完整文件")) }
            }
        }
    }
    item(key = "g:${f.path}") { Spacer(Modifier.height(10.dp)) }
}

/** 长行自动换行，不用左右拖。 */
@Composable
private fun DiffLine(r: DiffRow) {
    val base = Modifier.fillMaxWidth().background(sheetCardColor())
    if (r.mark == '@') {
        Text("⋯", base.padding(vertical = 2.dp), textAlign = TextAlign.Center, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
        return
    }
    val red = MaterialTheme.colorScheme.error
    val (bg, fg) = when (r.mark) {
        '+' -> AddColor.copy(alpha = 0.13f) to AddColor
        '-' -> red.copy(alpha = 0.10f) to red
        else -> Color.Transparent to MaterialTheme.colorScheme.outline
    }
    Row(base.background(bg).padding(end = 10.dp)) {
        Text("${r.no}", Modifier.width(38.dp).padding(end = 6.dp), textAlign = TextAlign.End, fontFamily = FontFamily.Monospace,
            fontSize = 10.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.outline, maxLines = 1)
        Text(r.mark.toString(), Modifier.width(12.dp), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp, color = fg)
        Text(r.text, Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 16.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}
