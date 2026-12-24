package com.dschat.app

import com.dschat.app.ui.NativeMarkdownPart
import com.dschat.app.ui.splitMarkdownCodeBlocks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeMarkdownTest {
    @Test
    fun splitsFencedCodeAndKeepsLanguageAndRawCode() {
        val src = "前文 **加粗**\n\n```kotlin\nval price = \"\$5\"\nval tex = \"\\\\frac{a}{b}\"\n```\n\n后文 \$x\$"
        val parts = splitMarkdownCodeBlocks(src)
        assertEquals(3, parts.size)
        assertEquals(NativeMarkdownPart(false, "前文 **加粗**\n"), parts[0])
        assertTrue(parts[1].isCode)
        assertEquals("kotlin", parts[1].language)
        assertEquals("val price = \"\$5\"\nval tex = \"\\\\frac{a}{b}\"", parts[1].text)
        assertEquals(NativeMarkdownPart(false, "\n后文 \$x\$"), parts[2])
    }

    @Test
    fun supportsTildeFencesAndFenceLength() {
        val src = "~~~python\nprint('\$x\$')\n~~~\n\n````md\n```\ninner\n```\n````"
        val parts = splitMarkdownCodeBlocks(src)
        assertEquals(2, parts.size)
        assertEquals("python", parts[0].language)
        assertEquals("print('\$x\$')", parts[0].text)
        assertEquals("md", parts[1].language)
        assertEquals("```\ninner\n```", parts[1].text)
    }

    @Test
    fun plainMarkdownWithoutFenceStaysOnePart() {
        val src = "行内 `\$x\$` 不是围栏。\n\n| A | B |\n|---|---|\n| 1 | 2 |"
        val parts = splitMarkdownCodeBlocks(src)
        assertEquals(1, parts.size)
        assertEquals(src, parts[0].text)
    }

    @Test
    fun unterminatedFenceDoesNotSwallowContent() {
        val src = "前文\n\n```kotlin\n未闭合的代码"
        val parts = splitMarkdownCodeBlocks(src)
        assertEquals(1, parts.size)
        assertEquals(src, parts[0].text)
    }

    @Test
    fun splitsStandaloneMathBlocksWithoutBreakingCodeBlocks() {
        val src = "前文\n\n$$\n\\text{Blend} = 0.5\\begin{pmatrix}255\\\\0\\\\0\\end{pmatrix}\n+ 0.5\n$$\n\n```kotlin\nval x = \"\$\$\"\n```\n\n后文"
        val parts = splitMarkdownCodeBlocks(src)
        assertEquals(4, parts.size)
        assertTrue(parts[1].isMath)
        assertEquals("\\text{Blend} = 0.5\\begin{pmatrix}255\\\\0\\\\0\\end{pmatrix}\n+ 0.5", parts[1].text)
        assertTrue(parts[2].isCode)
        assertEquals("kotlin", parts[2].language)
        assertEquals("val x = \"\$\$\"", parts[2].text)
        assertEquals(NativeMarkdownPart(false, "\n后文"), parts[3])
    }
}
