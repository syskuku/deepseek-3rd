package com.dschat.app.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
            Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                Text(
                    "系统默认",
                    fontSize = 15.sp,
                    color = if (fontChoice == "system") MiuixTheme.colorScheme.primary else ds.labelPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text("使用设备自带字体", fontSize = 11.sp, lineHeight = 16.sp, color = ds.labelTertiary)
            }
        }
        Surface(
            onClick = { if (miSansAvailable) onMiSans() else onDownload() },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = if (fontChoice == "misans") selectedColor else normalColor,
            border = if (fontChoice == "misans") BorderStroke(1.dp, MiuixTheme.colorScheme.primary.copy(alpha = 0.6f)) else null,
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                Text(
                    "MiSans",
                    fontSize = 15.sp,
                    color = if (fontChoice == "misans") MiuixTheme.colorScheme.primary else ds.labelPrimary,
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
        Text(error, fontSize = 12.sp, lineHeight = 18.sp, color = ds.error, modifier = Modifier.padding(top = 6.dp))
    }
}

/** 首次启动（新旧用户）都在第一屏选择主题色和字体，立即预览。 */
@Composable
fun AppearanceIntroScreen(vm: ChatViewModel, onContinue: () -> Unit) {
    val ds = LocalDsColors.current
    val themeColor by vm.themeColor.collectAsState()
    val fontChoice by vm.fontChoice.collectAsState()
    val fontRevision by vm.fontRevision.collectAsState()
    val downloading by vm.fontDownloading.collectAsState()
    val progress by vm.fontProgress.collectAsState()
    val fontError by vm.fontError.collectAsState()
    val miSansSystem = remember(fontRevision) { AppFonts.hasSystemMiSans() }
    val miSansDownloaded = remember(fontRevision) { AppFonts.hasDownloadedMiSans() }
    Surface(modifier = Modifier.fillMaxSize(), color = MiuixTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(22.dp))
            Text("先选一个喜欢的风格", fontSize = 26.sp, lineHeight = 34.sp, fontWeight = FontWeight.Normal, color = ds.labelPrimary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "主题色、字体与图标都可以随时在「设置 → 外观与个性化」中更改；浅色、深色、纯黑或跟随系统也随你切换。",
                fontSize = 14.sp, lineHeight = 21.sp, color = ds.labelSecondary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(26.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MiuixTheme.colorScheme.surfaceContainer,
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        Text("主题颜色", fontSize = 15.sp, color = ds.labelPrimary, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ThemeAccents.all.forEach { accent ->
                            val selected = accent.id == themeColor
                            val swatch = if (ds.isDark) accent.dark else accent.light
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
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
                                Text(accent.label, fontSize = 11.sp, color = if (selected) MiuixTheme.colorScheme.primary else ds.labelSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Text("字体", fontSize = 15.sp, color = ds.labelPrimary)
                    Spacer(Modifier.height(10.dp))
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
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "选择 MiSans 时，如果系统没有该字体，将下载约 8 MB 的 MiSans-Regular 到本机。",
                        fontSize = 11.sp, lineHeight = 17.sp, color = ds.labelTertiary,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            // 首屏只展示全部内置图标，不能点选；点击在 Android 上会重启任务，
            // 图标选择统一放到完成初始设置后的「设置 → 外观与个性化」中。
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MiuixTheme.colorScheme.surfaceContainer,
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
                    Text("应用图标预览", fontSize = 15.sp, color = ds.labelPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "完成初始设置后，可在「设置 → 外观与个性化」中随时更换桌面图标。",
                        fontSize = 11.sp, lineHeight = 16.sp, color = ds.labelTertiary,
                    )
                    Spacer(Modifier.height(10.dp))
                    AppIconManager.options.chunked(6).forEach { line ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            line.forEach { option ->
                                Column(
                                    Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Image(
                                        painter = painterResource(option.res),
                                        contentDescription = option.name,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)),
                                        contentScale = ContentScale.Crop,
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        option.name,
                                        fontSize = 10.sp, lineHeight = 13.sp,
                                        color = ds.labelSecondary,
                                        textAlign = TextAlign.Center, maxLines = 1,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                            repeat(6 - line.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                cornerRadius = 12.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("继续") }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** 升级用户：现在可添加其他模型服务商；新用户：说明服务商可随时添加。 */
@Composable
fun ProviderIntroScreen(isNewUser: Boolean, onAdd: () -> Unit, onSkip: () -> Unit) {
    val ds = LocalDsColors.current
    Surface(modifier = Modifier.fillMaxSize(), color = MiuixTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(28.dp))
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
                Column(Modifier.padding(18.dp)) {
                    Text("除 DeepSeek 外，还支持", fontSize = 13.sp, color = ds.labelTertiary)
                    Spacer(Modifier.height(8.dp))
                    Text("Xiaomi MiMo · OpenRouter\nVercel AI Gateway · OpenCode Go\nOpenCode Zen · Command Code\n自定义 OpenAI Responses API", fontSize = 15.sp, lineHeight = 24.sp, color = ds.labelPrimary)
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
            Button(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                cornerRadius = 12.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text(if (isNewUser) "添加其他供应商" else "去添加其他供应商") }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onSkip) { Text(if (isNewUser) "先直接使用" else "暂时跳过") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 新功能导览：告诉用户思考等级与模型切换已移到输入框旁的 Tune 图标内。 */
@Composable
fun FeatureTourScreen(onDone: () -> Unit) {
    val ds = LocalDsColors.current
    Surface(modifier = Modifier.fillMaxSize(), color = MiuixTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(20.dp))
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
            Button(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                cornerRadius = 12.dp,
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) { Text("知道了，开始使用") }
            Spacer(Modifier.height(24.dp))
        }
    }
}
