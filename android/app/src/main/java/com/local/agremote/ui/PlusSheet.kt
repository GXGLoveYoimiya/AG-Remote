package com.local.agremote.ui

import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.local.agremote.AppViewModel

/** 权限预设（Antigravity 的 AgentPermissionPreset），名字优先用 Antigravity 自带的中文。 */
private val PRESETS = listOf(
    "AGENT_PERMISSION_PRESET_DEFAULT" to ("Default" to "默认"),
    "AGENT_PERMISSION_PRESET_REQUEST_REVIEW" to ("Request Review" to "请求审核"),
    "AGENT_PERMISSION_PRESET_AUTO" to ("Auto" to "自动"),
    "AGENT_PERMISSION_PRESET_TURBO" to ("Turbo Mode" to "极速模式"),
)

fun presetLabel(vm: AppViewModel, p: String): String {
    val (_, fallback) = PRESETS.find { it.first == p }?.second ?: return I18n.t("默认")
    return I18n.t(fallback)
}

/** 「+」菜单：拍照 / 照片 / 文件，以及权限、插件、技能与规则、MCP服务。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlusSheet(vm: AppViewModel, onCamera: () -> Unit, onPhotos: () -> Unit, onFiles: () -> Unit,
              onInsert: (String) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val preset by vm.preset.collectAsState()
    val skills by vm.skills.collectAsState()
    val mcp by vm.mcp.collectAsState()
    val connectors by vm.connectors.collectAsState()
    val rules by vm.rules.collectAsState()
    // 同电脑端 Customizations：自己装的 / 内置的单独列；插件自带的归到插件名下（点开插件才显示）
    val ownSkills = remember(skills) { skills.filter { it.plugin.isBlank() && it.slash } }
    val ownRules = remember(rules) { rules.filter { it.plugin.isBlank() } }
    val pluginGroups = remember(skills, rules) { skillGroups(skills, rules) }
    var openGroup by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableStateOf("main") }
    var skillsTr by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.loadExtras() }

    AppBottomSheet(
        onDismissRequest = onClose,
        containerColor = MaterialTheme.colorScheme.surface,
        onBack = if (page != "main") ({ page = "main" }) else null,
    ) { dismiss ->
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                IconButton(onClick = { if (page == "main") dismiss() else page = "main" }, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(if (page == "main") Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack, "关闭")
                }
                Text(
                    when (page) {
                        "preset" -> tr("权限（和电脑同步）")
                        "plugins" -> tr("插件")
                        "skills" -> tr("技能与规则")
                        "mcp_servers" -> tr("MCP服务")
                        else -> tr("添加到会话")
                    },
                    Modifier.align(Alignment.Center), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                )
                if (page == "skills") {
                    androidx.compose.material3.TextButton(
                        onClick = { skillsTr = !skillsTr },
                        modifier = Modifier.align(Alignment.CenterEnd),
                    ) {
                        Icon(Icons.Rounded.Translate, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (skillsTr) tr("原文") else tr("翻译"))
                    }
                }
            }
            // 插件 / 技能与规则 / MCP 列表页固定高度（屏幕的六成），内容多了在里面滚动，不会随着条目增多把面板越撑越高
            val listH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.6f).dp
            val fixedH = page == "plugins" || page == "skills" || page == "mcp_servers"
            Column(Modifier.then(if (fixedH) Modifier.height(listH) else Modifier).noSheetOverscroll().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (page) {
                    "main" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BigButton(Icons.Rounded.PhotoCamera, tr("相机"), Modifier.weight(1f), onCamera)
                            BigButton(Icons.Rounded.Image, tr("照片"), Modifier.weight(1f), onPhotos)
                            BigButton(Icons.Rounded.UploadFile, tr("文件"), Modifier.weight(1f), onFiles)
                        }
                        Group {
                            NavItem(Icons.Rounded.FastForward, tr("权限"), presetLabel(vm, preset)) { page = "preset" }
                        }
                        Group {
                            NavItem(
                                Icons.Rounded.Extension,
                                tr("插件"),
                                connectors?.let { l -> if (l.isEmpty()) tr("未安装") else tr("{0} 个插件").replace("{0}", "${l.count { it.kind == "plugin" }}") /* 列表里也有用户自己加的 MCP 服务，只数插件 */ } ?: "", // 只显示数量，和下面两项一样一行，不把名字全列出来
                            ) { page = "plugins" }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            val skillCount = skills.count { it.slash }
                            NavItem(
                                Icons.Rounded.AutoStories,
                                tr("技能与规则"),
                                if (skillCount + rules.size == 0) "" else "$skillCount ${tr("技能")} · ${rules.size} ${tr("规则")}",
                            ) { page = "skills" }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            NavItem(
                                Icons.Rounded.Dns,
                                tr("MCP服务"),
                                mcp?.let { l -> if (l.isEmpty()) tr("未配置") else "${l.count { it.enabled }} / ${l.size} ${tr("已启用")}" } ?: "",
                            ) { page = "mcp_servers" }
                        }
                    }
                    "preset" -> Group {
                        PRESETS.forEachIndexed { k, (id, _) ->
                            if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                            val on = preset == id || (preset.isBlank() && id.endsWith("DEFAULT"))
                            Row(Modifier.fillMaxWidth().clickable { vm.setPreset(id); page = "main" }.padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(presetLabel(vm, id), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                if (on) Icon(Icons.Rounded.Check, "已选", tint = iconInk())
                            }
                        }
                    }
                    "plugins" -> {
                        val list = connectors
                        when {
                            list == null -> Text(tr("读取中…"), Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            list.isEmpty() -> Text(tr("未安装"),
                                Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else -> Group {
                                list.forEachIndexed { k, c ->
                                    if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    Row(Modifier.fillMaxWidth().clickable { vm.addMention(c); onClose() }
                                        .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        ConnectorLogo(vm, c.logo)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                                            val status = when {
                                                c.needsAuth -> tr("未配置")
                                                c.connected == true && c.account.isNotBlank() -> "${tr("已连接")} · ${c.account}"
                                                c.connected == true -> tr("已连接")
                                                c.connected == false -> tr("未配置")
                                                c.error.isNotBlank() -> c.error
                                                else -> c.description
                                            }
                                            Text(status, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                                color = if (c.needsAuth || c.connected == false || c.error.isNotBlank()) MaterialTheme.colorScheme.error
                                                else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        Text(tr("点一个插件，它会作为 @ 标签挂在输入框上方，发送时一起带给 agent（和电脑上 @ 插件一样）。"), Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    "skills" -> {
                        Text(tr("技能与规则由 agent 按需自动使用；点一项可插入到输入框中明确指定。"),
                            Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val pickSkill: (com.local.agremote.Skill) -> Unit = { s -> vm.addSlashChip("/${s.name}"); onClose() }
                        val pickRule: (com.local.agremote.RuleItem) -> Unit = { r -> onInsert("请遵循 ${r.name} 规则："); onClose() }
                        if (ownSkills.isNotEmpty()) {
                            Text("${tr("技能")}（${ownSkills.size}）", Modifier.padding(horizontal = 4.dp),
                                style = MaterialTheme.typography.labelLarge, color = accentText(MaterialTheme.colorScheme.primary))
                            Group {
                                ownSkills.forEachIndexed { k, s ->
                                    if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    val (desc, _) = rememberGoogleTranslated(vm.zh(s.description), skillsTr)
                                    CustomRow(vm, s.logo, s.icon, false, s.name, desc) { pickSkill(s) }
                                }
                            }
                        }
                        if (ownRules.isNotEmpty()) {
                            Text("${tr("规则")}（${ownRules.size}）", Modifier.padding(horizontal = 4.dp),
                                style = MaterialTheme.typography.labelLarge, color = accentText(MaterialTheme.colorScheme.primary))
                            Group {
                                ownRules.forEachIndexed { k, r ->
                                    if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    CustomRow(vm, r.logo, "", true, r.name, r.path) { pickRule(r) }
                                }
                            }
                        }
                        if (pluginGroups.isNotEmpty()) {
                            Text("${tr("插件自带")}（${pluginGroups.size}）", Modifier.padding(horizontal = 4.dp),
                                style = MaterialTheme.typography.labelLarge, color = accentText(MaterialTheme.colorScheme.primary))
                            Group {
                                pluginGroups.forEachIndexed { k, g ->
                                    if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    val open = openGroup == g.key
                                    Row(Modifier.fillMaxWidth().clickable { openGroup = if (open) null else g.key }
                                        .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        CustomIcon(vm, g.logo, "", false)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(g.name, style = MaterialTheme.typography.titleMedium)
                                            Text(groupSummary(g), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (open) {
                                        g.skills.forEach { s ->
                                            HorizontalDivider(Modifier.padding(start = 64.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            val (desc, _) = rememberGoogleTranslated(vm.zh(s.description), skillsTr)
                                            CustomRow(vm, s.logo, s.icon, false, s.name, desc, indent = true) { pickSkill(s) }
                                        }
                                        g.rules.forEach { r ->
                                            HorizontalDivider(Modifier.padding(start = 64.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                            CustomRow(vm, r.logo, "", true, r.name, tr("规则"), indent = true) { pickRule(r) }
                                        }
                                    }
                                }
                            }
                        }
                        if (skills.isEmpty() && rules.isEmpty()) {
                            Text(tr("暂无技能或规则。"), Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    "mcp_servers" -> {
                        val list = mcp
                        when {
                            list == null -> Text(tr("读取中…"), Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            list.isEmpty() -> Text(tr("电脑端暂未配置 MCP 服务。"), Modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            else -> Group {
                                list.forEachIndexed { k, srv ->
                                    if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    Row(
                                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
                                            Icon(Icons.Rounded.Dns, null, Modifier.padding(8.dp).size(20.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(srv.name, style = MaterialTheme.typography.titleMedium)
                                            val stText = when {
                                                srv.error.isNotBlank() -> srv.error
                                                !srv.enabled -> tr("已停用")
                                                srv.tools > 0 -> "${srv.tools} tools · ${tr("已启用")}"
                                                else -> srv.status.ifBlank { tr("已启用") }
                                            }
                                            Text(
                                                stText,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                color = if (srv.error.isNotBlank()) MaterialTheme.colorScheme.error
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        AppSwitch(checked = srv.enabled, onCheckedChange = { vm.toggleMcp(srv.name, it) })
                                    }
                                }
                            }
                        }
                        Text(tr("这里的 MCP 服务开关与电脑端 Antigravity 实时同步。"), Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun BigButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, color = sheetCardColor(), shape = RoundedCornerShape(24.dp), modifier = modifier) {
        Column(Modifier.padding(vertical = 18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
                Icon(icon, null, Modifier.padding(14.dp).size(26.dp))
            }
            Spacer(Modifier.size(10.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Surface(color = sheetCardColor(), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column { content() }
    }
}

@Composable
private fun NavItem(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
            Icon(icon, null, Modifier.padding(10.dp).size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (value.isNotBlank()) Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


@Composable
private fun ConnectorLogo(vm: AppViewModel, url: String) {
    val bmp by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, url) { value = vm.logoBitmap(url) }
    val b = bmp
    if (b != null) androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
    else Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape) {
        Icon(Icons.Rounded.Extension, null, Modifier.padding(8.dp).size(20.dp))
    }
}


/** @ 的连接器小标签：图标 + 名字，可选关闭按钮。输入框上方和已发消息里都用它。 */
@Composable
fun MentionChip(vm: AppViewModel, name: String, logo: String, kind: String = "", onRemove: (() -> Unit)? = null) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(50)) {
        Row(Modifier.padding(start = 8.dp, end = if (onRemove == null) 12.dp else 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            val bmp by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, logo) { value = if (logo.isBlank()) null else vm.logoBitmap(logo) }
            val b = bmp
            if (b != null) androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.size(18.dp))
            else Icon(namedIcon(kind) ?: Icons.Rounded.Extension, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (onRemove != null) IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, "移除", Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun SlashChip(cmd: String, vm: AppViewModel? = null, skill: com.local.agremote.Skill? = null, onRemove: (() -> Unit)? = null) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(50)) {
        Row(Modifier.padding(start = 8.dp, end = if (onRemove == null) 12.dp else 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            // 图标跟随技能：插件技能用插件图标，内置技能用自带图标
            if (vm != null && skill != null) CustomIcon(vm, skill.logo, skill.icon, false, 18.dp)
            else Icon(Icons.AutoMirrored.Rounded.Assignment, null, Modifier.size(18.dp), tint = iconInk())
            Spacer(Modifier.width(6.dp))
            Text(cmd, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (onRemove != null) IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, "移除", Modifier.size(16.dp))
            }
        }
    }
}


/** 插件自带的技能和规则，按插件分组（顺序按插件名） */
data class SkillGroup(val key: String, val name: String, val logo: String,
                      val skills: List<com.local.agremote.Skill>, val rules: List<com.local.agremote.RuleItem>)

fun skillGroups(skills: List<com.local.agremote.Skill>, rules: List<com.local.agremote.RuleItem>): List<SkillGroup> {
    val ps = skills.filter { it.plugin.isNotBlank() && it.slash }.groupBy { it.plugin }
    val pr = rules.filter { it.plugin.isNotBlank() }.groupBy { it.plugin }
    return (ps.keys + pr.keys).map { k ->
        val s = ps[k].orEmpty(); val r = pr[k].orEmpty()
        SkillGroup(k, s.firstOrNull()?.pluginName?.ifBlank { null } ?: r.firstOrNull()?.pluginName?.ifBlank { null } ?: k,
            s.firstOrNull()?.logo?.ifBlank { null } ?: r.firstOrNull()?.logo.orEmpty(), s, r)
    }.sortedBy { it.name.lowercase() }
}

fun groupSummary(g: SkillGroup): String = listOfNotNull(
    if (g.skills.isNotEmpty()) "${g.skills.size} ${I18n.t("技能")}" else null,
    if (g.rules.isNotEmpty()) "${g.rules.size} ${I18n.t("规则")}" else null,
).joinToString(" · ")

/** 技能 / 规则的图标：有 logo 用 logo（插件技能就是插件的图标），内置技能用它自带的图标名，都没有用默认图标 */
@Composable
fun CustomIcon(vm: AppViewModel, logo: String, icon: String, rule: Boolean, size: androidx.compose.ui.unit.Dp = 36.dp) {
    val bmp by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, logo) { value = if (logo.isBlank()) null else vm.logoBitmap(logo) }
    val b = bmp
    if (b != null) androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.size(size).clip(RoundedCornerShape(size / 3.6f)))
    else Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape, modifier = Modifier.size(size)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(namedIcon(icon) ?: if (rule) Icons.Rounded.Gavel else Icons.Rounded.AutoAwesome, null, Modifier.size(size * 0.55f))
        }
    }
}

/** 内置技能的图标名（Material Symbols 名字）→ 对应图标 */
fun namedIcon(name: String): ImageVector? = when (name) {
    "schedule" -> Icons.Rounded.Schedule
    "file" -> Icons.Rounded.Description
    "dir" -> Icons.Rounded.Folder
    "handyman" -> Icons.Rounded.Handyman
    "hub" -> Icons.Rounded.Hub
    // Antigravity 自带的斜杠指令：按指令意思配图标
    "cmd:/plan" -> Icons.Rounded.Checklist
    "cmd:/boost" -> Icons.Rounded.Bolt
    "cmd:/goal" -> Icons.Rounded.Flag
    "cmd:/grill-me" -> Icons.Rounded.QuestionAnswer
    "cmd:/teamwork" -> Icons.Rounded.Groups
    "cmd:/browser" -> Icons.Rounded.Language
    "cmd:/schedule" -> Icons.Rounded.Schedule
    "cmd:/learn" -> Icons.Rounded.School
    "cmd:/compact" -> Icons.Rounded.Compress
    else -> null
}

@Composable
private fun CustomRow(vm: AppViewModel, logo: String, icon: String, rule: Boolean, title: String, sub: String,
                      indent: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick)
        .padding(start = if (indent) 28.dp else 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        CustomIcon(vm, logo, icon, rule, if (indent) 28.dp else 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
