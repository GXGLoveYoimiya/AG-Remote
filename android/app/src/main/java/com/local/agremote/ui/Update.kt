package com.local.agremote.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.local.agremote.AppViewModel

/** 更新说明是中英双语（“## 中文”“## English”两段）：只显示和界面语言对应的那段 */
private fun notesFor(notes: String, lang: String): String {
    val zh = Regex("(?m)^##\\s*中文\\s*$").find(notes)
    val en = Regex("(?m)^##\\s*English\\s*$").find(notes)
    if (zh == null || en == null) return notes.trim()
    val (a, b) = if (zh.range.first < en.range.first) zh to en else en to zh
    val first = notes.substring(a.range.last + 1, b.range.first).trim()
    val second = notes.substring(b.range.last + 1).trim()
    val wantZh = lang.startsWith("zh")
    return if ((a === zh) == wantZh) first else second
}

/** 启动时检查更新：有新版本就弹窗显示更新说明，问要不要更新 */
@Composable
fun UpdateDialog(vm: AppViewModel) {
    val paired by vm.paired.collectAsState()
    LaunchedEffect(paired) { if (paired) vm.checkUpdate() } // 首次配对成功后也会查一次
    val u by vm.update.collectAsState()
    val progress by vm.updateProgress.collectAsState()
    val info = u ?: return
    val lang = LocalAppLang.current
    val downloading = progress != null
    AppAlertDialog(
        onDismissRequest = { if (!downloading) vm.dismissUpdate() },
        title = { Text(tr("发现新版本 {0}").replace("{0}", info.version)) },
        text = {
            Column {
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                    // 和其他弹窗的正文一样：14sp、次要文字颜色
                    Markdown(notesFor(info.notes, lang), Modifier.fillMaxWidth(), sizeSp = 14f, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (downloading) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(progress = { progress ?: 0f }, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { vm.installUpdate() }, enabled = !downloading) {
                Text(if (downloading) tr("正在下载…") else tr("更新"))
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.dismissUpdate() }, enabled = !downloading) { Text(tr("以后再说")) }
        },
    )
}
