package com.dschat.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dschat.app.ui.theme.LocalDsColors
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 外观与个性化：桌面图标、首页问候标识，以及进入整页聊天首页预览的入口。
 * 背景和输入框的调节不再放在这种小卡片里，而是放到 [ChatBackgroundSettingsScreen]。
 */
@Composable
fun AppearanceSettingsScreen(vm: ChatViewModel, onBack: () -> Unit) {
    val ds = LocalDsColors.current
    val context = LocalContext.current
    val greetingLogo by vm.greetingLogo.collectAsState()
    val iconChoice by vm.iconChoice.collectAsState()
    var showChatBackground by remember { mutableStateOf(false) }
    var backPreview by remember { mutableStateOf(0f) }
    val scrollBehavior = MiuixScrollBehavior()
    val topBarCollapsed by remember(scrollBehavior) {
        derivedStateOf { scrollBehavior.state.collapsedFraction >= 0.34f }
    }
    val titleMargin = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)

    if (showChatBackground) {
        ChatBackgroundSettingsScreen(vm, onBack = { showChatBackground = false })
        return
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
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            // 同上：阻断指针命中下层设置/聊天页。
            .pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent() } } },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassTopAppBar(
                title = "外观与个性化",
                largeTitle = "外观与个性化",
                isContentScrolled = topBarCollapsed,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    Box(Modifier.padding(start = 4.dp)) {
                        GlassIconButton(onClick = onBack) {
                            Symbol(MiuixIcons.Symbol.Back, "返回", tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                        }
                    }
                },
            )
            Column(
                modifier = Modifier.fillMaxSize().navigationBarsPadding()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            ) {
                Text(
                    "这些外观设置只影响你的本机界面，随时可以恢复默认。",
                    fontSize = 12.sp, lineHeight = 18.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                )

                SmallTitle(text = "桌面图标", insideMargin = titleMargin)
                AppearanceCard {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        AppIconManager.options.chunked(4).forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                line.forEach { option ->
                                    val selected = iconChoice == option.id
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Surface(
                                            onClick = {
                                                vm.setIconChoice(option.id)
                                                AppIconManager.apply(context, option.id)
                                            },
                                            modifier = Modifier.size(64.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (selected) MiuixTheme.colorScheme.tertiaryContainer
                                            else MiuixTheme.colorScheme.surface,
                                        ) {
                                            Image(
                                                painter = painterResource(option.res),
                                                contentDescription = option.name,
                                                modifier = Modifier.fillMaxSize().padding(4.dp).clip(RoundedCornerShape(13.dp)),
                                                contentScale = ContentScale.Crop,
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            option.name,
                                            fontSize = 11.sp, lineHeight = 15.sp,
                                            color = if (selected) MiuixTheme.colorScheme.primary else ds.labelSecondary,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }
                                }
                                repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        Text(
                            "点选后图标稍后更新。自绘图标欢迎投稿：可在设置页「问题反馈」联系我，或通过我的个人主页上的任意联系方式投稿；入选会写入贡献名单（以后单开一页）。",
                            fontSize = 11.sp, lineHeight = 17.sp, color = ds.labelTertiary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                SmallTitle(text = "聊天背景与输入框", insideMargin = titleMargin)
                AppearanceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { showChatBackground = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("调整聊天页面界面样式", fontSize = 15.sp, color = ds.labelPrimary)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "整页模拟首页：背景蒙版、输入框与侧边栏的透明/磨砂都边调边看。",
                                fontSize = 12.sp, lineHeight = 17.sp, color = ds.labelSecondary,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Symbol(MiuixIcons.Symbol.ChevronForward, null, tint = ds.labelTertiary, modifier = Modifier.size(20.dp))
                    }
                }

                SmallTitle(text = "首页问候", insideMargin = titleMargin)
                AppearanceCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { vm.setGreetingLogo(!greetingLogo) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "显示模型标识",
                            fontSize = 15.sp, color = ds.labelPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = greetingLogo,
                            onCheckedChange = { vm.setGreetingLogo(it) },
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun AppearanceCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        insideMargin = PaddingValues(0.dp),
    ) { Column(content = content) }
}

@Composable
private fun AppearanceToggleRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val ds = LocalDsColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Normal, color = ds.labelPrimary)
            Spacer(Modifier.height(2.dp))
            Text(summary, fontSize = 12.sp, lineHeight = 17.sp, color = ds.labelSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
