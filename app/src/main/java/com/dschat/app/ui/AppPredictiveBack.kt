package com.dschat.app.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.Composable
import kotlinx.coroutines.CancellationException

/**
 * Android 13+ 预测性返回统一入口（替换旧 BackHandler）。
 *
 * 手势进行中通过 [onProgress] 把进度交给页面做缩放/淡出预览；完成后才执行 [onBack]。
 * 取消手势会收到 CancellationException，此时只复位动画、不改导航状态。
 */
@Composable
fun AppPredictiveBack(
    enabled: Boolean = true,
    onProgress: (Float) -> Unit = {},
    onBack: () -> Unit,
) {
    PredictiveBackHandler(enabled = enabled) { progressFlow ->
        try {
            progressFlow.collect { event -> onProgress(event.progress.coerceIn(0f, 1f)) }
            onProgress(0f)
            onBack()
        } catch (e: CancellationException) {
            onProgress(0f)
            throw e
        }
    }
}
