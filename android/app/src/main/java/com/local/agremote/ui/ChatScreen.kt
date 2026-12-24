package com.local.agremote.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.local.agremote.OrchestratorRoles
import androidx.compose.ui.unit.lerp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.TextButton
import com.local.agremote.Translator
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalFocusManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Add
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.rounded.Image
import com.local.agremote.ModelInfo
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.drawscope.rotate
import com.local.agremote.AppViewModel
import com.local.agremote.Step
import org.json.JSONArray
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    vm: AppViewModel,
    onMenu: () -> Unit,
    showOverview: Boolean = false,
    onShowOverview: (Boolean) -> Unit = {},
    onCommandPalette: () -> Unit = {},
    onOpenCustomizations: () -> Unit = {},
    onOpenUsage: () -> Unit = {},
    mainView: Boolean = false,
    nested: Boolean = false,
    frozenState: com.local.agremote.ChatState? = null, // 在概览面板里打开的子代理：右上角不放按钮，避免套娃
) {
    val liveChat by vm.chat.collectAsState()
    val frozenMain by vm.frozenMain.collectAsState()
    val frozen = if (mainView) frozenMain else null
    val s = frozenState ?: frozen ?: liveChat
    val list by vm.list.collectAsState()
    val selected by vm.selected.collectAsState()
    val models by vm.models.collectAsState()
    val orchestratorRoles by vm.orchestratorRoles.collectAsState()
    val orchestratorModel by vm.orchestratorModel.collectAsState()
    val orchestratorExecutorModel by vm.orchestratorExecutorModel.collectAsState()
    val account by vm.account.collectAsState()
    val sendingQueuedIds by vm.sendingQueuedIds.collectAsState()
    var pickModel by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    var sideOpen by remember { mutableStateOf(false) } // 侧问面板
    val ctx = LocalContext.current
    val askPaletteMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.startVoice() else vm.showToast("需要麦克风权限才能语音输入")
    }
    LaunchedEffect(Unit) {
        vm.paletteAction.collect { act ->
            when (act) {
                "model" -> pickModel = true
                "voice" -> if (vm.recording.value) vm.stopVoice("keep")
                else if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.startVoice()
                else askPaletteMic.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }
    val voiceCall by vm.voiceCall.collectAsState()
    val parentStack by vm.parentStack.collectAsState()
    val curConv = s.conv ?: s.id?.let { id -> list.find { it.id == id } }
    val inSubagent = (frozen == null && parentStack.isNotEmpty()) || curConv?.isSubagent == true
    val focusManager = LocalFocusManager.current
    val visible = remember(s.steps) { s.steps.filter { it.kind != "hidden" } }
    val running = isRunning(s.conv?.status)
    val lastUserIdx = remember(visible) { visible.indexOfLast { it.kind == "user" } }
    val currentTurnSteps = remember(visible, lastUserIdx) { if (lastUserIdx >= 0) visible.drop(lastUserIdx + 1) else visible }
    // 正在干活：电脑说在运行、刚发出的消息还没回音、或者最后一条还是我的消息
    val working = running || s.pending != null || (visible.lastOrNull()?.kind == "user" && s.conv?.status != "idle")
    val turnActive = working || currentTurnSteps.any { it.status == "running" || it.status == "waiting" }
    val activePlan = remember(currentTurnSteps) { currentTurnSteps.lastOrNull { it.kind == "plan" }?.plan.orEmpty() }
    val planHasOpenSteps = remember(activePlan) { activePlan.any { it.status == "pending" || it.status == "in_progress" } }
    val showPlanCard = s.pending == null && turnActive && planHasOpenSteps
    val activeFocus = remember(currentTurnSteps) { currentTurnSteps.lastOrNull { it.kind == "focus" }?.text.orEmpty() }
    var revertTarget by remember(s.id) { mutableStateOf<Step?>(null) }
    var revertFiles by remember(s.id) { mutableStateOf(true) }
    // 实时语音的记录和普通消息分开存：按开始时间插进消息流里
    val rows = remember(visible, s.voiceChats, turnActive) { withVoiceChats(groupRows(visible, turnActive), s.voiceChats) }
    val listState = remember(s.id) { LazyListState() }

    // 有后台任务运行中时主动轻量轮询（即便主对话已是 idle），确保任务完成与新消息实时刷新
    LaunchedEffect(s.id, s.bgTasks.isNotEmpty()) {
        val cid = s.id ?: return@LaunchedEffect
        while (s.bgTasks.isNotEmpty()) {
            kotlinx.coroutines.delay(3000)
            if (com.local.agremote.AppState.foreground) vm.reloadChat(cid, full = false)
        }
    }

    // reverseLayout = true：索引 0 就是最底部最新消息，头部补全历史零跳动、零弹跳
    val atBottom by remember(listState) { derivedStateOf { !listState.canScrollBackward } }
    var prevQueuedCount by remember(s.id) { mutableIntStateOf(0) }
    var prevPending by remember(s.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(visible.size, visible.lastOrNull()?.text?.length, visible.lastOrNull()?.status, s.pending, s.queued.size, working) {
        val newQueued = s.queued.size > prevQueuedCount
        val newPending = s.pending != null && s.pending != prevPending
        prevQueuedCount = s.queued.size
        prevPending = s.pending
        if (visible.isEmpty() && s.pending == null && s.queued.isEmpty()) return@LaunchedEffect
        if (listState.isScrollInProgress) return@LaunchedEffect
        if (atBottom || newPending || newQueued) {
            listState.scrollToItem(0)
        }
    }

    // 额度圆环：进来先读一次，之后每分钟刷新；每轮回复结束也刷新
    LaunchedEffect(Unit) { while (true) { if (com.local.agremote.AppState.foreground) vm.refreshQuota(); kotlinx.coroutines.delay(60_000) } } // 在后台不刷新
    LaunchedEffect(working) { if (!working) vm.refreshQuota() }

    val projects by vm.projects.collectAsState()
    val newProjName by vm.newChatProjectName.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    if (inSubagent) {
                        IconButton(onClick = { focusManager.clearFocus(); vm.backToParent { onShowOverview(true) } }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("返回"))
                        }
                    } else {
                        IconButton(onClick = { focusManager.clearFocus(); onMenu() }) { Icon(Icons.Rounded.Menu, "对话列表") }
                    }
                },
                title = {
                    // 项目里的对话：“项目 / 对话标题”；子代理对话：直接显示子代理角色/标题
                    val projName = if (inSubagent) "" else if (s.id == null) newProjName
                        else projects.find { !it.sidecar && s.id in it.conversations }?.name ?: ""
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (projName.isNotBlank()) {
                            Icon(Icons.Outlined.Inventory2, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(projName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false))
                            if (s.id != null) Text("  /  ", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.outline)
                        }
                        if (s.id != null) Text(curConv?.title ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f, fill = false))
                    }
                },
                actions = actions@{
                    if (nested) return@actions
                    IconButton(onClick = { focusManager.clearFocus(); vm.openBrowser() }) {
                        Icon(Icons.Rounded.Language, "内置浏览器")
                    }
                    // 当前模型剩余的 5 小时额度，点开是用量页
                    if (s.id != null || s.pending != null) vm.fiveHourBucket(selected)?.let { b -> // 空白的新对话页不显示
                        IconButton(onClick = { focusManager.clearFocus(); onOpenUsage() }) { QuotaRing(b.remaining) }
                    }
                    if (s.id != null) {
                        if (curConv != null) {
                            Box {
                                IconButton(onClick = { focusManager.clearFocus(); moreMenu = true }) {
                                    Icon(Icons.Rounded.MoreVert, "更多操作")
                                }
                                ConvActionMenus(vm, curConv, expanded = moreMenu, onDismiss = { moreMenu = false }, showNewChat = true,
                                    onCommandPalette = { focusManager.clearFocus(); onCommandPalette() },
                                    onOverview = { focusManager.clearFocus(); onShowOverview(true) },
                                    onSideQuestion = { focusManager.clearFocus(); sideOpen = true })
                                if (sideOpen) SideQuestionSheet(vm, curConv.id) { sideOpen = false }
                            }
                        } else {
                            IconButton(onClick = { vm.newChat() }) { Icon(Icons.Rounded.EditNote, "新对话") }
                        }
                    }
                },
            )
        },
        bottomBar = { InputBar(vm, working, s.id, vm.modelChipLabel(selected), vm.modelLabel(selected)) { pickModel = true } },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            val empty = s.id == null && s.pending == null
            when {
                empty -> Column(Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    // App 自己的图标（和桌面图标、语音模式里的一样）
                    Image(painterResource(com.local.agremote.R.drawable.ic_fg), null, Modifier.size(84.dp).graphicsLayer { scaleX = 1.2f; scaleY = 1.2f }) // 图标画布四周留白多，放大显示
                    Spacer(Modifier.size(16.dp))
                    if (newProjName.isBlank()) Text(
                        greeting(account?.name),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    ) else {
                        // 项目里的新对话：“关于 书，我能帮你做些什么？”，项目名用强调色
                        val parts = tr("关于 {0}，我能帮你做些什么？").split("{0}")
                        val ac = accentText()
                        Text(
                            buildAnnotatedString {
                                append(parts.first())
                                withStyle(SpanStyle(color = ac)) { append(newProjName) }
                                append(parts.getOrElse(1) { "" })
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
                s.loading && s.steps.isEmpty() && s.pending == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                s.error != null && s.steps.isEmpty() -> Text(s.error ?: "", Modifier.align(Alignment.Center).padding(24.dp),
                    color = MaterialTheme.colorScheme.error)
                else -> androidx.compose.runtime.CompositionLocalProvider(LocalChatListState provides listState) {
                    val rowsRev = remember(rows) { rows.asReversed() }
                    val queuedRev = remember(s.queued) { s.queued.asReversed() }
                    LazyColumn(
                        state = listState,
                        reverseLayout = true,
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Top),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        val chatId = s.id ?: ""
                        val hasWorkspace = !s.conv?.workspace.isNullOrBlank()
                        item(key = "bottom") { Spacer(Modifier.size(4.dp)) }
                        if (working) item(key = "working") {
                            val lastIsRunningProcess = rows.lastOrNull()?.let { it is ChatRow.Process && it.answer == null } == true
                            WorkingRow(s.conv?.status == "canceling", if (lastIsRunningProcess) "" else activeFocus)
                        }
                        if (s.bgTasks.isNotEmpty()) item(key = "bg_tasks:$chatId") {
                            RunningTasksCard(s.bgTasks) { focusManager.clearFocus(); onShowOverview(true) }
                        }
                        if (showPlanCard) item(key = "plan_card:$chatId") {
                            PlanChecklistCard(activePlan)
                        }
                        if (!working && s.pending == null && s.planArtifacts.isNotEmpty()) {
                            items(s.planArtifacts, key = { "plan_art_${chatId}_${it.uri}" }) { pa ->
                                PlanArtifactProceedCard(
                                    artifact = pa,
                                    onOpen = { vm.openPreview(vm.previewOf(com.local.agremote.StepAttachment(pa.name, "text/markdown", pa.path))) },
                                    onProceed = { vm.proceedPlan(pa.uri, chatId) },
                                )
                            }
                        }
                        s.pending?.let { p -> item(key = "pending:$chatId") { UserBubble(vm, p, local = s.pendingFiles, mentions = s.pendingMentions) } }
                        items(queuedRev, key = { "q_${chatId}_" + it.id }) { q ->
                            val busyNow = q.id in sendingQueuedIds
                            UserBubble(
                                vm, q.text,
                                queued = true,
                                queuedImmediate = q.immediate,
                                sendingNow = busyNow,
                                onSendNow = if (q.immediate) null else ({ vm.sendQueuedNow(q) }),
                                onEditQueued = if (busyNow) null else ({ vm.editQueued(q) }),
                                onDeleteQueued = if (busyNow) null else ({ vm.deleteQueued(q) }),
                            )
                        }
                        items(rowsRev, key = { "${chatId}:${it.key}" }) { r ->
                            when (r) {
                                is ChatRow.Single -> StepItem(
                                    vm, chatId, hasWorkspace, r.step,
                                    onOpenSubagent = { sid, hint -> focusManager.clearFocus(); vm.openSubagent(sid, hint) },
                                    onRevert = { revertFiles = true; revertTarget = r.step },
                                )
                                is ChatRow.Process -> ProcessBlock(
                                    vm, chatId, r, listState,
                                    onOpenSubagent = { sid, hint -> focusManager.clearFocus(); vm.openSubagent(sid, hint) },
                                )
                                is ChatRow.Answer -> AnswerBody(
                                    vm,
                                    r.step,
                                    copy = r.isFinal,
                                    fileSummary = r.fileSummary,
                                    onReviewFiles = { focusManager.clearFocus(); onShowOverview(true) },
                                )
                                is ChatRow.FileSummary -> FilesChangedCard(r) { focusManager.clearFocus(); onShowOverview(true) }
                                is ChatRow.Voice -> VoiceChatBlock(vm, r.chat)
                            }
                        }
                        if (s.hasMoreHistory) {
                            item(key = "loading_history:$chatId") {
                                LaunchedEffect(chatId, s.steps.size) { vm.loadMoreHistory(chatId) }
                                Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.2.dp)
                                }
                            }
                        }
                    }
                }
            }
            if (!empty) {
                val surfaceCol = MaterialTheme.colorScheme.surface
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(12.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                0f to surfaceCol,
                                1f to Color.Transparent,
                            )
                        ),
                )
            }
        }
    }

    if (pickModel) ModelSheet(
        models = models,
        selected = selected,
        orchestratorRoles = orchestratorRoles,
        orchestratorModel = orchestratorModel,
        orchestratorExecutorModel = orchestratorExecutorModel,
        onPick = { vm.pickModel(it) },
        onPickOrchestrator = { vm.pickOrchestratorModel(it) },
        onPickExecutor = { vm.pickOrchestratorExecutorModel(it) },
        onClose = { pickModel = false },
    )
    if (showOverview && s.id != null) {
        OverviewSheet(
            vm = vm,
            onOpenCustomizations = { onShowOverview(false); onOpenCustomizations() },
            onClose = { onShowOverview(false) },
        )
    }
    val preview by vm.preview.collectAsState()
    preview?.let { PreviewDialog(it) { vm.openPreview(null) } }
    voiceCall?.let { VoiceCallScreen(vm, it) }
    val targetRevert = revertTarget
    val revertChatId = s.id
    if (targetRevert != null && revertChatId != null) {
        AppAlertDialog(
            onDismissRequest = { revertTarget = null },
            title = { Text(tr("撤回到此消息？")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("将撤回此消息及之后的回复，并把消息内容放回输入框。"))
                    if (targetRevert.text.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                targetRevert.text.trim(),
                                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { revertFiles = !revertFiles }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = revertFiles,
                            onCheckedChange = { revertFiles = it },
                        )
                        Text(
                            tr("还原文件更改"),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val t = targetRevert
                    val rf = revertFiles
                    revertTarget = null
                    vm.revertToStep(revertChatId, t.i, t.text, rf)
                }) { Text(tr("撤回")) }
            },
            dismissButton = {
                TextButton(onClick = { revertTarget = null }) { Text(tr("取消")) }
            },
        )
    }
}

