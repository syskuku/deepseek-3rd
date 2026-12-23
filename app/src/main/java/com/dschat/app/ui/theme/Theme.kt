package com.dschat.app.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontFamily
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import java.io.File

/**
 * 设计令牌。浅色与 Miuix 官方默认一致（灰 surface、白色分组卡片、蓝色 primary）；
 * “深色”刻意不使用纯黑（#1A1A1C 系），只有单独的“AMOLED”主题才使用纯黑画布。
 */
data class DsColors(
    val brand: Color,
    val brandText: Color,
    val bgBase: Color,
    val layer2: Color,
    val layer3: Color,
    val labelPrimary: Color,
    val labelSecondary: Color,
    val labelTertiary: Color,
    val labelCaption: Color,
    val labelDimmed: Color,
    val bubble: Color,
    val sidebarFill: Color,
    val sidebarActive: Color,
    val sidebarHover: Color,
    val inputMajor: Color,
    val borderL2: Color,
    val ghostActiveFill: Color,
    val ghostActiveBorder: Color,
    val ghostActiveHover: Color,
    val hover: Color,
    val error: Color,
    val codeBlock: Color,
    val inlineCode: Color,
    val tag: Color,
    val isDark: Boolean,
    val isAmoled: Boolean = false,
)

val DsLight = DsColors(
    brand = Color(0xFF3482FF),
    brandText = Color(0xFF3482FF),
    bgBase = Color(0xFFF7F7F7),
    layer2 = Color(0xFFFFFFFF),
    layer3 = Color(0xFFFFFFFF),
    labelPrimary = Color(0xFF000000),
    labelSecondary = Color(0xCC000000),
    labelTertiary = Color(0xFF959595),
    labelCaption = Color(0xFFB2B2B2),
    labelDimmed = Color(0xFFD9D9D9),
    bubble = Color(0xFFEAF2FF),
    sidebarFill = Color(0xFFFFFFFF),
    sidebarActive = Color(0xFFEAF2FF),
    sidebarHover = Color(0xFFF0F0F0),
    inputMajor = Color(0xFFFFFFFF),
    borderL2 = Color(0xFFE0E0E0),
    ghostActiveFill = Color(0xFFEAF2FF),
    ghostActiveBorder = Color(0xFF3482FF),
    ghostActiveHover = Color(0xFFDCEAFF),
    hover = Color(0xFFF0F0F0),
    error = Color(0xFFE94634),
    codeBlock = Color(0xFFF0F0F0),
    inlineCode = Color(0xFFF0F0F0),
    tag = Color(0xFFF0F0F0),
    isDark = false,
)

/** 深色：中性炭灰而非纯黑，卡片/浮层之间保留可辨的层次。 */
val DsDark = DsColors(
    brand = Color(0xFF3D8BFF),
    brandText = Color(0xFF6FA4FF),
    bgBase = Color(0xFF1A1A1D),
    layer2 = Color(0xFF26262B),
    layer3 = Color(0xFF303036),
    labelPrimary = Color(0xFFF2F2F4),
    labelSecondary = Color(0xCCFFFFFF),
    labelTertiary = Color(0xFF9B9BA3),
    labelCaption = Color(0xFF7A7A82),
    labelDimmed = Color(0xFF4A4A52),
    bubble = Color(0xFF24344D),
    sidebarFill = Color(0xFF202024),
    sidebarActive = Color(0xFF2B3B54),
    sidebarHover = Color(0xFF303038),
    inputMajor = Color(0xFF26262B),
    borderL2 = Color(0xFF3D3D45),
    ghostActiveFill = Color(0xFF243A5A),
    ghostActiveBorder = Color(0xFF3D7DFF),
    ghostActiveHover = Color(0xFF2D466B),
    hover = Color(0xFF33333A),
    error = Color(0xFFF26A62),
    codeBlock = Color(0xFF24242A),
    inlineCode = Color(0xFF34343B),
    tag = Color(0xFF33333A),
    isDark = true,
)

