package com.dschat.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.dschat.app.R
import com.dschat.app.data.AiProvider
import com.dschat.app.data.ChatMessage
import com.dschat.app.data.ModelOption
import com.dschat.app.data.ThinkingLevels
import com.dschat.app.ui.theme.LocalDsColors
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopup
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.menu.OverlayDropdownMenu
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Clear
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Mic
import top.yukonga.miuix.kmp.icon.symbol.MindMap
import top.yukonga.miuix.kmp.icon.symbol.Messages
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Send
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.VolumeOff
import top.yukonga.miuix.kmp.icon.symbol.VolumeUp
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.LocalContentColor
import java.io.File

/** Miuix tonal 按钮式开关：不使用描边胶囊，采用 MIUI 风格填色按钮。 */
@Composable
private fun ToggleChip(
    label: String,
    icon: top.yukonga.miuix.kmp.symbol.VariableSymbol,
    selected: Boolean,
    dimmed: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = ButtonDefaults.buttonColors(
        color = when {
            selected -> MiuixTheme.colorScheme.tertiaryContainer
            dimmed -> MiuixTheme.colorScheme.secondaryVariant
            else -> MiuixTheme.colorScheme.secondaryContainer
        },
        contentColor = when {
            selected -> MiuixTheme.colorScheme.onTertiaryContainer
            dimmed -> MiuixTheme.colorScheme.disabledOnSecondaryVariant
            else -> MiuixTheme.colorScheme.onSecondaryVariant
        },
        disabledColor = MiuixTheme.colorScheme.secondaryContainer,
        disabledContentColor = MiuixTheme.colorScheme.disabledOnSecondaryVariant,
    )
    Button(
        onClick = onClick,
        modifier = Modifier.height(34.dp),
        colors = colors,
        minHeight = 34.dp,
        minWidth = 0.dp,
        cornerRadius = 12.dp,
        insideMargin = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Symbol(icon, null, tint = LocalContentColor.current, modifier = Modifier.size(15.dp))
            Text(
                label, fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal,
            )
        }
    }
}

