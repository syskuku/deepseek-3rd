package com.dschat.app.ui

import android.widget.ImageView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dschat.app.ui.theme.LocalDsColors
import kotlinx.coroutines.delay
import ru.noties.jlatexmath.JLatexMathDrawable
import top.yukonga.miuix.kmp.basic.Text

/** 原生 Markdown 的一块：普通 Markdown 文本，或围栏代码块（带语言与原文）。 */
data class NativeMarkdownPart(
    val isCode: Boolean,
    val text: String,
    val language: String = "",
    val isMath: Boolean = false,
)

private val FENCE_OPEN = Regex("^ {0,3}(`{3,}|~{3,})(.*)$")

private fun isFenceClose(line: String, marker: Char, length: Int): Boolean {
    val trimmed = line.trimStart(' ', '\t')
    if (trimmed.isEmpty() || trimmed[0] != marker) return false
    var n = 0
    while (n < trimmed.length && trimmed[n] == marker) n++
    if (n < length) return false
    return trimmed.substring(n).trim().isEmpty()
}

/**
 * 把围栏代码块从 Markdown 里按行拆出来：普通文本交给 Markwon，
 * 代码块由 Compose 原生卡片显示并自带复制按钮。
 * 不启动 WebView，代码里的 `$`、反斜杠和 LaTeX 也不会再交给公式规范化器。
 */
fun splitMarkdownCodeBlocks(source: String): List<NativeMarkdownPart> {
    val text = source.replace("\r\n", "\n").replace('\r', '\n')
    val lines = text.split('\n')
    val parts = ArrayList<NativeMarkdownPart>()
    val buffer = ArrayList<String>()
    fun flushText() {
        if (buffer.isEmpty()) return
        val block = buffer.joinToString("\n")
        if (block.isNotBlank()) parts += NativeMarkdownPart(false, block)
        buffer.clear()
    }
    var i = 0
    while (i < lines.size) {
        if (lines[i].trim() == "$$") {
            var close = -1
            var j = i + 1
            while (j < lines.size) {
                if (lines[j].trim() == "$$") { close = j; break }
                j++
            }
            if (close > i) {
                flushText()
                val body = lines.subList(i + 1, close).joinToString("\n").trim()
                if (body.isNotEmpty()) parts += NativeMarkdownPart(false, body, isMath = true)
                i = close + 1
                continue
            }
        }
        val open = FENCE_OPEN.matchEntire(lines[i])
        if (open != null) {
            val markerRun = open.groupValues[1]
            val marker = markerRun[0]
            val fenceLen = markerRun.length
            var close = -1
            var j = i + 1
            while (j < lines.size) {
                if (isFenceClose(lines[j], marker, fenceLen)) { close = j; break }
                j++
            }
            if (close > i) {
                flushText()
                val body = lines.subList(i + 1, close).joinToString("\n")
                val lang = open.groupValues[2].trim().split(Regex("\\s+")).firstOrNull().orEmpty()
                parts += NativeMarkdownPart(true, body, lang)
                i = close + 1
                continue
            }
        }
        buffer += lines[i]
        i++
    }
    flushText()
    return parts
}

/**
 * 助手正文 / 思考区的原生 Markdown 渲染：
 * - 普通 Markdown 用 Markwon（含表格、删除线、图片、JLatexMath 公式），不创建 WebView；
 * - 围栏代码块抽出来，用 Compose 卡片显示，并有原生「复制」按钮。
 */
@Composable
fun NativeMarkdown(
    markdown: String,
    textColor: Int,
    linkColor: Int,
    modifier: Modifier = Modifier,
    textSizeSp: Float = 15f,
) {
    val parts = remember(markdown) { splitMarkdownCodeBlocks(markdown) }
    Column(modifier = modifier) {
        parts.forEach { part ->
            when {
                part.isCode -> NativeCodeBlock(part.text, part.language, textSizeSp)
                part.isMath -> NativeDisplayMath(part.text, textSizeSp, textColor)
                else -> MarkdownText(
                        markdown = part.text,
                        textColor = textColor,
                        linkColor = linkColor,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        textSizeSp = textSizeSp,
                    )
            }
        }
    }
}

/**
 * 独立成行的 $$...$$ 显示公式直接用 JLatexMath 原生 Drawable。
 * 不再交给 Markwon 的块解析器——它在本机对含 \\ 换行/矩阵的多行块会放弃渲染并留下原始 TeX。
 * 仍完全原生、零 WebView。
 */
@Composable
private fun NativeDisplayMath(formula: String, textSizeSp: Float, textColor: Int) {
    val density = LocalDensity.current
    val sizePx = with(density) { textSizeSp.sp.toPx() }
    val normalized = remember(formula) {
        val wrapped = MathNormalizer.normalizePreservingCode("\$\$" + formula + "\$\$").trim()
        if (wrapped.startsWith("\$\$") && wrapped.endsWith("\$\$")) {
            wrapped.substring(2, wrapped.length - 2).trim('\n')
        } else wrapped
    }
    val drawable = remember(normalized, textSizeSp, textColor) {
        runCatching {
            JLatexMathDrawable.builder(normalized)
                .textSize(sizePx)
                .color(textColor)
                .align(JLatexMathDrawable.ALIGN_CENTER)
                .build()
        }.getOrNull()
    }
    if (drawable == null) {
        // 极端不支持的命令：退到能读的原文文本，绝不再抛异常。
        MarkdownText(
            markdown = "$$" + formula + "$$",
            textColor = textColor,
            linkColor = textColor,
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            textSizeSp = textSizeSp,
        )
    } else {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            val intrinsicW = drawable.intrinsicWidth.toFloat().coerceAtLeast(1f)
            val intrinsicH = drawable.intrinsicHeight.toFloat().coerceAtLeast(1f)
            val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val scale = if (intrinsicW > maxW) maxW / intrinsicW else 1f
            val drawW = with(density) { (intrinsicW * scale).toDp() }
            val drawH = with(density) { (intrinsicH * scale).toDp() }
            AndroidView(
                modifier = Modifier.width(drawW).height(drawH),
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        contentDescription = formula
                    }
                }
                ,
                update = { it.setImageDrawable(drawable) },
            )
        }
    }
}

/** 原生代码块：语言标签 + 复制按钮 + 横向可滚动的等宽 Text（没有 WebView）。 */
@Composable
private fun NativeCodeBlock(code: String, language: String, textSizeSp: Float) {
    val ds = LocalDsColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var copied by remember(code) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) { delay(1600); copied = false }
    }
    val codeSize = (textSizeSp - 2f).coerceAtLeast(11.5f).sp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ds.codeBlock),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp).padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                language.ifBlank { "text" },
                fontSize = 11.sp,
                lineHeight = 15.sp,
                fontFamily = FontFamily.Monospace,
                color = ds.labelTertiary,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                        Toast.makeText(context, "代码已复制", Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 9.dp, vertical = 7.dp),
            ) {
                Text(
                    if (copied) "已复制" else "复制",
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (copied) ds.labelSecondary else ds.brandText,
                )
            }
        }
        Box(modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth().height(1.dp).background(ds.borderL2.copy(alpha = 0.55f)))
        Box(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                code,
                fontSize = codeSize,
                lineHeight = (codeSize.value * 1.55f).sp,
                fontFamily = FontFamily.Monospace,
                color = ds.labelPrimary,
                softWrap = false,
            )
        }
    }
}
