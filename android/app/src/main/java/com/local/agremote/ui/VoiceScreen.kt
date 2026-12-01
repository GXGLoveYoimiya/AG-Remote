package com.local.agremote.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Description
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.local.agremote.AppViewModel
import com.local.agremote.R
import com.local.agremote.VoiceCall
import kotlinx.coroutines.flow.drop


private fun speedLabel(s: Double) = (if (s % 1.0 == 0.0) s.toInt().toString() else s.toString()) + "×"

/**
 * 实时语音（布局参考 Claude 移动端的语音模式）：
 * 开场是图标 + 问候；说起来后像聊天一样一问一答；没说完的话以斜体浮在麦克风上方；
 * 底部一层柔光随声音起伏（你说话时主题主色、AI 说话时第三色）；中间大麦克风（点按静音），
 * 底栏：模型、外放、挂断；右上角齿轮打开语音设置。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceCallScreen(vm: AppViewModel, call: VoiceCall) {
    val phase by call.phase.collectAsState()
    val lines by call.lines.collectAsState()
    val err by call.error.collectAsState()
    val mic by call.micLevel.collectAsState()
    val ai by call.aiLevel.collectAsState()
    val muted by call.muted.collectAsState()
    val speaker by call.speaker.collectAsState()
    val account by vm.account.collectAsState()
    val models by vm.models.collectAsState()
    val selected by vm.selected.collectAsState()
    var sheet by remember { mutableStateOf<String?>(null) } // settings / add / model

    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }

    val aiSpeaking = ai > 0.02f
    val connecting = phase == VoiceCall.Phase.Connecting
    val ended = phase == VoiceCall.Phase.Ended || phase == VoiceCall.Phase.Failed
    val liveFinals = lines.filter { !it.interim }
    // 以电脑上实际保存的语音记录为准（顺序、是否真的发出去都和电脑一致）；
    // 电脑还没记下的本地识别结果接在后面，你说的那条显示为半透明“发送中”
    val callConv by call.convId.collectAsState()
    val chatNow by vm.chat.collectAsState()
    // 没带对话发起时电脑会新建一个：向电脑要它的 ID（否则读不到电脑保存的记录）
    var newConv by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(callConv) {
        repeat(10) { // 电脑告诉我们的“这次通话所在的对话”最准，手机当前停着的对话不一定是它
            kotlinx.coroutines.delay(1500)
            vm.voiceLastConv()?.let { newConv = it; return@LaunchedEffect }
        }
    }
    val voiceConv = callConv ?: newConv ?: chatNow.id
    var recorded by remember { mutableStateOf<List<com.local.agremote.VoiceLine>?>(null) }
    LaunchedEffect(voiceConv, newConv, phase == VoiceCall.Phase.Ended || phase == VoiceCall.Phase.Failed) {
        val stop = phase == VoiceCall.Phase.Ended || phase == VoiceCall.Phase.Failed
        val since = call.startedAt.value - 10_000
        while (true) {
            // 几个来源都试一下，用能查到“这次通话期间”记录的那个（通话自带的 ID 有时不是对话 ID）
            for (id in listOfNotNull(newConv, callConv, chatNow.id).distinct()) {
                val chats = vm.loadVoiceChats(id) ?: continue
                val mine = chats.filter { c -> runCatching { java.time.Instant.parse(c.startedAt).toEpochMilli() >= since }.getOrDefault(false) }
                if (mine.isNotEmpty()) { recorded = com.local.agremote.tidyVoiceLines(dropCorrected(mine.flatMap { it.lines }, call.lines.value)); break }
            }
            if (stop) break
            kotlinx.coroutines.delay(1500)
        }
    }
    val finals = remember(liveFinals, recorded) {
        val rec = recorded ?: emptyList() // 还没读到电脑记录：全部按开口/播放时间排，同样合并气泡
        fun norm(t: String) = t.filter { it.isLetterOrDigit() }
        val recNorm = rec.map { it.user to norm(it.text) }
        // 排序时间：电脑记录的是“识别完成”的时刻，AI 回得慢时你后说的话会被记到回复后面；
        // 所以你的话改用手机上开始听到这句的时间，顺序和实际说话的先后一致
        fun recAt(t: String) = runCatching { java.time.Instant.parse(t).toEpochMilli() }.getOrDefault(Long.MAX_VALUE)
        // 电脑已记下的部分：直接用整理后的电脑记录顺序（和关掉语音后对话里看到的一致）
        val out = rec.mapIndexed { i, l -> VoiceCall.Line(l.user, -1 - i, l.text, at = Long.MIN_VALUE + i) }.toMutableList()
        // 最后一句 AI 回答在手机上开始播放的时间（用于判断后识别出来的话是不是在它之前说的）
        val lastAiIdx = out.indexOfLast { !it.user }
        val lastAiAt = out.getOrNull(lastAiIdx)?.let { a -> liveFinals.lastOrNull { !it.user && norm(it.text).let { x -> x.isNotEmpty() && (norm(a.text).contains(x) || x.contains(norm(a.text))) } }?.at }
        val tail = mutableListOf<VoiceCall.Line>()
        liveFinals.forEach { l ->
            val n = norm(l.text)
            val saved = n.isEmpty() || recNorm.any { (u, r) -> u == l.user && r.isNotEmpty() && (r.contains(n) || n.contains(r)) }
            if (saved) return@forEach
            // 你在 AI 开口之前说的、但识别晚了的话：直接并进 AI 回答前面你的那个气泡，不单独出一个、也不跳来跳去
            // 判断方法和电脑记录相同：在 AI 那句还没说完时就收到了文字，才算是在它之前说的
            if (l.user && lastAiAt != null && l.seen < lastAiAt + com.local.agremote.voiceSpeakMs(out[lastAiIdx].text) && lastAiIdx > 0 && out[lastAiIdx - 1].user) {
                val u = out[lastAiIdx - 1]
                out[lastAiIdx - 1] = u.copy(text = u.text.trimEnd() + " " + l.text.trimStart())
            } else tail += l.copy(interim = l.user) // 电脑还没收到的：标成发送中
        }
        // 电脑记录在前（保持顺序），还没记下的按开口/播放时间接在后面；你连着说、中间 AI 没插话的，合成一个气泡
        val merged = mutableListOf<VoiceCall.Line>()
        // 还没记下的：AI 按开始播放的时间，你的话按收到文字的时间（AI 说话时听不准你何时开口，不再用开口时间）
        (out + tail.sortedBy { if (it.user) it.seen else it.at }).forEach { x ->
            val last = merged.lastOrNull()
            // 你的话：开头和你上一句结尾重复的部分去掉（同一句被识别两次）
            val prevU = merged.lastOrNull { it.user }?.text
            val xx = if (x.user && prevU != null) x.copy(text = com.local.agremote.dropVoiceOverlap(prevU, x.text)) else x
            if (xx.user && xx.text.isBlank()) return@forEach
            if (last != null && last.user && xx.user) merged[merged.size - 1] = last.copy(text = last.text.trimEnd() + " " + xx.text.trimStart(), interim = last.interim && xx.interim)
            else merged += xx
        }
        // AI 已经回了你的话：你之前那几句一定送到了，不再显示成灰色“发送中”
        val lastAi = merged.indexOfLast { !it.user }
        merged.mapIndexed { k, x -> if (x.user && x.interim && k < lastAi) x.copy(interim = false) else x }
    }
    val hint by call.hint.collectAsState()
    val interim = lines.lastOrNull { it.user && it.interim }?.text ?: hint?.let { tr(it) }
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Dialog(onDismissRequest = { vm.endVoiceCall() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false)) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            BottomGlow(level = if (aiSpeaking) ai else mic, warm = aiSpeaking, active = !ended && !connecting, dark = dark)

            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                // 右上角：语音设置
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                    CircleButton(Icons.Rounded.Settings, tr("语音设置"), size = 44) { sheet = "settings" }
                }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (finals.isEmpty()) {
                        // 开场：图标 + 问候；连接中略带模糊
                        Column(Modifier.align(Alignment.Center).padding(bottom = 60.dp).then(if (connecting) Modifier.blur(3.dp) else Modifier),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(painterResource(R.drawable.ic_fg), null, Modifier.size(96.dp))
                            val name = account?.name?.takeIf { it.isNotBlank() }
                            Text(when {
                                phase == VoiceCall.Phase.Failed -> err?.let { tr(it) } ?: tr("语音通话失败")
                                phase == VoiceCall.Phase.Ended -> tr("通话已结束")
                                name != null -> tr("来聊聊，{0}", name)
                                else -> tr("来聊聊")
                            }, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
                                color = if (phase == VoiceCall.Phase.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 32.dp))
                        }
                    } else {
                        val listState = rememberLazyListState()
                        LaunchedEffect(finals.size, finals.lastOrNull()?.text?.length) { listState.animateScrollToItem(finals.size - 1) }
                        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            itemsIndexed(finals, key = { i, _ -> i }) { _, l -> // 按位置做 key：同一个气泡从“本地识别”换成“电脑记录”时不重建、不跳动
                                if (l.user) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(20.dp),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.widthIn(max = 300.dp).alpha(if (l.interim) 0.5f else 1f)) {
                                        Text(l.text, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyLarge)
                                    }
                                } else Column {
                                    Row {
                                        Icon(Icons.Rounded.GraphicEq, null, Modifier.padding(top = 3.dp).size(16.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(8.dp))
                                        Text(l.text, style = MaterialTheme.typography.bodyLarge)
                                    }
                                    IconButton(onClick = { vm.copy(l.text) }, modifier = Modifier.padding(start = 14.dp).size(32.dp)) {
                                        Icon(Icons.Rounded.ContentCopy, tr("复制"), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                // 还没说完的话：斜体浮在麦克风上方
                // 说长了自动换行（最多 3 行），超出时只显示最新说的部分，不会再出现说满一行后后面看不到
                Box(Modifier.fillMaxWidth().heightIn(min = 40.dp), contentAlignment = Alignment.Center) {
                    if (interim != null) Text(if (interim.length > 90) "…" + interim.takeLast(90) else interim,
                        style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f), textAlign = TextAlign.Center,
                        maxLines = 3, modifier = Modifier.padding(horizontal = 32.dp))
                }

                // 大麦克风：点按静音 / 取消静音
                Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                    val micOn = !muted
                    val scale by animateFloatAsState(1f + mic * 0.12f, tween(100), label = "mic")
                    Surface(
                        shape = CircleShape,
                        color = if (micOn) MaterialTheme.colorScheme.surfaceContainerLowest else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shadowElevation = if (micOn) 8.dp else 0.dp,
                        modifier = Modifier.size((64 * scale).dp)
                            .clickable(enabled = !ended) { call.setMuted(!muted) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                if (muted) tr("取消静音") else tr("静音"), Modifier.size(26.dp))
                        }
                    }
                }

                // 底栏：附件、模型、外放、挂断
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    CircleButton(Icons.Rounded.Add, tr("添加到会话"), size = 44, enabled = !ended) { sheet = "add" }
                    Spacer(Modifier.width(10.dp))
                    Surface(onClick = { sheet = "model" }, shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shadowElevation = 3.dp, modifier = Modifier.height(44.dp)) {
                        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                            val chip = vm.modelChipLabel(selected)
                            if (chip.contains('\n')) {
                                // Orchestrator：和输入框同款，两行（Orchestrator / 执行模型）
                                val parts = chip.split('\n', limit = 2)
                                val twoLineStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 14.sp,
                                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
                                    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                                        alignment = androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
                                        trim = androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
                                    ),
                                )
                                Column(
                                    Modifier.height(44.dp),
                                    verticalArrangement = Arrangement.spacedBy((-5).dp, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.Start,
                                ) {
                                    Text(parts[0], style = twoLineStyle, maxLines = 1)
                                    Text(parts[1], style = twoLineStyle, maxLines = 1)
                                }
                            } else Text(chip, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.UnfoldMore, null, Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    CircleButton(if (speaker) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.Hearing,
                        if (speaker) tr("扬声器") else tr("听筒"), size = 44, enabled = !ended) { call.setSpeaker(!speaker) }
                    Spacer(Modifier.width(10.dp))
                    Surface(onClick = { vm.endVoiceCall() }, shape = CircleShape,
                        color = MaterialTheme.colorScheme.onSurface,
                        contentColor = MaterialTheme.colorScheme.surface, modifier = Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, tr("结束通话")) }
                    }
                }
            }
        }

        when (sheet) {
            "settings" -> SheetFrame(tr("语音设置"), onClose = { sheet = null }) { VoiceSettingsContent(vm, inCall = true) }
            "add" -> VoiceAddSheet(vm, onClose = { sheet = null })
            "model" -> ModelSheet(models, selected, onPick = { vm.pickVoiceModel(it) }, onClose = { sheet = null })
        }
    }
}

/** 底部柔光：颜色跟随 App 当前主题——你说话时用主色，AI 说话时用第三色；随音量起伏。 */
@Composable
private fun BottomGlow(level: Float, warm: Boolean, active: Boolean, dark: Boolean) {
    val strength by animateFloatAsState(if (active) 0.45f + level * 0.55f else 0.25f, tween(160), label = "glow")
    val listen = accent()
    val speak = MaterialTheme.colorScheme.tertiary
    val tint by animateFloatAsState(if (warm) 1f else 0f, tween(400), label = "tint")
    val c = androidx.compose.ui.graphics.lerp(listen, speak, tint)
    val a = strength * (if (dark) 0.5f else 0.6f)
    Canvas(Modifier.fillMaxSize()) {
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, c.copy(alpha = a * 0.55f), c.copy(alpha = a)),
            startY = h * 0.5f, endY = h))
        // AI 说话时两侧边缘也泛起暖光
        if (tint > 0.01f) {
            val r = size.width * 0.75f
            drawCircle(Brush.radialGradient(listOf(speak.copy(alpha = a * tint * 0.6f), Color.Transparent), Offset(0f, h), r), r, Offset(0f, h))
            drawCircle(Brush.radialGradient(listOf(speak.copy(alpha = a * tint * 0.6f), Color.Transparent), Offset(size.width, h), r), r, Offset(size.width, h))
        }
    }
}