/** 待发送附件条：缩略图 / 文档卡片 + 移除 */
@Composable
private fun DraftRow(drafts: List<DraftAttachment>, fileOf: (String) -> File, onRemove: (String) -> Unit) {
    val ds = LocalDsColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        drafts.forEach { d ->
            Box {
                if (d.isImage) {
                    AsyncImage(
                        model = fileOf(d.localPath),
                        contentDescription = d.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(ds.tag),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(ds.tag)
                            .padding(6.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Symbol(MiuixIcons.Symbol.File, null, tint = ds.labelTertiary, modifier = Modifier.size(16.dp))
                        Text(
                            d.name, fontSize = 9.sp, lineHeight = 11.sp, color = ds.labelSecondary,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = { onRemove(d.id) },
                    modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(18.dp),
                    shape = CircleShape,
                    color = ds.labelSecondary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Symbol(MiuixIcons.Symbol.Clear, "移除", tint = ds.bgBase, modifier = Modifier.size(11.dp))
                    }
                }
            }
        }
    }
}

/** 输入区：附件条 + 文本/按住说话 + 功能行（附件加号在发送键左侧） */
@Composable
fun ChatInputBar(
    streaming: Boolean,
    provider: AiProvider,
    thinkingLevel: String,
    search: Boolean,
    searchAvailable: Boolean,
    drafts: List<DraftAttachment>,
    fileOf: (String) -> File,
    onOpenThinking: () -> Unit,
    onToggleSearch: () -> Unit,
    modelButton: @Composable () -> Unit,
    onPickFiles: () -> Unit,
    onRemoveDraft: (String) -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onVoiceStart: () -> Boolean,
    onVoiceEnd: (cancel: Boolean) -> Unit,
    inputBox: InputBoxConfig = InputBoxConfig(),
    background: AppBackgroundConfig = AppBackgroundConfig(),
    backgroundBounds: Rect? = null,
    modifier: Modifier = Modifier,
) {
    val ds = LocalDsColors.current
    var text by remember { mutableStateOf("") }
    // 语音模式：空输入时发送键显示为麦克风，点击进入「按住说话」
    var voiceMode by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    var ownBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(text) { if (text.isNotBlank()) voiceMode = false }

    Box(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .onGloballyPositioned { ownBounds = it.boundsInWindow() },
    ) {
        if (inputBox.custom) {
            val windowRect = backgroundBounds
            val current = ownBounds
            if (inputBox.blurEnabled && windowRect != null && current != null && background.path.isNotBlank()) {
                AlignedBackdropGlass(
                    config = background.copy(opacity = 0f),
                    windowRect = windowRect,
                    ownRect = current,
                    modifier = Modifier.matchParentSize(),
                            blurRadius = (inputBox.blurRadius + background.blurRadius).coerceAtMost(80f).dp,
                )
            }
            Box(
                Modifier.matchParentSize().background(
                    MiuixTheme.colorScheme.surfaceContainer.copy(alpha = inputBox.opacity),
                ),
            )
        } else {
            Box(
                Modifier.matchParentSize().background(MiuixTheme.colorScheme.surfaceContainer),
            )
        }
    Column(modifier = Modifier.fillMaxWidth()) {
        if (drafts.isNotEmpty()) DraftRow(drafts, fileOf, onRemoveDraft)

        if (voiceMode && text.isBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            if (onVoiceStart()) {
                                holding = true
                                var cancelled = false
                                val startY = down.position.y
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull()
                                    if (change != null) {
                                        if (startY - change.position.y > 120) cancelled = true
                                        change.consume()
                                    }
                                } while (event.changes.any { it.pressed })
                                holding = false
                                onVoiceEnd(cancelled)
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (holding) "松手发送，上滑取消" else "按住说话",
                    fontSize = 16.sp,
                    color = if (holding) ds.brand else ds.labelPrimary,
                    fontWeight = if (holding) FontWeight.Normal else FontWeight.Normal,
                )
            }
        } else {
            GlassTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp, max = 190.dp),
                insideMargin = DpSize(14.dp, 12.dp),
                colors = TextFieldDefaults.textFieldColors(
                    backgroundColor = Color.Transparent,
                    borderColor = Color.Transparent,
                ),
                cornerRadius = 20.dp,
                label = "发消息或按住说话",
                useLabelAsPlaceholder = true,
                textStyle = MiuixTheme.textStyles.main.copy(
                    fontSize = 16.sp, lineHeight = 24.sp, color = ds.labelPrimary,
                ),
                singleLine = false,
                minLines = 1,
                maxLines = 8,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, top = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToggleChip(
                label = "智能搜索",
                icon = MiuixIcons.Symbol.Search,
                selected = search,
                dimmed = !searchAvailable,
                onClick = onToggleSearch,
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = onPickFiles, enabled = !streaming,
                modifier = Modifier.size(32.dp), minWidth = 32.dp, minHeight = 32.dp,
            ) {
                Symbol(
                    MiuixIcons.Symbol.Add, "上传文件",
                    tint = if (streaming) ds.labelDimmed else ds.labelSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(2.dp))
            // 模型选择：底部输入区右下角，附件 + 与语音键之间；弹出选择器锚定在此按钮。
            modelButton()
            Spacer(Modifier.width(2.dp))
            if (streaming) {
                Surface(
                    onClick = onStop, modifier = Modifier.size(32.dp), shape = CircleShape, color = ds.brand,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("■", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Normal)
                    }
                }
            } else if (text.isNotBlank() || drafts.isNotEmpty()) {
                Surface(
                    onClick = { onSend(text); text = "" },
                    modifier = Modifier.size(32.dp), shape = CircleShape, color = ds.brand,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Symbol(MiuixIcons.Symbol.Send, "发送", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            } else if (voiceMode) {
                IconButton(onClick = { voiceMode = false }, modifier = Modifier.size(32.dp), minWidth = 32.dp, minHeight = 32.dp) {
                    Symbol(MiuixIcons.Symbol.Edit, "键盘输入", tint = ds.labelSecondary, modifier = Modifier.size(20.dp))
                }
            } else {
                IconButton(onClick = { voiceMode = true }, modifier = Modifier.size(32.dp), minWidth = 32.dp, minHeight = 32.dp) {
                    Symbol(MiuixIcons.Symbol.Mic, "语音输入", tint = ds.labelSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
    }
}

/** 主界面：自定义抽屉 + Miuix 顶栏 + 消息列表 / 欢迎页 + 输入区 */
@Composable
fun ChatScreen(vm: ChatViewModel, onOpenSettings: () -> Unit, screenActive: Boolean = true) {
    val ds = LocalDsColors.current
    val sessions by vm.sessions.collectAsState()
    val active by vm.active.collectAsState()
    val streamingId by vm.streamingSessionId.collectAsState()
    val search by vm.search.collectAsState()
    val drafts by vm.drafts.collectAsState()
    val provider by vm.provider.collectAsState()
    val selectedModel by vm.model.collectAsState()
    val models by vm.models.collectAsState()
    val modelsLoading by vm.modelsLoading.collectAsState()
    val modelsError by vm.modelsError.collectAsState()
    val thinkingLevel by vm.thinkingLevel.collectAsState()
    val background by vm.background.collectAsState()
    val inputBox by vm.inputBox.collectAsState()
    val greetingLogo by vm.greetingLogo.collectAsState()
    val sidebar by vm.sidebar.collectAsState()

    var drawerOpen by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }
    var showThinkingSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var modelQuery by remember { mutableStateOf("") }
    var backPreview by remember { mutableStateOf(0f) }
    var backgroundBounds by remember { mutableStateOf(Rect.Zero) }
    val glassBackdrop = rememberLayerBackdrop()
    // 抽屉自己的一层：会话行「更多」菜单玻璃采样抽屉内容（而不是聊天首页），
    // 才能和其它 GlassPopup 菜单一样呈现“浮在背后的内容之上”的透明磨砂质感。
    val drawerBackdrop = rememberLayerBackdrop()
    var topBarBounds by remember { mutableStateOf(Rect.Zero) }
    // 顶栏最大展开高度（像素）：内容用同样的顶部留白与旧布局一致，
    // 同时可滚动内容仍从屏幕顶部开始排布，滚动时会穿过玻璃顶栏下方。
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val topBarInset = with(LocalDensity.current) { topBarHeightPx.toDp() }
    var moreAnchorBounds by remember { mutableStateOf(Rect.Zero) }
    var modelAnchorBounds by remember { mutableStateOf(Rect.Zero) }
    // 侧栏会话行的“更多”菜单请求；菜单交给页面根 Box 的 GlassPopup 渲染，
    // 避免被抽屉的 300dp 宽度和滑动变换裁剪 / 错位。
    var sessionMenu by remember { mutableStateOf<SessionMenuRequest?>(null) }
    LaunchedEffect(drawerOpen) { if (!drawerOpen) sessionMenu = null }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    // 只有标题已上滑收起（内容真的越过顶栏）时，顶栏按钮才浮起玻璃底；
    // 空会话/停在页面顶部时不显示任何玻璃背景。
    val topBarContentScrolled by remember(topAppBarScrollBehavior) {
        derivedStateOf { topAppBarScrollBehavior.state.collapsedFraction >= 0.34f }
    }
    val context = androidx.compose.ui.platform.LocalContext.current

    val session = active
    // DeepSeek 的联网搜索/自动标题属于 Anthropic 兼容接口的服务端工具；
    // 所有服务商都可使用联网搜索：DeepSeek flash 原生搜索，其余模型通过必填的
    // DeepSeek Key 调 deepseek-flash 搜索后提供资料，不再禁用入口。
    val searchAvailable = true
    val messages = remember(session) { session?.visibleMessages() ?: emptyList() }
    // 打开旧会话/发送消息后 listState 是程序化滚到底部的，不会走 nestedScroll 回调，
    // 顶栏的大标题会停在展开态压在聊天内容上。滚动停止后按列表真实位置同步一次
    // 顶栏高度：越过标题收起阈值就收成折叠态（并显示玻璃按钮/渐进模糊），回到顶部则展开。
    val hasMessages = messages.isNotEmpty()
    LaunchedEffect(listState, topAppBarScrollBehavior, session?.id, hasMessages) {
        snapshotFlow {
            Triple(
                topAppBarScrollBehavior.state.heightOffsetLimit,
                listState.isScrollInProgress,
                listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset,
            )
        }.collect { (limit, scrolling, position) ->
            val valid = limit.isFinite() && limit < -1f
            if (!scrolling && valid) {
                val threshold = (-limit * 0.34f).toInt()
                val collapse = hasMessages && (position.first > 0 || position.second > threshold)
                topAppBarScrollBehavior.state.heightOffset =
                    if (collapse) limit else 0f
            }
        }
    }
    val streaming = streamingId != null && streamingId == session?.id
    val autoRead by vm.autoRead.collectAsState()
    val readingId by vm.readingId.collectAsState()
    val compressing by vm.compressing.collectAsState()
    var showSummaryDialog by remember { mutableStateOf(false) }
    val contextSummary = session?.contextSummary

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.addDrafts(uris)
    }

    // 导出单个对话 JSON
    var exportJsonId by remember { mutableStateOf<String?>(null) }
    val exportJsonPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val id = exportJsonId
        if (uri != null && id != null) {
            scope.launch {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { vm.exportSessionJson(id, it) }
                    vm.toast("已导出单个对话 JSON")
                } catch (e: Exception) {
                    vm.toast("导出失败：${e.message ?: "未知错误"}")
                }
            }
        }
    }

    // 录音
    val recorder = remember { com.dschat.app.speech.VoiceRecorder() }
    var voiceError by remember { mutableStateOf<String?>(null) }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) voiceError = "需要麦克风权限才能语音输入"
    }

    // 编辑用户消息
    var editing by remember { mutableStateOf<ChatMessage?>(null) }

    // 底部跟随：默认跟随；只有用户亲手拖动才停止；回到底部自动恢复。
    var followBottom by remember { mutableStateOf(true) }
    val isAtBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()
            last == null || (
                last.index == messages.lastIndex &&
                    last.offset + last.size <= info.viewportEndOffset + 4
                )
        }
    }
    val lastTick = messages.lastOrNull()?.let { m ->
        m.blocks.size * 100000 + m.replyText.length +
            m.blocks.sumOf { if (it is com.dschat.app.data.ReplyBlock.Thinking) it.thinking.length else 0 }
    } ?: 0

    // 仅用户真正拖动才停止跟随；程序滚动/内容增高不打断（避免输出阶段脱底）
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) {
        if (isDragged) followBottom = false
    }
    LaunchedEffect(isAtBottom, isDragged) {
        if (isAtBottom && !isDragged) followBottom = true
    }
    // 发送新消息（条数增加）→ 重新跟随并滚到底
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            followBottom = true
            listState.animateScrollToItem(messages.lastIndex, Int.MAX_VALUE)
        }
    }
    // 流式增长：跟随期间用 requestScrollToItem（下一帧合并执行），避免逐 token 抢占滚动导致抖动
    LaunchedEffect(lastTick, followBottom) {
        if (messages.isNotEmpty() && followBottom) {
            listState.requestScrollToItem(messages.lastIndex, Int.MAX_VALUE)
        }
    }

    AppPredictiveBack(enabled = screenActive && drawerOpen, onProgress = { backPreview = it }) { drawerOpen = false }
    // 系统返回键优先关闭当前 Miuix 弹层，而不是直接退出 Activity。
    AppPredictiveBack(
        enabled = screenActive && (showMoreSheet || showModelSheet || showThinkingSheet),
        onProgress = { backPreview = it },
    ) {
        when {
            showModelSheet -> { showModelSheet = false; modelQuery = "" }
            showThinkingSheet -> showThinkingSheet = false
            showMoreSheet -> showMoreSheet = false
        }
    }
    AppPredictiveBack(
        enabled = screenActive && (showSummaryDialog || editing != null || voiceError != null),
        onProgress = { backPreview = it },
    ) {
        if (showSummaryDialog) showSummaryDialog = false
        if (editing != null) editing = null
        if (voiceError != null) voiceError = null
    }
    AppPredictiveBack(
        enabled = screenActive && sessionMenu != null,
        onProgress = { backPreview = it },
    ) { sessionMenu = null }

    val pageTitle = session?.title?.ifBlank { "新对话" } ?: "新对话"
    // 有弹层/弹窗正在展示时，把系统返回手势让给预测性返回；只有主聊天页才启用左缘拉抽屉。
    val edgeSwipeEnabled = !drawerOpen && !showModelSheet && !showThinkingSheet && !showMoreSheet &&
        sessionMenu == null && !showSummaryDialog && editing == null && voiceError == null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { backgroundBounds = it.boundsInWindow() }
            // 预测性返回手势预览：页面轻微缩小/淡出，完成时再执行返回。
            .graphicsLayer {
                val p = backPreview.coerceIn(0f, 1f)
                scaleX = 1f - 0.04f * p
                scaleY = 1f - 0.04f * p
                alpha = 1f - 0.10f * p
            }
            // Miuix 交互：在聊天区域（输入框以上）任意位置向右滑动即可拉出对话抽屉，
            // 不限左边缘；遇到弹层、输入区则让给正常手势。
            .pointerInput(screenActive && edgeSwipeEnabled) {
                if (!screenActive || !edgeSwipeEnabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.position.y > size.height - 118.dp.toPx()) return@awaitEachGesture
                    val startX = down.position.x
                    val startY = down.position.y
                    var dragging = false
                    var farthest = 0f
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        val dx = change.position.x - startX
                        val dy = change.position.y - startY
                        if (!dragging && dx > 10.dp.toPx() &&
                            kotlin.math.abs(dx) > kotlin.math.abs(dy)
                        ) dragging = true
                        if (dragging) {
                            if (dx > farthest) farthest = dx
                            change.consume()
                        }
                        if (!change.pressed) break
                    } while (event.changes.any { it.pressed })
                    if (dragging && farthest >= 72.dp.toPx()) drawerOpen = true
                }
            },
    ) {
        // layerBackdrop 记录“非玻璃”的页面内容（背景图 + 可滚动的消息/输入区），
        // 供 GlassTopAppBar 的玻璃按钮与滚动渐进模糊采样；顶栏本身在记录层之外，
        // 避免玻璃顶栏采样到自己。
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(glassBackdrop)) {
            AppBackground(
                config = background,
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
            ) {
            if (messages.isEmpty()) {
                // 空会话欢迎语：纯文字居中，不用卡片框住。
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .padding(top = topBarInset)
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.offset(y = (-12).dp),
                    ) {
                        val brand = provider == AiProvider.DEEPSEEK || provider == AiProvider.XIAOMI
                        if (greetingLogo && brand) {
                            if (provider == AiProvider.DEEPSEEK) {
                                Image(
                                    painter = painterResource(R.drawable.greeting_deepseek_logo),
                                    contentDescription = "DeepSeek",
                                    modifier = Modifier.width(50.dp).height(37.dp),
                                    contentScale = ContentScale.Fit,
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.greeting_mimo_logo),
                                    contentDescription = "Xiaomi MiMo",
                                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ds.labelPrimary),
                                    modifier = Modifier.width(48.dp).height(29.dp),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                            // MiMo 是两行字标，视觉上更紧凑，和问候语之间再留一点距离。
                            Spacer(Modifier.height(if (provider == AiProvider.XIAOMI) 16.dp else 10.dp))
                        }
                        Text(
                            remember(messages.isEmpty(), provider) { greetingForNow() },
                            fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold,
                            color = ds.labelPrimary.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        // 初始留出顶栏展开时的完整高度；向上滚动后条目会穿过玻璃顶栏下方，
                        // 由顶栏的 progressiveTextureBlur 带逐级模糊。
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp, top = topBarInset + 8.dp, bottom = 8.dp,
                        ),
                    ) {
                        contextSummary?.let { sum ->
                            item(key = "context-summary") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                        .clickable { showSummaryDialog = true },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Symbol(MiuixIcons.Symbol.Tune, null, tint = ds.labelTertiary, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "更早 ${sum.covered} 轮对话已压缩为摘要 · 点击查看",
                                        fontSize = 13.sp, color = ds.labelSecondary,
                                    )
                                }
                            }
                        }
                        itemsIndexed(messages, key = { _, m -> m.id }) { index, message ->
                            if (message.role == "user") {
                                UserMessageView(
                                    message = message,
                                    session = session!!,
                                    fileOf = vm::attachmentFile,
                                    onSwitchVersion = { vm.switchVersion(message.id, it) },
                                    onEdit = { editing = message },
                                )
                            } else {
                                AssistantMessageView(
                                    message = message,
                                    session = session!!,
                                    isLast = index == messages.lastIndex,
                                    reading = readingId == message.id,
                                    onRetry = vm::retryLast,
                                    onContinue = vm::continueLast,
                                    onRegenerate = { vm.regenerate(message.id) },
                                    onSwitchVersion = { vm.switchVersion(message.id, it) },
                                    onCopied = { vm.toast("已复制") },
                                    onReadAloud = { vm.toggleReadAloud(message) },
                                )
                            }
                        }
                    }
                    MessageAreaOverlay(
                        visible = !isAtBottom && messages.isNotEmpty(),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                    ) {
                        Surface(
                            onClick = {
                                followBottom = true
                                scope.launch { listState.animateScrollToItem(messages.lastIndex, Int.MAX_VALUE) }
                            },
                            shape = CircleShape, color = ds.layer3,
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Symbol(
                                    MiuixIcons.Symbol.ChevronForward, "回到底部",
                                    tint = ds.labelSecondary,
                                    modifier = Modifier.size(22.dp).rotate(90f),
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp),
            ) {
                if (compressing) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ds.tag, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        InfiniteProgressIndicator(
                            modifier = Modifier.size(14.dp), color = ds.brand, size = 14.dp, strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("正在压缩上下文，请稍候…", fontSize = 13.sp, color = ds.labelSecondary)
                    }
                }
                ChatInputBar(
                    streaming = streaming,
                    provider = provider,
                    thinkingLevel = thinkingLevel,
                    search = search && searchAvailable,
                    searchAvailable = searchAvailable,
                    drafts = drafts,
                    fileOf = vm::attachmentFile,
                    onOpenThinking = { showThinkingSheet = true },
                    modelButton = {
                        ModelPickerButton(
                            onClick = {
                                showModelSheet = true
                                if (models.isEmpty() && !modelsLoading) {
                                    vm.refreshModels(showErrors = false)
                                }
                            },
                            onAnchor = { modelAnchorBounds = it },
                        )
                    },
        onToggleSearch = { vm.setSearch(!search) },
                    onPickFiles = { filePicker.launch(arrayOf("*/*")) },
                    onRemoveDraft = vm::removeDraft,
                    onSend = vm::send,
                    onStop = vm::stop,
                    onVoiceStart = {
                        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                            context, android.Manifest.permission.RECORD_AUDIO,
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
                            false
                        } else {
                            recorder.start()
                        }
                    },
                    onVoiceEnd = { cancel ->
                        if (cancel) {
                            recorder.cancel()
                        } else {
                            val wav = recorder.stop()
                            if (wav != null) vm.sendVoice(wav) else vm.toast("未识别到语音内容")
                        }
                    },
                    inputBox = inputBox,
                    background = background,
                    backgroundBounds = backgroundBounds,
                )
                Text(
                    "内容由 AI 生成，请仔细甄别",
                    fontSize = 11.sp, lineHeight = 16.sp, color = ds.labelTertiary,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
        }

        // Miuix 官方 GlassTopAppBar：作为覆盖层放在可滚动内容之上。
        // - isContentScrolled = true：聊天背景始终在顶栏后方，页面顶部也显示玻璃按钮；
        // - progressiveBlur = true：内容向上滚入顶栏时，绘制从上到下逐渐变清晰的
        //   progressiveTextureBlur 带，模拟 HyperOS 相册页顶部的“内容从下往上模糊”。
        GlassTopAppBar(
            title = pageTitle,
            largeTitle = pageTitle,
            isContentScrolled = topBarContentScrolled,
            progressiveBlur = true,
            backdrop = glassBackdrop,
            scrollBehavior = topAppBarScrollBehavior,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .onSizeChanged { if (it.height > topBarHeightPx) topBarHeightPx = it.height },
            navigationIcon = {
                // GlassTopAppBar 的控件边距是 12dp，GlassIconButton 直径 44dp、
                // 24dp 图标居中（左右各 10dp）。补 4dp 后图标左缘 = 12+4+10 = 26dp，
                // 与 Miuix 大标题的 26dp 左内边距对齐。
                Box(Modifier.padding(start = 4.dp)) {
                    GlassIconButton(onClick = { drawerOpen = true }) {
                        Symbol(
                            MiuixIcons.Symbol.Sidebar, "历史对话",
                            tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp),
                        )
                    }
                }
            },
            actions = {
                GlassIconButton(onClick = { vm.setAutoRead(!autoRead) }) {
                    Symbol(
                        if (autoRead) MiuixIcons.Symbol.VolumeUp else MiuixIcons.Symbol.VolumeOff,
                        if (autoRead) "关闭自动朗读" else "开启自动朗读",
                        tint = if (autoRead) ds.brand else MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
                // 两个圆形玻璃按钮之间留 8dp，不再让胶囊边缘贴在一起。
                Spacer(Modifier.width(8.dp))
                GlassIconButton(
                    onClick = { showMoreSheet = true },
                    modifier = Modifier.onGloballyPositioned { moreAnchorBounds = it.boundsInWindow() },
                ) {
                    Symbol(
                        MiuixIcons.Symbol.More, "更多对话选项",
                        tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp),
                    )
                }
                // 4dp + 控件 12dp + 图标内 10dp = 26dp，与标题左缘 / 左侧按钮镜像对齐。
                Spacer(Modifier.width(4.dp))
            },
        )

        // 顶栏“更多”菜单：Miuix GlassPopup（玻璃表面），锚点是右上角 More 按钮。
        GlassPopup(
            show = showMoreSheet,
            onDismissRequest = { showMoreSheet = false },
            anchorBounds = moreAnchorBounds,
            backdrop = glassBackdrop,
            sizing = GlassPopupSizing(minWidth = 228.dp, maxHeight = 420.dp),
        ) {
            val canCompress = messages.isNotEmpty() && !streaming && !compressing
            GlassPopupItem(
                text = "开启新对话",
                icon = MiuixIcons.Symbol.Add.toImageVector(),
                onClick = {
                    showMoreSheet = false
                    vm.newChat()
                },
            )
            GlassPopupItem(
                text = "压缩更早的上下文",
                icon = MiuixIcons.Symbol.Tune.toImageVector(),
                enabled = canCompress,
                onClick = {
                    showMoreSheet = false
                    vm.compressContextNow()
                },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                color = MiuixTheme.colorScheme.dividerLine,
            )
            GlassPopupItem(
                text = "设置",
                icon = MiuixIcons.Symbol.Settings.toImageVector(),
                onClick = {
                    showMoreSheet = false
                    onOpenSettings()
                },
            )
        }

        ModelPickerGlassPopup(
            show = showModelSheet,
            anchorBounds = modelAnchorBounds,
            backdrop = glassBackdrop,
            provider = provider,
            selectedModel = selectedModel,
            models = models,
            loading = modelsLoading,
            error = modelsError,
            query = modelQuery,
            onQueryChange = { modelQuery = it },
            thinkingLevel = thinkingLevel,
            onThinkingLevelChange = { vm.setThinkingLevel(it) },
            onProviderSelect = { target ->
                if (target != provider) {
                    if (!vm.selectProvider(target)) {
                        showModelSheet = false
                        modelQuery = ""
                    } else {
                        modelQuery = ""
                    }
                }
            },
            onDismiss = {
                showModelSheet = false
                modelQuery = ""
            },
            onRefresh = { vm.refreshModels(showErrors = true) },
            onSelect = { id ->
                vm.selectModel(id)
                showModelSheet = false
                modelQuery = ""
            },
        )

        // 自定义侧栏：Miuix Surface 面板 + 动画 + 半透明遮罩（替代 Material 抽屉）
        AnimatedVisibility(
            visible = drawerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { drawerOpen = false },
            )
        }
        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInHorizontally { -it },
            exit = slideOutHorizontally { -it },
            modifier = Modifier.align(Alignment.CenterStart).layerBackdrop(drawerBackdrop),
        ) {
            Surface(
                modifier = Modifier.fillMaxHeight().width(300.dp),
                color = if (sidebar.custom) Color.Transparent else ds.sidebarFill,
                // 不投底部阴影：侧栏延伸到系统导航栏后面，系统底栏和侧栏背景一体。
                shadowElevation = 0.dp,
            ) {
                // 抽屉背景铺满状态栏和导航栏；文字内容只避让状态栏，底部仍由抽屉背景铺到导航栏。
                Box(modifier = Modifier.fillMaxSize()) {
                    if (sidebar.custom) {
                        // 与聊天背景同一张图、同一平移/缩放，裁出侧栏区域再模糊，
                        // 这样侧栏磨砂和背后的首页是连续的。
                        val widthPx = with(androidx.compose.ui.platform.LocalDensity.current) { 300.dp.toPx() }
                        val ownRect = Rect(
                            backgroundBounds.left, backgroundBounds.top,
                            backgroundBounds.left + widthPx, backgroundBounds.bottom,
                        )
                        if (sidebar.blurEnabled && background.path.isNotBlank()) {
                            AlignedBackdropGlass(
                                config = background.copy(opacity = 0f),
                                windowRect = backgroundBounds,
                                ownRect = ownRect,
                                modifier = Modifier.matchParentSize(),
                                blurRadius = (sidebar.blurRadius + background.blurRadius).coerceAtMost(80f).dp,
                            )
                        }
                        Box(
                            Modifier.matchParentSize().background(
                                MiuixTheme.colorScheme.surface.copy(alpha = sidebar.opacity),
                            ),
                        )
                    }
                    Box(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                        SessionDrawerContent(
                            sessions = sessions,
                            activeId = session?.id,
                            onNewChat = { drawerOpen = false; vm.newChat() },
                            onOpen = { id -> drawerOpen = false; vm.openSession(id) },
                            onRename = vm::renameSession,
                            onDelete = vm::deleteSession,
                            onExportJson = { id ->
                                drawerOpen = false
                                exportJsonId = id
                                exportJsonPicker.launch("deepseek-session.json")
                            },
                            onSettings = { drawerOpen = false; onOpenSettings() },
                            onOpenSessionMenu = { sessionMenu = it },
                            transparentBackground = sidebar.custom,
                        )
                    }
                }
            }
        }

        // 侧栏会话行的“更多”菜单：GlassPopup 放在页面根 Box（抽屉之外、之上），
        // 用点击时测得的按钮窗口坐标对齐，避免被 300dp 抽屉裁切/滑动变换带偏。
        // 采样刚录制好的 drawerBackdrop：菜单底下直接是生成的侧栏/会话行，
        // 与顶栏菜单使用同一套 Miuix GlassPopup 材质与圆角，但不会把聊天背景错采样进来。
        val menuRequest = sessionMenu
        GlassPopup(
            show = menuRequest != null,
            onDismissRequest = { sessionMenu = null },
            anchorBounds = menuRequest?.anchor ?: Rect.Zero,
            backdrop = drawerBackdrop,
            sizing = GlassPopupSizing(minWidth = 196.dp, maxWidth = 260.dp, maxHeight = 300.dp),
        ) {
            if (menuRequest != null) {
                GlassPopupItem(
                    text = "重命名",
                    icon = MiuixIcons.Symbol.Edit.toImageVector(),
                    onClick = {
                        sessionMenu = null
                        menuRequest.onRename()
                    },
                )
                GlassPopupItem(
                    text = "导出为 JSON",
                    icon = MiuixIcons.Symbol.Download.toImageVector(),
                    onClick = {
                        sessionMenu = null
                        menuRequest.onExport()
                    },
                )
                GlassPopupItem(
                    text = "删除",
                    icon = MiuixIcons.Symbol.Delete.toImageVector(),
                    contentColor = MiuixTheme.colorScheme.error,
                    onClick = {
                        sessionMenu = null
                        menuRequest.onDelete()
                    },
                )
            }
        }
    }

    // 思考等级选择面板：Miuix GlassBottomSheet（玻璃底部抽屉）
    GlassBottomSheet(
        show = showThinkingSheet,
        title = "思考等级",
        onDismissRequest = { showThinkingSheet = false },
        backdrop = LocalAppBackdrop.current,
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(innerPadding)
                .navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        ) {
            Text(
                if (provider == AiProvider.DEEPSEEK) "DeepSeek 原生接口支持开启或关闭深度思考。"
                else "${provider.label}：自动由服务商与模型决定，其他档位会以 reasoning effort 发送；不支持该档位的模型可能返回错误。",
                fontSize = 12.sp, lineHeight = 18.sp, color = ds.labelSecondary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            )
            ThinkingLevels.options(provider).forEach { (value, label) ->
                val selected = ThinkingLevels.normalize(provider, thinkingLevel) == value
                GlassPopupItem(
                    text = label,
                    summary = when (value) {
                        ThinkingLevels.AUTO -> "默认"
                        ThinkingLevels.OFF -> "不请求思考"
                        else -> null
                    },
                    selected = selected,
                    onClick = {
                        vm.setThinkingLevel(value)
                        showThinkingSheet = false
                    },
                )
            }
        }
    }

    // 上下文摘要弹窗
    GlassDialog(
        show = showSummaryDialog && contextSummary != null,
        title = "更早对话的摘要",
        onDismissRequest = { showSummaryDialog = false },
        backdrop = LocalAppBackdrop.current,
    ) {
        contextSummary?.let { summary ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text(summary.text, fontSize = 14.sp, lineHeight = 22.sp, color = ds.labelPrimary)
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassDialogButton(
                        onClick = { vm.clearContextSummary(); showSummaryDialog = false },
                        modifier = Modifier.weight(1f),
                    ) { Text("取消压缩", style = MiuixTheme.textStyles.button) }
                    GlassDialogButton(
                        onClick = { showSummaryDialog = false },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("关闭", style = MiuixTheme.textStyles.button) }
                }
            }
        }
    }

    // 编辑用户消息弹窗：修改后 fork 新分支重答
    editing?.let { msg ->
        var editText by remember(msg.id) { mutableStateOf(msg.content) }
        GlassDialog(
            show = true,
            title = "修改输入",
            onDismissRequest = { editing = null },
            backdrop = LocalAppBackdrop.current,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                GlassTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                    label = "消息内容",
                    useLabelAsPlaceholder = true,
                    minLines = 3,
                    maxLines = 8,
                    cornerRadius = 14.dp,
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    GlassDialogButton(
                        onClick = { editing = null },
                        modifier = Modifier.weight(1f),
                    ) { Text("取消", style = MiuixTheme.textStyles.button) }
                    Spacer(Modifier.width(10.dp))
                    GlassDialogButton(
                        enabled = editText.isNotBlank(),
                        role = GlassDialogButtonRole.Primary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            val id = msg.id
                            val content = editText
                            editing = null
                            vm.editUserMessage(id, content)
                        },
                    ) { Text("发送", style = MiuixTheme.textStyles.button) }
                }
            }
        }
    }

    // 语音权限 / 错误提示
    voiceError?.let { err ->
        GlassDialog(
            show = true,
            title = "语音输入",
            onDismissRequest = { voiceError = null },
            backdrop = LocalAppBackdrop.current,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(err, fontSize = 14.sp, lineHeight = 21.sp, color = ds.labelPrimary)
                Spacer(Modifier.height(12.dp))
                GlassDialogButton(
                    onClick = { voiceError = null },
                    modifier = Modifier.fillMaxWidth(),
                    role = GlassDialogButtonRole.Primary,
                ) { Text("知道了", style = MiuixTheme.textStyles.button) }
            }
        }
    }
}