/** 仅 AMOLED 主题：纯黑画布与近黑卡片，省电且高对比。 */
val DsAmoled = DsDark.copy(
    bgBase = Color(0xFF000000),
    layer2 = Color(0xFF111113),
    layer3 = Color(0xFF1B1B1F),
    bubble = Color(0xFF1B2C44),
    sidebarFill = Color(0xFF0B0B0D),
    sidebarActive = Color(0xFF1B2C44),
    sidebarHover = Color(0xFF1D1D22),
    inputMajor = Color(0xFF111113),
    borderL2 = Color(0xFF2D2D34),
    hover = Color(0xFF23232A),
    codeBlock = Color(0xFF141418),
    inlineCode = Color(0xFF24242A),
    tag = Color(0xFF1F1F24),
    isAmoled = true,
)

/** 可选主题强调色。浅色/深色各一套，保证在灰底、非黑深色与 AMOLED 纯黑上都可读。 */
data class ThemeAccent(
    val id: String,
    val label: String,
    val light: Color,
    val dark: Color,
)

object ThemeAccents {
    val all: List<ThemeAccent> = listOf(
        ThemeAccent("blue", "蓝", Color(0xFF3482FF), Color(0xFF4C8DFF)),
        ThemeAccent("purple", "紫", Color(0xFF7C4DFF), Color(0xFF9A7DFF)),
        ThemeAccent("green", "绿", Color(0xFF1F9D48), Color(0xFF4DBB70)),
        ThemeAccent("orange", "橙", Color(0xFFD97706), Color(0xFFE6A14A)),
        ThemeAccent("pink", "粉", Color(0xFFD81B60), Color(0xFFF06A9A)),
        ThemeAccent("cyan", "青", Color(0xFF00838F), Color(0xFF3FC5D4)),
    )
    val defaultId: String get() = "blue"
    fun find(id: String?): ThemeAccent = all.firstOrNull { it.id == id } ?: all.first()
}

private fun DsColors.withAccent(accent: ThemeAccent, dark: Boolean): DsColors {
    val a = if (dark) accent.dark else accent.light
    val soft = a.copy(alpha = if (dark) 0.24f else 0.13f).compositeOver(bgBase)
    return copy(
        brand = a,
        brandText = a,
        bubble = soft,
        sidebarActive = soft,
        ghostActiveFill = soft,
        ghostActiveBorder = a,
        ghostActiveHover = a.copy(alpha = if (dark) 0.32f else 0.20f).compositeOver(bgBase),
    )
}

private val MiuixDarkNotBlack get() = false // 保留命名占位，避免误用默认纯黑 darkColorScheme。

private fun miuixDarkNonBlackBase() = darkColorScheme(
    primary = Color(0xFF3D8BFF),
    onPrimary = Color.White,
    primaryVariant = Color(0xFF3D8BFF),
    primaryContainer = Color(0xFF3D8BFF),
    secondaryContainer = Color(0xFF35353C),
    onSecondaryContainer = Color(0xFFC9C9CF),
    secondaryVariant = Color(0xFF35353C),
    onSecondaryVariant = Color(0xFFE4E4EA),
    tertiaryContainer = Color(0xFF243A5A),
    onTertiaryContainer = Color(0xFF83B1FF),
    background = Color(0xFF1A1A1D),
    onBackground = Color(0xFFF2F2F4),
    onBackgroundVariant = Color(0xFFA6A6B0),
    surface = Color(0xFF1A1A1D),
    onSurface = Color(0xFFF2F2F4),
    onSurfaceSecondary = Color(0xCCFFFFFF),
    onSurfaceVariantSummary = Color(0x99FFFFFF),
    onSurfaceVariantActions = Color(0x66FFFFFF),
    surfaceVariant = Color(0xFF26262B),
    surfaceContainer = Color(0xFF26262B),
    onSurfaceContainer = Color(0xFFF2F2F4),
    onSurfaceContainerVariant = Color(0xFF9B9BA3),
    surfaceContainerHigh = Color(0xFF303036),
    onSurfaceContainerHigh = Color(0xFFB6B6BC),
    surfaceContainerHighest = Color(0xFF38383E),
    onSurfaceContainerHighest = Color(0xFFE9E9ED),
    outline = Color(0xFF45454D),
    dividerLine = Color(0xFF38383F),
    disabledOnSurface = Color(0xFF74747C),
    error = Color(0xFFF26A62),
    windowDimming = Color.Black.copy(alpha = 0.55f),
)