@Composable
private fun VoiceAddSheet(vm: AppViewModel, onClose: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    fun done(uris: List<android.net.Uri>) { if (uris.isNotEmpty()) { vm.sendVoiceAttachments(uris); onClose() } }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) cameraUri?.let { done(listOf(android.net.Uri.parse(it))) } }
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { done(it) }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { done(it) }
    SheetFrame(tr("添加到会话"), onClose) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AddTile(Icons.Rounded.PhotoCamera, tr("相机"), Modifier.weight(1f)) {
                val u = com.local.agremote.Attachments.cameraUri(ctx); cameraUri = u.toString(); camera.launch(u)
            }
            AddTile(Icons.Rounded.PhotoLibrary, tr("照片"), Modifier.weight(1f)) {
                photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            }
            AddTile(Icons.Rounded.Description, tr("文件"), Modifier.weight(1f)) { files.launch(arrayOf("*/*")) }
        }
    }
}

@Composable
private fun AddTile(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = sheetCardColor(), modifier = modifier.height(100.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(22.dp)) }
            }
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun CircleButton(icon: ImageVector, label: String, size: Int, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(onClick = onClick, enabled = enabled, shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 3.dp, modifier = Modifier.size(size.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, label, Modifier.size(22.dp)) }
    }
}

