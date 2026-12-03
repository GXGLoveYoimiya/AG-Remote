package com.local.agremote.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.agremote.AppViewModel
import com.local.agremote.ProjectGrants
import java.text.NumberFormat
import java.util.Locale

private data class RuleEntry(val action: String, val mode: String, val value: String)

private val RULE_RE = Regex("^([^(]+)\\((.*)\\)$")

private fun parseRuleEntries(grants: ProjectGrants, actions: List<String>): List<RuleEntry> {
    val map = LinkedHashMap<String, RuleEntry>()
    fun add(list: List<String>, mode: String) {
        for (raw in list) {
            val m = RULE_RE.matchEntire(raw.trim()) ?: continue
            val act = m.groupValues[1]
            if (act !in actions) continue
            val v = m.groupValues[2].trim()
            if (v.isEmpty()) continue
            val key = "$act\u0000$v"
            val prev = map[key]
            if (prev == null || mode == "deny" || (prev.mode == "allow" && mode == "ask")) {
                map[key] = RuleEntry(act, mode, v)
            }
        }
    }
    add(grants.allow, "allow")
    add(grants.ask, "ask")
    add(grants.deny, "deny")
    return map.values.sortedWith(compareBy<RuleEntry> { it.action }.thenBy { it.mode }.thenBy { it.value })
}

private fun replaceRuleEntries(grants: ProjectGrants, actions: List<String>, updated: List<RuleEntry>): ProjectGrants {
    fun keep(list: List<String>) = list.filter { raw ->
        val m = RULE_RE.matchEntire(raw.trim())
        m == null || m.groupValues[1] !in actions
    }.toMutableList()
    val allow = keep(grants.allow)
    val ask = keep(grants.ask)
    val deny = keep(grants.deny)
    for (r in updated) {
        val token = "${r.action}(${r.value.trim()})"
        when (r.mode) {
            "allow" -> allow.add(token)
            "ask" -> ask.add(token)
            "deny" -> deny.add(token)
        }
    }
    return ProjectGrants(allow, ask, deny)
}

private enum class GrantCategory(val actions: List<String>) {
    FILE(listOf("read_file", "write_file")),
    NETWORK(listOf("read_url")),
    TERMINAL(listOf("command", "unsandboxed")),
    MCP(listOf("mcp")),
    PLUGIN(listOf("plugin")),
}

/**
 * 项目设置页（对齐电脑端 Antigravity Project Settings）：
 * 顶部改名、文件夹列表、权限预设与 5 类允许/拒绝规则、自定义扩展 Token 占用、技能库、插件、危险区域删除。
 */
