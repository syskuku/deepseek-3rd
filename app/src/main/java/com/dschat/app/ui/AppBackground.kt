package com.dschat.app.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 聊天背景图状态。opacity 表示“背景蒙版不透明度”：越高，蒙版越厚、图片越淡。 */
data class AppBackgroundConfig(
    val path: String = "",
    val opacity: Float = 0.38f,
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val blurRadius: Float = 0f,
) {
    val hasImage: Boolean get() = path.isNotBlank()
    /** “背景蒙版不透明度”：越高，覆盖在图片上的底色越不透明，背景越淡。 */
    val imageAlpha: Float get() = (1f - opacity).coerceIn(0f, 1f)
}

/** 底部输入框自定义外观。 */
data class InputBoxConfig(
    val custom: Boolean = false,
    val opacity: Float = 0.78f,
    val blurEnabled: Boolean = false,
    val blurRadius: Float = 16f,
)

/** 侧边栏的透明磨砂外观；默认关闭，关闭时沿用原主题底色。 */
data class SidebarConfig(
    val custom: Boolean = false,
    val opacity: Float = 0.78f,
    val blurEnabled: Boolean = true,
    val blurRadius: Float = 18f,
)

fun decodeBackground(path: String): ImageBitmap? {
    if (path.isBlank()) return null
    return runCatching {
        val opts = BitmapFactory.Options().apply { inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }
        // Stock gallery photos can be huge; sample down to a reasonable size for Compose.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
        opts.inSampleSize = sample
        BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
    }.getOrNull()
}

/**
 * 在输入框内部重画与全页完全对齐的背景（同一张图、同一缩放和平移），再按 [blurRadius]
 * 模糊 — 这样磨砂输入框边缘后的画面和背后真正背景是连续的，不会出现“另一张背景”。
 *
 * [windowRect] 是背景画布在窗口中的位置，[ownRect] 是当前裁剪区域（输入框）的位置。
 */
@Composable
fun AlignedBackdropGlass(
    config: AppBackgroundConfig,
    windowRect: Rect,
    ownRect: Rect,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 0.dp,
) {
    val bitmap = remember(config.path) { decodeBackground(config.path) } ?: return
    if (windowRect.width <= 0f || windowRect.height <= 0f) return
    val density = LocalDensity.current
    val wDp = with(density) { windowRect.width.toDp() }
    val hDp = with(density) { windowRect.height.toDp() }
    val left = with(density) { (ownRect.left - windowRect.left).toDp() }
    val top = with(density) { (ownRect.top - windowRect.top).toDp() }
    Box(modifier = modifier.clipToBounds()) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .size(width = wDp, height = hDp)
                .offset(x = -left, y = -top)
                .graphicsLayer {
                    alpha = config.imageAlpha
                }
                .let { if (blurRadius > 0.dp) it.blur(blurRadius) else it },
        )
    }
}

/**
 * 应用级背景层。先铺基础 surface，再叠背景图（图片始终 crop 铺满）。
 * opacity 是背景蒙版的不透明度：越高图片越淡。
 * 放在内容下方即可，不需要改动页面自身的排版。
 */
@Composable
fun AppBackground(
    config: AppBackgroundConfig,
    modifier: Modifier = Modifier,
    blurRadius: Dp = 0.dp,
) {
    val bitmap = remember(config.path) { decodeBackground(config.path) }
    Box(modifier = modifier.clipToBounds().background(MiuixTheme.colorScheme.surface)) {
        if (bitmap != null) {
            val actualBlur = if (config.blurRadius > 0f) config.blurRadius.dp else blurRadius
            val imageModifier = Modifier.fillMaxSize().graphicsLayer {
                alpha = config.imageAlpha
            }.let { if (actualBlur > 0.dp) it.blur(actualBlur) else it }
            Image(
                bitmap = bitmap,
                contentDescription = "聊天背景",
                contentScale = ContentScale.Crop,
                modifier = imageModifier,
            )
        }
    }
}