/** 底部面板的统一外框：左上角关闭、标题居中。 */
@Composable
private fun SheetFrame(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    AppBottomSheet(onDismissRequest = onClose, containerColor = MaterialTheme.colorScheme.surface) { dismiss ->
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
            Box(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                IconButton(onClick = dismiss, modifier = Modifier.align(Alignment.CenterStart)) { Icon(Icons.Rounded.Close, tr("关闭")) }
                Text(title, Modifier.align(Alignment.Center), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

/**
 * 语音设置（都是 Antigravity 自带的设置项，和电脑同步）：音色（左右滑动的卡片，滑到即试听并选用）、语速、音量。
 * 设置页和通话中都用这一块。
 */
@Composable
fun VoiceSettingsContent(vm: AppViewModel, inCall: Boolean = false) {
    val cfg by vm.voiceCfg.collectAsState()
    val s = cfg.settings
    val voices = cfg.voices
    // 离开语音设置（返回或关掉面板）时立刻停止试听，不等它说完
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { vm.stopPreview() } }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (voices.isNotEmpty()) {
            SectionLabel(tr("音色") + if (inCall) "（" + tr("下次通话生效") + "）" else "")
            val start = voices.indexOfFirst { it.name == s.name }.coerceAtLeast(0)
            val pager = rememberPagerState(initialPage = start) { voices.size }
            // 用户滑到一个音色：选用并试听（初次显示不算）
            LaunchedEffect(pager, voices) {
                snapshotFlow { pager.settledPage }.drop(1).collect { i ->
                    voices.getOrNull(i)?.let { v -> vm.saveVoice(name = v.name); vm.previewVoice(v.name) }
                }
            }
            HorizontalPager(pager, contentPadding = PaddingValues(horizontal = 80.dp), pageSpacing = 14.dp,
                modifier = Modifier.fillMaxWidth().height(170.dp)) { i ->
                val v = voices[i]
                val cur = i == pager.currentPage
                Surface(onClick = { if (cur) vm.previewVoice(v.name) }, shape = RoundedCornerShape(28.dp),
                    color = sheetCardColor(),
                    border = androidx.compose.foundation.BorderStroke(if (cur) 1.5.dp else 1.dp,
                        if (cur) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxSize().padding(vertical = if (cur) 0.dp else 18.dp)) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(v.name, style = MaterialTheme.typography.titleLarge, fontWeight = if (cur) FontWeight.SemiBold else FontWeight.Normal)
                        if (v.tone.isNotBlank()) Text(v.tone, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                voices.indices.forEach { i ->
                    Box(Modifier.padding(3.dp).size(6.dp).background(
                        if (i == pager.currentPage) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant, CircleShape))
                }
            }
        }

        SectionLabel(tr("播放"))
        CardGroup {
            var speedMenu by remember { mutableStateOf(false) }
            ListRow(tr("语速"), value = speedLabel(s.speed), end = RowEnd.None, trailing = {
                Box {
                    Icon(Icons.Rounded.UnfoldMore, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    DropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }, shape = RoundedCornerShape(20.dp), containerColor = sheetCardColor()) {
                        cfg.speeds.forEach { sp ->
                            DropdownMenuItem(text = { Text(speedLabel(sp)) }, onClick = { speedMenu = false; vm.saveVoice(speed = sp) },
                                trailingIcon = { if (sp == s.speed) Icon(Icons.Rounded.Check, null) })
                        }
                    }
                }
            }) { speedMenu = true }
            CardDivider(indent = false)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row {
                    Text(tr("音量"), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text("${s.volume}%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                var vol by remember(s.volume) { mutableFloatStateOf(s.volume.toFloat()) }
                AppSlider(value = vol, onValueChange = { vol = it }, onValueChangeFinished = { vm.saveVoice(volume = vol.toInt()) }, valueRange = 0f..100f)
            }
        }
    }
}

/** 设置页里的实时语音：电脑不支持时给出原因。 */
@Composable
fun VoiceSettingsCard(vm: AppViewModel) {
    val cfg by vm.voiceCfg.collectAsState()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!cfg.available) CardBox {
            Text(tr("电脑上的 Antigravity 不支持实时语音（需要 2.35 或更新版本）"),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (cfg.voices.isNotEmpty()) VoiceSettingsContent(vm)
    }
}

/**
 * 你补说的一句先被识别错、电脑随后又按 AI 实际听到的内容补记了改正版时，
 * 电脑记录里错的那段还留在前一句末尾。用手机记下的文字出现时间找出它：
 * 在 AI 回答前几秒才冒出来的那段就是被改正的那句，去掉它，只留改正后的版本。
 * 完全没识别出来（前一句末尾没有新冒出的内容）时什么都不删。
 */
private fun dropCorrected(lines: List<com.local.agremote.VoiceLine>, live: List<VoiceCall.Line>): List<com.local.agremote.VoiceLine> {
    fun n(x: String) = x.filter { it.isLetterOrDigit() }
    fun t(l: com.local.agremote.VoiceLine) = runCatching { java.time.Instant.parse(l.time).toEpochMilli() }.getOrNull()
    fun sents(x: String) = Regex("[^。！？!?.]+[。！？!?.]*").findAll(x).map { it.value.trim() }.filter { it.isNotEmpty() }.toList()
    val out = lines.toMutableList()
    for (i in 2 until out.size) {
        val late = out[i]; val ai = out[i - 1]; val prev = out[i - 2]
        val ta = t(ai); val tl = t(late)
        // 补记的改正版：记在 AI 那句还没说完时
        if (!late.user || ai.user || !prev.user || ta == null || tl == null) continue
        if (tl < ta || tl >= ta + com.local.agremote.voiceSpeakMs(ai.text)) continue
        // 手机上对应前一句的那条，以及 AI 这句开始的时间
        val np = n(prev.text)
        val lp = live.lastOrNull { it.user && n(it.text).let { x -> x.isNotEmpty() && (np.contains(x) || x.contains(np)) } } ?: continue
        val aiLive = live.firstOrNull { !it.user && n(it.text).let { x -> x.isNotEmpty() && (n(ai.text).contains(x) || x.contains(n(ai.text))) } } ?: continue
        val before = lp.hist.lastOrNull { it.first < aiLive.seen - 3000 }?.second ?: continue
        // AI 回答前 3 秒内才新冒出来的句子
        val nb = n(before)
        val fresh = sents(lp.text).filter { !nb.contains(n(it)) }
        if (fresh.isEmpty()) continue
        val ps = sents(prev.text).toMutableList()
        var k = 0
        while (k < fresh.size && ps.size > 1 && n(ps.last()) == n(fresh[fresh.size - 1 - k])) { ps.removeAt(ps.size - 1); k++ }
        if (k > 0) out[i - 2] = prev.copy(text = ps.joinToString(" "))
    }
    return out
}
