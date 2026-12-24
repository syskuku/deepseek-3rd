package com.dschat.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.state.ToggleableState
import com.dschat.app.data.HistoryArchive
import com.dschat.app.ui.theme.AppFonts
import com.dschat.app.ui.theme.LocalDsColors
import com.dschat.app.ui.theme.ThemeAccents
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponentColors
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.menu.OverlayDropdownMenu
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Email
import top.yukonga.miuix.kmp.icon.symbol.File
import top.yukonga.miuix.kmp.icon.symbol.Link
import top.yukonga.miuix.kmp.icon.symbol.Lock
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.icon.symbol.UploadCloud
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置页，对照原版 SettingsDialog 的「通用设置 / 数据管理」分区，
 * 并按 MIT 许可与原版 README 的分发要求增加「关于与开源许可」。
 */
@Composable
fun SettingsScreen(vm: ChatViewModel, onBack: () -> Unit) {
    val ds = LocalDsColors.current
    val settingsBackdrop = rememberLayerBackdrop()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val theme by vm.theme.collectAsState()
    val themeColor by vm.themeColor.collectAsState()
    val fontChoice by vm.fontChoice.collectAsState()
    val fontRevision by vm.fontRevision.collectAsState()
    val fontDownloading by vm.fontDownloading.collectAsState()
    val fontProgress by vm.fontProgress.collectAsState()
    val fontError by vm.fontError.collectAsState()
    val busy by vm.busy.collectAsState()
    val currentProvider by vm.provider.collectAsState()
    val customBaseUrl by vm.customBaseUrl.collectAsState()

    var showApiKeyEdit by remember { mutableStateOf(false) }
    var showAppearance by remember { mutableStateOf(false) }
    var showLicense by remember { mutableStateOf(false) }
    var showMiuixLicense by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showDeleteAll by remember { mutableStateOf(false) }
    var showLinkImport by remember { mutableStateOf(false) }
    var linkUrl by remember { mutableStateOf("") }
    var showFeedbackPicker by remember { mutableStateOf(false) }
    var selectedFeedbackIds by remember { mutableStateOf(setOf<String>()) }
    val feedbackSessions by vm.sessions.collectAsState()
    var logRefresh by remember { mutableStateOf(0) }
    var backPreview by remember { mutableStateOf(0f) }

    // 设置页是从聊天页进入的子页面，系统返回键应先回到聊天而不是退出 App。
    AppPredictiveBack(enabled = !showApiKeyEdit && !showAppearance, onProgress = { backPreview = it }, onBack = onBack)
    // 弹窗打开时优先关闭弹窗，而不是连同设置页一起退出。
    AppPredictiveBack(
        enabled = pendingImportUri != null || showLinkImport || showFeedbackPicker || showDeleteAll || showLicense || showMiuixLicense,
        onProgress = { backPreview = it },
    ) {
        when {
            pendingImportUri != null -> pendingImportUri = null
            showLinkImport -> showLinkImport = false
            showFeedbackPicker -> showFeedbackPicker = false
            showDeleteAll -> showDeleteAll = false
            showLicense -> showLicense = false
            showMiuixLicense -> showMiuixLicense = false
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImportUri = uri
    }
    val singleJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val id = context.contentResolver.openInputStream(uri)?.use { vm.importSessionJson { it } }
                    vm.toast("已导入单个对话")
                    if (id != null) vm.openSession(id)
                } catch (e: Exception) {
                    vm.toast("导入失败：${e.message ?: "不是有效的对话 JSON"}")
                }
            }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out -> vm.exportArchive(out) }
                    vm.toast("导出成功")
                } catch (e: Exception) {
                    vm.toast("导出失败：${e.message ?: "未知错误"}")
                }
            }
        }
    }
    val logLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    com.dschat.app.util.FeedbackHelper.exportLog(context, uri)
                    vm.toast("日志已导出")
                } catch (e: Exception) {
                    vm.toast("导出失败：${e.message ?: "未知错误"}")
                }
            }
        }
    }

    val settingsTitleMargin = androidx.compose.foundation.layout.PaddingValues(
        start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp,
    )
    val miSansSystem = remember(fontRevision) { AppFonts.hasSystemMiSans() }
    val miSansDownloaded = remember(fontRevision) { AppFonts.hasDownloadedMiSans() }

    // 设置页完整盖在仍组合的聊天页上；根节点声明指针命中域，避免空白处点击穿透到下层。
    Box(
        modifier = Modifier.fillMaxSize().pointerInput(Unit) {
            awaitPointerEventScope { while (true) { awaitPointerEvent() } }
        },
    ) {
        val settingsScrollBehavior = MiuixScrollBehavior()
        val settingsTopBarCollapsed by remember(settingsScrollBehavior) {
            derivedStateOf { settingsScrollBehavior.state.collapsedFraction >= 0.34f }
        }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val p = backPreview.coerceIn(0f, 1f)
                // 预测性返回：让设置页像前景卡片一样右移缩小，露出下面仍在组合的
                // 聊天界面，这样用户能真正看到“将返回哪里”。
                // 位移/缩放幅度加大：哪怕只拉了一小段，也能明显露出下层聊天页。
                translationX = size.width * 0.42f * p
                scaleX = 1f - 0.10f * p
                scaleY = 1f - 0.10f * p
                alpha = 1f - 0.04f * p
                shape = RoundedCornerShape(20.dp)
                clip = p > 0.001f
            }
            // background 必须放在 graphicsLayer 之后，才会跟前景卡片一起位移/裁切；
            // 放在之前会整屏铺着不透明的灰底，返回目标永远露不出来。
            .background(MiuixTheme.colorScheme.surface)
            .nestedScroll(settingsScrollBehavior.nestedScrollConnection),
    ) {
        GlassTopAppBar(
            title = "设置",
            largeTitle = "设置",
            isContentScrolled = settingsTopBarCollapsed,
            scrollBehavior = settingsScrollBehavior,
            navigationIcon = {
                Box(Modifier.padding(start = 4.dp)) {
                    GlassIconButton(onClick = onBack) {
                        Symbol(MiuixIcons.Symbol.Back, "返回", tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                    }
                }
            },
            actions = {
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 12.dp)) {
                        InfiniteProgressIndicator(size = 16.dp, strokeWidth = 2.dp, color = ds.brand)
                    }
                }
            },
        )

        Column(
            modifier = Modifier.fillMaxSize().layerBackdrop(settingsBackdrop)
                .background(MiuixTheme.colorScheme.surface)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        ) {
            Text(
                    "DeepSeek(3rd) · 版本 0.8.8 · 第三方 Android 移植",
                fontSize = 12.sp, lineHeight = 18.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
            )
            SmallTitle(text = "通用设置", insideMargin = settingsTitleMargin)
            SettingsCard {
                BasicComponent(
                    title = "主题",
                    insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    bottomAction = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            GlassTabRow(
                                // Miuix 官方玻璃标签行；四档等宽胶囊。
                                tabs = listOf("系统", "浅色", "深色", "纯黑"),
                                selectedIndex = when (theme) {
                                    "light" -> 1
                                    "dark" -> 2
                                    "amoled" -> 3
                                    else -> 0
                                },
                                onSelect = { index ->
                                    vm.setTheme(listOf("system", "light", "dark", "amoled")[index])
                                },
                                backdrop = settingsBackdrop,
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp),
                            )
                            Text(
                                "主题颜色",
                                fontSize = 13.sp, fontWeight = FontWeight.Normal,
                                color = ds.labelSecondary,
                                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                            )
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
                                            modifier = Modifier.size(34.dp),
                                            shape = CircleShape,
                                            color = swatch,
                                            border = if (selected) BorderStroke(2.dp, MiuixTheme.colorScheme.onSurface) else null,
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (selected) {
                                                    Symbol(
                                                        MiuixIcons.Symbol.Ok, "当前主题颜色",
                                                        tint = if (ds.isDark) Color(0xFF151515) else Color.White,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            accent.label,
                                            fontSize = 11.sp,
                                            color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    },
                )
                SettingsDivider()
                val miSansAvailable = miSansSystem || miSansDownloaded
                GlassDropdownPreference(
                    onSelectedIndexChange = { index ->
                        if (index == 0) {
                            vm.setFontChoice("system")
                        } else if (miSansAvailable) {
                            vm.setFontChoice("misans")
                        } else {
                            vm.downloadMiSans()
                        }
                    },
                    items = listOf("系统默认字体", "MiSans"),
                    selectedIndex = if (fontChoice == "misans") 1 else 0,
                    title = "字体",
                    summary = when {
                        fontDownloading -> "正在下载 MiSans ${(fontProgress * 100).toInt()}%"
                        fontChoice == "misans" -> "MiSans"
                        else -> "系统默认字体"
                    },
                    backdrop = settingsBackdrop,
                    showValue = false,
                    insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                )
                SettingsDivider()
                SettingRow(
                    title = "外观与个性化",
                    subtitle = "桌面图标、聊天背景、输入框与问候标识",
                    onClick = { showAppearance = true },
                ) {
                    Symbol(MiuixIcons.Symbol.ChevronForward, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
                }
            }
            SmallTitle(text = "朗读", insideMargin = settingsTitleMargin)
            SettingsCard {
                val autoRead by vm.autoRead.collectAsState()
                BasicComponent(
                    title = "自动朗读",
                    summary = "开启后每次回复自动发声",
                    insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    endActions = { Switch(checked = autoRead, onCheckedChange = { vm.setAutoRead(it) }) },
                    onClick = { vm.setAutoRead(!autoRead) },
                )
            }
            SmallTitle(text = "模型服务", insideMargin = settingsTitleMargin)
            SettingsCard {
                SettingRow(
                    title = "API Key 与模型服务商",
                    subtitle = "${currentProvider.label} · DeepSeek Key ${maskKey(vm.currentApiKey())}",
                    onClick = { showApiKeyEdit = true },
                ) {
                    Symbol(MiuixIcons.Symbol.ChevronForward, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
                }
            }

            SmallTitle(text = "数据管理", insideMargin = settingsTitleMargin)
            SettingsCard {
            SettingRow(
                title = "导入历史对话",
                subtitle = "导入历史对话会覆盖全部本地对话和附件，支持 DeepSeek 导出的 ZIP 文件。",
                onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed")) },
            ) {
                Symbol(MiuixIcons.Symbol.UploadCloud, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "从链接导入",
                subtitle = "粘贴 DeepSeek 官方导出链接，自动下载并导入（同样覆盖本地对话）。",
                onClick = { linkUrl = ""; showLinkImport = true },
            ) {
                Symbol(MiuixIcons.Symbol.Link, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "导入单个对话（JSON）",
                subtitle = "导入由「导出为 JSON」生成的单个对话，合并为新对话，不覆盖现有记录。",
                onClick = { singleJsonLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            ) {
                Symbol(MiuixIcons.Symbol.UploadCloud, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "导出所有历史对话",
                subtitle = "包含所有历史对话；不包含 API Key。",
                onClick = { exportLauncher.launch(HistoryArchive.exportFileName()) },
            ) {
                Symbol(MiuixIcons.Symbol.Download, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "删除所有对话",
                subtitle = "删除后，所有对话都将被清空且无法找回",
                titleColor = ds.error,
                onClick = { showDeleteAll = true },
            ) {
                Symbol(MiuixIcons.Symbol.Delete, null, tint = ds.error, modifier = Modifier.size(18.dp))
            }

            }
            SmallTitle(text = "帮助与反馈", insideMargin = settingsTitleMargin)
            SettingsCard {
            SettingRow(
                title = "问题反馈（一键邮件）",
                subtitle = "自动附日志，可勾选问题会话一并发送给维护者",
                onClick = { selectedFeedbackIds = emptySet(); showFeedbackPicker = true },
            ) {
                Symbol(MiuixIcons.Symbol.Email, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "导出日志",
                subtitle = "保存应用日志与设备信息到文件",
                onClick = { logLauncher.launch("deepseek3rd-log.txt") },
            ) {
                Symbol(MiuixIcons.Symbol.File, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "清除已记录日志",
                subtitle = "当前 ${remember(logRefresh) { com.dschat.app.util.AppLog.sizeBytes() / 1024 }} KB（上限2MB，不含API Key）",
                onClick = {
                    com.dschat.app.util.AppLog.clear()
                    logRefresh++
                    vm.toast("日志已清除")
                },
            ) {
                Symbol(MiuixIcons.Symbol.Delete, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }

            }
            SmallTitle(text = "关于与开源许可", insideMargin = settingsTitleMargin)
            SettingsCard {
                SettingRow(title = "DeepSeek(3rd)", subtitle = "版本 0.8.8 · 第三方 Android 移植，非 DeepSeek 官方产品") {}
            SettingRow(
                title = "检查更新",
                subtitle = "优先国内云，GitHub 兜底",
                onClick = { vm.checkUpdate(manual = true) },
            ) {
                Symbol(MiuixIcons.Symbol.ChevronForward, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "贡献者：Syskuku",
                subtitle = "www.imikufans.com",
                onClick = { uriHandler.openUri("https://www.imikufans.com") },
            ) {
                Symbol(MiuixIcons.Symbol.ChevronForward, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "基于 deepseek-ai/chat-demo",
                subtitle = "MIT License · Copyright (c) 2026 DeepSeek",
                onClick = { uriHandler.openUri("https://github.com/deepseek-ai/chat-demo") },
            ) {
                Symbol(MiuixIcons.Symbol.ChevronForward, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "Miuix 组件许可",
                subtitle = "Apache License 2.0 · Copyright 2025 compose-miuix-ui contributors",
                onClick = { showMiuixLicense = true },
            ) {
                Symbol(MiuixIcons.Symbol.ChevronForward, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            SettingRow(
                title = "开源许可",
                subtitle = "MIT 许可证全文与第三方组件许可",
                onClick = { showLicense = true },
            ) {
                Symbol(MiuixIcons.Symbol.ChevronForward, null, tint = ds.labelTertiary, modifier = Modifier.size(18.dp))
            }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "本应用为社区移植作品，与 DeepSeek 官方无关。API Key 仅保存在本机加密存储中；聊天请求直连你选择的模型服务商，不经过任何中转服务器。",
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = ds.labelTertiary,
                modifier = Modifier.padding(vertical = 16.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

        if (showApiKeyEdit) {
            ApiKeyScreen(
                initialDeepSeekKey = vm.currentApiKey(),
                initialProvider = currentProvider,
                initialProviderKey = vm.savedKey(currentProvider),
                initialCustomBaseUrl = customBaseUrl,
                title = "API Key 与模型服务商",
                onVerified = { dsKey, target, providerKey, baseUrl ->
                    vm.verifyAndSaveKeys(dsKey, target, providerKey, baseUrl)
                    showApiKeyEdit = false
                    vm.toast(
                        if (target == com.dschat.app.data.AiProvider.DEEPSEEK) "DeepSeek API Key 已更新"
                        else "已切换到 ${target.label}",
                    )
                },
                onCancel = { showApiKeyEdit = false },
            )
        }
        if (showAppearance) {
            AppearanceSettingsScreen(vm, onBack = { showAppearance = false })
        }
    }

    // 导入覆盖确认（原版 historyImportConfirm）
    pendingImportUri?.let { uri ->
        GlassDialog(
            show = true,
            onDismissRequest = { pendingImportUri = null },
            title = "确认导入历史对话？",
            summary = "上传的历史对话会覆盖当前所有对话记录，是否确认导入？",
            backdrop = settingsBackdrop,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassDialogButton(
                    onClick = { pendingImportUri = null },
                    modifier = Modifier.weight(1f),
                ) { Text("取消", style = MiuixTheme.textStyles.button) }
                GlassDialogButton(
                    onClick = {
                        val u = uri
                        pendingImportUri = null
                        scope.launch {
                            try {
                                val count = vm.importArchive {
                                    context.contentResolver.openInputStream(u) ?: throw IllegalStateException("无法读取文件")
                                }
                                vm.toast(if (count == 1) "已导入 1 个对话" else "已导入 $count 个对话")
                            } catch (e: Exception) {
                                vm.toast(e.message ?: "文件导入失败，可能是文件格式错误或使用了旧版的对话导出 ZIP 文件，请前往 DeepSeek 重新导出历史对话文件后再次导入。")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                ) { Text("确认导入", style = MiuixTheme.textStyles.button) }
            }
        }
    }

    // 从链接导入
    if (showLinkImport) {
        GlassDialog(
            show = true,
            onDismissRequest = { showLinkImport = false },
            title = "从链接导入历史对话",
            backdrop = settingsBackdrop,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "粘贴 DeepSeek 官方导出的下载链接，将自动下载并导入。导入会覆盖当前所有对话记录。",
                    fontSize = 13.sp, lineHeight = 19.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(12.dp))
                LinkPasteField(
                    value = linkUrl,
                    onChange = { linkUrl = it },
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassDialogButton(
                        onClick = { showLinkImport = false },
                        modifier = Modifier.weight(1f),
                    ) { Text("取消", style = MiuixTheme.textStyles.button) }
                    GlassDialogButton(
                        enabled = linkUrl.isNotBlank(),
                        onClick = {
                            val u = linkUrl.trim()
                            showLinkImport = false
                            scope.launch {
                                try {
                                    val count = vm.importFromUrl(u)
                                    vm.toast(if (count == 1) "已导入 1 个对话" else "已导入 $count 个对话")
                                } catch (e: Exception) {
                                    vm.toast(e.message ?: "导入失败，请检查链接是否有效")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("下载并导入", style = MiuixTheme.textStyles.button) }
                }
            }
        }
    }

    // 问题反馈：勾选问题会话一并邮件发送
    if (showFeedbackPicker) {
        GlassDialog(
            show = true,
            onDismissRequest = { showFeedbackPicker = false },
            title = "问题反馈",
            backdrop = settingsBackdrop,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "将自动附加应用日志。可勾选有问题的对话，一并导出发送给维护者。",
                    fontSize = 13.sp, lineHeight = 19.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 280.dp)
                        .verticalScroll(androidx.compose.foundation.rememberScrollState()),
                ) {
                    feedbackSessions.forEach { meta ->
                        val checked = meta.id in selectedFeedbackIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedFeedbackIds = if (checked) selectedFeedbackIds - meta.id else selectedFeedbackIds + meta.id
                                },
                        ) {
                            Checkbox(
                                state = ToggleableState(checked),
                                onClick = {
                                    selectedFeedbackIds = if (checked) selectedFeedbackIds - meta.id else selectedFeedbackIds + meta.id
                                },
                            )
                            Text(
                                meta.title.ifBlank { "新对话" },
                                fontSize = 14.sp, color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassDialogButton(
                        onClick = { showFeedbackPicker = false },
                        modifier = Modifier.weight(1f),
                    ) { Text("取消", style = MiuixTheme.textStyles.button) }
                    GlassDialogButton(
                        onClick = {
                            val ids = selectedFeedbackIds.toList()
                            showFeedbackPicker = false
                            scope.launch {
                                try {
                                    val files = ids.mapNotNull { vm.sessionJsonFile(it) }
                                    com.dschat.app.util.FeedbackHelper.emailFeedback(context, files)
                                } catch (e: Exception) {
                                    vm.toast("无法打开邮件应用：${e.message}")
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        role = GlassDialogButtonRole.Primary,
                    ) { Text("发送邮件", style = MiuixTheme.textStyles.button) }
                }
            }
        }
    }

    // 删除所有确认
    if (showDeleteAll) {
        GlassDialog(
            show = true,
            onDismissRequest = { showDeleteAll = false },
            title = "删除后，所有对话都将被清空且无法找回",
            summary = "本地保存的附件及未发送的草稿也将被删除。",
            backdrop = settingsBackdrop,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassDialogButton(
                    onClick = { showDeleteAll = false },
                    modifier = Modifier.weight(1f),
                ) { Text("取消", style = MiuixTheme.textStyles.button) }
                GlassDialogButton(
                    onClick = { vm.deleteAllSessions(); showDeleteAll = false },
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Destructive,
                ) { Text("删除", style = MiuixTheme.textStyles.button) }
            }
        }
    }

    // 开源许可全文
    if (showLicense) {
        LicenseDialog(onDismiss = { showLicense = false })
    }

    if (showMiuixLicense) {
        GlassDialog(
            show = true,
            onDismissRequest = { showMiuixLicense = false },
            title = "Miuix 版权许可",
            backdrop = settingsBackdrop,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Text("Miuix（compose-miuix-ui）", fontSize = 14.sp, color = ds.labelPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Copyright 2025 compose-miuix-ui contributors\n\n" +
                            "Licensed under the Apache License, Version 2.0 (the \"License\"); " +
                            "you may not use this file except in compliance with the License. " +
                            "You may obtain a copy of the License at\n\n" +
                            "http://www.apache.org/licenses/LICENSE-2.0\n\n" +
                            "Unless required by applicable law or agreed to in writing, software distributed " +
                            "under the License is distributed on an \"AS IS\" BASIS, WITHOUT WARRANTIES OR " +
                            "CONDITIONS OF ANY KIND, either express or implied. See the License for the " +
                            "specific language governing permissions and limitations under the License.",
                        fontSize = 12.sp, lineHeight = 18.sp, color = ds.labelSecondary,
                    )
                }
                Spacer(Modifier.height(12.dp))
                GlassDialogButton(
                    onClick = { showMiuixLicense = false },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("关闭", style = MiuixTheme.textStyles.button) }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MiuixTheme.colorScheme.dividerLine,
    )
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String?,
    titleColor: androidx.compose.ui.graphics.Color? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val titleColors = if (titleColor != null) {
        BasicComponentColors(titleColor, titleColor.copy(alpha = 0.38f))
    } else {
        BasicComponentDefaults.titleColor()
    }
    BasicComponent(
        modifier = Modifier.fillMaxWidth(),
        title = title,
        titleColor = titleColors,
        summary = subtitle,
        endActions = { trailing() },
        onClick = onClick,
        insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    )
    SettingsDivider()
}

private fun maskKey(key: String): String =
    if (key.length <= 8) "已设置" else key.take(5) + "····" + key.takeLast(4)

@Composable
private fun LicenseDialog(onDismiss: () -> Unit) {
    val ds = LocalDsColors.current
    val context = LocalContext.current
    val mitText = remember {
        runCatching { context.assets.open("LICENSE").bufferedReader().readText() }
            .getOrDefault("MIT License · Copyright (c) 2026 DeepSeek")
    }
    GlassDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = "开源许可",
        backdrop = LocalAppBackdrop.current,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text("本应用基于 DeepSeek chat-demo 移植，按 MIT 许可证分发：", fontSize = 13.sp, color = ds.labelSecondary)
                Spacer(Modifier.height(8.dp))
                Text(
                    mitText,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = ds.labelSecondary,
                    modifier = Modifier.background(ds.tag, RoundedCornerShape(8.dp)).padding(10.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text("第三方开源组件", fontSize = 13.sp, fontWeight = FontWeight.Normal, color = ds.labelPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    "· OkHttp / Okio — Apache License 2.0 (Square, Inc.)\n" +
                        "· kotlinx.serialization / kotlinx.coroutines — Apache License 2.0 (JetBrains)\n" +
                        "· Markwon — Apache License 2.0 (Noties)\n" +
                        "· Miuix — Apache License 2.0 (Copyright 2025 compose-miuix-ui contributors)\n" +
                        "· AndroidX / Jetpack Compose / Material 3 — Apache License 2.0 (The Android Open Source Project)\n" +
                        "· Tink (via androidx.security:security-crypto) — Apache License 2.0 (Google)\n\n" +
                        "Android 平台本身依 Apache License 2.0 授权。各组件完整许可文本见其官方仓库。",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = ds.labelSecondary,
                )
            }
            Spacer(Modifier.height(12.dp))
            GlassDialogButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("关闭", style = MiuixTheme.textStyles.button) }
        }
    }
}