@Composable
fun ProjectSettingsScreen(vm: AppViewModel, projectId: String, onBack: () -> Unit) {
    val detail by vm.projectDetail.collectAsState()
    val loading by vm.projectDetailLoading.collectAsState()
    val d = detail?.takeIf { it.id == projectId }

    LaunchedEffect(projectId) { vm.loadProjectDetail(projectId) }

    var renaming by remember(projectId) { mutableStateOf(false) }
    var addingFolder by remember(projectId) { mutableStateOf(false) }
    var presetMenu by remember(projectId) { mutableStateOf(false) }
    var editingCat by remember(projectId) { mutableStateOf<GrantCategory?>(null) }
    var showTokenDetails by remember(projectId) { mutableStateOf(false) }
    var skillsOpen by remember(projectId) { mutableStateOf(false) }
    var pluginsOpen by remember(projectId) { mutableStateOf(false) }
    var deletingPluginId by remember(projectId) { mutableStateOf<String?>(null) }
    var confirmDeleteProject by remember(projectId) { mutableStateOf(false) }

    val presetOptions = listOf(
        "" to tr("继承全局设置"),
        "AGENT_PERMISSION_PRESET_DEFAULT" to tr("默认"),
        "AGENT_PERMISSION_PRESET_REQUEST_REVIEW" to tr("请求审核"),
        "AGENT_PERMISSION_PRESET_AUTO" to tr("自动"),
        "AGENT_PERMISSION_PRESET_TURBO" to tr("极速模式"),
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(tr("项目设置"), onBack = onBack) {
                IconButton(onClick = { vm.loadProjectDetail(projectId) }) {
                    Icon(Icons.Rounded.Refresh, tr("刷新"))
                }
            }
        },
    ) { pad ->
        if (d == null) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) {
                if (loading) CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.5.dp)
                else Text(tr("读取项目设置失败"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }

        val isAutoProj = d.sidecarId.isNotBlank()
        val fileCount = remember(d.grants) { parseRuleEntries(d.grants, GrantCategory.FILE.actions).size }
        val netCount = remember(d.grants) { parseRuleEntries(d.grants, GrantCategory.NETWORK.actions).size }
        val termCount = remember(d.grants) { parseRuleEntries(d.grants, GrantCategory.TERMINAL.actions).size }
        val mcpCount = remember(d.grants) { parseRuleEntries(d.grants, GrantCategory.MCP.actions).size }
        val plugCount = remember(d.grants) { parseRuleEntries(d.grants, GrantCategory.PLUGIN.actions).size }

        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. 顶部：项目名 + 铅笔图标改名 + 副标题
            item(key = "hdr") {
                CardBox {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            d.name,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        IconButton(onClick = { renaming = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Edit, tr("重命名项目"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr("管理项目文件夹、智能体设置与权限。"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 2. 文件夹列表
            item(key = "sec_folders") { SectionLabel(tr("项目文件夹")) }
            item(key = "folders_card") {
                CardGroup {
                    if (d.folders.isEmpty()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(tr("暂未添加文件夹"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        d.folders.forEachIndexed { idx, folder ->
                            if (idx > 0) CardDivider()
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.Folder, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(12.dp))
                                Text(folder, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                IconButton(
                                    onClick = { vm.updateProjectSettings(d.id, folders = d.folders.filterNot { it == folder }) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, tr("移除"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    CardDivider(indent = false)
                    Row(
                        Modifier.fillMaxWidth().clickable { addingFolder = true }.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(20.dp), tint = accentText())
                        Spacer(Modifier.width(10.dp))
                        Text(tr("添加文件夹"), style = MaterialTheme.typography.bodyMedium, color = accentText(), fontWeight = FontWeight.Medium)
                    }
                }
            }

            // 3. 权限设置
            item(key = "sec_perm") { SectionLabel(tr("权限设置")) }
            if (isAutoProj) {
                item(key = "auto_banner") {
                    CardBox {
                        Text(
                            tr("此项目创建用于 {0} 自动化任务", d.sidecarName.ifBlank { d.name }),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item(key = "perm_card") {
                val curPresetKey = if (d.permissionPreset == "AGENT_PERMISSION_PRESET_UNSPECIFIED") "" else d.permissionPreset
                val curPresetLabel = presetOptions.find { it.first == curPresetKey }?.second ?: tr("继承全局设置")
                CardGroup {
                    Box(Modifier.fillMaxWidth()) {
                        ListRow(
                            title = tr("权限预设"),
                            value = curPresetLabel,
                            end = RowEnd.None,
                            trailing = {
                                Icon(Icons.Rounded.UnfoldMore, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            },
                            onClick = { presetMenu = true },
                        )
                        // 菜单挂在这一行的右下角：从右侧当前值下方弹出，右对齐
                        Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp)) {
                        DropdownMenu(presetMenu, { presetMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                            presetOptions.forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    trailingIcon = { if (curPresetKey == key) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                    onClick = { presetMenu = false; vm.updateProjectSettings(d.id, permissionPreset = key) },
                                )
                            }
                        }
                        }
                    }
                    CardDivider(indent = false)
                    // 沙盒模式：这个项目里 agent 运行的终端命令是否放进隔离环境（同电脑端项目设置的 Enable sandbox mode）
                    run {
                        val sbAvail by vm.sandboxAvailable.collectAsState()
                        val cur = when (d.sandboxMode) { true -> "on"; false -> "off"; else -> "inherit" }
                        val label = mapOf("inherit" to tr("继承全局设置"), "on" to tr("已开启"), "off" to tr("已关闭"))
                        var sbMenu by remember { mutableStateOf(false) }
                        Box(Modifier.fillMaxWidth()) {
                            ListRow(
                                title = tr("沙盒模式"),
                                desc = if (sbAvail) tr("开启后，agent 在这个项目里运行的终端命令会放在隔离环境中执行，只能访问项目文件夹，碰不到电脑上的其他文件和系统设置，可防止误删文件或改坏系统。")
                                       else tr("当前电脑环境不支持终端沙盒"),
                                value = if (sbAvail) label[cur] else tr("已关闭"),
                                end = RowEnd.None,
                                titleColor = if (sbAvail) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                trailing = { if (sbAvail) Icon(Icons.Rounded.UnfoldMore, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                onClick = if (sbAvail) ({ sbMenu = true }) else null,
                            )
                            Box(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp)) {
                                DropdownMenu(sbMenu, { sbMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                                    listOf("inherit", "on", "off").forEach { k ->
                                        DropdownMenuItem(
                                            text = { Text(label[k]!!) },
                                            trailingIcon = { if (cur == k) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                            onClick = { sbMenu = false; vm.updateProjectSettings(d.id, sandboxMode = k) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    CardDivider(indent = false)
                    PermOpenRow(tr("文件访问规则"), tr("配置允许或拒绝读写的文件与目录"), fileCount) { editingCat = GrantCategory.FILE }
                    CardDivider(indent = false)
                    PermOpenRow(tr("网络访问规则"), tr("配置允许或拒绝读取的网址与域名"), netCount) { editingCat = GrantCategory.NETWORK }
                    CardDivider(indent = false)
                    PermOpenRow(tr("终端命令"), tr("配置终端命令与沙盒外命令的允许/拒绝规则"), termCount) { editingCat = GrantCategory.TERMINAL }
                    CardDivider(indent = false)
                    PermOpenRow(tr("MCP 工具"), tr("配置智能体可调用的 MCP 外部工具规则"), mcpCount) { editingCat = GrantCategory.MCP }
                    CardDivider(indent = false)
                    PermOpenRow(tr("插件权限"), tr("配置插件免确认执行的允许/拒绝规则"), plugCount) { editingCat = GrantCategory.PLUGIN }
                }
            }

            // 4. 自定义扩展（Token 占用 + 明细）
            item(key = "sec_cust") { SectionLabel(tr("自定义扩展")) }
            item(key = "token_card") {
                val tb = d.tokenBudget
                val ratio = if (tb.max > 0) (tb.used.toFloat() / tb.max.toFloat()).coerceIn(0f, 1f) else 0f
                val nf = remember { NumberFormat.getIntegerInstance(Locale.US) }
                CardBox {
                    Text(
                        tr("已启用的规则、技能与扩展会占用上下文 Token 预算。"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr("{0} / {1} 个 Token", nf.format(tb.used), nf.format(tb.max)),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            "${(ratio * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    )
                    if (tb.items.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        val byCat = remember(tb.items) {
                            tb.items.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.tokens } }
                        }
                        // 类别标签和“显示明细”放同一行（同电脑端），按钮在右边，卡片底下不再空一大块
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            byCat.entries.take(3).forEach { (cat, sum) ->
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    Text(
                                        "${tr(cat)} · ${nf.format(sum)}",
                                        Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                            TextButton(
                                onClick = { showTokenDetails = !showTokenDetails },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                modifier = Modifier.heightIn(min = 32.dp),
                            ) {
                                Text(if (showTokenDetails) tr("收起明细") else tr("显示 {0} 项明细", tb.items.size))
                            }
                        }
                        if (showTokenDetails) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                tb.items.forEach { it ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(it.name, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.width(8.dp))
                                        Text(tr(it.category), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(8.dp))
                                        Text("${nf.format(it.tokens)}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. 技能库（数量角标、可折叠）
            item(key = "sec_skills") {
                CollapsibleSectionHeader(tr("技能库"), d.skills.size, skillsOpen) { skillsOpen = !skillsOpen }
            }
            if (skillsOpen) {
                item(key = "skills_card") {
                    if (d.skills.isEmpty()) {
                        CardBox { Text(tr("暂无技能"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else CardGroup {
                        d.skills.forEachIndexed { idx, sk ->
                            if (idx > 0) CardDivider(indent = false)
                            val tag = when {
                                sk.pluginName.isNotBlank() -> "${tr("插件")}: ${sk.pluginName}"
                                sk.scope == "workspace" -> tr("工作区")
                                else -> tr("全局")
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(sk.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        Spacer(Modifier.width(8.dp))
                                        ScopeTag(tag)
                                    }
                                    if (sk.description.isNotBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(sk.description, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                IconButton(onClick = { vm.copy(sk.name) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.ContentCopy, tr("复制"), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // 6. 插件（数量角标、可折叠）
            item(key = "sec_plugins") {
                CollapsibleSectionHeader(tr("插件"), d.plugins.size, pluginsOpen) { pluginsOpen = !pluginsOpen }
            }
            if (pluginsOpen) {
                item(key = "plugins_card") {
                    if (d.plugins.isEmpty()) {
                        CardBox { Text(tr("暂无插件"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else CardGroup {
                        d.plugins.forEachIndexed { idx, pl ->
                            if (idx > 0) CardDivider(indent = false)
                            val tag = if (pl.scope == "workspace") tr("工作区") else tr("全局")
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(pl.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                        Spacer(Modifier.width(8.dp))
                                        ScopeTag(tag)
                                    }
                                    if (pl.description.isNotBlank()) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(pl.description, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                IconButton(onClick = { vm.copy(pl.name) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.ContentCopy, tr("复制"), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { deletingPluginId = pl.id }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Delete, tr("删除"), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                }
                                Spacer(Modifier.width(4.dp))
                                AppSwitch(checked = pl.enabled, onCheckedChange = { vm.toggleProjectPlugin(d.id, pl.id, it) })
                            }
                        }
                    }
                }
            }

            // 7. 危险区域
            item(key = "sec_danger") { SectionLabel(tr("危险区域")) }
            item(key = "danger_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = sheetCardColor(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(tr("删除项目"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error)
                        Text(
                            if (isAutoProj) tr("此项目由 {0} 自动化管理，只能通过删除该自动化来删除", d.sidecarName.ifBlank { d.name })
                            else tr("永久删除此项目。项目里的对话会保留在会话列表中，电脑上的文件夹不会被删除。"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { confirmDeleteProject = true },
                            enabled = !isAutoProj,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                                disabledContainerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(tr("删除项目"))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }

        // 重命名对话框
        if (renaming) {
            var newName by remember(d.name) { mutableStateOf(d.name) }
            AppAlertDialog(
                onDismissRequest = { renaming = false },
                title = { Text(tr("重命名项目")) },
                text = { OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text(tr("名称")) }) },
                confirmButton = {
                    TextButton(onClick = { renaming = false; vm.updateProjectSettings(d.id, name = newName.trim()) }, enabled = newName.isNotBlank()) {
                        Text(tr("保存"))
                    }
                },
                dismissButton = { TextButton(onClick = { renaming = false }) { Text(tr("取消")) } },
            )
        }

        // 添加文件夹对话框
        if (addingFolder) {
            var folderPath by remember { mutableStateOf("") }
            AppAlertDialog(
                onDismissRequest = { addingFolder = false },
                title = { Text(tr("添加文件夹")) },
                text = {
                    OutlinedTextField(
                        folderPath, { folderPath = it }, singleLine = true,
                        label = { Text(tr("电脑上的文件夹路径")) },
                        placeholder = { Text("D:/Projects/xxx") },
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val clean = folderPath.trim()
                            addingFolder = false
                            if (clean.isNotBlank() && clean !in d.folders) {
                                vm.updateProjectSettings(d.id, folders = d.folders + clean)
                            }
                        },
                        enabled = folderPath.isNotBlank(),
                    ) { Text(tr("好")) }
                },
                dismissButton = { TextButton(onClick = { addingFolder = false }) { Text(tr("取消")) } },
            )
        }

        // 规则编辑底部面板
        editingCat?.let { cat ->
            RuleGrantsSheet(
                category = cat,
                grants = d.grants,
                onSave = { nextGrants ->
                    vm.updateProjectSettings(d.id, grants = nextGrants)
                },
                onClose = { editingCat = null },
            )
        }

        // 删除插件确认
        deletingPluginId?.let { plId ->
            val plName = d.plugins.find { it.id == plId }?.name ?: plId
            AppAlertDialog(
                onDismissRequest = { deletingPluginId = null },
                title = { Text(tr("删除")) },
                text = { Text("「$plName」") },
                confirmButton = {
                    TextButton(onClick = { deletingPluginId = null; vm.deleteProjectPlugin(d.id, plId) }) {
                        Text(tr("删除"), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = { deletingPluginId = null }) { Text(tr("取消")) } },
            )
        }

        // 删除项目确认
        if (confirmDeleteProject) {
            AppAlertDialog(
                onDismissRequest = { confirmDeleteProject = false },
                title = { Text(tr("删除项目？")) },
                text = { Text("「${d.name}」" + tr("这个项目会被删除。项目里的对话不会删，会回到历史会话里；电脑上的文件夹也不会动。")) },
                confirmButton = {
                    TextButton(onClick = { confirmDeleteProject = false; vm.deleteProject(d.id); onBack() }) {
                        Text(tr("删除"), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = { confirmDeleteProject = false }) { Text(tr("取消")) } },
            )
        }
    }
}

@Composable
private fun PermOpenRow(title: String, desc: String, count: Int, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (count > 0) {
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text("$count", Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        FilledTonalButton(
            onClick = onOpen,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(tr("打开"), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun CollapsibleSectionHeader(title: String, count: Int, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(onClick = onToggle).padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Text("$count", Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ScopeTag(label: String) {
    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(label, Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun RuleGrantsSheet(
    category: GrantCategory,
    grants: ProjectGrants,
    onSave: (ProjectGrants) -> Unit,
    onClose: () -> Unit,
) {
    val entries = remember(grants, category) { parseRuleEntries(grants, category.actions) }
    var newAction by remember(category) { mutableStateOf(category.actions.first()) }
    var newMode by remember(category) { mutableStateOf("allow") }
    var newValue by remember(category) { mutableStateOf("") }
    var actionMenu by remember { mutableStateOf(false) }
    var modeMenu by remember { mutableStateOf(false) }

    val sheetTitle = when (category) {
        GrantCategory.FILE -> tr("文件访问规则")
        GrantCategory.NETWORK -> tr("网络访问规则")
        GrantCategory.TERMINAL -> tr("终端命令")
        GrantCategory.MCP -> tr("MCP 工具")
        GrantCategory.PLUGIN -> tr("插件权限")
    }
    val placeholder = when (category) {
        GrantCategory.FILE -> "/path/to/file"
        GrantCategory.NETWORK -> "https://example.com"
        GrantCategory.TERMINAL -> "npm test"
        GrantCategory.MCP -> "server/tool"
        GrantCategory.PLUGIN -> "plugin_action"
    }
    val lang = LocalAppLang.current
    fun actionLabel(a: String) = when (a) {
        "read_file" -> I18n.t(lang, "文件读取")
        "write_file" -> I18n.t(lang, "文件写入")
        "read_url" -> I18n.t(lang, "读取网址")
        "command" -> I18n.t(lang, "终端命令")
        "unsandboxed" -> I18n.t(lang, "沙盒外命令")
        "mcp" -> I18n.t(lang, "MCP 工具")
        "plugin" -> I18n.t(lang, "插件权限")
        else -> a
    }
    fun modeLabel(m: String) = when (m) {
        "allow" -> I18n.t(lang, "允许")
        "ask" -> I18n.t(lang, "询问")
        else -> I18n.t(lang, "拒绝")
    }

    AppBottomSheet(onDismissRequest = onClose, containerColor = MaterialTheme.colorScheme.surface) { dismiss ->
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().noSheetOverscroll().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(sheetTitle, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = dismiss) { Icon(Icons.Rounded.Close, tr("关闭")) }
            }

            // 添加新规则
            CardBox {
                if (category.actions.size > 1) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("类型"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(8.dp))
                        Box {
                            FilledTonalButton(onClick = { actionMenu = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                Text(actionLabel(newAction), style = MaterialTheme.typography.labelMedium)
                            }
                            DropdownMenu(actionMenu, { actionMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                                category.actions.forEach { a ->
                                    DropdownMenuItem(
                                        text = { Text(actionLabel(a)) },
                                        trailingIcon = { if (newAction == a) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                        onClick = { actionMenu = false; newAction = a },
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        FilledTonalButton(onClick = { modeMenu = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(modeLabel(newMode), style = MaterialTheme.typography.labelMedium)
                        }
                        DropdownMenu(modeMenu, { modeMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                            listOf("allow", "ask", "deny").forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(modeLabel(m)) },
                                    trailingIcon = { if (newMode == m) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = iconInk()) },
                                    onClick = { modeMenu = false; newMode = m },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = newValue,
                        onValueChange = { newValue = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text(placeholder, fontSize = 13.sp) },
                    )
                    FilledTonalButton(
                        onClick = {
                            val v = newValue.trim()
                            if (v.isNotEmpty()) {
                                val next = entries.filterNot { it.action == newAction && it.value == v } + RuleEntry(newAction, newMode, v)
                                onSave(replaceRuleEntries(grants, category.actions, next))
                                newValue = ""
                            }
                        },
                        enabled = newValue.isNotBlank(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) { Text(tr("添加")) }
                }
            }

            // 已有规则列表
            if (entries.isEmpty()) {
                CardBox { Text(tr("暂无规则"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else CardGroup {
                entries.forEachIndexed { idx, r ->
                    if (idx > 0) CardDivider(indent = false)
                    Row(
                        Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val badgeColor = when (r.mode) {
                            "deny" -> MaterialTheme.colorScheme.error
                            "allow" -> accentText()
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeColor.copy(alpha = 0.14f),
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                val nextMode = when (r.mode) { "allow" -> "ask"; "ask" -> "deny"; else -> "allow" }
                                val next = entries.map { if (it == r) it.copy(mode = nextMode) else it }
                                onSave(replaceRuleEntries(grants, category.actions, next))
                            },
                        ) {
                            Text(modeLabel(r.mode), Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Medium)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.value, fontFamily = FontFamily.Monospace, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (category.actions.size > 1) {
                                Text(actionLabel(r.action), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(
                            onClick = {
                                val next = entries.filterNot { it == r }
                                onSave(replaceRuleEntries(grants, category.actions, next))
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Rounded.Close, tr("删除"), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