/** 顶栏 More 弹出菜单里的原生 Miuix 菜单行（与设置/抽屉的分组行一致）。 */
@Composable
private fun MoreMenuRow(
    title: String,
    icon: top.yukonga.miuix.kmp.symbol.VariableSymbol,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    // SuperListPopup 的 ListPopupColumn 会用 intrinsic 尺寸测量子项；Miuix BasicComponent
    // 在这种约束组合下会抛 IllegalArgumentException（width=MAX,height=0）。弹出菜单行
    // 用轻量 Row，与 SessionDrawer 的 SessionMenuItem 同样安全，也保留 Miuix 图标/字阶。
    val tint = if (enabled) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.disabledOnSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Symbol(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            color = tint,
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            fontWeight = FontWeight.Normal,
        )
    }
}

@Composable
private fun MessageAreaOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(visible = visible, modifier = modifier, enter = fadeIn(), exit = fadeOut()) {
        content()
    }
}

@Composable
private fun ModelRow(
    model: ModelOption,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
) {
    val ds = LocalDsColors.current
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) ds.ghostActiveFill else Color.Transparent,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    model.title,
                    fontSize = 15.sp,
                    fontWeight = if (selected) FontWeight.Normal else FontWeight.Normal,
                    color = if (selected) selectedColor else ds.labelPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (model.displayName != model.id) {
                    Text(
                        model.id, fontSize = 11.sp, color = ds.labelTertiary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (model.supportsReasoning == true || model.contextLength != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 3.dp)) {
                        if (model.supportsReasoning == true) {
                            Text("支持思考", fontSize = 11.sp, color = ds.labelTertiary)
                        }
                        model.contextLength?.let {
                            Text("上下文 ${if (it >= 1000) "${it / 1000}k" else "$it"}", fontSize = 11.sp, color = ds.labelTertiary)
                        }
                    }
                }
            }
            if (selected) {
                Spacer(Modifier.width(8.dp))
                Symbol(MiuixIcons.Symbol.Ok, "当前模型", tint = selectedColor, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ModelPickerButton(
    onClick: () -> Unit,
    onAnchor: (Rect) -> Unit,
) {
    val ds = LocalDsColors.current
    Box(contentAlignment = Alignment.Center) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(32.dp)
                .onGloballyPositioned { onAnchor(it.boundsInWindow()) },
            minWidth = 32.dp,
            minHeight = 32.dp,
        ) {
            Symbol(
                MiuixIcons.Symbol.Tune, "选择模型",
                tint = ds.labelSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * 输入区“选择模型”按钮的 Miuix 玻璃弹出面板：GlassPopup + GlassTextField
 * （搜索模型）+ GlassDropdownPreference（思考等级 / 模型服务商）。
 * 放在整页根 Box 的最后，锚点是底部模型按钮的窗口坐标。
 */
@Composable
private fun BoxScope.ModelPickerGlassPopup(
    show: Boolean,
    anchorBounds: Rect,
    backdrop: Backdrop?,
    provider: AiProvider,
    selectedModel: String,
    models: List<ModelOption>,
    loading: Boolean,
    error: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    thinkingLevel: String,
    onThinkingLevelChange: (String) -> Unit,
    onProviderSelect: (AiProvider) -> Unit,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val ds = LocalDsColors.current
    GlassPopup(
        show = show,
        onDismissRequest = onDismiss,
        anchorBounds = anchorBounds,
        backdrop = backdrop,
        sizing = GlassPopupSizing(maxWidth = 280.dp, maxHeight = 520.dp),
    ) {
        val filtered = remember(models, query) {
            val q = query.trim().lowercase()
            if (q.isBlank()) models
            else models.filter { it.id.lowercase().contains(q) || it.displayName.lowercase().contains(q) }
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    label = "搜索模型",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    cornerRadius = 14.dp,
                    insideMargin = DpSize(10.dp, 7.dp),
                )
                Spacer(Modifier.width(4.dp))
                GlassIconButton(
                    onClick = { if (!loading) onRefresh() },
                    size = 36.dp,
                ) {
                    Symbol(
                        MiuixIcons.Symbol.Refresh, "刷新模型列表",
                        tint = if (loading) ds.labelDimmed else ds.labelSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                "${provider.label} · ${if (loading) "正在获取模型…" else "共 ${models.size} 个模型"}",
                fontSize = 12.sp, color = ds.labelTertiary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            )
            error?.let { err ->
                Text(
                    err, fontSize = 13.sp, lineHeight = 19.sp, color = ds.error,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
            when {
                loading && models.isEmpty() -> Box(
                    modifier = Modifier.fillMaxWidth().height(110.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    InfiniteProgressIndicator(color = ds.brand, size = 26.dp, strokeWidth = 3.dp)
                }
                models.isEmpty() -> Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(error ?: "还没有获取到模型列表", fontSize = 13.sp, color = ds.labelSecondary)
                    Spacer(Modifier.height(6.dp))
                    GlassDialogButton(
                        onClick = onRefresh,
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("重新获取模型列表", style = MiuixTheme.textStyles.button)
                    }
                }
                else -> Column(
                    // GlassPopup 会对内容做内在测量，LazyColumn 是 SubcomposeLayout，
                    // 不能响应内在测量（会抛 IllegalStateException 闪退）。这里改用
                    // 普通 Column + verticalScroll：模型数量多时仍可滚动/搜索过滤。
                    modifier = Modifier.width(260.dp).heightIn(max = 190.dp)
                        .verticalScroll(rememberScrollState()).padding(vertical = 2.dp),
                ) {
                    filtered.forEach { m ->
                        ModelRow(m, m.id == selectedModel, ds.brandText) { onSelect(m.id) }
                        Spacer(Modifier.height(4.dp))
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            "没有匹配的模型，试试刷新或换一个关键词",
                            fontSize = 13.sp, color = ds.labelSecondary,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        )
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                color = MiuixTheme.colorScheme.dividerLine,
            )
            val thinkOptions = ThinkingLevels.options(provider)
            val thinkSelected = ThinkingLevels.normalize(provider, thinkingLevel)
            GlassDropdownPreference(
                onSelectedIndexChange = { index ->
                    thinkOptions.getOrNull(index)?.first?.let(onThinkingLevelChange)
                },
                items = thinkOptions.map { it.second },
                selectedIndex = thinkOptions.indexOfFirst { it.first == thinkSelected },
                title = "思考等级",
                summary = "可在此直接切换",
                backdrop = backdrop,
                insideMargin = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                color = MiuixTheme.colorScheme.dividerLine,
            )
            val providerOptions = AiProvider.selectable
            GlassDropdownPreference(
                onSelectedIndexChange = { index ->
                    providerOptions.getOrNull(index)?.let(onProviderSelect)
                },
                items = providerOptions.map { it.label },
                selectedIndex = providerOptions.indexOf(provider),
                title = "模型服务商",
                summary = "切换后自动刷新模型列表",
                backdrop = backdrop,
                insideMargin = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
            )
            Text(
                "不同服务商、不同模型支持的思考等级可能不同。",
                fontSize = 11.sp, lineHeight = 16.sp, color = ds.labelTertiary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
            )
        }
    }
}
