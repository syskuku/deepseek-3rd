package com.dschat.app.ui

import androidx.compose.runtime.compositionLocalOf
import top.yukonga.miuix.kmp.blur.Backdrop

/**
 * 整个页面内容（不含顶层 Scaffold 的弹窗宿主与遮罩）的采样层。
 *
 * 顶层 Scaffold 的 popup host 会把 GlassDialog / GlassBottomSheet 画在这层之外，
 * 所以页面内任意位置弹出的玻璃对话框都可以用这份 backdrop 采样背后的页面，
 * 不会采样到玻璃表面自身。
 */
val LocalAppBackdrop = compositionLocalOf<Backdrop?> { null }
