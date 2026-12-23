package com.dschat.app.ui

import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.icon.symbol.Paste
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 链接粘贴输入框，使用 Miuix GlassTextField（玻璃对话框里的文本输入框）
 * 与 GlassDialogButton（剪贴板读取操作）。用于开屏导入引导与设置页链接导入。
 */
@Composable
fun LinkPasteField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current

    Column(modifier = modifier.fillMaxWidth()) {
        GlassTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            label = "下载链接",
            useLabelAsPlaceholder = true,
            minLines = 1,
            maxLines = 4,
        )
        Spacer(Modifier.height(10.dp))
        GlassDialogButton(
            onClick = {
                val text = clipboard.getText()?.text?.trim()
                if (!text.isNullOrBlank()) onChange(text)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Symbol(
                MiuixIcons.Symbol.Paste, null,
                tint = LocalContentColor.current, modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("从剪贴板一键读取", style = MiuixTheme.textStyles.button)
        }
    }
}