private fun miuixDarkAmoledBase() = darkColorScheme(
    primary = Color(0xFF3D8BFF),
    onPrimary = Color.White,
    primaryVariant = Color(0xFF3D8BFF),
    secondaryContainer = Color(0xFF1E1E23),
    onSecondaryContainer = Color(0xFF9A9AA2),
    secondaryVariant = Color(0xFF1E1E23),
    onSecondaryVariant = Color(0xFFDDDDE3),
    tertiaryContainer = Color(0xFF1B2C44),
    onTertiaryContainer = Color(0xFF7EAEFF),
    background = Color.Black,
    onBackground = Color(0xFFF2F2F4),
    onBackgroundVariant = Color(0xFF9A9AA2),
    surface = Color.Black,
    onSurface = Color(0xFFF2F2F4),
    onSurfaceSecondary = Color(0xCCFFFFFF),
    onSurfaceVariantSummary = Color(0x99FFFFFF),
    onSurfaceVariantActions = Color(0x66FFFFFF),
    surfaceVariant = Color(0xFF111113),
    surfaceContainer = Color(0xFF111113),
    onSurfaceContainer = Color(0xFFF2F2F4),
    onSurfaceContainerVariant = Color(0xFF8E8E96),
    surfaceContainerHigh = Color(0xFF1B1B1F),
    onSurfaceContainerHigh = Color(0xFFA0A0A8),
    surfaceContainerHighest = Color(0xFF222228),
    onSurfaceContainerHighest = Color(0xFFE9E9ED),
    outline = Color(0xFF2D2D34),
    dividerLine = Color(0xFF26262D),
    disabledOnSurface = Color(0xFF5C5C65),
    error = Color(0xFFF26A62),
    windowDimming = Color.Black.copy(alpha = 0.72f),
)

private fun miuixLightBase() = lightColorScheme()

private fun miuixLight(accent: Color) = miuixLightBase().copy(
    primary = accent,
    primaryVariant = accent,
    primaryContainer = accent,
    tertiaryContainer = accent.copy(alpha = 0.13f).compositeOver(Color.White),
    onTertiaryContainer = accent,
)

private fun miuixDarkNonBlack(accent: Color) = miuixDarkNonBlackBase().copy(
    primary = accent,
    primaryVariant = accent,
    primaryContainer = accent,
    tertiaryContainer = accent.copy(alpha = 0.22f).compositeOver(Color(0xFF26262B)),
    onTertiaryContainer = accent,
)

private fun miuixDarkAmoled(accent: Color) = miuixDarkAmoledBase().copy(
    primary = accent,
    primaryVariant = accent,
    primaryContainer = accent,
    tertiaryContainer = accent.copy(alpha = 0.22f).compositeOver(Color(0xFF111113)),
    onTertiaryContainer = accent,
)

val LocalDsColors = staticCompositionLocalOf { DsLight }
val LocalAppFontChoice = staticCompositionLocalOf { "system" }
val LocalAppFontRevision = staticCompositionLocalOf { 0 }

/**
 * 如果设备系统自带 MiSans（如小米/HyperOS），优先使用；没有则维持系统默认字体。
 * 当前测试 Pixel 9 Pro (Android 17) 的 /system/fonts 没有 MiSans。
 */
object AppFonts {
    val miSansFile: File? by lazy { findMiSansFile() }
    val miSansTypeface: Typeface? by lazy {
        val file = miSansFile ?: return@lazy null
        runCatching { Typeface.createFromFile(file) }.getOrNull()
    }
    val miSansFamily: FontFamily? by lazy { miSansTypeface?.let { FontFamily(it) } }

