package com.dschat.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dschat.app.R
import com.dschat.app.ui.theme.AppFonts
import com.dschat.app.ui.theme.LocalDsColors
import com.dschat.app.ui.theme.ThemeAccents
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Mic
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.Tune
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/** 可复用字体选择控件：系统默认 / MiSans（无可用的 MiSans 时一键下载）。 */
@Composable
fun FontChoiceControl(
    fontChoice: String,
    miSansAvailable: Boolean,
    miSansSystem: Boolean,
    miSansDownloaded: Boolean,
    downloading: Boolean,
    progress: Float,
    error: String?,
    onSystem: () -> Unit,
    onMiSans: () -> Unit,
    onDownload: () -> Unit,
) {
    val ds = LocalDsColors.current
    val selectedColor = MiuixTheme.colorScheme.tertiaryContainer
    val normalColor = MiuixTheme.colorScheme.surfaceContainer
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            onClick = onSystem,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = if (fontChoice == "system") selectedColor else normalColor,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "系统默认",
                    fontSize = 15.sp,
                    color = if (fontChoice == "system") MiuixTheme.colorScheme.primary else ds.labelPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text("使用设备自带字体", fontSize = 11.sp, lineHeight = 16.sp, color = ds.labelTertiary, textAlign = TextAlign.Center)
            }
        }
        Surface(
            onClick = { if (miSansAvailable) onMiSans() else onDownload() },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = if (fontChoice == "misans") selectedColor else normalColor,
            border = if (fontChoice == "misans") BorderStroke(1.dp, MiuixTheme.colorScheme.primary.copy(alpha = 0.6f)) else null,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "MiSans",
                    fontSize = 15.sp,
                    color = if (fontChoice == "misans") MiuixTheme.colorScheme.primary else ds.labelPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        downloading -> "正在下载 ${(progress * 100).toInt()}%"
                        miSansAvailable && miSansDownloaded -> "已下载 · 点击选择"
                        miSansAvailable -> "系统已安装 · 点击选择"
                        else -> "一键下载（约 8 MB）"
                    },
                    fontSize = 11.sp, lineHeight = 16.sp,
                    color = if (downloading) MiuixTheme.colorScheme.primary else ds.labelTertiary,
                    textAlign = TextAlign.Center,
                )
                if (downloading) {
                    Spacer(Modifier.height(7.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth().height(3.dp)
                            .background(MiuixTheme.colorScheme.secondaryContainer, RoundedCornerShape(99.dp)),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(progress.coerceIn(0.02f, 1f)).height(3.dp)
                                .background(MiuixTheme.colorScheme.primary, RoundedCornerShape(99.dp)),
                        )
                    }
                }
            }
        }
    }
    if (!error.isNullOrBlank()) {
        Text(error, fontSize = 12.sp, lineHeight = 18.sp, color = ds.error, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
    }
}

private val iconPreviewCopy = mapOf(
    "0" to "蓝发小鲸鱼，头顶「3rd.」气泡",
    "1" to "橙发花饰，捧着书的少女",
    "2" to "白兔耳 + 橙黑发饰，抱小兔",
    "3" to "珊瑚粉短发，白贝雷帽配粉结",
    "4" to "蓝紫猫耳，举着「基米」小牌",
    "5" to "金色双马尾，黑色小礼服",
    "6" to "银发小龙角，白裙礼服",
    "7" to "棕发红围巾，暖呼呼的日常",
    "8" to "奶白猫耳卷发，蓝色蝴蝶结",
    "9" to "银发红簪，小铃铛点缀",
    "old" to "最初的蓝鲸女仆 + 「3rd.」标识",
)

/** 首屏图标预览：与官网一致的两行反向无缝滚动，一行向左、一行向右。 */
@Composable
private fun IconPreviewMarquee(iconChoice: String) {
    val byId = AppIconManager.options.associateBy { it.id }
    val firstRow = listOf("0", "2", "4", "6", "8", "old").mapNotNull { byId[it] }
    val secondRow = listOf("1", "3", "5", "7", "9").mapNotNull { byId[it] }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconMarqueeRow(firstRow, iconChoice, durationMillis = 26000, leftward = true)
        IconMarqueeRow(secondRow, iconChoice, durationMillis = 22000, leftward = false)
    }
}

