package com.dschat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import com.dschat.app.ui.ProviderIntroScreen
import com.dschat.app.ui.SettingsScreen
import com.dschat.app.ui.UpdateDialog
import com.dschat.app.ui.theme.DeepSeekTheme
import com.dschat.app.ui.theme.LocalDsColors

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
        // 仅 debug 包且本机尚未配置 Key 时才用测试旁路；绝不覆盖用户已填的真实 Key
        if (BuildConfig.DEBUG && intent.getBooleanExtra("bypass_key", false)) {
            val s = (application as DeepSeekApp).settings
            if (s.apiKey.isNullOrBlank()) s.apiKey = "sk-debug-bypass"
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
            var onboardingDone by remember { mutableStateOf(settings.onboardingDone) }
            var providerIntroDone by remember { mutableStateOf(settings.providerIntroDone) }
            var featureTourDone by remember { mutableStateOf(settings.featureTourDone) }
            var showAddProvider by remember { mutableStateOf(false) }
            // 本次 0.6.0 升级的反馈页对所有用户只展示一次；旧用户此前没机会看到它。
            var showFeedbackTip by remember { mutableStateOf(!settings.feedbackV06Done) }
            val snackbar = remember { SnackbarHostState() }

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
                    if (ready) {
                        // 聊天页一直留在组合树里，设置页作为上层覆盖它。
                        // 预测性返回时才能透过缩放/位移的设置页真正看到要返回的聊天界面。
                        Box(modifier = Modifier.fillMaxSize()) {
                            ChatScreen(vm, onOpenSettings = { showSettings = true }, screenActive = !showSettings)
                            if (showSettings) {
                                // 设置页自己铺满状态栏/导航栏并自行处理 inset；不要套 Scaffold 的 padding，
                                // 否则顶部和底部会露出下层聊天页的背景，看起来像透明栏。
                                Box(modifier = Modifier.fillMaxSize()) {
                                    SettingsScreen(vm, onBack = { showSettings = false })
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                            when {
                                !appearanceDone -> AppearanceIntroScreen(vm) {
                                    settings.appearanceDone = true
                                    appearanceDone = true
                                }
                                !hasKey -> ApiKeyScreen(
                                    onVerified = { deepseekKey, provider, providerKey, baseUrl ->
                                        vm.verifyAndSaveKeys(deepseekKey, provider, providerKey, baseUrl)
                                        onboardingDone = settings.onboardingDone
                                        providerIntroDone = settings.providerIntroDone
                                        featureTourDone = settings.featureTourDone
                                    },
                                )
                                !onboardingDone -> ImportOnboardingScreen(
                                    onImport = { link -> vm.importFromUrl(link) },
                                    onDone = {
                                        settings.onboardingDone = true
                                        onboardingDone = true
                                        showFeedbackTip = true
                                    },
                                )
                                showAddProvider -> ApiKeyScreen(
                                    initialDeepSeekKey = vm.currentApiKey(),
                                    initialProvider = currentProvider,
                                    initialProviderKey = vm.savedKey(currentProvider),
                                    initialCustomBaseUrl = settings.customBaseUrl,
                                    title = "添加模型服务商",
                                    onVerified = { deepseekKey, provider, providerKey, baseUrl ->
                                        vm.verifyAndSaveKeys(deepseekKey, provider, providerKey, baseUrl)
                                        settings.providerIntroDone = true
                                        providerIntroDone = true
                                        showAddProvider = false
                                        vm.toast(
                                            if (provider == com.dschat.app.data.AiProvider.DEEPSEEK) "已切换到 DeepSeek"
                                            else "已添加并切换到 ${provider.label}",
                                        )
                                    },
                                    onCancel = { showAddProvider = false },
                                )
                                !providerIntroDone -> ProviderIntroScreen(
                                    isNewUser = !hadKeyAtLaunch,
                                    onAdd = { showAddProvider = true },
                                    onSkip = {
                                        settings.providerIntroDone = true
                                        providerIntroDone = true
                                    },
                                )
                                !featureTourDone -> FeatureTourScreen(
                                    onDone = {
                                        settings.featureTourDone = true
                                        featureTourDone = true
                                        // 升级用户与新用户一样，都在首次体验导览结束后看到最后的反馈页。
                                        showFeedbackTip = true
                                    },
                                )
                                showFeedbackTip -> FeedbackTipScreen(
                                    onDone = {
                                        settings.onboardingDone = true
                                        settings.feedbackV06Done = true
                                        onboardingDone = true
                                        showFeedbackTip = false
                                    },
                                )
                                else -> Unit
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