    private var fontDir: File? = null
    private var downloadedStamp: Long = -1L
    private var downloadedTypeface: Typeface? = null
    private var downloadedFamily: FontFamily? = null

    fun attach(context: Context) {
        fontDir = File(context.filesDir, "fonts")
    }

    /** MiSans 由应用内“一键下载”保存到私有目录，不入 APK。 */
    fun downloadedFile(): File? {
        val f = fontDir?.let { File(it, "MiSans-Regular.ttf") } ?: return null
        return f.takeIf { it.isFile && it.length() == 8122324L }
    }

    fun downloadedTypeface(): Typeface? {
        val f = downloadedFile() ?: run {
            downloadedStamp = -1L
            downloadedTypeface = null
            downloadedFamily = null
            return null
        }
        val stamp = f.lastModified() * 31L + f.length()
        if (stamp != downloadedStamp) {
            downloadedStamp = stamp
            downloadedTypeface = runCatching { Typeface.createFromFile(f) }.getOrNull()
            downloadedFamily = downloadedTypeface?.let { FontFamily(it) }
        }
        return downloadedTypeface
    }

    fun downloadedFamily(): FontFamily? {
        downloadedTypeface()
        return downloadedFamily
    }

    fun hasSystemMiSans(): Boolean = miSansFamily != null

    fun hasDownloadedMiSans(): Boolean = downloadedFile() != null

    /** null 代表系统默认字体。 */
    fun familyFor(choice: String): FontFamily? = when (choice) {
        "misans" -> downloadedFamily() ?: miSansFamily
        else -> null
    }

    fun typefaceFor(choice: String): Typeface? = when (choice) {
        "misans" -> downloadedTypeface() ?: miSansTypeface
        else -> null
    }

    fun statusLabel(): String =
        if (miSansFamily != null) "MiSans（系统字体）" else "系统默认字体（未检测到系统 MiSans）"

    /**
     * WebView 回复正文的字体设置：family 为 CSS font-family，faceUrl 非空时先注入
     * @font-face 使用应用私有目录里下载的字体文件（系统默认返回 sans-serif）。
     */
    fun webFontSpec(choice: String): Pair<String, String?> {
        if (choice != "misans") return "sans-serif" to null
        val downloaded = downloadedFile()
        if (downloaded != null) {
            return "'AppMiSans',sans-serif" to android.net.Uri.fromFile(downloaded).toString()
        }
        if (miSansFamily != null) {
            return "'MiSans','MiSans VF',-apple-system,'PingFang SC','Microsoft YaHei',sans-serif" to null
        }
        return "sans-serif" to null
    }

    private fun findMiSansFile(): File? {
        val dirs = listOf(
            "/system/fonts", "/system/font", "/product/fonts", "/product/font",
            "/vendor/fonts", "/vendor/font", "/data/fonts", "/data/system/fonts",
        )
        val candidates = ArrayList<File>()
        for (d in dirs) {
            val files = runCatching { File(d).listFiles() }.getOrNull() ?: continue
            for (f in files) {
                if (!f.isFile) continue
                val n = f.name.lowercase()
                if ("misans" in n && (n.endsWith(".ttf") || n.endsWith(".otf") || n.endsWith(".ttc"))) {
                    candidates += f
                }
            }
        }
        // 选常规字重；否则拿第一个 MiSans 文件（VF 等也能用）。
        return candidates.firstOrNull { it.name.contains("regular", true) || it.name.contains("vf", true) }
            ?: candidates.firstOrNull()
    }
}

private fun TextStyles.withAppFont(family: FontFamily): TextStyles = copy(
    main = main.copy(fontFamily = family),
    paragraph = paragraph.copy(fontFamily = family),
    body1 = body1.copy(fontFamily = family),
    body2 = body2.copy(fontFamily = family),
    button = button.copy(fontFamily = family),
    footnote1 = footnote1.copy(fontFamily = family),
    footnote2 = footnote2.copy(fontFamily = family),
    headline1 = headline1.copy(fontFamily = family),
    headline2 = headline2.copy(fontFamily = family),
    subtitle = subtitle.copy(fontFamily = family),
    title1 = title1.copy(fontFamily = family),
    title2 = title2.copy(fontFamily = family),
    title3 = title3.copy(fontFamily = family),
    title4 = title4.copy(fontFamily = family),
)

