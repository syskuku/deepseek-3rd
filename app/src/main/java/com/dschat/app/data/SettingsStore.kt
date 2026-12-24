package com.dschat.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

/**
 * 本机设置：API Key（加密存储）、深度思考/智能搜索开关、主题。
 * 与官方 demo 的 localStorage 设置项对应；加密失败时降级为普通 SharedPreferences。
 */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences = try {
        val masterKey = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        EncryptedSharedPreferences.create(
            "dschat_settings",
            masterKey,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    } catch (_: Throwable) {
        context.getSharedPreferences("dschat_settings_fallback", Context.MODE_PRIVATE)
    }

    var apiKey: String?
        get() = prefs.getString(KEY_API, null)?.takeIf { it.isNotBlank() }
        set(value) = prefs.edit().putString(KEY_API, value?.trim()).apply()

    var thinking: Boolean
        get() = prefs.getBoolean(KEY_THINKING, false)
        set(value) = prefs.edit().putBoolean(KEY_THINKING, value).apply()

    /** 当前服务商 id（见 [AiProvider]）。旧版本没有此项时默认 DeepSeek。 */
    var providerId: String
        get() = prefs.getString(KEY_PROVIDER, AiProvider.DEEPSEEK.id) ?: AiProvider.DEEPSEEK.id
        set(value) = prefs.edit().putString(KEY_PROVIDER, value).apply()

    /**
     * 思考等级：off / auto / low / medium / high。
     * 旧版本用布尔 thinking，迁移时开启视为 high；未开启或没有记录时新默认 low。
     */
    var thinkingLevel: String
        get() = prefs.getString(KEY_THINKING_LEVEL, null)
            ?: if (prefs.getBoolean(KEY_THINKING, false)) ThinkingLevels.HIGH else ThinkingLevels.LOW
        set(value) {
            prefs.edit()
                .putString(KEY_THINKING_LEVEL, value)
                .putBoolean(KEY_THINKING, value != ThinkingLevels.OFF)
                .apply()
        }

    /** 自定义 OpenAI Responses API 的根地址（例如 https://api.openai.com/v1）。 */
    var customBaseUrl: String
        get() = prefs.getString(KEY_CUSTOM_BASE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_BASE, value?.trim() ?: "").apply()

    /** DeepSeek 以外的服务商 Key。DeepSeek 始终使用上面的 [apiKey]。 */
    fun providerKey(provider: AiProvider): String? {
        if (provider == AiProvider.DEEPSEEK) return apiKey
        return prefs.getString(KEY_PROVIDER_PREFIX + provider.id, null)?.takeIf { it.isNotBlank() }
    }

    fun setProviderKey(provider: AiProvider, value: String?) {
        if (provider == AiProvider.DEEPSEEK) {
            apiKey = value
        } else {
            prefs.edit().putString(KEY_PROVIDER_PREFIX + provider.id, value?.trim()).apply()
        }
    }

    /** 每个服务商各自记住上次选中的模型。 */
    fun modelFor(provider: AiProvider): String =
        prefs.getString(KEY_MODEL_PREFIX + provider.id, null)?.takeIf { it.isNotBlank() } ?: provider.defaultModel

    fun setModelFor(provider: AiProvider, model: String) {
        prefs.edit().putString(KEY_MODEL_PREFIX + provider.id, model.trim()).apply()
    }

    var search: Boolean
        get() = prefs.getBoolean(KEY_SEARCH, false)
        set(value) = prefs.edit().putBoolean(KEY_SEARCH, value).apply()

    /** light / dark / amoled / system */
    var theme: String
        get() = prefs.getString(KEY_THEME, "system") ?: "system"
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    /** 主题强调色 id（blue / purple / green / orange / pink / cyan） */
    var themeColor: String
        get() = prefs.getString(KEY_THEME_COLOR, "blue") ?: "blue"
        set(value) = prefs.edit().putString(KEY_THEME_COLOR, value).apply()

    /** 字体：system（系统默认）或 misans（系统/已下载的 MiSans） */
    var fontChoice: String
        get() = prefs.getString(KEY_FONT_CHOICE, "system")?.takeIf { it == "misans" || it == "system" } ?: "system"
        set(value) = prefs.edit().putString(KEY_FONT_CHOICE, value).apply()

    /** 桌面图标选择：内置编号 0..9、old 或 custom。 */
    var iconChoice: String
        get() = prefs.getString(KEY_ICON_CHOICE, "0") ?: "0"
        set(value) = prefs.edit().putString(KEY_ICON_CHOICE, value).apply()

    var customIconPath: String
        get() = prefs.getString(KEY_CUSTOM_ICON_PATH, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_ICON_PATH, value).apply()

    /** 首页问候语上方显示 DeepSeek / MiMo 品牌 Logo；默认开，可在设置关闭。 */
    var showGreetingLogo: Boolean
        get() = prefs.getBoolean(KEY_GREETING_LOGO, true)
        set(value) = prefs.edit().putBoolean(KEY_GREETING_LOGO, value).apply()

    /** 聊天背景图片路径（应用私有目录）与透明度/缩放/偏移。 */
    var backgroundPath: String
        get() = prefs.getString(KEY_BG_PATH, "") ?: ""
        set(value) = prefs.edit().putString(KEY_BG_PATH, value).apply()

    var backgroundOpacity: Float
        get() = prefs.getFloat(KEY_BG_OPACITY, 0.38f)
        set(value) = prefs.edit().putFloat(KEY_BG_OPACITY, value).apply()

    /** 背景图自身的模糊半径（dp）。与“蒙版不透明度”相互独立。 */
    var backgroundBlurRadius: Float
        get() = prefs.getFloat(KEY_BG_BLUR, 0f)
        set(value) = prefs.edit().putFloat(KEY_BG_BLUR, value.coerceIn(0f, 40f)).apply()

    var backgroundZoom: Float
        get() = prefs.getFloat(KEY_BG_ZOOM, 1f)
        set(value) = prefs.edit().putFloat(KEY_BG_ZOOM, value).apply()

    var backgroundOffsetX: Float
        get() = prefs.getFloat(KEY_BG_OFFSET_X, 0f)
        set(value) = prefs.edit().putFloat(KEY_BG_OFFSET_X, value).apply()

    var backgroundOffsetY: Float
        get() = prefs.getFloat(KEY_BG_OFFSET_Y, 0f)
        set(value) = prefs.edit().putFloat(KEY_BG_OFFSET_Y, value).apply()

    /** 底部输入框自定义（默认关闭=保持原样）。 */
    var customInputBox: Boolean
        get() = prefs.getBoolean(KEY_INPUT_CUSTOM, false)
        set(value) = prefs.edit().putBoolean(KEY_INPUT_CUSTOM, value).apply()

    var inputOpacity: Float
        get() = prefs.getFloat(KEY_INPUT_OPACITY, 0.78f)
        set(value) = prefs.edit().putFloat(KEY_INPUT_OPACITY, value.coerceIn(0.1f, 1f)).apply()

    var inputBlurEnabled: Boolean
        get() = prefs.getBoolean(KEY_INPUT_BLUR_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_INPUT_BLUR_ENABLED, value).apply()

    var inputBlurRadius: Float
        get() = prefs.getFloat(KEY_INPUT_BLUR_RADIUS, 16f)
        set(value) = prefs.edit().putFloat(KEY_INPUT_BLUR_RADIUS, value.coerceIn(0f, 40f)).apply()

    /** 侧边栏透明/磨砂自定义，默认关闭保持旧外观。 */
    var customSidebar: Boolean
        get() = prefs.getBoolean(KEY_SIDEBAR_CUSTOM, false)
        set(value) = prefs.edit().putBoolean(KEY_SIDEBAR_CUSTOM, value).apply()

    var sidebarOpacity: Float
        get() = prefs.getFloat(KEY_SIDEBAR_OPACITY, 0.78f)
        set(value) = prefs.edit().putFloat(KEY_SIDEBAR_OPACITY, value.coerceIn(0.1f, 1f)).apply()

    var sidebarBlurEnabled: Boolean
        get() = prefs.getBoolean(KEY_SIDEBAR_BLUR_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_SIDEBAR_BLUR_ENABLED, value).apply()

    var sidebarBlurRadius: Float
        get() = prefs.getFloat(KEY_SIDEBAR_BLUR_RADIUS, 18f)
        set(value) = prefs.edit().putFloat(KEY_SIDEBAR_BLUR_RADIUS, value.coerceIn(0f, 40f)).apply()

    /** 回复后自动朗读（默认关） */
    var autoRead: Boolean
        get() = prefs.getBoolean(KEY_AUTO_READ, false)
        set(value) = prefs.edit().putBoolean(KEY_AUTO_READ, value).apply()

    /** 朗读音色 stella / tide */
    var ttsVoice: String
        get() = prefs.getString(KEY_TTS_VOICE, "stella") ?: "stella"
        set(value) = prefs.edit().putString(KEY_TTS_VOICE, value).apply()

    /** 是否已完成首次导入引导 */
    var onboardingDone: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING, value).apply()

    /** 新版首次启动的外观选择（主题色 + 字体）是否完成。 */
    var appearanceDone: Boolean
        get() = prefs.getBoolean(KEY_APPEARANCE_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_APPEARANCE_DONE, value).apply()

    /** 升级用户“支持添加其他供应商”说明页是否完成。 */
    var providerIntroDone: Boolean
        get() = prefs.getBoolean(KEY_PROVIDER_INTRO_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_PROVIDER_INTRO_DONE, value).apply()

    /** 模型/思考等级新位置导览是否完成。 */
    var featureTourDone: Boolean
        get() = prefs.getBoolean(KEY_FEATURE_TOUR_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_FEATURE_TOUR_DONE, value).apply()

    /** 0.6.0 从旧版本升级来的用户也要看到一次问题反馈说明页。 */
    var feedbackV06Done: Boolean
        get() = prefs.getBoolean(KEY_FEEDBACK_V06_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_FEEDBACK_V06_DONE, value).apply()

    /** 首次启动的 API Key 步骤是否完成；与 hasKey 解耦，升级回放时可用已有 Key 预填。 */
    var apiIntroDone: Boolean
        get() = prefs.getBoolean(KEY_API_INTRO_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_API_INTRO_DONE, value).apply()

    /** 最近一次已经完整播放过首次启动动画的 versionCode；升级后据此回放一次新版引导。 */
    var onboardingVersion: Int
        get() = prefs.getInt(KEY_ONBOARDING_VERSION, 0)
        set(value) = prefs.edit().putInt(KEY_ONBOARDING_VERSION, value).apply()

    companion object {
        private const val KEY_API = "api_key"
        private const val KEY_THINKING = "thinking"
        private const val KEY_SEARCH = "search"
        private const val KEY_THEME = "theme"
        private const val KEY_THEME_COLOR = "theme_color"
        private const val KEY_FONT_CHOICE = "font_choice"
        private const val KEY_ICON_CHOICE = "icon_choice"
        private const val KEY_CUSTOM_ICON_PATH = "custom_icon_path"
        private const val KEY_GREETING_LOGO = "greeting_logo"
        private const val KEY_BG_PATH = "background_path"
        private const val KEY_BG_OPACITY = "background_opacity"
        private const val KEY_BG_BLUR = "background_blur_radius"
        private const val KEY_BG_ZOOM = "background_zoom"
        private const val KEY_BG_OFFSET_X = "background_offset_x"
        private const val KEY_BG_OFFSET_Y = "background_offset_y"
        private const val KEY_INPUT_CUSTOM = "input_custom"
        private const val KEY_INPUT_OPACITY = "input_opacity"
        private const val KEY_INPUT_BLUR_ENABLED = "input_blur_enabled"
        private const val KEY_INPUT_BLUR_RADIUS = "input_blur_radius"
        private const val KEY_SIDEBAR_CUSTOM = "sidebar_custom"
        private const val KEY_SIDEBAR_OPACITY = "sidebar_opacity"
        private const val KEY_SIDEBAR_BLUR_ENABLED = "sidebar_blur_enabled"
        private const val KEY_SIDEBAR_BLUR_RADIUS = "sidebar_blur_radius"
        private const val KEY_APPEARANCE_DONE = "appearance_intro_done"
        private const val KEY_PROVIDER_INTRO_DONE = "provider_intro_done"
        private const val KEY_FEATURE_TOUR_DONE = "feature_tour_done"
        private const val KEY_FEEDBACK_V06_DONE = "feedback_v06_done"
        private const val KEY_API_INTRO_DONE = "api_intro_done"
        private const val KEY_ONBOARDING_VERSION = "onboarding_version"
        private const val KEY_AUTO_READ = "auto_read"
        private const val KEY_TTS_VOICE = "tts_voice"
        private const val KEY_ONBOARDING = "onboarding_done"
        private const val KEY_PROVIDER = "provider_id"
        private const val KEY_THINKING_LEVEL = "thinking_level"
        private const val KEY_CUSTOM_BASE = "custom_base_url"
        private const val KEY_PROVIDER_PREFIX = "provider_key_"
        private const val KEY_MODEL_PREFIX = "provider_model_"
    }
}