/** 收到系统分享的内容时弹窗让用户选择放进新对话还是当前会话。 */
@Composable
fun ShareDialog(vm: AppViewModel, onPicked: () -> Unit = {}) {
    val share by vm.pendingShare.collectAsState()
    val s = share ?: return
    val chatState by vm.chat.collectAsState()
    val list by vm.list.collectAsState()
    val hasCurConv = chatState.id != null
    val curConvTitle = remember(chatState.id, chatState.conv, list) {
        val id = chatState.id ?: return@remember ""
        val c = chatState.conv ?: list.find { it.id == id }
        c?.title.orEmpty()
    }
    val fileCount = s.names.size
    val hasText = s.text.isNotBlank()
    val summary = when {
        fileCount == 1 && hasText -> tr("1 个文件和一段文字")
        fileCount > 1 && hasText -> tr("{0} 个文件和一段文字", fileCount)
        fileCount == 1 -> tr("1 个文件")
        fileCount > 1 -> tr("{0} 个文件", fileCount)
        else -> tr("一段文字")
    }

    AppAlertDialog(
        onDismissRequest = { vm.dismissPendingShare() },
        title = { Text(tr("分享到 AG Remote")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(summary, style = MaterialTheme.typography.bodyMedium)
                if (fileCount in 1..3) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            s.names.forEach { name ->
                                Text(
                                    name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                if (hasText) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            s.text,
                            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (hasCurConv) {
                    Spacer(Modifier.height(2.dp))
                    Button(
                        onClick = { onPicked(); vm.acceptPendingShare(newChat = false) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Text(
                                tr("发送到当前会话"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            if (curConvTitle.isNotBlank()) {
                                Text(
                                    curConvTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LocalContentColor.current.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = { onPicked(); vm.acceptPendingShare(newChat = true) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                            Text(tr("新对话"), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!hasCurConv) {
                Button(onClick = { onPicked(); vm.acceptPendingShare(newChat = true) }) {
                    Text(tr("新对话"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.dismissPendingShare() }) {
                Text(tr("取消"))
            }
        },
    )
}

@Composable
private fun greeting(name: String?): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val key = when (h) { in 5..10 -> "早上好"; in 11..12 -> "中午好"; in 13..17 -> "下午好"; else -> "晚上好" }
    val g = tr(key)
    val sep = if (LocalAppLang.current.startsWith("zh") || LocalAppLang.current == "ja") "，" else ", "
    return if (name.isNullOrBlank()) g else "$g$sep$name"
}

@Composable
private fun WorkingRow(canceling: Boolean, focus: String = "") {
    Row(Modifier.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        ThinkingSpark(accent(), Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        ShimmerText(when {
            canceling -> tr("正在停止…")
            focus.isNotBlank() -> focus
            else -> tr("正在运行…")
        })
    }
}

@Composable
private fun RunningTasksCard(tasks: List<com.local.agremote.BackgroundTaskItem>, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = accent())
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                val first = tasks.first()
                Text(
                    if (tasks.size == 1) first.title else "${tr("后台任务运行中")} (${tasks.size})",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val sub = if (tasks.size == 1) first.progress.ifBlank { first.command } else first.title
                if (sub.isNotBlank()) {
                    Text(
                        sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun PlanArtifactProceedCard(
    artifact: com.local.agremote.PlanArtifact,
    onOpen: () -> Unit,
    onProceed: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpen),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Description, null, Modifier.size(20.dp), tint = accentText())
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(artifact.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (artifact.summary.isNotBlank()) {
                    Text(artifact.summary, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onProceed,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(tr("继续执行"), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PlanChecklistCard(steps: List<com.local.agremote.PlanStep>) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val doneCount = steps.count { it.status == "done" }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    ) {
        TopAnchored(expanded) { Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    tr("执行计划"),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    tr("{0}/{1} 步骤").replace("{0}", "$doneCount").replace("{1}", "${steps.size}"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    null,
                    Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
            if (expanded) {
                Column(
                    Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    steps.forEach { st ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            when (st.status) {
                                "done" -> Icon(Icons.Rounded.Check, null, Modifier.size(15.dp), tint = iconInk())
                                "in_progress" -> CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 1.8.dp, color = accent())
                                "failed" -> Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.error)
                                else -> {
                                    val c = MaterialTheme.colorScheme.outlineVariant
                                    Canvas(Modifier.size(15.dp)) {
                                        drawCircle(color = c, radius = size.minDimension * 0.38f, style = Stroke(width = 1.5.dp.toPx()))
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                st.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (st.status == "done" || st.status == "skipped") MaterialTheme.colorScheme.outline
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        } }
    }
}

/** 思考中的小动画：仅在 Draw 阶段读取动画值，零重组、零触发布局，避免思考中阻塞列表滚动与点击。 */
@Composable
private fun ThinkingSpark(color: Color, modifier: Modifier = Modifier) {
    val tr = rememberInfiniteTransition(label = "spark")
    val phState = tr.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "ph")
    val path = remember { androidx.compose.ui.graphics.Path() }
    androidx.compose.foundation.Canvas(modifier) {
        val ph = phState.value
        val twoPi = (2 * Math.PI).toFloat()
        fun star(c: Offset, r: Float, col: Color) {
            path.reset()
            path.moveTo(c.x, c.y - r)
            path.quadraticTo(c.x, c.y, c.x + r, c.y)
            path.quadraticTo(c.x, c.y, c.x, c.y + r)
            path.quadraticTo(c.x, c.y, c.x - r, c.y)
            path.quadraticTo(c.x, c.y, c.x, c.y - r)
            path.close()
            drawPath(path, col)
        }
        val big = size.minDimension * 0.42f * (0.78f + 0.22f * (0.5f - 0.5f * kotlin.math.cos(ph * twoPi)))
        val mainC = Offset(size.width * 0.44f, size.height * 0.56f)
        rotate(ph * 90f, pivot = mainC) { star(mainC, big, color) }
        val tw = kotlin.math.sin((ph + 0.5f) * twoPi).coerceAtLeast(0f) // 小星：主星缩小时它亮起来
        if (tw > 0.02f) star(Offset(size.width * 0.86f, size.height * 0.16f), size.minDimension * 0.15f * (0.5f + 0.5f * tw), color.copy(alpha = tw))
    }
}

/** 思考中的柔和呼吸提示：仅在 GPU graphicsLayer 阶段改透明度，零重组、零文本重排。 */
@Composable
private fun ShimmerText(text: String) {
    val tr = rememberInfiniteTransition(label = "shimmer")
    val alphaState = tr.animateFloat(
        0.42f, 1f,
        infiniteRepeatable(tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "alpha",
    )
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.graphicsLayer { alpha = alphaState.value },
    )
}

/** 模型选择：主力模型一组，下面是思考强度和更多模型；点选不自动关闭，仅点 X 或空白处手动关闭。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModelSheet(
    models: List<ModelInfo>,
    selected: String,
    orchestratorRoles: OrchestratorRoles = OrchestratorRoles(),
    orchestratorModel: String = "",
    orchestratorExecutorModel: String = "",
    onPick: (String) -> Unit,
    onPickOrchestrator: (String) -> Unit = {},
    onPickExecutor: (String) -> Unit = {},
    onClose: () -> Unit,
) {
    val effortSuffix = remember { Regex("-(low|medium|high|xhigh|max)$") }
    val effortOrder = remember { listOf("low", "medium", "high", "xhigh", "max") }
    fun isOrchEntry(m: ModelInfo) =
        m.id == "gemini-pro-coordinator" || m.id == "gemini-pro-orchestrator" || m.id.startsWith("gemini-pro-orchestrator-")

    val families = remember(models) { models.groupBy { it.family }.toList() }
    // 标注 New 的放主界面（若无 tag 则沿用 grouped 分组），Leaving Soon / Notice 等归入“更多模型”
    fun isMain(levels: List<ModelInfo>): Boolean {
        val tag = levels.first().tag.trim()
        return when {
            tag.equals("New", ignoreCase = true) -> true
            tag.isNotEmpty() -> false
            else -> levels.first().grouped
        }
    }
    fun familyRank(fam: String): Int = when {
        fam.startsWith("Gemini", ignoreCase = true) -> 0
        fam.equals("Orchestrator", ignoreCase = true) -> 1
        fam.startsWith("Claude", ignoreCase = true) -> 2
        else -> 3
    }
    val main = families.filter { isMain(it.second) }.sortedBy { familyRank(it.first) }
    val more = families.filter { !isMain(it.second) }
    val cur = models.find { it.model == selected }
    val curIsOrch = cur != null && isOrchEntry(cur)
    val curLevels = families.find { it.first == cur?.family }?.second ?: emptyList()

    fun roleFamilies(bases: List<String>): List<Pair<String, List<ModelInfo>>> {
        val out = mutableListOf<Pair<String, List<ModelInfo>>>()
        for (base in bases) {
            val matches = models.filter { m ->
                !isOrchEntry(m) && m.id.isNotBlank() && m.id.replace(effortSuffix, "") == base
            }
            if (matches.isNotEmpty()) {
                matches.groupBy { it.family }.forEach { (fam, list) ->
                    if (out.none { it.first == fam }) out += fam to list
                }
            }
        }
        return out
    }
    fun defaultRoleModel(fams: List<Pair<String, List<ModelInfo>>>): ModelInfo? {
        val first = fams.firstOrNull()?.second ?: return null
        fun effortOf(m: ModelInfo) = effortSuffix.find(m.id)?.groupValues?.get(1) ?: ""
        return first.find { effortOf(it) == "high" }
            ?: first.maxByOrNull { effortOrder.indexOf(effortOf(it)) }
    }

    val plannerFams = remember(models, orchestratorRoles) { roleFamilies(orchestratorRoles.orchestrators) }
    val executorFams = remember(models, orchestratorRoles) { roleFamilies(orchestratorRoles.executors) }
    val effPlanner = models.find { it.model == orchestratorModel }
        ?.takeIf { m -> plannerFams.any { it.second.any { x -> x.model == m.model } } }
        ?: defaultRoleModel(plannerFams)
    val effExecutor = models.find { it.model == orchestratorExecutorModel }
        ?.takeIf { m -> executorFams.any { it.second.any { x -> x.model == m.model } } }
        ?: defaultRoleModel(executorFams)
    val effPlannerLevels = plannerFams.find { it.first == effPlanner?.family }?.second ?: emptyList()
    val effExecutorLevels = executorFams.find { it.first == effExecutor?.family }?.second ?: emptyList()

    var page by remember { mutableStateOf("main") }
    val orchThinkingSummary = listOfNotNull(
        effPlanner?.level?.takeIf { it.isNotBlank() },
        effExecutor?.level?.takeIf { it.isNotBlank() },
    ).distinct().joinToString(" / ")
    fun pageDepth(p: String): Int = if (p == "main") 0 else 1
    fun goBack() { page = "main" }

    // 切换模型系列时默认选中 Medium 思考强度（点击当前已选系列保持不变）
    fun pickFamily(levels: List<ModelInfo>) {
        if (levels.any { it.model == selected }) return
        val target = levels.find { it.level.equals("Medium", ignoreCase = true) } ?: levels.first()
        onPick(target.model)
    }

    fun pickRoleFamily(levels: List<ModelInfo>, curRole: ModelInfo?, pick: (String) -> Unit) {
        val current = curRole?.takeIf { c -> levels.any { it.model == c.model } }
        val target = current ?: levels.find { it.level.equals("Medium", ignoreCase = true) } ?: levels.first()
        pick(target.model)
    }

    AppBottomSheet(
        onDismissRequest = onClose,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
        onBack = if (page != "main") ({ goBack() }) else null,
    ) { dismiss ->
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp)) {
                IconButton(onClick = { if (page == "main") dismiss() else goBack() }, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(if (page == "main") Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack, "关闭")
                }
                Text(
                    when (page) {
                        "levels", "orch_levels" -> tr("思考强度")
                        "more" -> tr("更多模型")
                        "orchestrator" -> "Orchestrator"
                        else -> tr("选择模型")
                    },
                    Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (models.isEmpty()) {
                Text(tr("读取中…"), Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        val forward = pageDepth(targetState) >= pageDepth(initialState)
                        (slideInHorizontally { if (forward) it else -it } + fadeIn()) togetherWith
                            (slideOutHorizontally { if (forward) -it else it } + fadeOut())
                    },
                    label = "model_sheet_page",
                ) { activePage ->
                    Column(
                        Modifier.noSheetOverscroll().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (activePage) {
                            "main" -> {
                                Group {
                                    main.forEachIndexed { k, (fam, levels) ->
                                        if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                        if (levels.any { isOrchEntry(it) }) {
                                            val shortPlanner = if (curIsOrch) {
                                                (effPlanner?.family?.replace(Regex("^(Gemini\\s+[\\d.]+|Gemini|Claude)\\s+", RegexOption.IGNORE_CASE), "")
                                                    ?: cur.level)
                                            } else ""
                                            ComboRow(fam, levels.first().tag, shortPlanner, curIsOrch) {
                                                if (!curIsOrch) onPick(levels.first().model)
                                                page = "orchestrator"
                                            }
                                        } else {
                                            OptionRow(fam, levels.first().desc, levels.first().tag, fam == cur?.family) { pickFamily(levels) }
                                        }
                                    }
                                }
                                if (curIsOrch && (effPlannerLevels.size > 1 || effExecutorLevels.size > 1)) {
                                    Group { NavRow(tr("思考强度"), orchThinkingSummary) { page = "orch_levels" } }
                                } else if (!curIsOrch && curLevels.size > 1 && cur?.grouped == true) {
                                    Group { NavRow(tr("思考强度"), cur.level) { page = "levels" } }
                                }
                                if (more.isNotEmpty()) {
                                    Group {
                                        NavRow(tr("更多模型"), if (more.any { it.first == cur?.family }) cur?.family ?: "" else "") { page = "more" }
                                    }
                                }
                            }
                            "orchestrator" -> {
                                if (plannerFams.isNotEmpty() || executorFams.isNotEmpty()) {
                                    if (plannerFams.isNotEmpty()) {
                                        Text(tr("Orchestrator 模型"), Modifier.padding(start = 8.dp, top = 2.dp),
                                            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Group {
                                            plannerFams.forEachIndexed { k, (fam, levels) ->
                                                if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                                OptionRow(fam, levels.first().desc, "", fam == effPlanner?.family) {
                                                    pickRoleFamily(levels, effPlanner, onPickOrchestrator)
                                                }
                                            }
                                        }
                                    }
                                    if (executorFams.isNotEmpty()) {
                                        Text(tr("执行器模型"), Modifier.padding(start = 8.dp, top = 4.dp),
                                            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Group {
                                            executorFams.forEachIndexed { k, (fam, levels) ->
                                                if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                                OptionRow(fam, levels.first().desc, "", fam == effExecutor?.family) {
                                                    pickRoleFamily(levels, effExecutor, onPickExecutor)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Group {
                                        val items = families.find { it.second.any { m -> isOrchEntry(m) } }?.second ?: emptyList()
                                        items.forEachIndexed { k, m ->
                                            if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                            OptionRow(m.level.ifBlank { m.label }, m.desc, "", m.model == selected) { onPick(m.model) }
                                        }
                                    }
                                }
                            }
                            "orch_levels" -> {
                                if (effPlannerLevels.size > 1) {
                                    Text("${tr("Orchestrator 模型")} · ${effPlanner?.family.orEmpty()}",
                                        Modifier.padding(start = 8.dp, top = 2.dp),
                                        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Group {
                                        effPlannerLevels.forEachIndexed { k, m ->
                                            if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                            OptionRow(m.level, "", "", m.model == effPlanner?.model) { onPickOrchestrator(m.model) }
                                        }
                                    }
                                }
                                if (effExecutorLevels.size > 1) {
                                    Text("${tr("执行器模型")} · ${effExecutor?.family.orEmpty()}",
                                        Modifier.padding(start = 8.dp, top = 4.dp),
                                        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Group {
                                        effExecutorLevels.forEachIndexed { k, m ->
                                            if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                            OptionRow(m.level, "", "", m.model == effExecutor?.model) { onPickExecutor(m.model) }
                                        }
                                    }
                                }
                            }
                            "levels" -> Group {
                                curLevels.forEachIndexed { k, m ->
                                    if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    OptionRow(m.level, "", "", m.model == selected) { onPick(m.model) }
                                }
                            }
                            "more" -> Group {
                                more.forEachIndexed { k, (fam, levels) ->
                                    if (k > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    OptionRow(fam, levels.first().desc, levels.first().tag, fam == cur?.family) { pickFamily(levels) }
                                }
                            }
                        }
                    }
                }
            }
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
private fun TagPill(tag: String) {
    if (tag.isBlank()) return
    Spacer(Modifier.width(8.dp))
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(50)) {
        Text(tag, Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun OptionRow(title: String, desc: String, tag: String, checked: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                TagPill(tag)
            }
            if (desc.isNotBlank()) Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (checked) Icon(Icons.Rounded.Check, "已选", tint = iconInk())
    }
}

@Composable
private fun ComboRow(title: String, tag: String, value: String, checked: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            TagPill(tag)
        }
        if (value.isNotBlank()) {
            Text(value, Modifier.padding(end = 4.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (checked) Icon(Icons.Rounded.Check, "已选", Modifier.padding(end = 4.dp).size(18.dp), tint = iconInk())
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NavRow(title: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


@Composable
private fun StepItem(
    vm: AppViewModel,
    chatId: String,
    hasWorkspace: Boolean,
    step: Step,
    onOpenSubagent: (String, String) -> Unit = { _, _ -> },
    onRevert: () -> Unit = {},
) {
    when {
        step.waiting != null -> WaitingCard(vm, hasWorkspace, step)
        step.kind == "user" -> UserBubble(
            vm, step.text,
            remote = step.attachments,
            mentions = step.mentions,
            time = step.time,
            onRevert = onRevert,
        )
        step.kind == "assistant" -> AnswerBody(vm, step)
        step.kind == "error" -> ErrorCard(step.text, step.errorReason, step.actionUrl)
        else -> ToolRow(chatId, step, onOpenSubagent)
    }
}

/** 长消息折叠后显示的行数。 */
private const val USER_BUBBLE_LINES = 6
/** 至少这么多行才折叠：只比折叠后多一两行时折了也省不了地方（“展开”按钮本身还占一行），直接全显示。 */
private const val USER_BUBBLE_FOLD_AT = 10

/**
 * 倒序聊天列表里的可展开内容：[key]（展开状态）一变，高度从原来的平滑过渡到新的，
 * 并在同一帧按高度差滚动列表抵消——顶部停在原处，只有底部伸缩（倒序列表默认会把它往上顶）。
 * 其他原因的高度变化（比如回复还在流式输出）不做动画，照常跟随。
 * [heightFor]：按内容完整高度算出要显示的高度（多出的部分裁掉）；默认就是完整高度。
 */
@Composable
private fun TopAnchored(key: Any?, modifier: Modifier = Modifier, heightFor: (Int) -> Int = { it }, content: @Composable () -> Unit) {
    val listState = LocalChatListState.current
    val refs = remember { IntArray(3) { -1 } } // [上次布局高度, 内容实际高度, 状态刚变、动画还没开始时停在的高度]
    val keyRef = remember { arrayOf(key) }
    var animH by remember { mutableIntStateOf(-1) } // 动画中显示的高度，-1 = 不在动画
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(key) {
        if (!started) { started = true; return@LaunchedEffect }
        withFrameNanos {} // 等新内容量出高度
        val from = refs[2].takeIf { it >= 0 } ?: animH.takeIf { it >= 0 } ?: refs[0]
        refs[2] = -1
        if (from < 0) return@LaunchedEffect
        var cur = from
        animH = from
        val step: (Int) -> Unit = { newH ->
            val dh = newH - cur
            if (dh != 0) {
                cur = newH
                animH = newH
                Snapshot.sendApplyNotifications()
                if (listState != null) {
                    val used = listState.dispatchRawDelta(dh.toFloat())
                    // 内容原本不满一屏时列表滚不动（dispatchRawDelta 按上一次的结果直接返回 0），
                    // 一旦变得超过一屏，倒序列表会改成贴底排列、整页往上跳。没抵消掉的部分改用
                    // requestScrollToItem 在这一帧的布局里补上（超出可滚范围的会被列表自己截掉）
                    val left = dh - used
                    if (kotlin.math.abs(left) >= 1f) {
                        listState.requestScrollToItem(
                            listState.firstVisibleItemIndex,
                            (listState.firstVisibleItemScrollOffset + left).roundToInt().coerceAtLeast(0),
                        )
                    }                }
            }
        }
        Animatable(0f).animateTo(1f, tween(220, easing = FastOutSlowInEasing)) {
            step((from + (refs[1] - from) * value).roundToInt())
        }
        step(refs[1])
        animH = -1
    }
    androidx.compose.ui.layout.Layout(content, modifier.clipToBounds()) { measurables, c ->
        val ps = measurables.map { it.measure(c.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity)) }
        val w = ps.maxOfOrNull { it.width } ?: c.minWidth
        val full = heightFor(ps.maxOfOrNull { it.height } ?: 0)
        refs[1] = full
        if (keyRef[0] != key) { keyRef[0] = key; if (refs[0] >= 0) refs[2] = refs[0] }
        // 每次都先读 animH：只有读过，动画中它变了才会重新排版（之前状态刚变那一帧没读到，高度就卡住了）
        val a = animH
        val h = when {
            refs[2] >= 0 -> refs[2]
            a >= 0 -> a
            else -> full
        }.coerceIn(c.minHeight, c.maxHeight)
        refs[0] = h
        layout(w, h) { ps.forEach { it.place(0, 0) } }
    }
}

@Composable
private fun UserBubble(vm: AppViewModel, text: String, remote: List<com.local.agremote.StepAttachment> = emptyList(),
                       local: List<com.local.agremote.Attachment> = emptyList(),
                       mentions: List<com.local.agremote.Mention> = emptyList(),
                       time: String = "",
                       queued: Boolean = false,
                       queuedImmediate: Boolean = false,
                       sendingNow: Boolean = false,
                       onSendNow: (() -> Unit)? = null,
                       onEditQueued: (() -> Unit)? = null,
                       onDeleteQueued: (() -> Unit)? = null,
                       onRevert: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), horizontalAlignment = Alignment.End) {
        if (mentions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.widthIn(max = 320.dp).padding(bottom = 6.dp)) {
                mentions.forEach { m -> MentionChip(vm, m.name, m.logo, m.kind) }
            }
        }
        // 附件：图片显示缩略图，其他文件显示文件名
        if (remote.isNotEmpty() || local.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.widthIn(max = 320.dp).padding(bottom = 6.dp)) {
                local.forEach { a ->
                    if (a.thumb != null) Box(
                        Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)).clickable { vm.openPreview(localPreview(a)) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(a.thumb.asImageBitmap(), a.name, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        if (a.mime.startsWith("video/")) VideoPlayBadge()
                    }
                    else FileCard(a.name) { vm.openPreview(localPreview(a)) }
                }
                remote.forEach { a -> AttachmentView(vm, a) }
            }
        }
        val bubbleBg = if (queued) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.primaryContainer
        if (text.isNotBlank()) Surface(
            color = bubbleBg,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            var expanded by rememberSaveable(text.hashCode(), text.length) { mutableStateOf(false) }
            val linkColor = accentText(MaterialTheme.colorScheme.primary)
            val bodyStyle = MaterialTheme.typography.bodyLarge
            val annotated = remember(text, linkColor) {
                val re = Regex("""https?://[^\s<>)\]"'，。；：！？、】）》]+""")
                buildAnnotatedString {
                    var last = 0
                    for (m in re.findAll(text)) {
                        append(text.substring(last, m.range.first))
                        var u = m.value
                        var trail = ""
                        while (u.isNotEmpty() && u.last() in charArrayOf('.', ',', ';', ':', '!', '?', ')', ']')) {
                            trail = u.last() + trail
                            u = u.dropLast(1)
                        }
                        if (u.startsWith("http://", true) || u.startsWith("https://", true)) {
                            pushLink(
                                androidx.compose.ui.text.LinkAnnotation.Clickable(
                                    tag = "url",
                                    styles = androidx.compose.ui.text.TextLinkStyles(
                                        style = SpanStyle(
                                            color = linkColor,
                                            textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                                        ),
                                    ),
                                    linkInteractionListener = { vm.openLink(u) },
                                ),
                            )
                            append(u)
                            pop()
                            append(trail)
                        } else {
                            append(m.value)
                        }
                        last = m.range.last + 1
                    }
                    if (last < text.length) append(text.substring(last))
                }
            }
            val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
            val density = androidx.compose.ui.platform.LocalDensity.current
            val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
            val maxBubbleDp = (screenWidthDp - 28.dp).coerceAtMost(320.dp)
            val maxTextPx = with(density) { (maxBubbleDp - 28.dp).roundToPx().coerceAtLeast(1) }
            // 只量前 USER_BUBBLE_FOLD_AT 行就知道要不要折叠（不用 BoxWithConstraints，免得 LazyColumn 滚动时重新子组合卡顿）
            val probe = remember(annotated, bodyStyle, maxTextPx) {
                textMeasurer.measure(
                    text = annotated,
                    style = bodyStyle,
                    maxLines = USER_BUBBLE_FOLD_AT,
                    constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxTextPx),
                )
            }
            val canCollapse = probe.lineCount >= USER_BUBBLE_FOLD_AT
            val textColor = if ((bubbleBg.red * 0.299f + bubbleBg.green * 0.587f + bubbleBg.blue * 0.114f) > 0.5f) Color.Black
                else MaterialTheme.colorScheme.onPrimaryContainer
            // 长消息：文字始终按全文排版，只靠外框高度裁切；“展开/收起”那一行固定贴在外框底部，
            // 有自己的底色，不压字。收起时露出完整的前几行（最后一行渐隐）。展开、收起都是同一块内容被拉开/收拢，
            // 中途不换内容（不然收起一点下去就先变成短的，会闪一下）；顶部不动，只有底部伸缩。只有点“展开/收起”才切换
            val textBlock: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { bottomPad ->
                SelectionContainer(Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = bottomPad)) {
                    Text(annotated, color = textColor, style = bodyStyle)
                }
            }
            if (!canCollapse) textBlock(10.dp)
            else {
                val rowH = 30.dp
                val collapsedPx = with(density) { (10.dp + rowH).roundToPx() } + probe.getLineBottom(USER_BUBBLE_LINES - 1).roundToInt()
                Box {
                    val rowPx = with(density) { rowH.toPx() }
                    TopAnchored(
                        expanded,
                        // 按钮那一行底下的文字不画（不然在气泡圆角边缘会漏出一两个像素）
                        Modifier.drawWithContent { clipRect(bottom = size.height - rowPx) { this@drawWithContent.drawContent() } },
                        heightFor = { full -> if (expanded) full else minOf(collapsedPx, full) },
                    ) {
                        textBlock(rowH)
                    }
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                        val fade by animateFloatAsState(if (expanded) 0f else 1f, tween(200), label = "fade")
                        if (fade > 0.01f) {
                            val lineH = with(density) { (probe.getLineBottom(0) - probe.getLineTop(0)).toDp() }
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(lineH)
                                    .background(
                                        androidx.compose.ui.graphics.Brush.verticalGradient(
                                            0f to bubbleBg.copy(alpha = 0f),
                                            1f to bubbleBg.copy(alpha = fade),
                                        ),
                                    ),
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().height(rowH).background(bubbleBg).padding(end = 10.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val subTint = iconInk()
                            Row(
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { expanded = !expanded }
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (expanded) tr("收起") else tr("展开"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = subTint,
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    null,
                                    Modifier.size(16.dp),
                                    tint = subTint,
                                )
                            }
                        }
                    }
                }
            }
        }
        if (queued) {
            Row(
                Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(4.dp))
                    Text(if (queuedImmediate) tr("发送中…") else tr("排队中"),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onSendNow != null) {
                    Surface(
                        onClick = onSendNow,
                        enabled = !sendingNow,
                        color = if (sendingNow) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (sendingNow) {
                                CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.8.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(tr("发送中…"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.width(3.dp))
                                Text(tr("立刻发送"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
                if (onEditQueued != null) {
                    Surface(
                        onClick = onEditQueued,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Edit, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(3.dp))
                            Text(tr("编辑"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (onDeleteQueued != null) {
                    Surface(
                        onClick = onDeleteQueued,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(50),
                    ) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Close, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(2.dp))
                            Text(tr("取消"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        } else if (time.isNotBlank() || onRevert != null) {
            Row(
                Modifier.padding(top = 2.dp, end = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val t = relTime(time)
                if (t.isNotBlank()) {
                    Text(
                        t,
                        Modifier.padding(end = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                if (text.isNotBlank()) {
                    IconButton(onClick = { vm.copy(text) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.ContentCopy, tr("复制"), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.outline)
                    }
                }
                if (onRevert != null) {
                    IconButton(onClick = onRevert, modifier = Modifier.size(30.dp)) {
                        Icon(Undo2Icon, tr("撤回"), Modifier.size(16.dp), tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}

private val Undo2Icon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Undo2",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(9f, 14f)
            lineTo(4f, 9f)
            lineTo(9f, 4f)
            moveTo(4f, 9f)
            horizontalLineTo(14.5f)
            arcTo(5.5f, 5.5f, 0f, false, true, 14.5f, 20f)
            horizontalLineTo(11f)
        }
    }.build()
}

/** 消息里的一个附件：图片和视频显示缩略图，其他显示文件卡片；点开预览。 */
@Composable
private fun AttachmentView(vm: AppViewModel, a: com.local.agremote.StepAttachment) {
    when {
        a.mime.startsWith("image/") -> RemoteImage(vm, a)
        a.mime.startsWith("video/") -> RemoteVideo(vm, a)
        else -> FileCard(a.name) { vm.openPreview(vm.previewOf(a)) }
    }
}

@Composable
private fun VideoPlayBadge(size: Int = 38) {
    Surface(color = Color.Black.copy(alpha = 0.55f), shape = CircleShape, modifier = Modifier.size(size.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, "播放视频", Modifier.size((size * 0.62f).dp), tint = Color.White)
        }
    }
}

@Composable
private fun RemoteVideo(vm: AppViewModel, a: com.local.agremote.StepAttachment) {
    val bmp by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, a.path, a.ref) { value = vm.videoThumbBitmap(a) }
    val b = bmp
    Box(
        Modifier.size(120.dp).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { vm.openPreview(vm.previewOf(a)) },
        contentAlignment = Alignment.Center,
    ) {
        if (b != null) Image(b.asImageBitmap(), a.name, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        VideoPlayBadge()
    }
}

@Composable
private fun RemoteImage(vm: AppViewModel, a: com.local.agremote.StepAttachment) {
    val bmp by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, a.path, a.ref) { value = vm.mediaBitmap(a) }
    val b = bmp
    val m = Modifier.size(120.dp).clip(RoundedCornerShape(16.dp)).clickable { vm.openPreview(vm.previewOf(a)) }
    if (b != null) Image(b.asImageBitmap(), a.name, m, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
    else Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(16.dp), modifier = m) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Image, null, tint = MaterialTheme.colorScheme.outline) }
    }
}

@Composable
private fun FileCard(name: String, onClick: () -> Unit) {
    // 卡片固定宽度：文件名再长也只显示省略号
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(14.dp),
        modifier = Modifier.width(200.dp)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Description, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f))
        }
    }
}

data class TurnFileChange(val path: String, val name: String, val additions: Int, val deletions: Int)

/** 一段连续的 agent 活动：思考、工具调用、中间回复收进活动折叠块，最后的回答与改动汇总单独显示。 */
private sealed interface ChatRow {
    val key: String
    data class Single(val step: Step) : ChatRow { override val key get() = "s${step.i}" }
    data class Process(
        val steps: List<Step>,
        val answer: Step?,
        val focus: String = "",
        val plan: List<com.local.agremote.PlanStep> = emptyList(),
        val startTime: String = "",
        val endTime: String = "",
        val anchorI: Int = 0,
    ) : ChatRow { override val key get() = "p${steps.firstOrNull()?.i ?: answer?.i ?: anchorI}" }
    data class Answer(val step: Step, val isFinal: Boolean = true, val fileSummary: FileSummary? = null) : ChatRow { override val key get() = "a${step.i}" }
    data class FileSummary(
        override val key: String,
        val files: List<TurnFileChange>,
        val added: Int,
        val removed: Int,
    ) : ChatRow
    data class Voice(val chat: com.local.agremote.VoiceChatRec) : ChatRow { override val key get() = "v${chat.startedAt}" }
}

private fun rowTime(r: ChatRow): String = when (r) {
    is ChatRow.Single -> r.step.time
    is ChatRow.Process -> r.steps.firstOrNull()?.time ?: r.startTime.ifBlank { r.answer?.time ?: "" }
    is ChatRow.Answer -> r.step.time
    is ChatRow.FileSummary -> ""
    is ChatRow.Voice -> r.chat.startedAt
}

/** 把每次语音通话插到它开始之后的第一条消息前面（时间都是 ISO 格式，可以直接比较）。 */
private fun withVoiceChats(rows: List<ChatRow>, chats: List<com.local.agremote.VoiceChatRec>): List<ChatRow> {
    if (chats.isEmpty()) return rows
    val out = rows.toMutableList()
    for (c in chats.sortedBy { it.startedAt }) {
        val at = out.indexOfFirst { it !is ChatRow.Voice && rowTime(it).isNotBlank() && rowTime(it) > c.startedAt }
        if (at < 0) out += ChatRow.Voice(c) else out.add(at, ChatRow.Voice(c))
    }
    return out
}

/** 一次实时语音通话：标题行（时长）+ 双方说的话，样式和普通消息一致。 */
@Composable
private fun VoiceChatBlock(vm: AppViewModel, c: com.local.agremote.VoiceChatRec) {
    val secs = runCatching {
        (java.time.Instant.parse(c.stoppedAt).toEpochMilli() - java.time.Instant.parse(c.startedAt).toEpochMilli()) / 1000
    }.getOrNull()
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.GraphicEq, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(tr("实时语音") + (secs?.let { " · %d:%02d".format(it / 60, it % 60) } ?: ""),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        com.local.agremote.tidyVoiceLines(c.lines).forEach { l ->
            if (l.user) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                    modifier = Modifier.widthIn(max = 320.dp)) {
                    SelectionContainer {
                        Text(l.text, Modifier.padding(horizontal = 14.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            } else Row(Modifier.fillMaxWidth().padding(end = 24.dp)) {
                Icon(Icons.Rounded.GraphicEq, null, Modifier.padding(top = 4.dp).size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                SelectionContainer { Text(l.text, style = MaterialTheme.typography.bodyLarge) }
            }
        }
    }
}

private fun groupRows(steps: List<Step>, turnActive: Boolean = false): List<ChatRow> {
    val out = mutableListOf<ChatRow>()
    var seg = mutableListOf<Step>()
    var segFocus = ""
    var segPlan: List<com.local.agremote.PlanStep> = emptyList()
    var segStartTime = ""
    var segEndTime = ""
    var segAnchorI = 0
    var lastAnswerIdx = -1
    val turnFiles = LinkedHashMap<String, TurnFileChange>()
    var lastFileStepI = 0

    fun touchSegTime(st: Step) {
        val t0 = st.startTime.ifBlank { st.time }
        if (t0.isNotBlank() && (segStartTime.isBlank() || t0 < segStartTime)) segStartTime = t0
        val t1 = st.time.ifBlank { st.startTime }
        if (t1.isNotBlank() && (segEndTime.isBlank() || t1 > segEndTime)) segEndTime = t1
    }

    fun flushProcess(answer: Step? = null) {
        if (seg.isEmpty()) {
            segFocus = ""; segPlan = emptyList(); segStartTime = ""; segEndTime = ""; segAnchorI = 0
            return
        }
        out += ChatRow.Process(seg, answer, segFocus, segPlan, segStartTime, segEndTime, segAnchorI)
        seg = mutableListOf()
        segFocus = ""; segPlan = emptyList(); segStartTime = ""; segEndTime = ""; segAnchorI = 0
    }

    fun markTurnFinal() {
        val summary = if (turnFiles.isNotEmpty()) {
            val list = turnFiles.values.toList()
            turnFiles.clear()
            ChatRow.FileSummary(
                key = "fs_$lastFileStepI",
                files = list,
                added = list.sumOf { it.additions },
                removed = list.sumOf { it.deletions },
            )
        } else null
        if (lastAnswerIdx >= 0) {
            val prev = out[lastAnswerIdx] as? ChatRow.Answer
            if (prev != null) out[lastAnswerIdx] = prev.copy(isFinal = true, fileSummary = summary)
            lastAnswerIdx = -1
        } else if (summary != null) {
            out += summary
        }
    }

    for (st in steps) {
        when {
            st.waiting != null || st.kind == "user" || st.kind == "error" -> {
                flushProcess(null)
                if (st.kind == "user" || st.kind == "error") {
                    markTurnFinal()
                    turnFiles.clear()
                }
                out += ChatRow.Single(st)
            }
            st.kind == "focus" -> {
                if (segAnchorI == 0) segAnchorI = st.i
                segFocus = st.text
                touchSegTime(st)
            }
            st.kind == "plan" -> {
                if (segAnchorI == 0) segAnchorI = st.i
                segPlan = st.plan
                touchSegTime(st)
            }
            st.kind == "assistant" && (st.text.isNotBlank() || st.attachments.isNotEmpty()) -> {
                touchSegTime(st)
                if (st.thinking.isNotBlank()) seg += st
                flushProcess(st)
                lastAnswerIdx = out.size
                out += ChatRow.Answer(st, isFinal = false)
            }
            else -> {
                if (segAnchorI == 0) segAnchorI = st.i
                touchSegTime(st)
                if (st.kind == "file" && st.text.isNotBlank() && st.status != "error") {
                    val k = st.text.lowercase()
                    val name = st.text.substringAfterLast('/').substringAfterLast('\\')
                    val prev = turnFiles[k]
                    turnFiles[k] = TurnFileChange(
                        path = st.text,
                        name = name,
                        additions = (prev?.additions ?: 0) + st.additions,
                        deletions = (prev?.deletions ?: 0) + st.deletions,
                    )
                    lastFileStepI = st.i
                }
                seg += st
            }
        }
    }
    flushProcess(null)
    if (!turnActive) markTurnFinal()
    return out
}

private fun parseIsoMs(iso: String): Long? =
    if (iso.isBlank()) null else runCatching { java.time.Instant.parse(iso).toEpochMilli() }.getOrNull()

private fun formatElapsed(ms: Long, compact: Boolean): String {
    val totalSec = (ms / 1000L).coerceAtLeast(1L)
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return when {
        h > 0L -> if (m > 0L) "${h}h ${m}m" else "${h}h"
        m > 0L -> if (compact) "${m}m" else "${m}m ${s}s"
        else -> "${s}s"
    }
}

@Composable
private fun FilesChangedCard(r: ChatRow.FileSummary, onReview: () -> Unit) {
    var expanded by rememberSaveable(r.key) { mutableStateOf(false) }
    val green = Color(0xFF2E7D32)
    val red = Color(0xFFC62828)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
    ) {
        TopAnchored(expanded) { Column(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 3.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tr("{0} 个文件已更改").replace("{0}", "${r.files.size}"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (r.added > 0 || r.removed > 0) {
                        Spacer(Modifier.width(8.dp))
                        if (r.added > 0) Text("+${r.added}", style = MaterialTheme.typography.bodyMedium, color = green)
                        if (r.removed > 0) {
                            Spacer(Modifier.width(4.dp))
                            Text("-${r.removed}", style = MaterialTheme.typography.bodyMedium, color = red)
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        if (expanded) Icons.Rounded.ExpandMore else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        null,
                        Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.outline,
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    onClick = onReview,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Difference, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(5.dp))
                        Text(tr("审查"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            if (expanded) {
                Column(
                    Modifier.padding(start = 12.dp, end = 12.dp, bottom = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    r.files.forEach { f ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Description, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.outline)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                f.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (f.additions > 0) Text("+${f.additions}", style = MaterialTheme.typography.labelSmall, color = green)
                            if (f.deletions > 0) {
                                Spacer(Modifier.width(6.dp))
                                Text("-${f.deletions}", style = MaterialTheme.typography.labelSmall, color = red)
                            }
                        }
                    }
                }
            }
        } }
    }
}

@Composable
private fun ProcessBlock(
    vm: AppViewModel,
    chatId: String,
    r: ChatRow.Process,
    listState: LazyListState,
    onOpenSubagent: (String, String) -> Unit = { _, _ -> },
) {
    var open by rememberSaveable(chatId, r.key) { mutableStateOf(false) }
    var showBody by remember(chatId, r.key) { mutableStateOf(open) }
    var animating by remember(chatId, r.key) { mutableStateOf(false) }
    var renderedH by remember(chatId, r.key) { mutableIntStateOf(0) }
    val fullHRef = remember(chatId, r.key) { intArrayOf(0) }
    val currentHRef = remember(chatId, r.key) { intArrayOf(0) }
    val progress = remember(chatId, r.key) { Animatable(if (open) 1f else 0f) }
    var initialized by remember(chatId, r.key) { mutableStateOf(false) }

    LaunchedEffect(open) {
        if (!initialized) {
            initialized = true
            showBody = open
            animating = false
            progress.snapTo(if (open) 1f else 0f)
            return@LaunchedEffect
        }
        if (open) {
            if (!showBody) {
                renderedH = 0
                currentHRef[0] = 0
                animating = true
                showBody = true
                progress.snapTo(0f)
                // 等待 1 帧让 Box 在高度 0 时测出完整目标高度 fullHRef[0]
                withFrameNanos {}
                if (fullHRef[0] == 0) withFrameNanos {}
            } else {
                renderedH = currentHRef[0]
                animating = true
            }
            val targetH = fullHRef[0]
            if (targetH > 0) {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                ) {
                    val newH = (fullHRef[0] * value).roundToInt()
                    val dh = newH - currentHRef[0]
                    if (dh != 0) {
                        currentHRef[0] = newH
                        renderedH = newH
                        Snapshot.sendApplyNotifications()
                        listState.dispatchRawDelta(dh.toFloat())
                    }
                }
                val finalDh = fullHRef[0] - currentHRef[0]
                if (finalDh != 0) {
                    currentHRef[0] = fullHRef[0]
                    renderedH = fullHRef[0]
                    Snapshot.sendApplyNotifications()
                    listState.dispatchRawDelta(finalDh.toFloat())
                }
            }
            animating = false
        } else {
            if (!showBody) return@LaunchedEffect
            if (!animating) {
                currentHRef[0] = fullHRef[0]
                renderedH = fullHRef[0]
                progress.snapTo(1f)
            }
            animating = true
            if (currentHRef[0] > 0) {
                progress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                ) {
                    val newH = (fullHRef[0] * value).roundToInt()
                    val dh = newH - currentHRef[0]
                    if (dh != 0) {
                        currentHRef[0] = newH
                        renderedH = newH
                        Snapshot.sendApplyNotifications()
                        listState.dispatchRawDelta(dh.toFloat())
                    }
                }
                val finalDh = 0 - currentHRef[0]
                if (finalDh != 0) {
                    currentHRef[0] = 0
                    renderedH = 0
                    Snapshot.sendApplyNotifications()
                    listState.dispatchRawDelta(finalDh.toFloat())
                }
            }
            animating = false
            showBody = false
        }
    }

    val running = r.answer == null && r.steps.any { it.status == "running" || it.status == "waiting" }
    val cur = r.steps.lastOrNull { it.status == "running" } ?: r.steps.lastOrNull()
    val startMs = remember(r.startTime, r.steps.firstOrNull()?.startTime, r.steps.firstOrNull()?.time) {
        parseIsoMs(r.startTime) ?: parseIsoMs(r.steps.firstOrNull()?.startTime.orEmpty())
            ?: parseIsoMs(r.steps.firstOrNull()?.time.orEmpty())
    }
    val endMs = remember(r.endTime, r.answer?.time, r.steps.lastOrNull()?.time) {
        parseIsoMs(r.endTime) ?: parseIsoMs(r.answer?.time.orEmpty()) ?: parseIsoMs(r.steps.lastOrNull()?.time.orEmpty())
    }
    var nowMs by remember(running, startMs) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(running, startMs) {
        if (running && startMs != null) {
            while (true) {
                nowMs = System.currentTimeMillis()
                kotlinx.coroutines.delay(1000)
            }
        }
    }
    val liveElapsed = if (running && startMs != null) formatElapsed((nowMs - startMs).coerceAtLeast(1000L), compact = false) else ""
    val doneElapsed = if (!running && startMs != null && endMs != null) formatElapsed((endMs - startMs).coerceAtLeast(1000L), compact = true) else ""
    val headText = when {
        running -> r.focus.ifBlank {
            when {
                cur == null -> tr("思考中")
                cur.kind == "assistant" -> tr("思考中")
                cur.text.isNotBlank() -> "${cur.title} ${cur.text.substringAfterLast('/').substringAfterLast('\\')}"
                else -> cur.title
            }
        }
        doneElapsed.isNotBlank() -> tr("已耗时 {0}").replace("{0}", doneElapsed)
        else -> {
            val tools = r.steps.count { it.kind != "assistant" }
            if (tools > 0) "${tr("思考过程")} · $tools ${tr("个步骤")}" else tr("思考过程")
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { open = !open }
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                headText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (running && liveElapsed.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(liveElapsed, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outlineVariant)
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                if (open) Icons.Rounded.ExpandMore else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                null,
                Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
            if (!running && r.plan.isNotEmpty()) {
                val doneSteps = r.plan.count { it.status == "done" }
                val totalSteps = r.plan.size
                val frac = (doneSteps.toFloat() / totalSteps.coerceAtLeast(1)).coerceIn(0f, 1f)
                val ringTrack = MaterialTheme.colorScheme.outlineVariant
                val ringFill = MaterialTheme.colorScheme.outline
                Spacer(Modifier.width(10.dp))
                Canvas(Modifier.size(13.dp)) {
                    val sw = 2.dp.toPx()
                    drawCircle(color = ringTrack, style = Stroke(width = sw))
                    if (frac > 0f) {
                        drawArc(
                            color = ringFill,
                            startAngle = -90f,
                            sweepAngle = 360f * frac,
                            useCenter = false,
                            style = Stroke(width = sw, cap = StrokeCap.Round),
                        )
                    }
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    tr("{0}/{1} 步骤").replace("{0}", "$doneSteps").replace("{1}", "$totalSteps"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                )
            }
        }
        if (showBody) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .graphicsLayer { alpha = if (animating) progress.value else 1f }
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        fullHRef[0] = placeable.height
                        val h = if (animating) renderedH.coerceIn(0, placeable.height) else placeable.height
                        if (!animating) currentHRef[0] = placeable.height
                        layout(placeable.width, h) {
                            placeable.placeRelative(0, 0)
                        }
                    },
            ) {
                Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    r.steps.forEach { st ->
                        if (st.kind == "assistant") {
                            if (st.thinking.isNotBlank()) ThinkingBody(vm, chatId, st)
                            if (st !== r.answer) AnswerBody(vm, st, copy = false)
                        } else ToolRow(chatId, st, onOpenSubagent)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingBody(vm: AppViewModel, chatId: String, step: Step) {
    val showZhSet by vm.showZh.collectAsState()
    val showZh = "$chatId:${step.i}" in showZhSet
    val targetLang = LocalAppLang.current
    var translated by remember(step.thinking, targetLang) { mutableStateOf(Translator.cached(step.thinking, targetLang)) }
    var busy by remember(chatId, step.i, targetLang) { mutableStateOf(false) }
    val ctx = LocalContext.current
    LaunchedEffect(showZh, step.thinking, targetLang) {
        if (!showZh) return@LaunchedEffect
        val cached = Translator.cached(step.thinking, targetLang)
        if (cached != null) { translated = cached; return@LaunchedEffect }
        busy = true
        runCatching { Translator.translate(step.thinking, targetLang) }
            .onSuccess { translated = it }
            .onFailure {
                vm.showToast("翻译失败：${it.message}")
                vm.setThinkingZh(chatId, step.i, false)
            }
        busy = false
    }
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (showZh) tr("Google 翻译") else tr("原文"), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline)
                TextButton(onClick = { vm.setThinkingZh(chatId, step.i, !showZh) }, enabled = !busy) {
                    if (busy) CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                    else {
                        Icon(Icons.Rounded.Translate, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showZh) tr("显示原文") else tr("翻译"), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            SelectionContainer {
                Text(if (showZh) translated ?: step.thinking else step.thinking, Modifier.padding(end = 8.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AnswerBody(
    vm: AppViewModel,
    step: Step,
    copy: Boolean = true,
    fileSummary: ChatRow.FileSummary? = null,
    onReviewFiles: () -> Unit = {},
) {
    val chat by vm.chat.collectAsState()
    val votes by vm.votes.collectAsState()
    val vote = votes["${chat.id ?: ""}:${step.i}"] ?: 0
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        if (step.attachments.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 4.dp)) {
                step.attachments.forEach { a -> AttachmentView(vm, a) }
            }
        }
        if (step.text.isNotBlank()) {
            Markdown(step.text, Modifier.fillMaxWidth().padding(horizontal = 2.dp), onLink = { vm.openLink(it) })
        }
        if (fileSummary != null) {
            FilesChangedCard(fileSummary, onReview = onReviewFiles)
        }
        if (step.text.isNotBlank() && copy && step.status != "running") Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
                IconButton(onClick = { vm.copy(step.text) }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.ContentCopy, tr("复制"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
                }
                IconButton(
                    onClick = {
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, step.text)
                        }
                        val chooser = android.content.Intent.createChooser(send, I18n.t("分享"))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { ctx.startActivity(chooser) }
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.Rounded.Share, tr("分享"), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
                }
                IconButton(onClick = { vm.vote(step.i, if (vote == 1) 0 else 1) }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (vote == 1) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                        "点赞",
                        Modifier.size(18.dp),
                        tint = if (vote == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    )
                }
                IconButton(onClick = { vm.vote(step.i, if (vote == -1) 0 else -1) }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (vote == -1) Icons.Rounded.ThumbDown else Icons.Outlined.ThumbDown,
                        "点踩",
                        Modifier.size(18.dp),
                        tint = if (vote == -1) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                    )
                }
                val t = msgTime(step.time)
                if (t.isNotBlank()) {
                    Spacer(Modifier.width(6.dp))
                    Text(t, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }
            }
        if (step.status == "running" && step.text.isBlank() && step.thinking.isBlank()) {
            Text(tr("思考中…"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
        }
    }
}

private fun iconFor(step: Step): ImageVector = when {
    step.subagentId.isNotBlank() || step.type.contains("subagent") -> Icons.Rounded.SmartToy
    step.kind == "file" -> Icons.Rounded.EditNote
    step.type.contains("command") || step.type.contains("terminal") -> Icons.Rounded.Terminal
    step.type.startsWith("view") -> Icons.Rounded.Description
    step.type.contains("directory") -> Icons.Rounded.FolderOpen
    step.type.contains("search") || step.type == "find" -> Icons.Rounded.Search
    step.type.contains("browser") || step.type.contains("url") || step.type.contains("web") -> Icons.Rounded.Language
    else -> Icons.Rounded.Build
}

@Composable
private fun ToolRow(
    chatId: String,
    step: Step,
    onOpenSubagent: ((String, String) -> Unit)? = null,
) {
    var open by rememberSaveable(chatId, step.i) { mutableStateOf(false) }
    val subId = step.subagentId.takeIf { it.isNotBlank() }
    val canOpenSub = subId != null && onOpenSubagent != null
    val hasMore = step.detail.isNotBlank() || step.sub.isNotBlank()
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        TopAnchored(open) { Column {
            Row(
                Modifier.fillMaxWidth().clickable(enabled = canOpenSub || hasMore) {
                    if (subId != null && onOpenSubagent != null) onOpenSubagent.invoke(subId, step.text.ifBlank { step.title })
                    else open = !open
                }.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(iconFor(step), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(step.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (step.text.isNotBlank()) Text(
                        shortPath(step.text), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        maxLines = if (open) 6 else 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                StepStatusIcon(step.status)
                if (canOpenSub) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (open) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(Modifier.padding(12.dp)) {
                    if (step.sub.isNotBlank()) Text(step.sub, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (step.detail.isNotBlank()) {
                        Spacer(Modifier.size(6.dp))
                        Box(Modifier.heightIn(max = 420.dp).horizontalScroll(rememberScrollState())) {
                            SelectionContainer { CodeText(step.detail, isDiff = step.kind == "file") }
                        }
                    }
                }
            }
        } }
    }
}

@Composable
private fun CodeText(text: String, isDiff: Boolean) {
    val add = Color(0xFF2E9E5B); val del = MaterialTheme.colorScheme.error
    val annotated = remember(text, isDiff) {
        buildAnnotatedString {
            text.lines().forEachIndexed { k, line ->
                if (k > 0) append('\n')
                val color = when {
                    !isDiff -> null
                    line.startsWith("+") -> add
                    line.startsWith("-") -> del
                    else -> null
                }
                if (color != null) withStyle(SpanStyle(color = color)) { append(line) } else append(line)
            }
        }
    }
    Text(annotated, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp))
}

@Composable
private fun StepStatusIcon(status: String) {
    when (status) {
        "running" -> CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        "waiting" -> Icon(Icons.Rounded.TouchApp, "等待确认", Modifier.size(18.dp), tint = Color(0xFFE08A00))
        "error" -> Icon(Icons.Rounded.ErrorOutline, "出错", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
        "canceled" -> Icon(Icons.Rounded.Cancel, "已取消", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
        else -> Icon(Icons.Rounded.CheckCircle, "完成", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outlineVariant)
    }
}

internal fun shortPath(s: String): String {
    if (s.contains('\n')) return s.lineSequence().first()
    val parts = s.split('/', '\\').filter { it.isNotEmpty() }
    return if ((s.contains('/') || s.contains('\\')) && parts.size > 3 && !s.contains(' ')) "…/" + parts.takeLast(3).joinToString("/") else s
}

@Composable
private fun ErrorCard(text: String, reason: String = "", actionUrl: String = "") {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val verify = reason == "VALIDATION_REQUIRED"
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp)) {
            Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (verify) {
                    Text(tr("需要验证 Google 账号"), color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(tr("Google 要求重新验证你的账号，验证完成前 agent 无法回复。点下面的按钮，用 Antigravity 登录的那个 Google 账号完成验证，然后重新发送消息即可。"),
                        color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                } else {
                    SelectionContainer { Text(text, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium) }
                }
                if (actionUrl.isNotBlank()) Button(
                    onClick = {
                        // 用系统浏览器打开：Google 不允许在 App 内嵌网页里登录
                        runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(actionUrl))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                ) { Text(if (verify) tr("去验证") else tr("打开网页")) }
            }
        }
    }
}

/** agent 停下来等你确认的操作。 */
@Composable
private fun WaitingCard(vm: AppViewModel, hasWorkspace: Boolean, step: Step) {
    val w = step.waiting ?: return
    var busy by remember(step.i, step.status) { mutableStateOf(false) }
    var denyDialog by remember(step.i) { mutableStateOf(false) }
    var denyReason by remember(step.i) { mutableStateOf("") }
    fun send(accept: Boolean, scope: String? = null, answers: JSONArray? = null, text: String? = null) {
        busy = true
        vm.respond(step, accept, scope = scope, answers = answers, text = text, onError = { busy = false })
    }

    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TouchApp, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                Spacer(Modifier.width(8.dp))
                Text(waitingTitle(w.kind, w.action, step), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            if (w.kind == "permission" && w.label.isNotBlank()) {
                Text(w.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
            val body = when (w.kind) {
                "runCommand" -> step.text
                "filePermission" -> w.target.ifBlank { w.label.ifBlank { w.path } }
                "permission" -> w.target.ifBlank { step.text }
                else -> step.text
            }
            if (body.isNotBlank()) {
                Surface(color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp)) {
                    SelectionContainer {
                        Text(body, Modifier.fillMaxWidth().padding(10.dp),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                    }
                }
            }
            if (w.reason.isNotBlank()) {
                Text(w.reason, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f))
            }
            if (w.kind == "elicitation") {
                ElicitationForm(w, busy, onSubmit = { json -> send(true, text = json) }, onDecline = { send(false) })
            } else if (w.kind == "askQuestion") {
                AskQuestionForm(step, busy) { answers -> send(true, answers = answers) }
                OutlinedButton(onClick = { send(false) }, enabled = !busy) { Text(tr("跳过")) }
            } else if (w.kind == "permission" || w.kind == "filePermission") {
                val scopes = if (w.scopes.isNotEmpty()) w.scopes else buildList {
                    add("PERMISSION_SCOPE_ONCE")
                    add("PERMISSION_SCOPE_CONVERSATION")
                    if (hasWorkspace || w.kind == "filePermission") add("PERMISSION_SCOPE_WORKSPACE")
                    if (!w.persistBlocked) add("PERMISSION_SCOPE_GLOBAL")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    scopes.forEach { sc ->
                        val label = scopeLabel(sc)
                        if (sc == "PERMISSION_SCOPE_ONCE") {
                            Button(onClick = { send(true, scope = sc) }, enabled = !busy) { Text(label) }
                        } else {
                            FilledTonalButton(onClick = { send(true, scope = sc) }, enabled = !busy) { Text(label) }
                        }
                    }
                    OutlinedButton(onClick = { send(false) }, enabled = !busy) { Text(tr("拒绝")) }
                    if (w.kind == "permission") {
                        TextButton(onClick = { denyDialog = true }, enabled = !busy) { Text(tr("拒绝并说明")) }
                    }
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { send(false) }, enabled = !busy) { Text(tr("拒绝")) }
                    Button(onClick = { send(true) }, enabled = !busy) {
                        Text(if (w.kind == "runCommand") tr("运行") else tr("确认"))
                    }
                }
            }
        }
    }

    if (denyDialog) {
        AppAlertDialog(
            onDismissRequest = { denyDialog = false },
            title = { Text(tr("拒绝并告诉 agent 原因")) },
            text = {
                OutlinedTextField(
                    value = denyReason,
                    onValueChange = { denyReason = it },
                    placeholder = { Text(tr("例如：换一种方式，不要修改这个文件")) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4,
                )
            },
            confirmButton = {
                Button(onClick = { denyDialog = false; send(false, text = denyReason.trim()) }) { Text(tr("拒绝")) }
            },
            dismissButton = {
                TextButton(onClick = { denyDialog = false }) { Text(tr("取消")) }
            },
        )
    }
}

private fun scopeLabel(scope: String) = when (scope) {
    "PERMISSION_SCOPE_ONCE" -> I18n.t("允许一次")
    "PERMISSION_SCOPE_CONVERSATION" -> I18n.t("本对话允许")
    "PERMISSION_SCOPE_WORKSPACE" -> I18n.t("本工作区允许")
    "PERMISSION_SCOPE_PROJECT" -> I18n.t("本项目允许")
    "PERMISSION_SCOPE_GLOBAL" -> I18n.t("全局允许")
    else -> scope.removePrefix("PERMISSION_SCOPE_").lowercase()
}

/** MCP 工具请求你填写内容：按它给的字段（JSON Schema）生成表单；要求打开网址的，给一个打开按钮 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ElicitationForm(w: com.local.agremote.Waiting, busy: Boolean, onSubmit: (String) -> Unit, onDecline: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    if (w.elicitMessage.isNotBlank()) Text(w.elicitMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
    val schema = remember(w.elicitSchema) { runCatching { JSONObject(w.elicitSchema) }.getOrNull() }
    val props = schema?.optJSONObject("properties")
    val required = remember(schema) { schema?.optJSONArray("required")?.let { a -> (0 until a.length()).map { a.optString(it) }.toSet() } ?: emptySet() }
    val keys = remember(props) { props?.keys()?.asSequence()?.toList() ?: emptyList() }
    val values = remember(w.elicitSchema) { androidx.compose.runtime.mutableStateMapOf<String, String>() }
    if (w.elicitUrl.isNotBlank()) {
        OutlinedButton(onClick = { openWebLink(ctx, w.elicitUrl) }, enabled = !busy) { Text(tr("打开网页")) }
    }
    keys.forEach { k ->
        val p = props!!.optJSONObject(k) ?: JSONObject()
        val title = p.optString("title").ifBlank { k } + if (k in required) " *" else ""
        val enumArr = p.optJSONArray("enum")
        when {
            enumArr != null -> {
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0 until enumArr.length()).map { enumArr.optString(it) }.forEach { opt ->
                        androidx.compose.material3.FilterChip(selected = values[k] == opt, onClick = { values[k] = opt }, label = { Text(opt) })
                    }
                }
            }
            p.optString("type") == "boolean" -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), color = MaterialTheme.colorScheme.onTertiaryContainer)
                androidx.compose.material3.Switch(checked = values[k] == "true", onCheckedChange = { values[k] = it.toString() })
            }
            else -> OutlinedTextField(values[k] ?: "", { values[k] = it }, Modifier.fillMaxWidth(), label = { Text(title) },
                supportingText = p.optString("description").takeIf { it.isNotBlank() }?.let { d -> { Text(d) } },
                keyboardOptions = if (p.optString("type") in setOf("number", "integer"))
                    androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                else androidx.compose.foundation.text.KeyboardOptions.Default)
        }
    }
    val ready = required.all { !values[it].isNullOrBlank() }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onDecline, enabled = !busy) { Text(tr("拒绝")) }
        Button(onClick = {
            val o = JSONObject()
            keys.forEach { k ->
                val v = values[k] ?: return@forEach
                if (v.isBlank()) return@forEach
                when (props?.optJSONObject(k)?.optString("type")) {
                    "integer" -> o.put(k, v.toLongOrNull() ?: v)
                    "number" -> o.put(k, v.toDoubleOrNull() ?: v)
                    "boolean" -> o.put(k, v == "true")
                    else -> o.put(k, v)
                }
            }
            onSubmit(o.toString())
        }, enabled = !busy && ready) { Text(tr("提交")) }
    }
}

private fun waitingTitle(kind: String, action: String, step: Step) = when (kind) {
    "runCommand" -> I18n.t("agent 想运行命令")
    "permission" -> when (action) {
        "command" -> I18n.t("agent 想运行命令")
        "read_file" -> I18n.t("agent 想读取文件")
        "write_file", "edit_file" -> I18n.t("agent 想修改文件")
        else -> I18n.t("agent 请求权限")
    }
    "filePermission" -> I18n.t("agent 想访问文件")
    "askQuestion" -> I18n.t("agent 有问题问你")
    "elicitation" -> I18n.t("工具需要你填写信息")
    "openBrowserUrl" -> I18n.t("agent 想打开网页")
    else -> I18n.t("等待你确认") + "：${step.title}"
}

@Composable
private fun AskQuestionForm(step: Step, busy: Boolean, onSubmit: (JSONArray) -> Unit) {
    val qs = step.waiting?.questions ?: emptyList()
    val picked = remember(step.i) { mutableStateMapOf<Int, List<String>>() }
    val texts = remember(step.i) { mutableStateListOf<String>().apply { repeat(qs.size) { add("") } } }
    qs.forEachIndexed { qi, q ->
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(q.question, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                q.options.forEach { (id, label) ->
                    val sel = picked[qi]?.contains(id) == true
                    FilterChip(selected = sel, onClick = {
                        val cur = picked[qi] ?: emptyList()
                        picked[qi] = if (q.multi) (if (sel) cur - id else cur + id) else listOf(id)
                    }, label = { Text(label) })
                }
            }
            OutlinedTextField(texts[qi], { texts[qi] = it }, Modifier.fillMaxWidth(), placeholder = { Text(tr("或者自己写…")) }, singleLine = false)
        }
    }
    Button(onClick = {
        val arr = JSONArray()
        qs.forEachIndexed { qi, q ->
            arr.put(JSONObject().put("question", q.question).put("optionIds", JSONArray(picked[qi] ?: emptyList<String>()))
                .put("text", texts.getOrElse(qi) { "" }))
        }
        onSubmit(arr)
    }, enabled = !busy) { Text(tr("提交")) }
}

private fun assistantName(modelLabel: String): String = when {
    modelLabel.contains("gemini", ignoreCase = true) -> "Gemini"
    modelLabel.contains("claude", ignoreCase = true) -> "Claude"
    else -> "Agent"
}

/**
 * 输入栏：没打字时收成一行；点开或有内容时，上面输入、下面是模型按钮和按钮组。
 * 录音时下面一行换成：取消 · 声纹 · 停止 · 发送。
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun InputBar(vm: AppViewModel, working: Boolean, id: String?, modelLabel: String, fullLabel: String, onPickModel: () -> Unit) {
    val textState = remember(id) { TextFieldState(initialText = vm.getDraft(id)) }
    val text = textState.text.toString()
    val allDrafts by vm.drafts.collectAsState()
    var draftRestoredKey by remember(id) { mutableStateOf<String?>(null) }
    LaunchedEffect(id, text) {
        if (textState.text.toString() == text) vm.updateDraft(id, text)
        if (text.isNotEmpty()) draftRestoredKey = vm.draftKey(id)
    }
    LaunchedEffect(id, allDrafts) {
        val key = vm.draftKey(id)
        val saved = allDrafts[key].orEmpty()
        if (draftRestoredKey != key && saved.isNotEmpty() && textState.text.isEmpty()) {
            draftRestoredKey = key
            textState.setTextAndPlaceCursorAtEnd(saved)
        }
    }
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val ctx = LocalContext.current
    val chatState by vm.chat.collectAsState()
    val sending = chatState.pending != null
    val recording by vm.recording.collectAsState()
    val finalizing by vm.sttFinalizing.collectAsState()
    val sttText by vm.sttText.collectAsState()
    val sttStable by vm.sttStable.collectAsState()
    val levels by vm.levels.collectAsState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    // isImeVisible 在键盘开始收起的第一帧就会立刻变 false（不等键盘完全退完），
    // 让收起动画和键盘下滑同步执行，不再等键盘退完才卡顿一下再收起。
    val imeVisible = WindowInsets.isImeVisible

    var holdMode by remember { mutableStateOf(false) }
    var holdCancel by remember { mutableStateOf(false) }
    var holdImeAtStart by remember { mutableStateOf(false) }
    var surfacePos by remember { mutableStateOf(Offset.Zero) }
    var micBounds by remember { mutableStateOf(Rect.Zero) }
    var extraMicBounds by remember { mutableStateOf(Rect.Zero) }
    var inputBounds by remember { mutableStateOf(Rect.Zero) }

    LaunchedEffect(recording) {
        if (!recording) { holdMode = false; holdCancel = false }
    }

    fun setText(t: String) { textState.setTextAndPlaceCursorAtEnd(t) } // 光标放到末尾
    val receiveContent = remember(ctx) {
        ReceiveContentListener { transferable ->
            val cd = transferable.clipEntry.clipData
            var handled = false
            for (i in 0 until cd.itemCount) {
                val uri = cd.getItemAt(i).uri ?: continue
                val mime = ctx.contentResolver.getType(uri)
                    ?: (0 until cd.description.mimeTypeCount).map { cd.description.getMimeType(it) }
                        .firstOrNull { it.startsWith("image/") || it.startsWith("video/") }
                    ?: if (transferable.hasMediaType(MediaType.Image)) "image/png" else ""
                if (mime.startsWith("image/") || mime.startsWith("video/")) {
                    // 立刻读取字节，防止输入法临时 URI 权限在回调返回后失效
                    val bytes = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                    if (bytes != null && bytes.isNotEmpty()) {
                        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "pasted_${System.currentTimeMillis()}.png"
                        vm.addPastedBytes(name, mime, bytes)
                        handled = true
                    } else {
                        vm.addFromUris(listOf(uri))
                        handled = true
                    }
                }
            }
            if (handled) transferable.consume { it.uri != null } else transferable
        }
    }
    val atts by vm.attachments.collectAsState()
    val mentions by vm.mentions.collectAsState()
    val slashChips by vm.slashChips.collectAsState()
    var plus by remember { mutableStateOf(false) }
    fun picked(uris: List<android.net.Uri>) { if (uris.isNotEmpty()) { plus = false; vm.addFromUris(uris) } }
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) cameraUri?.let { picked(listOf(android.net.Uri.parse(it))) }
    }
    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { picked(it) }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked(it) }
    fun sendNow(t: String) {
        if (t.isBlank() && atts.isEmpty() && slashChips.isEmpty()) return
        draftRestoredKey = vm.draftKey(id)
        vm.clearDraft(id)
        textState.clearText()
        // 只发附件不打字时正文就是空的，和电脑上一样，不替用户补话
        vm.send(t.trim()) { }
    }
    // 开始录音时记录光标前后两段文字，识别结果精准插在闪烁光标位置后面，并把光标移到新插入文字末尾
    var baseBefore by remember { mutableStateOf("") }
    var baseAfter by remember { mutableStateOf("") }
    fun join(said: String) = baseBefore + said + baseAfter
    fun applyAtCursor(said: String) {
        val merged = baseBefore + said + baseAfter
        val cursor = (baseBefore.length + said.length).coerceIn(0, merged.length)
        textState.edit {
            replace(0, length, merged)
            selection = androidx.compose.ui.text.TextRange(cursor)
        }
    }

    LaunchedEffect(id) {
        vm.sttResult.collect { (said, send) ->
            // 停止时已经先填了临时结果，这里用最终结果替换并保持光标在新文字末尾
            if (send) sendNow(join(said)) else applyAtCursor(said)
        }
    }
    val replaceDraft by vm.replaceDraft.collectAsState()
    LaunchedEffect(id, replaceDraft) {
        val (key, full) = replaceDraft ?: return@LaunchedEffect
        if (key != vm.draftKey(id)) return@LaunchedEffect
        vm.clearReplaceDraft()
        setText(full)
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    val pendingDraft by vm.pendingDraft.collectAsState()
    LaunchedEffect(id, pendingDraft) {
        val draft = pendingDraft ?: return@LaunchedEffect
        vm.clearPendingDraft()
        val curText = textState.text.toString()
        setText(if (curText.isBlank()) draft else curText.trimEnd() + "\n" + draft)
        runCatching { focus.requestFocus() }
        keyboard?.show()
    }
    fun stopKeep() {
        // 先把已经识别出的部分插进光标位置，不让它“消失”，最终结果回来再替换
        if (sttText.isNotBlank()) applyAtCursor(sttText)
        vm.stopVoice("keep")
    }
    val askMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.startVoice() else vm.showToast("需要麦克风权限才能语音输入")
    }
    fun startVoice() {
        val full = textState.text.toString()
        val sel = textState.selection
        val start = sel.min.coerceIn(0, full.length)
        val end = sel.max.coerceIn(start, full.length)
        baseBefore = full.substring(0, start)
        baseAfter = full.substring(end)
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.startVoice()
        else askMic.launch(Manifest.permission.RECORD_AUDIO)
    }
    val voiceActive = recording || finalizing
    val expanded = imeVisible || sending || working || text.isNotEmpty() || voiceActive || atts.isNotEmpty() || mentions.isNotEmpty() || slashChips.isNotEmpty()
    var prevIme by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible) {
        if (prevIme && !imeVisible && focused && text.isEmpty() && !voiceActive && atts.isEmpty() && mentions.isEmpty() && slashChips.isEmpty()) {
            focusManager.clearFocus()
        }
        prevIme = imeVisible
    }
    val hasContent = text.isNotBlank() || atts.isNotEmpty() || slashChips.isNotEmpty()
    val canStop = id != null && working && !hasContent
    // 实时语音入口（电脑上 Antigravity 2.35+ 才有）：输入框为空时，在听写麦克风旁边
    val voiceCfg by vm.voiceCfg.collectAsState()
    val showVoiceMode = voiceCfg.available && !hasContent && !canStop
    val askVoiceMic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.startVoiceCall() else vm.showToast("需要麦克风权限才能语音通话")
    }
    fun startVoiceMode() {
        focusManager.clearFocus()
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) vm.startVoiceCall()
        else askVoiceMic.launch(Manifest.permission.RECORD_AUDIO)
    }

    val curVoiceActive by rememberUpdatedState(voiceActive)
    val curExpanded by rememberUpdatedState(expanded)
    val curId by rememberUpdatedState(id)
    val curHasContent by rememberUpdatedState(hasContent)
    val curCanStop by rememberUpdatedState(canStop)
    val curImeVisible by rememberUpdatedState(imeVisible)
    val curStartVoice by rememberUpdatedState(::startVoice)
    val curStopKeep by rememberUpdatedState(::stopKeep)

    val skills by vm.skills.collectAsState()
    val connectors by vm.connectors.collectAsState()
    val projects by vm.projects.collectAsState()
    val cursorPos = textState.selection.end.coerceIn(0, text.length)
    val beforeCursor = text.substring(0, cursorPos)
    // 从光标往前找最近一个在词首的 / 或 @（同一行、不太长），中间可以有空格：搜索时忽略空格
    val tokenStart = run {
        val lineStart = beforeCursor.lastIndexOf('\n') + 1
        var i = beforeCursor.length - 1
        var found = -1
        while (i >= lineStart && beforeCursor.length - i <= 200) {
            val ch = beforeCursor[i]
            // 超过 40 个字就不当成搜索了，除非在 @ 后面写的是盘符路径
            val near = beforeCursor.length - i <= 40 || beforeCursor.startsWith(":/", i + 2) || beforeCursor.startsWith(":\\", i + 2)
            if (near && (ch == '/' || ch == '@' || ch == '＠') && (i == lineStart || beforeCursor[i - 1].isWhitespace())) { found = i; break }
            i--
        }
        if (found >= 0) found else beforeCursor.lastIndexOfAny(charArrayOf(' ', '\n', '\t')) + 1
    }
    val activeToken = beforeCursor.substring(tokenStart)
    val triggerChar = when {
        voiceActive || !focused -> null
        activeToken.startsWith("/") -> '/'
        activeToken.startsWith("@") || activeToken.startsWith("＠") -> '@'
        else -> null
    }
    val triggerQuery = if (triggerChar != null) normQuery(activeToken.drop(1)) else ""
    LaunchedEffect(triggerChar) {
        if (triggerChar != null) {
            vm.loadExtras()
            if (triggerChar == '@' && connectors == null) vm.loadConnectors()
        }
    }
    val rules by vm.rules.collectAsState()
    var openGroup by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(triggerQuery) { if (triggerQuery.isNotBlank()) openGroup = null }
    // @ 后面的字拿去电脑上搜文件：停止输入 0.2 秒再搜，关掉提示框就清空
    var fileHits by remember { mutableStateOf<List<com.local.agremote.FileHit>>(emptyList()) }
    val fileQuery = if (triggerChar == '@' && vm.prefs.mentionFiles) activeToken.drop(1).trim() else null
    LaunchedEffect(id, fileQuery) {
        if (fileQuery == null) { fileHits = emptyList(); return@LaunchedEffect }
        kotlinx.coroutines.delay(200)
        fileHits = vm.searchFiles(fileQuery)
    }
    val hints = remember(triggerChar, triggerQuery, skills, rules, connectors, projects, openGroup, fileHits) {
        data class HintItem(
            val key: String,
            val label: String,
            val desc: String,
            val insert: String,
            val connector: com.local.agremote.Connector? = null,
            val slashCmd: String? = null,
            val logo: String = "",
            val icon: String = "",
            val rule: Boolean = false,
            val showIcon: Boolean = false,
            val group: String? = null,
            val indent: Boolean = false,
        )
        fun skillHint(sk: com.local.agremote.Skill, indent: Boolean = false) = HintItem("skill_${sk.plugin}_${sk.name}", "/${sk.name}",
            sk.description, "/${sk.name} ", slashCmd = "/${sk.name}", logo = sk.logo, icon = sk.icon, showIcon = true, indent = indent)
        fun ruleHint(r: com.local.agremote.RuleItem, indent: Boolean = false) = HintItem("rule_${r.path}", r.name,
            if (r.pluginName.isNotBlank()) "${r.pluginName} · ${I18n.t("规则")}" else I18n.t("规则"), "请遵循 ${r.name} 规则：",
            logo = r.logo, rule = true, showIcon = true, indent = indent)
        when (triggerChar) {
            // 斜杠指令 = 技能与规则，同电脑端 Customizations：自己装的 / 内置的直接列，插件自带的归在插件下（点开才显示；输入关键字时一起搜）
            '/' -> buildList {
                val slashSkills = skills.filter { it.slash }
                // Antigravity 自带的指令排最前（按指令名和关键词搜）
                val builtinCmds = SLASH_COMMANDS.filter { s -> triggerQuery.isBlank() || normQuery(s.cmd).contains(triggerQuery) || normQuery(s.keywords).contains(triggerQuery) }
                builtinCmds.forEach { s ->
                    add(HintItem("slash_${s.cmd}", s.cmd, I18n.t(s.desc), "${s.cmd} ", slashCmd = s.cmd, icon = "cmd:${s.cmd}", showIcon = true))
                }
                val builtinNames = SLASH_COMMANDS.map { it.cmd.removePrefix("/").lowercase() }.toSet()
                if (triggerQuery.isBlank()) {
                    slashSkills.filter { it.plugin.isBlank() && it.name.lowercase() !in builtinNames }.forEach { add(skillHint(it)) }
                    rules.filter { it.plugin.isBlank() }.forEach { add(ruleHint(it)) }
                    skillGroups(skills, rules).forEach { g ->
                        add(HintItem("group_${g.key}", g.name, groupSummary(g), "", logo = g.logo, showIcon = true, group = g.key))
                        if (openGroup == g.key) {
                            g.skills.forEach { add(skillHint(it, true)) }
                            g.rules.forEach { add(ruleHint(it, true)) }
                        }
                    }
                } else {
                    // 只按名字（和所属插件名）搜，不搜说明：说明里碰巧有这个词的不相干技能不会冒出来
                    slashSkills.filter { sk ->
                        sk.name.lowercase() !in builtinNames &&
                            (normQuery(sk.name).contains(triggerQuery) || normQuery(sk.pluginName).contains(triggerQuery))
                    }.forEach { add(skillHint(it)) }
                    rules.filter { r -> normQuery(r.name).contains(triggerQuery) || normQuery(r.pluginName).contains(triggerQuery) }
                        .forEach { add(ruleHint(it)) }
                }
            }
            '@' -> buildList {
                var byName = 0
                connectors.orEmpty().filter { it.enabled }.filter { c ->
                    triggerQuery.isBlank() ||
                        normQuery(c.name).contains(triggerQuery) ||
                        normQuery(c.description).contains(triggerQuery) ||
                        normQuery(c.account).contains(triggerQuery)
                }.sortedByDescending { normQuery(it.name).contains(triggerQuery) }.also { hits ->
                    byName = hits.count { normQuery(it.name).contains(triggerQuery) }
                }.forEach { c ->
                    add(HintItem("conn_${c.kind}_${c.key}", "@${c.name}", c.description.ifBlank { c.account }, "@${c.name} ", connector = c,
                        logo = c.logo, showIcon = true))
                }
                // 文件排在名字对得上的扩展后面、只是简介里提到的扩展前面
                fileHits.forEachIndexed { i, f ->
                    val kind = if (f.isDir) "dir" else "file"
                    add(byName + i, HintItem("file_${f.path}", f.name, f.dir, "", icon = kind, showIcon = true,
                        connector = com.local.agremote.Connector(f.path, kind, f.name, "", "", true, null, "", false, "")))
                }
                skills.filter { sk ->
                    triggerQuery.isBlank() || normQuery(sk.name).contains(triggerQuery) || normQuery(sk.pluginName).contains(triggerQuery)
                }.forEach { sk ->
                    add(HintItem("askill_${sk.plugin}_${sk.name}", "@${sk.name}", sk.description, "@${sk.name} ", logo = sk.logo, icon = sk.icon, showIcon = true))
                }
                projects.filter { !it.sidecar }.filter { p ->
                    triggerQuery.isBlank() || normQuery(p.name).contains(triggerQuery)
                }.forEach { p ->
                    add(HintItem("proj_${p.id}", "@${p.name}", p.folders.firstOrNull().orEmpty(), "@${p.name} "))
                }
            }
            else -> emptyList()
        }
    }

    Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 4.dp)) {
        // 提示框是浮层：盖在输入框上方的内容上，不占位置，主界面不会被顶上去
        var hintAnchorW by remember { mutableStateOf(0) }
        var hintTr by rememberSaveable { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth().onSizeChanged { hintAnchorW = it.width }) {
          if (triggerChar != null && hints.isNotEmpty() && hintAnchorW > 0) androidx.compose.ui.window.Popup(
            popupPositionProvider = remember {
                object : androidx.compose.ui.window.PopupPositionProvider {
                    override fun calculatePosition(anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize,
                                                   layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize) =
                        androidx.compose.ui.unit.IntOffset(anchorBounds.left, anchorBounds.top - popupContentSize.height)
                }
            },
            properties = androidx.compose.ui.window.PopupProperties(focusable = false, clippingEnabled = false),
          ) {
            Surface(
                color = sheetCardColor(),
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 6.dp,
                modifier = Modifier.padding(bottom = 8.dp).width(with(LocalDensity.current) { hintAnchorW.toDp() }).heightIn(max = 300.dp),
            ) {
              Column {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (triggerChar == '/') tr("操作") else tr("提及"), Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    androidx.compose.material3.TextButton(onClick = { hintTr = !hintTr }) {
                        Icon(Icons.Rounded.Translate, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (hintTr) tr("原文") else tr("翻译"))
                    }
                }
                val hintList = androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(triggerQuery, fileHits) { hintList.scrollToItem(0) } // 换了搜索内容就回到最上面
                LazyColumn(state = hintList, contentPadding = PaddingValues(bottom = 6.dp)) {
                    items(hints, key = { it.key }) { hint ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val c = hint.connector
                                    val sc = hint.slashCmd
                                    val grp = hint.group
                                    when {
                                        grp != null -> openGroup = if (openGroup == grp) null else grp
                                        c != null -> {
                                            textState.edit {
                                                replace(tokenStart, cursorPos, "")
                                                selection = androidx.compose.ui.text.TextRange(tokenStart)
                                            }
                                            vm.addMention(c)
                                        }
                                        sc != null -> {
                                            textState.edit {
                                                replace(tokenStart, cursorPos, "")
                                                selection = androidx.compose.ui.text.TextRange(tokenStart)
                                            }
                                            vm.addSlashChip(sc)
                                        }
                                        else -> {
                                            val insertText = hint.insert
                                            textState.edit {
                                                replace(tokenStart, cursorPos, insertText)
                                                selection = androidx.compose.ui.text.TextRange(tokenStart + insertText.length)
                                            }
                                        }
                                    }
                                }
                                .padding(start = if (hint.indent) 36.dp else 20.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                          if (hint.showIcon) {
                            CustomIcon(vm, hint.logo, hint.icon, hint.rule, if (hint.indent) 24.dp else 30.dp)
                            Spacer(Modifier.width(12.dp))
                          }
                          Column(Modifier.weight(1f)) {
                            Text(
                                hint.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                color = accentText(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (hint.desc.isNotBlank()) {
                                val (descShown, _) = rememberGoogleTranslated(vm.zh(hint.desc), hintTr && !hint.key.startsWith("file_"))
                                Text(
                                    descShown,
                                    Modifier.padding(top = 2.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                          }
                          if (hint.group != null) Icon(if (openGroup == hint.group) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null,
                              tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
              }
            }
          }
        }
        // 输入框：卡片底色 + 细边框 + 柔和阴影（各主题风格统一，只有颜色跟随主题）
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(28.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .onGloballyPositioned { surfacePos = it.positionInRoot() }
                .pointerInput(Unit) {
                    val stopDragPx = with(density) { 80.dp.toPx() }
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (curVoiceActive) return@awaitEachGesture
                        val rootDown = surfacePos + down.position
                        val primaryIsMic = !curHasContent && !curCanStop
                        val onMic = (primaryIsMic && micBounds.contains(rootDown)) ||
                            ((curHasContent || curCanStop) && extraMicBounds.contains(rootDown))
                        val onCollapsedInput = !curExpanded && !curImeVisible && inputBounds.contains(rootDown)
                        if (!onMic && !onCollapsedInput) return@awaitEachGesture

                        val downX = down.position.x
                        val downY = down.position.y
                        val holdTimeout = if (onMic) 240L else 320L
                        val exitedEarly = withTimeoutOrNull(holdTimeout) {
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                                if (!ch.pressed) return@withTimeoutOrNull true
                                val dx = ch.position.x - downX
                                val dy = ch.position.y - downY
                                if (kotlin.math.hypot(dx.toDouble(), dy.toDouble()) > touchSlop * 2) return@withTimeoutOrNull true
                            }
                        }
                        if (exitedEarly != null) return@awaitEachGesture

                        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            curStartVoice()
                            return@awaitEachGesture
                        }

                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val imeAtStart = curImeVisible
                        holdImeAtStart = imeAtStart
                        holdMode = true
                        holdCancel = false
                        curStartVoice()

                        while (true) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == down.id }
                            if (ch == null || !ch.pressed) {
                                ch?.consume()
                                break
                            }
                            ch.consume()
                            val shouldCancel = if (onMic) (downX - ch.position.x) > stopDragPx else (ch.position.x < size.width * 0.35f)
                            if (shouldCancel != holdCancel) {
                                holdCancel = shouldCancel
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                        val wasCancel = holdCancel
                        holdMode = false
                        holdCancel = false
                        when {
                            !wasCancel -> vm.stopVoice("send")
                            imeAtStart -> curStopKeep()
                            else -> vm.stopVoice("cancel")
                        }
                    }
                },
        ) {
            Column(Modifier.padding(8.dp)) {
                val primary = @Composable {
                    FilledIconButton(
                        onClick = {
                            when {
                                hasContent -> sendNow(text)
                                canStop -> vm.cancel()
                                else -> startVoice()
                            }
                        },
                        modifier = Modifier.size(44.dp).onGloballyPositioned { micBounds = it.boundsInRoot() },
                        colors = when {
                            hasContent -> IconButtonDefaults.filledIconButtonColors(containerColor = accent(), contentColor = onAccent())
                            canStop -> IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                            else -> IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
                        },
                    ) {
                        Icon(
                            when { hasContent -> Icons.Rounded.ArrowUpward; canStop -> Icons.Rounded.Stop; else -> Icons.Rounded.Mic },
                            when { hasContent -> "发送"; canStop -> "停止 agent"; else -> "语音输入" },
                        )
                    }
                }

                val plusBtn = @Composable {
                    // “+”有一个浅色圆底
                    FilledTonalIconButton(
                        onClick = { plus = true },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(Icons.Rounded.Add, "添加到会话")
                    }
                }
                if ((mentions.isNotEmpty() || slashChips.isNotEmpty()) && !voiceActive) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 8.dp, top = 4.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        slashChips.forEach { cmd -> SlashChip(cmd, vm, skills.firstOrNull { "/${it.name}" == cmd }
                            ?: SLASH_COMMANDS.firstOrNull { it.cmd == cmd }?.let { com.local.agremote.Skill(it.cmd.drop(1), "", true, icon = "cmd:${it.cmd}") }) { vm.removeSlashChip(cmd) } }
                        mentions.forEach { c -> MentionChip(vm, c.name, c.logo, c.kind) { vm.removeMention(c) } }
                    }
                }
                if (atts.isNotEmpty() && !voiceActive) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 8.dp, top = 4.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        atts.forEach { a ->
                            AttachmentChip(a, onOpen = { vm.openPreview(localPreview(a)) }) { vm.removeAttachment(a) }
                        }
                    }
                }
                // 输入区：展开/收起进度直接与系统键盘实时高度 1:1 绑定（怎么来的就怎么回去，120Hz 同步无卡顿），
                // 发送中/有文字/录音时由 stayProgress 平滑接管，且「+」和主按钮始终固定不闪烁。
                val imePx = WindowInsets.ime.getBottom(density)
                // 分母用这次键盘要弹到的高度：换成更矮的键盘（如从日文键盘换回英文）后进度照样能到 1，
                // 不会卡在半展开（模型按钮压在“+”底下）；收起时目标是 0，沿用最后一次打开的高度
                val imeTarget = WindowInsets.imeAnimationTarget.getBottom(density)
                var peakIme by remember { mutableIntStateOf(0) }
                if (imeTarget > 0) peakIme = imeTarget else if (imePx > peakIme) peakIme = imePx
                val stayExpanded = sending || working || text.isNotEmpty() || voiceActive || atts.isNotEmpty() || mentions.isNotEmpty() || slashChips.isNotEmpty()
                val imeFrac = if (peakIme > 0) (imePx.toFloat() / peakIme).coerceIn(0f, 1f) else if (imeVisible) 1f else 0f
                val stayProgress by animateFloatAsState(
                    targetValue = if (stayExpanded) 1f else 0f,
                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                    label = "stayMorph",
                )
                val progress = maxOf(imeFrac, stayProgress)
                val showTopField = !holdMode || text.isNotBlank() || sttText.isNotBlank() || holdImeAtStart
                if (!voiceActive) {
                    val endCollapsed = if (canStop || showVoiceMode) 104.dp else 52.dp
                    val startPad = lerp(48.dp, 6.dp, progress)
                    val endPad = lerp(endCollapsed, 6.dp, progress)
                    val topPad = lerp(0.dp, 2.dp, progress)
                    val bottomPad = lerp(0.dp, 50.dp, progress)
                    val fieldMinH = lerp(44.dp, 32.dp, progress)
                    var rightGroupW by remember { mutableIntStateOf(0) }
                    Box(Modifier.fillMaxWidth()) {
                        // 文本框：收起时夹在左右按钮之间，展开时平滑升到上方
                        Box(
                            Modifier.fillMaxWidth()
                                .padding(start = startPad, end = endPad, top = topPad, bottom = bottomPad)
                                .heightIn(min = fieldMinH, max = 160.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            BasicTextField(
                                state = textState,
                                modifier = Modifier.fillMaxWidth()
                                    .contentReceiver(receiveContent)
                                    .onGloballyPositioned { inputBounds = it.boundsInRoot() }
                                    .focusRequester(focus).onFocusChanged { focused = it.isFocused },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(accentText(MaterialTheme.colorScheme.primary)),
                                decorator = { inner ->
                                    Box {
                                        if (text.isEmpty()) {
                                            val ai = assistantName(fullLabel)
                                            val phStyle = MaterialTheme.typography.bodyLarge
                                            val phColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            val fixed = when { sending -> tr("正在发送…"); working -> tr("排队发送消息"); else -> null } // 运行中发的消息会排队
                                            if (fixed != null) Text(fixed, style = phStyle, color = phColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            else {
                                                val collapsedPh = if (id == null) tr("输入或长按说话") else cjkSpace(tr("回复{0}或长按说话", ai))
                                                val expandedPh = if (id == null) cjkSpace(tr("与{0}对话", ai)) else cjkSpace(tr("回复{0}", ai))
                                                val k = (progress / 0.35f).coerceIn(0f, 1f)
                                                if (k < 1f) Text(collapsedPh, Modifier.graphicsLayer { alpha = 1f - k }, style = phStyle, color = phColor,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                if (k > 0f) Text(expandedPh, Modifier.graphicsLayer { alpha = k }, style = phStyle, color = phColor,
                                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        inner()
                                    }
                                },
                            )
                        }
                        // 唯一「+」按钮 + 模型选择按钮：同一基线垂直居中
                        // 左组最多用到右侧按钮组左边，名字太长就省略，不会钻到麦克风底下
                        Row(Modifier.align(Alignment.BottomStart).padding(end = with(LocalDensity.current) { rightGroupW.toDp() } + 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.zIndex(1f)) { plusBtn() }
                            if (progress > 0.02f) {
                                Spacer(Modifier.width(8.dp)) // “+”的圆底和模型按钮隔开
                                val chipK = ((progress - 0.1f) / 0.9f).coerceIn(0f, 1f)
                                Surface(
                                    onClick = { if (expanded) onPickModel() },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f, fill = false).graphicsLayer {
                                        translationX = -(1f - chipK) * 60.dp.toPx() // 从“+”底下滑出来
                                        alpha = chipK
                                    },
                                ) {
                                    if (modelLabel.contains('\n')) {
                                        val parts = modelLabel.split('\n', limit = 2)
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
                                            Modifier.height(44.dp).padding(horizontal = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy((-5).dp, Alignment.CenterVertically),
                                            horizontalAlignment = Alignment.Start,
                                        ) {
                                            Text(parts[0], style = twoLineStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(parts[1], style = twoLineStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    } else {
                                        Box(Modifier.height(44.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                                            Text(modelLabel, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        // 唯一右侧操作组（麦克风/发送/停止）：始终固定在右下角
                        Row(Modifier.align(Alignment.BottomEnd).onSizeChanged { rightGroupW = it.width }, verticalAlignment = Alignment.CenterVertically) {
                            if (hasContent || canStop) {
                                FilledTonalIconButton(
                                    onClick = { startVoice() },
                                    modifier = Modifier.size(44.dp).onGloballyPositioned { extraMicBounds = it.boundsInRoot() },
                                ) {
                                    Icon(Icons.Rounded.Mic, if (hasContent) "继续语音输入" else "语音输入")
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                            primary()
                            if (showVoiceMode) {
                                Spacer(Modifier.width(8.dp))
                                FilledIconButton(onClick = { startVoiceMode() }, modifier = Modifier.size(44.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    )) {
                                    Icon(Icons.Rounded.GraphicEq, tr("实时语音"))
                                }
                            }
                        }
                    }
                } else {
                    if (showTopField) {
                        Box(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp).heightIn(min = 24.dp, max = 160.dp)) {
                            if (text.isNotBlank() || sttText.isNotBlank()) {
                                Text(buildAnnotatedString {
                                    if (text.isNotBlank()) append(text.trimEnd() + " ")
                                    // 已确认的字是正常颜色，还在识别（可能会变）的部分是灰色
                                    val stable = sttStable.takeIf { it.isNotBlank() && sttText.startsWith(it) } ?: ""
                                    append(stable)
                                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)) {
                                        append(sttText.removePrefix(stable).ifBlank { if (stable.isEmpty()) "…" else "" })
                                    }
                                }, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            } else if (!holdMode) {
                                Text(tr("正在识别，请说话…"), style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                val ai = assistantName(fullLabel)
                                Text(if (id == null) cjkSpace(tr("与{0}对话", ai)) else cjkSpace(tr("回复{0}", ai)),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (finalizing) {
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.size(44.dp))
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(tr("正在转录…"), style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            FilledTonalIconButton(onClick = {}, enabled = false, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, "正在转录")
                            }
                        }
                    } else if (recording && holdMode) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val leftIsCancel = !holdImeAtStart && holdCancel
                            val leftColors = when {
                                leftIsCancel -> IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError)
                                holdCancel -> IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary)
                                else -> IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            FilledIconButton(onClick = {}, modifier = Modifier.size(44.dp), colors = leftColors) {
                                Icon(if (leftIsCancel) Icons.Rounded.Close else Icons.Rounded.Stop,
                                    if (leftIsCancel) "松开以取消" else "松开即停止")
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                when {
                                    leftIsCancel -> tr("松开以取消")
                                    holdCancel -> tr("松开即停止")
                                    else -> tr("松开以发送")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (leftIsCancel) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Waveform(levels, Modifier.weight(1f).height(36.dp).padding(horizontal = 10.dp))
                            val rightColors = if (!holdCancel) IconButtonDefaults.filledIconButtonColors()
                            else IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                            FilledIconButton(onClick = {}, modifier = Modifier.size(44.dp), colors = rightColors) {
                                Icon(Icons.Rounded.ArrowUpward, "松开以发送")
                            }
                        }
                    } else if (recording) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledTonalIconButton(onClick = { vm.stopVoice("cancel") }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Rounded.Close, "取消")
                            }
                            Waveform(levels, Modifier.weight(1f).height(36.dp).padding(horizontal = 12.dp))
                            FilledTonalIconButton(onClick = { stopKeep() }, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Rounded.Stop, "停止识别")
                            }
                            Spacer(Modifier.width(8.dp))
                            FilledIconButton(onClick = { vm.stopVoice("send") }, modifier = Modifier.size(44.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent(), contentColor = onAccent())) {
                                Icon(Icons.Rounded.ArrowUpward, "识别完直接发送")
                            }
                        }
                    }
                }
            }
        }
    }

    if (plus) PlusSheet(vm,
        onCamera = { val u = com.local.agremote.Attachments.cameraUri(ctx); cameraUri = u.toString(); cameraLauncher.launch(u) },
        onPhotos = { photoLauncher.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
        onFiles = { fileLauncher.launch(arrayOf("*/*")) },
        onInsert = { t -> val cur = textState.text.toString(); setText(if (cur.isBlank()) t else cur.trimEnd() + "\n" + t) }, onClose = { plus = false })
}

/** 输入框上方的附件预览：图片和视频显示缩略图，其他文件显示文件名；点开可预览。 */
@Composable
private fun AttachmentChip(a: com.local.agremote.Attachment, onOpen: () -> Unit, onRemove: () -> Unit) {
    Box {
        if (a.thumb != null) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onOpen), contentAlignment = Alignment.Center) {
                Image(a.thumb.asImageBitmap(), a.name, Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                if (a.mime.startsWith("video/")) VideoPlayBadge(size = 26)
            }
        } else {
            // 卡片固定 180×64：文件名再长也只显示省略号，不会把卡片撑大
            Surface(onClick = onOpen, color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.width(180.dp)) {
                Row(Modifier.height(64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Description, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(formatFileSize(a.size), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(18.dp))
                }
            }
        }
        Surface(onClick = onRemove, shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface,
            modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(20.dp)) {
            Icon(Icons.Rounded.Close, "移除", Modifier.padding(3.dp), tint = MaterialTheme.colorScheme.inverseOnSurface)
        }
    }
}

/** 格式化文件大小（KB / MB / GB）。 */
private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024 -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> "${(bytes + 1023L) / 1024L} KB"
}

/** 汉字和英文/数字之间补一个空格（“与Gemini对话” → “与 Gemini 对话”）。 */
private fun cjkSpace(s: String): String = s
    .replace(Regex("([\u4e00-\u9fff\u3040-\u30ff])([A-Za-z0-9])"), "$1 $2")
    .replace(Regex("([A-Za-z0-9])([\u4e00-\u9fff\u3040-\u30ff])"), "$1 $2")

/** 额度圆环：圈的长度是这 5 小时已用掉的比例；用得少是蓝色，过 60% 变橙黄，过 85% 变红。 */
@Composable
private fun QuotaRing(remaining: Double) {
    val used = ((1.0 - remaining) * 100).toInt().coerceIn(0, 100)
    val color = when {
        used >= 85 -> MaterialTheme.colorScheme.error
        used >= 60 -> Color(0xFFF0A030)
        else -> Color(0xFF66D17A) // 用得少：浅绿色
    }
    CircularProgressIndicator(progress = { used / 100f }, modifier = Modifier.size(20.dp), color = color,
        trackColor = color.copy(alpha = 0.2f), strokeWidth = 2.5.dp, strokeCap = StrokeCap.Round, gapSize = 0.dp)
}

/** 声纹：最近一段时间的音量柱，新的在右边。 */
@Composable
private fun Waveform(levels: List<Float>, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.onSurface
    val idle = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        val bars = 40
        val gap = size.width / bars
        val w = (gap * 0.45f).coerceAtLeast(2f)
        val data = levels.takeLast(bars)
        for (k in 0 until bars) {
            val idx = k - (bars - data.size)
            val v = if (idx >= 0) data[idx] else 0f
            val h = (size.height * v).coerceAtLeast(w)
            val x = k * gap + gap / 2
            drawLine(if (idx >= 0) color else idle, Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2),
                strokeWidth = w, cap = StrokeCap.Round)
        }
    }
}

/** 提示搜索用：小写，去掉空格、- 和 _（输入 “big query” 也能找到 bigquery-…） */
internal fun normQuery(s: String): String = s.lowercase().filter { !it.isWhitespace() && it != '-' && it != '_' }
