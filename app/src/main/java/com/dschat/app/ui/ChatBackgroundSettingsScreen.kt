package com.dschat.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dschat.app.data.AiProvider
import com.dschat.app.ui.theme.LocalDsColors
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Sidebar
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.icon.symbol.VolumeUp
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max

/**
 * 独立的聊天背景与输入框设置页：上半部是接近真实首页的整页模拟（真的 AppBackground
 * + 真的 ChatInputBar），下半部是调节面板。所有滑杆/开关都直接改 ViewModel 状态，
 * 预览立即更新；背景图始终自动 Crop 铺满，不再提供平移和缩放。
 */
@Composable
fun ChatBackgroundSettingsScreen(vm: ChatViewModel, onBack: () -> Unit) {
    val ds = LocalDsColors.current
    val background by vm.background.collectAsState()
    val inputBox by vm.inputBox.collectAsState()
    val provider by vm.provider.collectAsState()
    val search by vm.search.collectAsState()
    val thinkingLevel by vm.thinkingLevel.collectAsState()
    val greetingLogo by vm.greetingLogo.collectAsState()
    val sidebar by vm.sidebar.collectAsState()
    val sessions by vm.sessions.collectAsState()
    val active by vm.active.collectAsState()
    var backPreview by remember { mutableStateOf(0f) }
    var previewBounds by remember { mutableStateOf(Rect.Zero) }
    var previewTopBounds by remember { mutableStateOf(Rect.Zero) }
    var tab by remember { mutableStateOf(0) }
    val backgroundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBackground(uri)
    }

    AppPredictiveBack(enabled = true, onProgress = { backPreview = it }, onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = backPreview.coerceIn(0f, 1f)
                translationX = size.width * 0.42f * p
                scaleX = 1f - 0.10f * p
                scaleY = 1f - 0.10f * p
                alpha = 1f - 0.04f * p
                shape = RoundedCornerShape(20.dp)
                clip = p > 0.001f
            }
            .background(MiuixTheme.colorScheme.surface)
            .pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent() } } },
    ) {
        Column(Modifier.fillMaxSize()) {
            // 紧凑页头，把最大面积留给真正的首页模拟。
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding()
                    .height(66.dp).padding(start = 10.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Symbol(MiuixIcons.Symbol.Back, "返回", tint = ds.labelPrimary, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(4.dp))
                Text("调整聊天页面界面样式", fontSize = 20.sp, color = ds.labelPrimary)
                Spacer(Modifier.weight(1f))
                Text("实时预览", fontSize = 11.sp, color = ds.labelTertiary)
            }

            Box(
                modifier = Modifier
                    .weight(1f).fillMaxWidth()
                    .onGloballyPositioned { previewBounds = it.boundsInWindow() },
            ) {
                AppBackground(config = background, modifier = Modifier.matchParentSize())
                Column(Modifier.fillMaxSize()) {
                    // 首页顶栏的模拟：图标、标题都直接画在背景上，没有单独白底。
                    Box(
                        modifier = Modifier.fillMaxWidth()
                            .onGloballyPositioned { previewTopBounds = it.boundsInWindow() },
                    ) {
                        if (inputBox.custom) {
                            if (inputBox.blurEnabled && background.path.isNotBlank()) {
                                AlignedBackdropGlass(
                                    config = background.copy(opacity = 0f),
                                    windowRect = previewBounds,
                                    ownRect = previewTopBounds,
                                    modifier = Modifier.matchParentSize(),
                                        blurRadius = (inputBox.blurRadius + background.blurRadius).coerceAtMost(80f).dp,
                                )
                            }
                            Box(
                                Modifier.matchParentSize().background(
                                    MiuixTheme.colorScheme.surfaceContainer.copy(alpha = inputBox.opacity),
                                ),
                            )
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 18.dp, top = 14.dp)
                                    .height(44.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Symbol(MiuixIcons.Symbol.Sidebar, null, tint = ds.labelPrimary, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.weight(1f))
                                Symbol(MiuixIcons.Symbol.VolumeUp, null, tint = ds.brand, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(16.dp))
                                Symbol(MiuixIcons.Symbol.More, null, tint = ds.labelPrimary, modifier = Modifier.size(24.dp))
                            }
                            Text(
                                "新对话",
                                fontSize = 28.sp, lineHeight = 36.sp,
                                color = ds.labelPrimary,
                                modifier = Modifier.padding(start = 28.dp, top = 18.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (greetingLogo && (provider == AiProvider.DEEPSEEK || provider == AiProvider.XIAOMI)) {
                                if (provider == AiProvider.DEEPSEEK) {
                                    Image(
                                        painter = painterResource(com.dschat.app.R.drawable.greeting_deepseek_logo),
                                        contentDescription = null,
                                        modifier = Modifier.width(50.dp).height(37.dp),
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(com.dschat.app.R.drawable.greeting_mimo_logo),
                                        contentDescription = null,
                                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ds.labelPrimary),
                                        modifier = Modifier.width(48.dp).height(29.dp),
                                    )
                                }
                                Spacer(Modifier.height(if (provider == AiProvider.XIAOMI) 16.dp else 10.dp))
                            }
                            Text(
                                remember { greetingForNow() },
                                fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold,
                                color = ds.labelPrimary.copy(alpha = 0.90f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.offset(y = (-12).dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    ) {
                        ChatInputBar(
                            streaming = false,
                            provider = provider,
                            thinkingLevel = thinkingLevel,
                            search = search,
                            searchAvailable = true,
                            drafts = emptyList(),
                            fileOf = { java.io.File("") },
                            onOpenThinking = {},
                            onToggleSearch = {},
                            modelButton = {
                                IconButton(onClick = {}, modifier = Modifier.size(32.dp)) {
                                    Symbol(MiuixIcons.Symbol.Tune, null, tint = ds.labelSecondary, modifier = Modifier.size(20.dp))
                                }
                            },
                            onPickFiles = {},
                            onRemoveDraft = {},
                            onSend = {},
                            onStop = {},
                            onVoiceStart = { false },
                            onVoiceEnd = {},
                            inputBox = inputBox,
                            background = background,
                            backgroundBounds = previewBounds,
                        )
                        Text(
                            "内容由 AI 生成，请仔细甄别",
                            fontSize = 11.sp, lineHeight = 16.sp, color = ds.labelTertiary,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (tab == 2) {
                    // 侧边栏页直接用真实的抽屉内容做预览（同一份外观组件、同一套数据）。
                    Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.34f)))
                    val widthPx = with(LocalDensity.current) { 300.dp.toPx() }
                    Surface(
                        modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().width(300.dp),
                        color = if (sidebar.custom) Color.Transparent else MiuixTheme.colorScheme.surface,
                        shadowElevation = 0.dp,
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            if (sidebar.custom) {
                                if (sidebar.blurEnabled && background.path.isNotBlank() && previewBounds.width > 0f) {
                                    AlignedBackdropGlass(
                                        config = background.copy(opacity = 0f),
                                        windowRect = previewBounds,
                                        ownRect = Rect(
                                            previewBounds.left, previewBounds.top,
                                            previewBounds.left + widthPx, previewBounds.bottom,
                                        ),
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
                            SessionDrawerContent(
                                sessions = sessions,
                                activeId = active?.id,
                                onNewChat = {},
                                onOpen = {},
                                onRename = { _, _ -> },
                                onDelete = {},
                                onExportJson = {},
                                onSettings = {},
                                transparentBackground = true,
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MiuixTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = 10.dp,
            ) {
                Column(
                    Modifier.navigationBarsPadding().padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    GlassTabRow(
                        tabs = listOf("背景", "输入框", "侧边栏"),
                        selectedIndex = tab,
                        onSelect = { tab = it },
                        backdrop = null,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 330.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        if (tab == 0) {
                            BackgroundControls(
                                background = background,
                                onPick = { backgroundPicker.launch(arrayOf("image/*")) },
                                onOpacity = { vm.setBackgroundOpacity(it) },
                                onBlur = { vm.setBackgroundBlurRadius(it) },
                                onClear = { vm.clearBackground() },
                            )
                        } else if (tab == 1) {
                            InputBoxControls(
                                inputBox = inputBox,
                                hasBackground = background.path.isNotBlank(),
                                onCustom = { vm.setInputCustom(it) },
                                onOpacity = { vm.setInputOpacity(it) },
                                onBlur = { vm.setInputBlurEnabled(it) },
                                onRadius = { vm.setInputBlurRadius(it) },
                            )
                        } else {
                            SidebarControls(
                                sidebar = sidebar,
                                hasBackground = background.path.isNotBlank(),
                                onCustom = { vm.setSidebarCustom(it) },
                                onOpacity = { vm.setSidebarOpacity(it) },
                                onBlur = { vm.setSidebarBlurEnabled(it) },
                                onRadius = { vm.setSidebarBlurRadius(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackgroundControls(
    background: AppBackgroundConfig,
    onPick: () -> Unit,
    onOpacity: (Float) -> Unit,
    onBlur: (Float) -> Unit,
    onClear: () -> Unit,
) {
    val ds = LocalDsColors.current
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        if (background.path.isBlank()) {
            Text(
                "选一张图片。接下来上面整个首页都会立刻换成你的背景，拖动滑杆时也一直实时显示。",
                fontSize = 12.sp, lineHeight = 18.sp, color = ds.labelSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onPick,
                modifier = Modifier.fillMaxWidth().height(46.dp).padding(top = 2.dp),
                cornerRadius = 12.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("选择背景图片") }
        } else {
            Button(
                onClick = onPick,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                cornerRadius = 12.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("更换背景图片") }
            BackgroundSlider(
                label = "背景蒙版不透明度",
                value = background.opacity,
                valueText = "${(background.opacity * 100).toInt()}%",
            ) { onOpacity(it) }
            BackgroundSlider(
                label = "背景模糊强度",
                value = background.blurRadius,
                valueText = "${background.blurRadius.toInt()}",
                range = 0f..40f,
            ) { onBlur(it) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "数值越高，蒙版越不透明，背景越淡。图片始终自动适应并铺满界面。",
                    modifier = Modifier.weight(1f),
                    fontSize = 11.sp, lineHeight = 16.sp, color = ds.labelTertiary,
                )
                TextButton(onClick = onClear) { Text("移除", color = ds.error) }
            }
        }
    }
}

@Composable
private fun InputBoxControls(
    inputBox: InputBoxConfig,
    hasBackground: Boolean,
    onCustom: (Boolean) -> Unit,
    onOpacity: (Float) -> Unit,
    onBlur: (Boolean) -> Unit,
    onRadius: (Float) -> Unit,
) {
    val ds = LocalDsColors.current
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        BackgroundToggleRow(
            title = "自定义输入框",
            summary = "默认保持原样。开启后，输入框只铺一层半透明颜色；磨砂使用与首页连续的真实背景。",
            checked = inputBox.custom,
            onCheckedChange = onCustom,
        )
        if (inputBox.custom) {
            BackgroundSlider(
                label = "输入框不透明度",
                value = inputBox.opacity,
                valueText = "${(inputBox.opacity * 100).toInt()}%",
            ) { onOpacity(it) }
            BackgroundToggleRow(
                title = "磨砂效果",
                summary = if (hasBackground) "使用与首页连续的真实背景做输入框模糊，不是另贴一张图。"
                else "当前没有聊天背景，选择背景后模糊效果可见。",
                checked = inputBox.blurEnabled,
                onCheckedChange = onBlur,
            )
            if (inputBox.blurEnabled) {
                BackgroundSlider(
                    label = "模糊强度",
                    value = inputBox.blurRadius,
                    valueText = "${inputBox.blurRadius.toInt()}",
                    range = 0f..40f,
                ) { onRadius(it) }
            }
        }
    }
}

@Composable
private fun SidebarControls(
    sidebar: SidebarConfig,
    hasBackground: Boolean,
    onCustom: (Boolean) -> Unit,
    onOpacity: (Float) -> Unit,
    onBlur: (Boolean) -> Unit,
    onRadius: (Float) -> Unit,
) {
    val ds = LocalDsColors.current
    Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
        BackgroundToggleRow(
            title = "自定义侧边栏",
            summary = "默认保持原有主题底色；开启后可用半透明底色 + 磨砂背景。切到这一页时，上方预览就是真实的侧边栏。",
            checked = sidebar.custom,
            onCheckedChange = onCustom,
        )
        if (sidebar.custom) {
            BackgroundSlider(
                label = "侧边栏不透明度",
                value = sidebar.opacity,
                valueText = "${(sidebar.opacity * 100).toInt()}%",
            ) { onOpacity(it) }
            BackgroundToggleRow(
                title = "磨砂效果",
                summary = if (hasBackground) "对侧边栏背后的同一张聊天背景做模糊，边缘与首页连续。"
                else "当前没有聊天背景；只有半透明底色可见，设置背景后会显示磨砂。",
                checked = sidebar.blurEnabled,
                onCheckedChange = onBlur,
            )
            if (sidebar.blurEnabled) {
                BackgroundSlider(
                    label = "模糊强度",
                    value = sidebar.blurRadius,
                    valueText = "${sidebar.blurRadius.toInt()}",
                    range = 0f..40f,
                ) { onRadius(it) }
            }
        }
    }
}

@Composable
private fun BackgroundToggleRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val ds = LocalDsColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = ds.labelPrimary)
            Spacer(Modifier.height(2.dp))
            Text(summary, fontSize = 11.sp, lineHeight = 16.sp, color = ds.labelSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun BackgroundSlider(
    label: String,
    value: Float,
    valueText: String,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit,
) {
    val ds = LocalDsColors.current
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 13.sp, color = ds.labelPrimary, modifier = Modifier.weight(1f))
            Text(valueText, fontSize = 12.sp, color = ds.labelSecondary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