@Composable
private fun IconMarqueeRow(
    entries: List<AppIconOption>,
    iconChoice: String,
    durationMillis: Int,
    leftward: Boolean,
) {
    val cardWidth = 152.dp
    val gap = 8.dp
    val density = LocalDensity.current
    // 一组 = n 张卡 + n 个间距（末尾也留一个，供第二组无缝接上）。
    val shiftPx = with(density) { (cardWidth * entries.size + gap * entries.size).toPx() }
    // graphicsLayer 的图层只有节点自身大小；轨道必须显式给足两组的宽度，
    // 否则滚到第一屏宽度之后就会露出空白。
    val trackWidth = cardWidth * (entries.size * 2) + gap * (entries.size * 2 - 1)
    val transition = rememberInfiniteTransition(label = "icon-marquee-$leftward")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "icon-marquee-progress-$leftward",
    )
    Box(modifier = Modifier.fillMaxWidth().clipToBounds()) {
        Row(
            modifier = Modifier
                // 必须用 requiredWidth：普通 width 会被父级 411dp 的约束压回去，
                // 图层就只剩一屏宽，走完一屏后整行会消失。requiredWidth 才让两条轨道完整被合成。
                .requiredWidth(trackWidth)
                .graphicsLayer {
                    // 左滚：随进度向左移一整组；右滚：从 -1 组回到 0，画面等效向右移。
                    translationX = if (leftward) -progress * shiftPx else -(1f - progress) * shiftPx
                },
            horizontalArrangement = Arrangement.spacedBy(gap),
        ) {
            repeat(2) { copy ->
                entries.forEach { option ->
                    IconPreviewCard(
                        option = option,
                        description = iconPreviewCopy[option.id].orEmpty(),
                        current = option.id == iconChoice,
                        width = cardWidth,
                        duplicate = copy == 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun IconPreviewCard(
    option: AppIconOption,
    description: String,
    current: Boolean,
    width: Dp,
    duplicate: Boolean,
) {
    val ds = LocalDsColors.current
    Surface(
        modifier = Modifier.width(width),
        shape = RoundedCornerShape(16.dp),
        color = MiuixTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(option.res),
                contentDescription = if (duplicate) null else "${option.name}桌面图标",
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        option.name,
                        modifier = Modifier.weight(1f),
                        fontSize = 11.5.sp, lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ds.labelPrimary,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (current) {
                        Text(
                            "当前",
                            fontSize = 8.sp, lineHeight = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    description,
                    fontSize = 9.sp, lineHeight = 12.sp,
                    color = ds.labelTertiary,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 首次启动（新旧用户）都在第一屏选择主题色和字体，立即预览。整屏内容居中。 */
@Composable
fun AppearanceIntroScreen(vm: ChatViewModel, showAction: Boolean = true, onContinue: () -> Unit) {
    val ds = LocalDsColors.current
    val themeColor by vm.themeColor.collectAsState()
    val iconChoice by vm.iconChoice.collectAsState()
    val fontChoice by vm.fontChoice.collectAsState()
    val fontRevision by vm.fontRevision.collectAsState()
    val downloading by vm.fontDownloading.collectAsState()
    val progress by vm.fontProgress.collectAsState()
    val fontError by vm.fontError.collectAsState()
    val miSansSystem = remember(fontRevision) { AppFonts.hasSystemMiSans() }
    val miSansDownloaded = remember(fontRevision) { AppFonts.hasDownloadedMiSans() }
    Surface(modifier = Modifier.fillMaxWidth(), color = MiuixTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(6.dp))
            Text(
                "DeepSeek(3rd)",
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
                color = MiuixTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "先选一个喜欢的风格",
                fontSize = 27.sp,
                lineHeight = 35.sp,
                fontWeight = FontWeight.Normal,
                color = ds.labelPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "主题色、字体与图标都可以随时在「设置 → 外观与个性化」中更改；浅色、深色、纯黑或跟随系统也随你切换。",
                fontSize = 13.5.sp, lineHeight = 20.sp, color = ds.labelSecondary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MiuixTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("主题颜色", fontSize = 15.sp, color = ds.labelPrimary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(11.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ThemeAccents.all.forEach { accent ->
                            val selected = accent.id == themeColor
                            val swatch = if (ds.isDark) accent.dark else accent.light
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    onClick = { vm.setThemeColor(accent.id) },
                                    modifier = Modifier.size(38.dp),
                                    shape = CircleShape,
                                    color = swatch,
                                    border = if (selected) BorderStroke(2.dp, ds.labelPrimary) else null,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (selected) Symbol(MiuixIcons.Symbol.Ok, "当前主题颜色", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(accent.label, fontSize = 11.sp, color = if (selected) MiuixTheme.colorScheme.primary else ds.labelSecondary, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("字体", fontSize = 15.sp, color = ds.labelPrimary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(9.dp))
                    FontChoiceControl(
                        fontChoice = fontChoice,
                        miSansAvailable = miSansSystem || miSansDownloaded,
                        miSansSystem = miSansSystem,
                        miSansDownloaded = miSansDownloaded,
                        downloading = downloading,
                        progress = progress,
                        error = fontError,
                        onSystem = { vm.setFontChoice("system") },
                        onMiSans = { vm.setFontChoice("misans") },
                        onDownload = { vm.downloadMiSans() },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "选择 MiSans 时，如果系统没有该字体，将下载约 8 MB 的 MiSans-Regular 到本机。",
                        fontSize = 11.sp, lineHeight = 17.sp, color = ds.labelTertiary, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            // 首屏只展示全部内置图标，不能点选；图标选择统一放到完成初始设置后的设置里。
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MiuixTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("应用图标预览", fontSize = 15.sp, color = ds.labelPrimary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "完成初始设置后，可在「设置 → 外观与个性化」中随时更换桌面图标。",
                        fontSize = 11.sp, lineHeight = 16.sp, color = ds.labelTertiary, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    AppIconManager.options.firstOrNull { it.id == iconChoice }?.let { current ->
                        Text(
                            "当前使用：${current.name} · 共 11 款",
                            fontSize = 10.sp, lineHeight = 14.sp,
                            color = MiuixTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    IconPreviewMarquee(iconChoice)
                }
            }
            Spacer(Modifier.height(10.dp))
            if (showAction) {
                Button(
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    cornerRadius = 12.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) { Text("继续") }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** 升级用户：现在可添加其他模型服务商；新用户：说明服务商可随时添加。 */
@Composable
fun ProviderIntroScreen(
    isNewUser: Boolean,
    showAction: Boolean = true,
    onAdd: () -> Unit,
    onSkip: () -> Unit,
) {
    val ds = LocalDsColors.current
    Surface(modifier = Modifier.fillMaxWidth(), color = MiuixTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(18.dp))
            Text(
                if (isNewUser) "模型服务商可以随时添加" else "现在支持添加其他供应商了",
                fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Normal,
                color = ds.labelPrimary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MiuixTheme.colorScheme.surfaceContainer,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("除 DeepSeek 外，还支持", fontSize = 13.sp, color = ds.labelTertiary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text("Xiaomi MiMo · OpenRouter\nVercel AI Gateway · OpenCode Go\nOpenCode Zen · Command Code\n自定义 OpenAI Responses API", fontSize = 15.sp, lineHeight = 24.sp, color = ds.labelPrimary, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                if (isNewUser) {
                    "你已选好首选模型服务商。以后也可以添加其他服务商的 Key，并在聊天页底部的模型按钮里随时切换。"
                } else {
                    "你可以继续使用 DeepSeek，也可以添加其他服务商的 Key。切换服务商后，聊天请求会直接发送给所选服务商。"
                },
                fontSize = 14.sp, lineHeight = 22.sp, color = ds.labelSecondary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "DeepSeek API Key 仍为必填：不论使用哪家模型，都可以用 DeepSeek 联网搜索、语音输入与朗读；使用其他模型进行 DeepSeek 联网搜索时无需收取 DeepSeek API 费用。",
                fontSize = 12.sp, lineHeight = 19.sp, color = ds.labelTertiary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            if (showAction) {
                Button(
                    onClick = onAdd,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    cornerRadius = 12.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) { Text(if (isNewUser) "添加其他供应商" else "去添加其他供应商") }
                Spacer(Modifier.height(8.dp))
            }
            TextButton(onClick = onSkip) { Text(if (isNewUser) "先直接使用" else "暂时跳过") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 新功能导览：告诉用户思考等级与模型切换已移到输入框旁的 Tune 图标内。 */
@Composable
fun FeatureTourScreen(onDone: () -> Unit, showAction: Boolean = true) {
    val ds = LocalDsColors.current
    Surface(modifier = Modifier.fillMaxWidth(), color = MiuixTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(18.dp))
            Text("模型和思考，都在这里", fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Normal, color = ds.labelPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("输入框旁的「模型与思考」按钮是新的入口", fontSize = 14.sp, lineHeight = 21.sp, color = ds.labelSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MiuixTheme.colorScheme.surfaceContainer,
            ) {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                        color = MiuixTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Symbol(MiuixIcons.Symbol.Add, "添加附件", tint = ds.labelTertiary, modifier = Modifier.size(23.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Surface(modifier = Modifier.size(48.dp), shape = CircleShape, color = MiuixTheme.colorScheme.primary) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Symbol(MiuixIcons.Symbol.Tune, "模型与思考", tint = MiuixTheme.colorScheme.onPrimary, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text("模型与思考", fontSize = 12.sp, color = MiuixTheme.colorScheme.primary)
                            }
                            Symbol(MiuixIcons.Symbol.Mic, "语音输入", tint = ds.labelTertiary, modifier = Modifier.size(23.dp))
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "点击这个图标，可以：\n切换模型 · 切换模型服务商 · 调整思考等级\n\n思考等级已收进这个面板，不再占用首页输入框上方的位置。",
                        fontSize = 14.sp, lineHeight = 22.sp, color = ds.labelSecondary, textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            if (showAction) {
                Button(
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    cornerRadius = 12.dp,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                ) { Text("知道了，开始使用") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 首次启动步骤。ordinal 用于判断页面切换方向，progress 用于显示六步进度。 */
enum class OnboardingStep(val label: String, val progress: Int) {
    APPEARANCE("风格", 1),
    API_KEY("API Key", 2),
    IMPORT("导入对话", 3),
    PROVIDER_INTRO("服务商", 4),
    ADD_PROVIDER("添加服务商", 4),
    FEATURE_TOUR("新功能", 5),
    FEEDBACK_TIP("问题反馈", 6),
}

/** 悬浮在首次启动流程右上角的步骤提示，给每个“下一步”一个可见的落点。 */
@Composable
fun OnboardingProgress(step: OnboardingStep, modifier: Modifier = Modifier) {
    val ds = LocalDsColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MiuixTheme.colorScheme.tertiaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                step.progress.toString().padStart(2, '0') + " / 06",
                fontSize = 10.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                step.label,
                fontSize = 10.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ds.labelSecondary,
            )
        }
    }
}

/**
 * API Key 与导入这类自带表单状态的步骤，把主按钮的文案/可用性/动作回传给统一的
 * OnboardingActionDock。这样首次启动从头到尾只有一颗会“接力”的主按钮。
 */
class OnboardingActionHandle(initialLabel: String, initialEnabled: Boolean) {
    var label by mutableStateOf(initialLabel)
    var enabled by mutableStateOf(initialEnabled)
    var onClick: () -> Unit = {}

    fun update(label: String, enabled: Boolean, onClick: () -> Unit) {
        if (this.label != label) this.label = label
        if (this.enabled != enabled) this.enabled = enabled
        this.onClick = onClick
    }
}

/**
 * 首次启动唯一的固定主按钮。
 * 点击后：按钮底色先保持，旧文案淡出；页面内容上浮、模糊消散，新内容从上方散开落入；
 * 按钮随即轻轻下沉到新内容下方，新文案随后淡入。步骤只切换内容，按钮不会重新创建。
 */
@Composable
fun OnboardingActionDock(
    step: OnboardingStep,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    var shownStep by remember { mutableStateOf(step) }
    var shownEnabled by remember { mutableStateOf(enabled) }
    val transitioning = step != shownStep
    val liveEnabled = if (transitioning) shownEnabled else enabled

    LaunchedEffect(step, enabled) {
        if (step != shownStep) {
            // 先让旧文案淡出、旧内容退场；期间按钮保留旧的底色与可用状态。
            delay(480)
            shownEnabled = enabled
            shownStep = step
        } else {
            shownEnabled = enabled
        }
    }

    val baseColors = ButtonDefaults.buttonColorsPrimary()
    val bg by animateColorAsState(
        targetValue = if (liveEnabled) baseColors.color else baseColors.disabledColor,
        animationSpec = tween(600),
        label = "onboarding-action-bg",
    )
    val fg by animateColorAsState(
        targetValue = if (liveEnabled) baseColors.contentColor else baseColors.disabledContentColor,
        animationSpec = tween(600),
        label = "onboarding-action-fg",
    )
    val colors = baseColors.copy(
        color = bg,
        disabledColor = bg,
        contentColor = fg,
        disabledContentColor = fg,
    )
    // 点击时按钮先微微上提，等新内容落位后再下沉到新内容下方。
    val dockLift by animateFloatAsState(
        targetValue = if (transitioning) -8f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "onboarding-action-lift",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp)
            .graphicsLayer { translationY = dockLift.dp.toPx() },
    ) {
        Button(
            onClick = { if (!transitioning && enabled) onClick() },
            enabled = liveEnabled && !transitioning,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            cornerRadius = 12.dp,
            colors = colors,
        ) {
            AnimatedContent(
                targetState = label,
                contentAlignment = Alignment.Center,
                transitionSpec = {
                    fadeIn(animationSpec = tween(600, delayMillis = 350)) togetherWith
                        fadeOut(animationSpec = tween(600))
                },
                label = "onboarding-action-label",
            ) { text ->
                Text(text, style = MiuixTheme.textStyles.button)
            }
        }
    }
}

/**
 * 真正首次启动时的开场：先让 Logo 从模糊中淡入，再带出 DeepSeek(3rd) 字样；
 * 两者非线性上移的同时，第一屏内容从屏幕下方接续升起，落位后交还普通向导界面。
 * 每一段主运动 600ms，淡入淡出时间略短，避免僵硬。
 */
@Composable
fun OnboardingOpeningGate(
    enabled: Boolean,
    onFinished: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content()
        return
    }
    val ds = LocalDsColors.current
    val accent = MiuixTheme.colorScheme.primary
    val reveal = remember { Animatable(0f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoBlur = remember { Animatable(22f) }
    val logoScale = remember { Animatable(0.84f) }
    val wordAlpha = remember { Animatable(0f) }
    val wordOffset = remember { Animatable(18f) }
    val brandRise = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Logo：模糊淡入 + 从略小放大到 1。
        coroutineScope {
            launch { logoAlpha.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
            launch { logoBlur.animateTo(0f, tween(600, easing = FastOutSlowInEasing)) }
            launch { logoScale.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        }
        delay(260)
        // 文字：Logo 基本清晰后从下方 18dp 接上。
        coroutineScope {
            launch { wordAlpha.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
            launch { wordOffset.animateTo(0f, tween(600, easing = FastOutSlowInEasing)) }
        }
        delay(280)
        // 品牌上移与内容从下方升起同拍开始（600ms）；旧品牌在上移中淡出。
        coroutineScope {
            launch { reveal.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
            launch { brandRise.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        }
        delay(80)
        onFinished()
    }

    Box(modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface)) {
        // 第一屏真实内容：先藏在屏幕底部外，再非线性托上来。
        Box(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = reveal.value
                translationY = (1f - reveal.value) * 340.dp.toPx()
                scaleX = 0.95f + 0.05f * reveal.value
                scaleY = 0.95f + 0.05f * reveal.value
            },
        ) { content() }

        // 开场品牌层，覆盖在内容上方；在转入第一屏前消失。
        Box(
            modifier = Modifier.fillMaxSize()
                .pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent() } } },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.graphicsLayer {
                    translationY = -brandRise.value * 320.dp.toPx()
                    alpha = 1f - brandRise.value
                    val s = 1f - 0.28f * brandRise.value
                    scaleX = s
                    scaleY = s
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier.size(210.dp).background(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.07f), Color.Transparent),
                            ),
                            shape = CircleShape,
                        ),
                    )
                    Image(
                        painter = painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(122.dp).graphicsLayer {
                            alpha = logoAlpha.value
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            renderEffect = if (logoBlur.value > 0.15f) {
                                BlurEffect(logoBlur.value.dp.toPx(), logoBlur.value.dp.toPx(), TileMode.Clamp)
                            } else null
                        },
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "DeepSeek(3rd)",
                    modifier = Modifier.graphicsLayer {
                        alpha = wordAlpha.value
                        translationY = wordOffset.value.dp.toPx()
                    },
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                    color = ds.labelPrimary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