@Composable
fun DeepSeekTheme(
    themePreference: String,
    themeColor: String = "blue",
    fontChoice: String = "system",
    fontRevision: Int = 0,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val accent = ThemeAccents.find(themeColor)
    val dark = when (themePreference) {
        "light" -> false
        "dark", "amoled" -> true
        else -> systemDark
    }
    val amoled = themePreference == "amoled"
    val ds = when {
        amoled -> DsAmoled
        dark -> DsDark
        else -> DsLight
    }.withAccent(accent, dark)
    val miuixController = remember(themePreference, themeColor, systemDark) {
        when (themePreference) {
            "light" -> ThemeController(colorSchemeMode = ColorSchemeMode.Light, lightColors = miuixLight(accent.light))
            "dark" -> ThemeController(colorSchemeMode = ColorSchemeMode.Dark, darkColors = miuixDarkNonBlack(accent.dark), isDark = true)
            "amoled" -> ThemeController(colorSchemeMode = ColorSchemeMode.Dark, darkColors = miuixDarkAmoled(accent.dark), isDark = true)
            else -> ThemeController(
                colorSchemeMode = ColorSchemeMode.System,
                lightColors = miuixLight(accent.light),
                darkColors = miuixDarkNonBlack(accent.dark),
                isDark = systemDark,
            )
        }
    }
    // MiuixTheme.textStyles 是 @Composable 读值，必须在 composition 内直接读，不能放进 remember 计算块。
    val baseMiuiStyles = MiuixTheme.textStyles
    // “系统默认”不再自动套 MiSans；只有用户选择 MiSans 时才切换（系统自带优先，否则用已下载的）。
    val fontFamily = remember(fontChoice, fontRevision) { AppFonts.familyFor(fontChoice) }
    val fontStyles = fontFamily?.let { baseMiuiStyles.withAppFont(it) } ?: baseMiuiStyles
    // 用户反馈页面大标题偏重/偏大：Miuix TopAppBar 固定使用 title1，32sp 降到 28sp
    // （字重由组件内部固定为 Medium，字号可全局收紧），让聊天与设置页顶栏更轻。
    val miuixStyles = fontStyles.copy(title1 = fontStyles.title1.copy(fontSize = 28.sp))
    CompositionLocalProvider(
        LocalDsColors provides ds,
        LocalAppFontChoice provides fontChoice,
        LocalAppFontRevision provides fontRevision,
    ) {
        // 所有可见组件使用 Miuix。MaterialTheme 仅为兼容层保留颜色上下文。
        MiuixTheme(controller = miuixController, textStyles = miuixStyles) {
            MaterialTheme(
                colorScheme = if (dark) {
                    androidx.compose.material3.darkColorScheme(
                        primary = ds.brand,
                        onPrimary = Color.White,
                        background = ds.bgBase,
                        onBackground = ds.labelPrimary,
                        surface = ds.bgBase,
                        onSurface = ds.labelPrimary,
                        surfaceVariant = ds.layer2,
                        onSurfaceVariant = ds.labelSecondary,
                        outline = ds.borderL2,
                        error = ds.error,
                    )
                } else {
                    androidx.compose.material3.lightColorScheme(
                        primary = ds.brand,
                        onPrimary = Color.White,
                        background = ds.bgBase,
                        onBackground = ds.labelPrimary,
                        surface = ds.bgBase,
                        onSurface = ds.labelPrimary,
                        surfaceVariant = ds.sidebarFill,
                        onSurfaceVariant = ds.labelSecondary,
                        outline = ds.borderL2,
                        error = ds.error,
                    )
                },
                content = content,
            )
        }
    }
}
