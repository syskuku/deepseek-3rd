package com.dschat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import com.dschat.app.ui.ApiKeyScreen
import com.dschat.app.ui.AppIconManager
import com.dschat.app.ui.AppearanceIntroScreen
import com.dschat.app.ui.ChatScreen
import com.dschat.app.ui.ChatViewModel
import com.dschat.app.ui.FeatureTourScreen
import com.dschat.app.ui.FeedbackTipScreen
import com.dschat.app.ui.ImportOnboardingScreen
import com.dschat.app.ui.LocalAppBackdrop
import com.dschat.app.ui.OnboardingProgress
import com.dschat.app.ui.OnboardingStep
import com.dschat.app.ui.OnboardingActionDock
import com.dschat.app.ui.OnboardingActionHandle
import com.dschat.app.ui.OnboardingOpeningGate
import com.dschat.app.ui.ProviderIntroScreen
import com.dschat.app.ui.SettingsScreen
import com.dschat.app.ui.UpdateDialog
import com.dschat.app.ui.theme.DeepSeekTheme
import com.dschat.app.ui.theme.LocalDsColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Android 10+ 的导航栏/状态栏对比度遮罩会在抽屉打开时把系统栏区域染成一条不透明色带，
        // 盖住本应延伸到状态栏和手势导航栏后面的侧栏。显式关闭，让背景真正铺满。
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        val appSettings = (application as DeepSeekApp).settings
        // 升级到新的 versionCode 时，让已经完成过引导的用户完整回放一次新版动画；
        // 只重置引导标记，不清 Key、主题、模型、会话与其它外观数据。API Key 页会用已有 Key 预填。
        if (appSettings.onboardingDone && appSettings.onboardingVersion < BuildConfig.VERSION_CODE) {
            appSettings.onboardingVersion = BuildConfig.VERSION_CODE
            appSettings.appearanceDone = false
            appSettings.apiIntroDone = false
            appSettings.onboardingDone = false
            appSettings.providerIntroDone = false
            appSettings.featureTourDone = false
            appSettings.feedbackV06Done = false
        }
        // 仅 debug 包且本机尚未配置 Key 时才用测试旁路；绝不覆盖用户已填的真实 Key
        if (BuildConfig.DEBUG && intent.getBooleanExtra("bypass_key", false)) {
            if (appSettings.apiKey.isNullOrBlank()) appSettings.apiKey = "sk-debug-bypass"
            appSettings.apiIntroDone = true
        }
        setContent {
            // Miuix 的弹层内部使用 NavigationBackHandler，根组合必须提供 dispatcher owner；
            // 否则第一次打开 SuperBottomSheet / SuperDialog 会直接崩溃。
            val navigationEventOwner = rememberNavigationEventDispatcherOwner(parent = null)
            CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides navigationEventOwner) {
            val vm: ChatViewModel = viewModel()
            val theme by vm.theme.collectAsState()
            val themeColor by vm.themeColor.collectAsState()
            val fontChoice by vm.fontChoice.collectAsState()
            val fontRevision by vm.fontRevision.collectAsState()
            val hasKey by vm.hasApiKey.collectAsState()
            val currentProvider by vm.provider.collectAsState()
            val iconChoice by vm.iconChoice.collectAsState()
            var showSettings by remember { mutableStateOf(false) }
            val settings = (application as DeepSeekApp).settings
            // 用于区分“第一次安装的新用户”和带着旧 Key 升级的老用户。
            val hadKeyAtLaunch = remember { hasKey }
            var appearanceDone by remember { mutableStateOf(settings.appearanceDone) }
            var apiIntroDone by remember { mutableStateOf(settings.apiIntroDone) }
            var onboardingDone by remember { mutableStateOf(settings.onboardingDone) }
            var providerIntroDone by remember { mutableStateOf(settings.providerIntroDone) }
            var featureTourDone by remember { mutableStateOf(settings.featureTourDone) }
            var showAddProvider by remember { mutableStateOf(false) }
            // 本次 0.6.0 升级的反馈页对所有用户只展示一次；旧用户此前没机会看到它。
            var showFeedbackTip by remember { mutableStateOf(!settings.feedbackV06Done) }
            // 首次启动的开场品牌动画只在进入第一屏时播放一次。
            var showOpening by remember { mutableStateOf(!settings.appearanceDone) }
            // 最后一屏「开始使用」：先让整个引导屏原地模糊、缩小、淡出，让下面已经生成的聊天页透出来。
            var onboardingLeaving by remember { mutableStateOf(false) }
            val onboardingDissolve = remember { Animatable(0f) }
            val onboardingScope = rememberCoroutineScope()
            val snackbar = remember { SnackbarHostState() }

            val finishOnboardingWithDissolve: () -> Unit = {
                if (!onboardingLeaving) {
                    onboardingLeaving = true
                    onboardingScope.launch {
                        onboardingDissolve.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
                        settings.onboardingDone = true
                        settings.feedbackV06Done = true
                        settings.onboardingVersion = BuildConfig.VERSION_CODE
                        onboardingDone = true
                        showFeedbackTip = false
                        onboardingLeaving = false
                        onboardingDissolve.snapTo(0f)
                    }
                }
            }

            LaunchedEffect(Unit) {
                vm.toast.collect { snackbar.showSnackbar(it) }
            }
            // 只预注册了内置图标 alias；选择修改后同步启用对应的桌面入口。
            LaunchedEffect(iconChoice) {
                AppIconManager.apply(applicationContext, iconChoice)
            }

            // 启动时静默检查更新（有 Key 后）
            LaunchedEffect(hasKey) {
                if (hasKey) vm.checkUpdate(manual = false)
            }

            DeepSeekTheme(theme, themeColor, fontChoice = fontChoice, fontRevision = fontRevision) {
                val ds = LocalDsColors.current
                val appBackdrop = rememberLayerBackdrop()
                CompositionLocalProvider(LocalAppBackdrop provides appBackdrop) {
                Scaffold(
                    containerColor = ds.bgBase,
                    snackbarHost = { SnackbarHost(snackbar) },
                ) { padding ->
                    // 采样整个页面内容（不含 Scaffold 的弹窗宿主与遮罩），作为全局
                    // GlassDialog / GlassBottomSheet 的背景采样源。
                    Box(modifier = Modifier.fillMaxSize().layerBackdrop(appBackdrop)) {
                    val ready = hasKey && appearanceDone && onboardingDone && providerIntroDone &&
                        featureTourDone && !showFeedbackTip
                    val onboardingStep: OnboardingStep? = when {
                        !appearanceDone -> OnboardingStep.APPEARANCE
                        !apiIntroDone -> OnboardingStep.API_KEY
                        !onboardingDone -> OnboardingStep.IMPORT
                        showAddProvider -> OnboardingStep.ADD_PROVIDER
                        !providerIntroDone -> OnboardingStep.PROVIDER_INTRO
                        !featureTourDone -> OnboardingStep.FEATURE_TOUR
                        showFeedbackTip -> OnboardingStep.FEEDBACK_TIP
                        else -> null
                    }
                    if (ready || onboardingLeaving) {
                        // 聊天页一直留在组合树里，设置页作为上层覆盖它。
                        // 预测性返回时才能透过缩放/位移的设置页真正看到要返回的聊天界面。
                        Box(modifier = Modifier.fillMaxSize()) {
                            ChatScreen(vm, onOpenSettings = { showSettings = true }, screenActive = !showSettings && !onboardingLeaving)
                            if (showSettings) {
                                // 设置页自己铺满状态栏/导航栏并自行处理 inset；不要套 Scaffold 的 padding，
                                // 否则顶部和底部会露出下层聊天页的背景，看起来像透明栏。
                                Box(modifier = Modifier.fillMaxSize()) {
                                    SettingsScreen(vm, onBack = { showSettings = false })
                                }
                            }
                        }
                    }
                    if (!ready || onboardingLeaving) {
                        val dissolveProgress = onboardingDissolve.value
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .consumeWindowInsets(padding)
                                .graphicsLayer {
                                    alpha = 1f - onboardingDissolve.value
                                    val s = 1f - 0.06f * onboardingDissolve.value
                                    scaleX = s
                                    scaleY = s
                                    translationY = -18.dp.toPx() * onboardingDissolve.value
                                }
                                .blur((dissolveProgress * 18f).dp)
                                .pointerInput(onboardingLeaving) {
                                    if (onboardingLeaving) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                event.changes.forEach { it.consume() }
                                            }
                                        }
                                    }
                                },
                        ) {
                            if (onboardingStep != null) {
                                // 首次启动只保留一颗固定主按钮：步骤更换的是内容，不重建按钮。
                                val stepAction = remember(onboardingStep) {
                                    OnboardingActionHandle(
                                        initialLabel = when (onboardingStep) {
                                            OnboardingStep.IMPORT -> "导入历史对话"
                                            else -> "保存并开始使用"
                                        },
                                        initialEnabled = false,
                                    )
                                }
                                val actionLabel = when (onboardingStep) {
                                    OnboardingStep.APPEARANCE -> "继续"
                                    OnboardingStep.API_KEY, OnboardingStep.ADD_PROVIDER, OnboardingStep.IMPORT -> stepAction.label
                                    OnboardingStep.PROVIDER_INTRO -> if (hadKeyAtLaunch) "去添加其他供应商" else "添加其他供应商"
                                    OnboardingStep.FEATURE_TOUR -> "知道了，开始使用"
                                    OnboardingStep.FEEDBACK_TIP -> "开始使用"
                                }
                                val actionEnabled = when (onboardingStep) {
                                    OnboardingStep.API_KEY, OnboardingStep.ADD_PROVIDER, OnboardingStep.IMPORT -> stepAction.enabled
                                    else -> !onboardingLeaving
                                }
                                val actionClick: () -> Unit = when (onboardingStep) {
                                    OnboardingStep.APPEARANCE -> {
                                        { settings.appearanceDone = true; appearanceDone = true }
                                    }
                                    OnboardingStep.API_KEY, OnboardingStep.ADD_PROVIDER, OnboardingStep.IMPORT -> stepAction.onClick
                                    OnboardingStep.PROVIDER_INTRO -> { { showAddProvider = true } }
                                    OnboardingStep.FEATURE_TOUR -> {
                                        {
                                            settings.featureTourDone = true
                                            featureTourDone = true
                                            showFeedbackTip = true
                                        }
                                    }
                                    OnboardingStep.FEEDBACK_TIP -> {
                                        { finishOnboardingWithDissolve() }
                                    }
                                }
                                val pageBg by animateColorAsState(
                                    targetValue = if (onboardingStep == OnboardingStep.IMPORT) ds.bgBase else MiuixTheme.colorScheme.surface,
                                    animationSpec = tween(260),
                                    label = "onboarding-page-bg",
                                )
                                OnboardingOpeningGate(
                                    enabled = showOpening && onboardingStep == OnboardingStep.APPEARANCE,
                                    onFinished = { showOpening = false },
                                ) {
                                    BoxWithConstraints(
                                        modifier = Modifier.fillMaxSize().background(pageBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        // 主按钮属于这道居中的内容列：内容换页时它跟着内容底边走，而不是钉在屏幕底部。
                                        val contentViewportHeight = (maxHeight - 78.dp).coerceAtLeast(220.dp)
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            AnimatedContent(
                                                targetState = onboardingStep,
                                                transitionSpec = {
                                                    // 每段主运动 600ms：旧内容向上模糊淡出；新内容从顶部散开落入。
                                                    val enter = slideInVertically(
                                                        animationSpec = tween(600, delayMillis = 120, easing = FastOutSlowInEasing),
                                                    ) { h -> -h / 5 } +
                                                        fadeIn(animationSpec = tween(600, delayMillis = 90))
                                                    val exit = slideOutVertically(
                                                        animationSpec = tween(600, easing = FastOutSlowInEasing),
                                                    ) { h -> -h / 9 } +
                                                        fadeOut(animationSpec = tween(480))
                                                    (enter togetherWith exit).using(
                                                        SizeTransform(
                                                            clip = false,
                                                            sizeAnimationSpec = { _, _ ->
                                                                tween(600, easing = FastOutSlowInEasing)
                                                            },
                                                        ),
                                                    )
                                                },
                                                label = "onboarding-step",
                                                modifier = Modifier.fillMaxWidth().heightIn(max = contentViewportHeight),
                                                contentAlignment = Alignment.Center,
                                            ) { step ->
                                                val contentBlur by transition.animateFloat(
                                                    transitionSpec = {
                                                        if (targetState == EnterExitState.Visible) tween(600, delayMillis = 90)
                                                        else tween(600)
                                                    },
                                                    label = "onboarding-content-blur",
                                                ) { state ->
                                                    when (state) {
                                                        EnterExitState.Visible -> 0f
                                                        EnterExitState.PreEnter -> 16f
                                                        EnterExitState.PostExit -> 14f
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .blur(contentBlur.dp),
                                                ) {
                                                    // 给居中的步骤胶囊留一条顶部安全带，避免和居中标题撞在一起。
                                                    Box(modifier = Modifier.fillMaxWidth().padding(top = 34.dp)) {
                                                    when (step) {
                                                        OnboardingStep.APPEARANCE -> AppearanceIntroScreen(vm, showAction = false) {
                                                            settings.appearanceDone = true
                                                            appearanceDone = true
                                                        }
                                                        OnboardingStep.API_KEY -> ApiKeyScreen(
                                                            initialDeepSeekKey = vm.currentApiKey(),
                                                            initialProvider = currentProvider,
                                                            initialProviderKey = vm.savedKey(currentProvider),
                                                            initialCustomBaseUrl = settings.customBaseUrl,
                                                            onVerified = { deepseekKey, provider, providerKey, baseUrl ->
                                                                vm.verifyAndSaveKeys(deepseekKey, provider, providerKey, baseUrl)
                                                                settings.apiIntroDone = true
                                                                apiIntroDone = true
                                                                onboardingDone = settings.onboardingDone
                                                                providerIntroDone = settings.providerIntroDone
                                                                featureTourDone = settings.featureTourDone
                                                            },
                                                            actionHandle = stepAction,
                                                        )
                                                        OnboardingStep.IMPORT -> ImportOnboardingScreen(
                                                            onImport = { link -> vm.importFromUrl(link) },
                                                            onDone = {
                                                                settings.onboardingDone = true
                                                                onboardingDone = true
                                                                showFeedbackTip = true
                                                            },
                                                            actionHandle = stepAction,
                                                        )
                                                        OnboardingStep.ADD_PROVIDER -> ApiKeyScreen(
                                                            initialDeepSeekKey = vm.currentApiKey(),
                                                            initialProvider = currentProvider,
                                                            initialProviderKey = vm.savedKey(currentProvider),
                                                            initialCustomBaseUrl = settings.customBaseUrl,
                                                            title = "添加模型服务商",
                                                            onVerified = { deepseekKey, provider, providerKey, baseUrl ->
                                                                vm.verifyAndSaveKeys(deepseekKey, provider, providerKey, baseUrl)
                                                                settings.apiIntroDone = true
                                                                apiIntroDone = true
                                                                settings.providerIntroDone = true
                                                                providerIntroDone = true
                                                                showAddProvider = false
                                                                vm.toast(
                                                                    if (provider == com.dschat.app.data.AiProvider.DEEPSEEK) "已切换到 DeepSeek"
                                                                    else "已添加并切换到 ${provider.label}",
                                                                )
                                                            },
                                                            onCancel = { showAddProvider = false },
                                                            actionHandle = stepAction,
                                                        )
                                                        OnboardingStep.PROVIDER_INTRO -> ProviderIntroScreen(
                                                            isNewUser = !hadKeyAtLaunch,
                                                            showAction = false,
                                                            onAdd = { showAddProvider = true },
                                                            onSkip = {
                                                                settings.providerIntroDone = true
                                                                providerIntroDone = true
                                                            },
                                                        )
                                                        OnboardingStep.FEATURE_TOUR -> FeatureTourScreen(
                                                            onDone = {
                                                                settings.featureTourDone = true
                                                                featureTourDone = true
                                                                showFeedbackTip = true
                                                            },
                                                            showAction = false,
                                                        )
                                                        OnboardingStep.FEEDBACK_TIP -> FeedbackTipScreen(
                                                            onDone = { finishOnboardingWithDissolve() },
                                                            showAction = false,
                                                        )
                                                    }
                                                    }
                                                    OnboardingProgress(
                                                        step = step,
                                                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
                                                    )
                                                }
                                            }
                                            OnboardingActionDock(
                                                step = onboardingStep,
                                                label = actionLabel,
                                                enabled = actionEnabled,
                                                onClick = actionClick,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                    // 更新弹窗也必须有根 Scaffold 的 MiuixPopupHost，因此放在 Box 内容内，
                    // 不能放到 Scaffold 外（否则 GlassDialog 不会显示）。
                    UpdateDialog(vm)
                }
                }
            }
            }
        }
    }
}
