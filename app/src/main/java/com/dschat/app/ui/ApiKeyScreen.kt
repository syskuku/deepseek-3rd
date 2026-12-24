package com.dschat.app.ui

import androidx.compose.foundation.background
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Hide
import top.yukonga.miuix.kmp.icon.symbol.Show
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dschat.app.data.AiProvider
import com.dschat.app.net.ApiCondition
import com.dschat.app.net.ApiError
import com.dschat.app.net.classifyError
import com.dschat.app.ui.theme.LocalDsColors
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 首次启动 / 设置中修改：配置模型服务商与 API Key。
 *
 * DeepSeek API Key 是全局必填项（联网搜索、语音输入与朗读依赖它）；选择其他
 * 服务商时再填写该服务商的 Key。点保存时会先验证 DeepSeek Key，再验证所选
 * 服务商并拉取模型列表，全部成功才落盘。
 */
@Composable
fun ApiKeyScreen(
    initialDeepSeekKey: String = "",
    initialProvider: AiProvider = AiProvider.DEEPSEEK,
    initialProviderKey: String = "",
    initialCustomBaseUrl: String = "",
    title: String = "配置模型服务",
    onVerified: suspend (deepseekKey: String, provider: AiProvider, providerKey: String, customBaseUrl: String) -> Unit,
    onCancel: (() -> Unit)? = null,
    actionHandle: OnboardingActionHandle? = null,
) {
    val ds = LocalDsColors.current
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val screenBackdrop = rememberLayerBackdrop()

    var provider by remember { mutableStateOf(initialProvider) }
    var deepseekKey by remember { mutableStateOf(initialDeepSeekKey) }
    val providerKeys = remember {
        mutableStateMapOf<String, String>().apply {
            if (initialProvider != AiProvider.DEEPSEEK && initialProviderKey.isNotBlank()) {
                put(initialProvider.id, initialProviderKey)
            }
        }
    }
    var customBase by remember { mutableStateOf(initialCustomBaseUrl) }
    var visible by remember { mutableStateOf(false) }
    var showProviderPicker by remember { mutableStateOf(false) }
    var verifying by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var backPreview by remember { mutableStateOf(0f) }
    AppPredictiveBack(
        enabled = showProviderPicker || onCancel != null,
        onProgress = { backPreview = it },
    ) {
        if (showProviderPicker) showProviderPicker = false else onCancel?.invoke()
    }

    fun friendlyError(e: Throwable): String = when (classifyError(e)) {
        ApiCondition.NETWORK -> "网络异常，请检查你的网络状况"
        ApiCondition.RATE_LIMITED -> "请求过于频繁，请稍后再试"
        ApiCondition.UNAUTHORIZED -> e.message?.takeIf { it.isNotBlank() } ?: "API Key 无效，请检查后重试"
        else -> e.message?.takeIf { it.isNotBlank() } ?: "校验失败，请稍后重试"
    }

    fun submit() {
        if (verifying) return
        error = null
        val dsKey = deepseekKey.trim()
        if (dsKey.isBlank()) { error = "请输入 DeepSeek API Key（必填）"; return }
        val pKey = if (provider == AiProvider.DEEPSEEK) "" else providerKeys[provider.id].orEmpty().trim()
        if (provider != AiProvider.DEEPSEEK && pKey.isBlank()) {
            error = "请输入 ${provider.label} 的 API Key"
            return
        }
        if (provider == AiProvider.CUSTOM && customBase.trim().isBlank()) {
            error = "请输入兼容 OpenAI Responses API 的服务地址"
            return
        }
        val target = provider
        val base = if (target == AiProvider.CUSTOM) customBase.trim() else ""
        scope.launch {
            verifying = true
            try {
                onVerified(dsKey, target, pKey, base)
            } catch (e: ApiError) {
                error = friendlyError(e)
            } catch (e: Exception) {
                error = friendlyError(e)
            } finally {
                verifying = false
            }
        }
    }

    actionHandle?.let { handle ->
        SideEffect {
            handle.update(
                label = if (verifying) "正在验证并获取模型…"
                    else if (provider == AiProvider.DEEPSEEK) "保存并开始使用"
                    else "验证并保存两个 Key",
                enabled = !verifying && deepseekKey.isNotBlank(),
            ) { submit() }
        }
    }

    val hosted = actionHandle != null
    Box(
        modifier = Modifier
            .then(if (hosted) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
            .pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent() } } }
            .graphicsLayer {
            val p = backPreview.coerceIn(0f, 1f)
            // 预测性返回时有实底色的卡片右移缩小，露出下面仍组合着的设置页。
            translationX = size.width * 0.42f * p
            scaleX = 1f - 0.10f * p
            scaleY = 1f - 0.10f * p
            alpha = 1f - 0.04f * p
            shape = RoundedCornerShape(20.dp)
            clip = p > 0.001f
        }
            // 背景也要在 graphicsLayer 内部一起移动，否则会整屏盖住底层的设置页。
            .layerBackdrop(screenBackdrop)
            .background(MiuixTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .then(if (hosted) Modifier.fillMaxWidth() else Modifier.fillMaxSize())
                // 从设置页进入时没有被外层 Scaffold 的 padding 包住，必须自己避让状态栏；
                // 首次启动（onCancel == null）已由 MainActivity 的外层 padding 处理，避免双倍。
                .then(if (onCancel != null && !hosted) Modifier.statusBarsPadding() else Modifier)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            // 首次启动（无返回入口）时把标题、说明居中，避免整页重心偏左。
            horizontalAlignment = if (onCancel == null) Alignment.CenterHorizontally else Alignment.Start,
        ) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = if (onCancel == null) 0.dp else 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (onCancel == null) Arrangement.Center else Arrangement.Start,
            ) {
                if (onCancel != null) {
                    GlassIconButton(onClick = onCancel, size = 40.dp) {
                        Symbol(MiuixIcons.Symbol.Back, "返回", tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
                    }
                }
                Column(
                    modifier = if (onCancel != null) Modifier.weight(1f) else Modifier,
                    horizontalAlignment = if (onCancel == null) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    Text("模型与 API", fontSize = 30.sp, lineHeight = 38.sp, fontWeight = FontWeight.Normal, color = MiuixTheme.colorScheme.onSurface, textAlign = if (onCancel == null) TextAlign.Center else TextAlign.Start)
                    Text(title + " · DeepSeek(3rd)", fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, textAlign = if (onCancel == null) TextAlign.Center else TextAlign.Start)
                }
            }
            Spacer(Modifier.height(16.dp))

            // 当前服务商：Miuix 分组列表行，点击展开切换列表
            Card(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp),
            ) {
                BasicComponent(
                    title = provider.label,
                    summary = provider.hint,
                    endActions = {
                        Symbol(MiuixIcons.Symbol.ChevronForward, "切换服务商", tint = MiuixTheme.colorScheme.onSurfaceVariantActions, modifier = Modifier.size(20.dp))
                    },
                    onClick = { error = null; showProviderPicker = true },
                    insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                )
            }
            Spacer(Modifier.height(14.dp))

            // DeepSeek Key 永远必填
            KeywordField(
                value = deepseekKey,
                onValueChange = { deepseekKey = it; error = null },
                label = if (provider == AiProvider.DEEPSEEK) "DeepSeek API Key（必填）" else "DeepSeek API Key（仍必填）",
                visible = visible,
                onToggleVisible = { visible = !visible },
                imeAction = if (provider == AiProvider.DEEPSEEK) ImeAction.Done else ImeAction.Next,
                onDone = { submit() },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))

            Text(
                "DeepSeek API Key 必填：用于联网搜索、语音输入与朗读。其他服务商也支持使用 DeepSeek 联网搜索；使用其他模型时无需收取 DeepSeek API 费用。其他服务商的 Key 只用于该服务商的对话与模型列表。",
                fontSize = 12.sp, lineHeight = 18.sp, color = ds.labelSecondary,
                textAlign = if (onCancel == null) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            if (provider != AiProvider.DEEPSEEK) {
                if (provider == AiProvider.CUSTOM) {
                    GlassTextField(
                        value = customBase,
                        onValueChange = { customBase = it; error = null },
                        modifier = Modifier.fillMaxWidth(),
                        label = "自定义 API 根地址（例如 https://api.openai.com/v1）",
                        useLabelAsPlaceholder = false,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                    )
                    Spacer(Modifier.height(10.dp))
                }
                KeywordField(
                    value = providerKeys[provider.id].orEmpty(),
                    onValueChange = { providerKeys[provider.id] = it; error = null },
                    label = "${provider.label} API Key",
                    visible = visible,
                    onToggleVisible = { visible = !visible },
                    imeAction = ImeAction.Done,
                    onDone = { submit() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { uriHandler.openUri(provider.docsUrl) }) {
                    Text(if (provider == AiProvider.CUSTOM) "查看 OpenAI Responses API 文档" else "获取 ${provider.label} API Key / 查看文档", fontSize = 13.sp)
                }
            } else {
                TextButton(onClick = { uriHandler.openUri("https://platform.deepseek.com/api_keys") }) {
                    Text("前往 DeepSeek 开放平台获取 API Key", fontSize = 13.sp)
                }
            }

            error?.let { msg ->
                Spacer(Modifier.height(4.dp))
                Text(msg, color = ds.error, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(10.dp))
            if (actionHandle == null) {
                Button(
                    onClick = { submit() },
                    enabled = !verifying && deepseekKey.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        color = MiuixTheme.colorScheme.primary,
                        disabledColor = MiuixTheme.colorScheme.disabledPrimaryButton,
                        contentColor = MiuixTheme.colorScheme.onPrimary,
                        disabledContentColor = MiuixTheme.colorScheme.disabledOnPrimaryButton,
                    ),
                ) {
                    Text(if (verifying) "正在验证并获取模型…" else if (provider == AiProvider.DEEPSEEK) "保存并开始使用" else "验证并保存两个 Key")
                }
            }
            if (onCancel != null) {
                TextButton(onClick = onCancel) { Text("取消") }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "DeepSeek Key 与各服务商 Key 仅保存在本机加密存储中；聊天请求直连所选服务商，不经过中转服务器。",
                fontSize = 12.sp, lineHeight = 18.sp, color = ds.labelTertiary, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
        }
    }

    if (showProviderPicker) {
        GlassDialog(
            show = true,
            title = "选择模型服务商",
            onDismissRequest = { showProviderPicker = false },
            backdrop = screenBackdrop,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AiProvider.selectable.forEach { item ->
                    GlassPopupItem(
                        text = item.label,
                        summary = item.hint,
                        selected = item == provider,
                        onClick = {
                            provider = item
                            showProviderPicker = false
                            error = null
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun KeywordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    imeAction: ImeAction,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ds = LocalDsColors.current
    GlassTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        useLabelAsPlaceholder = false,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            // 密码可见性图标贴在输入框内部，只保留纯图标触控区，不加玻璃底。
            IconButton(
                onClick = onToggleVisible,
                modifier = Modifier.size(40.dp),
                minWidth = 40.dp,
                minHeight = 40.dp,
            ) {
                Symbol(
                    if (visible) MiuixIcons.Symbol.Hide else MiuixIcons.Symbol.Show,
                    contentDescription = if (visible) "隐藏" else "显示",
                    tint = ds.labelTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    )
}
