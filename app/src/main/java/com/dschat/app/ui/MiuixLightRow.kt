package com.dschat.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.BasicComponentColors
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 与 Miuix `BasicComponent` 同样的列表行布局，但标题使用 Normal 字重。
 *
 * 用户明确反馈“很多地方字体粗了”。Miuix 自带的 BasicComponent 在内部固定用
 * FontWeight.Medium，无法通过主题/参数覆盖；设置页和提供商店里最显眼的行标题
 * 全部来自它，所以这里提供同名轻字重版本（只保留本 App 用到的参数形态）。
 */
@Composable
fun BasicComponent(
    modifier: Modifier = Modifier,
    title: String? = null,
    titleColor: BasicComponentColors = BasicComponentDefaults.titleColor(),
    summary: String? = null,
    summaryColor: BasicComponentColors = BasicComponentDefaults.summaryColor(),
    startAction: @Composable (() -> Unit)? = null,
    endActions: @Composable RowScope.() -> Unit = {},
    bottomAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    holdDownState: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    val interaction = interactionSource ?: remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick,
                    )
                } else Modifier
            )
            .padding(insideMargin),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            startAction?.invoke()
            if (startAction != null) Spacer(Modifier.width(10.dp))
            if (title != null || summary != null) {
                Column(modifier = Modifier.weight(1f)) {
                    if (title != null) {
                        Text(
                            text = title,
                            // 列表行标题比 Miuix 自带 17sp 的 BasicComponent 小一档，
                            // 视觉更轻，也避免设置/API 页显得拥挤。
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            color = if (enabled) titleColor.color else titleColor.disabledColor,
                        )
                    }
                    if (summary != null) {
                        Text(
                            text = summary,
                            fontSize = 13.sp,
                            color = if (enabled) summaryColor.color else summaryColor.disabledColor,
                        )
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            endActions()
        }
        bottomAction?.invoke()
    }
}
