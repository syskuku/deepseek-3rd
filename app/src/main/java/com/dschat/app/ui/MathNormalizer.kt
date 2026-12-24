package com.dschat.app.ui

/**
 * 公式适配（纯逻辑，可单元测试）：
 * 1) Markwon ext-latex 仅识别 $$...$$；把 \(...\)、\[...\]、单 $...$ 统一升级为 $$。
 * 2) JLatexMath 不支持 \textcolor/\colorbox/\fcolorbox，映射为其原生 \fgcolor/\bgcolor（颜色转十六进制）。
 *    \scalebox/\boxed/\frac/\sqrt 等 JLatexMath 原生支持，保留。
 */
object MathNormalizer {

    fun normalize(md: String): String {
        var s = md
        s = Regex("\\\\\\[([\\s\\S]*?)\\\\\\]").replace(s) { "\$\$" + it.groupValues[1].trim() + "\$\$" }
        s = Regex("\\\\\\(([\\s\\S]*?)\\\\\\)").replace(s) { "\$\$" + it.groupValues[1].trim() + "\$\$" }
        s = Regex("(?<!\\$)\\$(?!\\$)([^$\\n]+?)(?<!\\$)\\$(?!\\$)").replace(s) { m ->
            val inner = m.groupValues[1]
            if (inner.startsWith(" ") || inner.endsWith(" ")) m.value else "\$\$$inner\$\$"
        }
        s = rewriteColorCommands(s)
        s = rewriteJLatexCompat(s)
        s = rewriteMatrixEnvironments(s)
        s = wrapBareFormulaLines(s)
        return s
    }

    // Kotlin 字符串里的 "\$" 只会得到裸的 $，在正则里被当成行尾锚点；
    // 必须用 "\\$" 才是字面量 $。此前这里实际没匹配到 $$ 块，wrapBareFormulaLines
    // 把多行公式的每一行又各包了一层 $$，导致真机上整页公式裸露。
    private val MATH_BLOCK = Regex("\\$\\$[\\s\\S]*?\\$\\$")
    private val FORMULA_CMD = Regex("\\\\(fcolorbox|colorbox|textcolor|bgcolor|fgcolor|scalebox|boxed|frac|sqrt|sum|int|lim|begin|mathrm|mathbb|text|alpha|beta|gamma|theta|lambda|pi|sigma|omega|infty|partial|nabla|cdot|times|leq|geq|neq|approx|equiv|subset|cup|cap|forall|exists|rightarrow|leftarrow|Rightarrow|overline|underline|hat|bar|vec|dot)\\b")
    private val CJK = Regex("[一-鿿]")

    /** 模型有时输出不带定界符的裸公式行；把纯公式行包裹成 $$ 以便渲染（跳过已有 $$ 块与中文 prose） */
    private fun wrapBareFormulaLines(s: String): String {
        val sb = StringBuilder()
        var last = 0
        for (m in MATH_BLOCK.findAll(s)) {
            sb.append(wrapPlain(s.substring(last, m.range.first)))
            sb.append(m.value)
            last = m.range.last + 1
        }
        sb.append(wrapPlain(s.substring(last)))
        return sb.toString()
    }

    private fun wrapPlain(seg: String): String = seg.lines().joinToString("\n") { line ->
        val t = line.trim()
        if (t == "\$\$") return@joinToString line // 独立定界符行保持原样
        // 去掉行内已有的首尾 $$，避免包裹后出现重复 $$ 漏在公式后
        val core = t.removePrefix("\$\$").removeSuffix("\$\$").trim()
        if (core.isNotEmpty() && FORMULA_CMD.containsMatchIn(core) && !CJK.containsMatchIn(core)) "\$\$$core\$\$" else line
    }

    /**
     * 面向 KaTeX（WebView）的规范化：
     * - 定界符前置转换 \(..\)->$..$、\[..\]->$$..$$（避免 markdown-it 转义破坏）。
     * - 模型有时输出 JLatexMath 方言 \bgcolor/\fgcolor，映射为 KaTeX 原生 \colorbox/\textcolor。
     * - 裸公式行包裹（跳过中文 prose 与已有 $$ 块）。
     */
    fun normalizeForKatex(md: String): String {
        var s = md
        s = Regex("\\\\\\[([\\s\\S]*?)\\\\\\]").replace(s) { "\$\$" + it.groupValues[1].trim() + "\$\$" }
        s = Regex("\\\\\\(([\\s\\S]*?)\\\\\\)").replace(s) { "\$" + it.groupValues[1].trim() + "\$" }
        s = mapCommands(s, mapOf("bgcolor" to "colorbox", "fgcolor" to "textcolor"))
        s = unwrapScalebox(s)
        s = fixKatexColors(s)
        s = wrapBareFormulaLines(s)
        return s
    }

    /**
     * 正文 KaTeX 渲染入口：把围栏代码块与行内代码整段保护起来，只对真正的 Markdown/LaTeX
     * 运行 normalizeForKatex。否则代码里的 `$`、`\(`、`\\`、`\frac`、`\bgcolor` 容易被
     * 当成公式改坏（正是之前“带 LaTeX 的代码块/模板排版异常”的来源）。
     */
    fun normalizePreservingCode(md: String): String = transformPreservingCode(md, ::normalize)

    fun normalizeForKatexPreservingCode(md: String): String = transformPreservingCode(md, ::normalizeForKatex)

    private fun transformPreservingCode(md: String, transform: (String) -> String): String {
        val chunks = ArrayList<String>()
        val mask = StringBuilder()
        var i = 0
        while (i < md.length) {
            val lineStart = i == 0 || md[i - 1] == '\n'
            if (lineStart) {
                var indent = i
                while (indent < md.length && md[indent] == ' ' && indent - i < 4) indent++
                if ((md.startsWith("```", indent) || md.startsWith("~~~", indent))) {
                    val marker = md[indent]
                    var run = indent
                    while (run < md.length && md[run] == marker) run++
                    val fenceLen = run - indent
                    var p = run
                    if (p < md.length && md[p] == '\r') p++
                    if (p < md.length && md[p] == '\n') p++
                    var closeEnd = md.length
                    while (p < md.length) {
                        var ls = p
                        while (ls < md.length && md[ls] == ' ') ls++
                        var q = ls
                        while (q < md.length && md[q] == marker) q++
                        if (q - ls >= fenceLen) {
                            var r = q
                            while (r < md.length && md[r] != '\n') r++
                            val tail = md.substring(q, r).trimEnd('\r', ' ', '\t')
                            if (tail.isEmpty()) {
                                closeEnd = if (r < md.length) r + 1 else r
                                break
                            }
                        }
                        val nl = md.indexOf('\n', p)
                        if (nl < 0) { p = md.length; break }
                        p = nl + 1
                    }
                    chunks += md.substring(i, closeEnd)
                    mask.append("\uE000C").append(chunks.lastIndex).append("\uE001")
                    i = closeEnd
                    continue
                }
            }
            if (md[i] == '`') {
                var k = i
                while (k < md.length && md[k] == '`') k++
                val len = k - i
                var p = k
                var found = -1
                while (p < md.length) {
                    if (md[p] == '`') {
                        var q = p
                        while (q < md.length && md[q] == '`') q++
                        if (q - p == len) { found = q; break }
                        p = q
                    } else p++
                }
                if (found > 0) {
                    chunks += md.substring(i, found)
                    mask.append("\uE000C").append(chunks.lastIndex).append("\uE001")
                    i = found
                    continue
                }
            }
            mask.append(md[i])
            i++
        }
        var normalized = transform(mask.toString())
        for ((idx, chunk) in chunks.withIndex()) {
            normalized = normalized.replace("\uE000C$idx\uE001", chunk)
        }
        return normalized
    }

    /** KaTeX 颜色需 #RRGGBB；把 colorbox/textcolor/fcolorbox 的裸 hex/[HTML] 颜色参数补 # */
    private fun fixKatexColors(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length && s[i + 1].isLetter()) {
                val (cmd, next) = readCmd(s, i)
                if (cmd == "colorbox" || cmd == "textcolor" || cmd == "fcolorbox") {
                    val n = if (cmd == "fcolorbox") 3 else 2
                    val parsed = readArgs(s, next, n)
                    if (parsed != null) {
                        val (args, end) = parsed
                        sb.append('\\').append(cmd)
                        for (a in 0 until n - 1) sb.append("{#").append(colorToHex(args[a])).append('}')
                        sb.append('{').append(fixKatexColors(args.last())).append('}')
                        i = end
                        continue
                    }
                }
                sb.append('\\').append(cmd)
                i = next
            } else {
                sb.append(s[i])
                i++
            }
        }
        return sb.toString()
    }

    /** KaTeX 不支持 \scalebox，解包保留内容（递归），避免整块渲染失败 */
    private fun unwrapScalebox(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length && s[i + 1].isLetter()) {
                val (cmd, next) = readCmd(s, i)
                if (cmd == "scalebox") {
                    val parsed = readArgs(s, next, 2)
                    if (parsed != null) {
                        val (args, end) = parsed
                        sb.append(unwrapScalebox(args[1]))
                        i = end
                        continue
                    }
                }
                sb.append('\\').append(cmd)
                i = next
            } else {
                sb.append(s[i])
                i++
            }
        }
        return sb.toString()
    }

    /** 把指定命令重写为目标命令（保留平衡花括号参数，递归处理内容） */
    private fun mapCommands(s: String, mapping: Map<String, String>): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length && s[i + 1].isLetter()) {
                val (cmd, next) = readCmd(s, i)
                val target = mapping[cmd]
                if (target != null) {
                    val parsed = readArgs(s, next, 2)
                    if (parsed != null) {
                        val (args, end) = parsed
                        sb.append('\\').append(target).append('{').append(args[0]).append("}{")
                            .append(mapCommands(args[1], mapping)).append('}')
                        i = end
                        continue
                    }
                }
                sb.append('\\').append(cmd)
                i = next
            } else {
                sb.append(s[i])
                i++
            }
        }
        return sb.toString()
    }

    private fun readCmd(s: String, i: Int): Pair<String, Int> {
        var j = i + 1
        while (j < s.length && s[j].isLetter()) j++
        return s.substring(i + 1, j) to j
    }

    private fun readArgs(s: String, start: Int, n: Int): Pair<List<String>, Int>? {
        var i = start
        val args = ArrayList<String>()
        repeat(n) {
            while (i < s.length && s[i].isWhitespace()) i++
            if (i >= s.length || s[i] != '{') return null
            var depth = 0
            val sb = StringBuilder()
            i++
            while (i < s.length) {
                val c = s[i]
                when {
                    c == '{' -> { depth++; sb.append(c) }
                    c == '}' -> {
                        if (depth == 0) { i++; args.add(sb.toString()); return@repeat }
                        depth--; sb.append(c)
                    }
                    c == '\\' && i + 1 < s.length -> { sb.append(c); i++; sb.append(s[i]) }
                    else -> sb.append(c)
                }
                i++
            }
            return null
        }
        return args to i
    }

    private val NAMED_COLORS = mapOf(
        "black" to "000000", "white" to "FFFFFF", "red" to "FF0000", "green" to "008000",
        "blue" to "0000FF", "yellow" to "FFFF00", "orange" to "FFA500", "purple" to "800080",
        "cyan" to "00FFFF", "magenta" to "FF00FF", "gray" to "808080", "grey" to "808080",
        "brown" to "A52A2A", "pink" to "FFC0CB", "lime" to "00FF00", "teal" to "008080",
        "violet" to "EE82EE", "gold" to "FFD700", "silver" to "C0C0C0", "navy" to "000080",
        "darkred" to "8B0000", "darkgreen" to "006400", "darkblue" to "00008B", "lightgray" to "D3D3D3",
    )

    fun colorToHex(raw: String): String {
        var c = raw.trim()
        val model = Regex("^\\[([a-zA-Z]+)]\\s*").find(c)
        if (model != null) {
            val modelName = model.groupValues[1]
            c = c.substring(model.range.last + 1).trim().removeSurrounding("{", "}").trim()
            // [rgb] 是 0–1 浮点，[RGB] 是 0–255 整数；之前 lowercase 后比较 "RGB" 分支永远不命中，
            // 导致 [RGB]{128,0,128} 被当浮点截成 FF00FF（真机颜色游戏页里紫色方块变洋红）。
            when (modelName) {
                "rgb" -> {
                    val p = c.split(",").map { it.trim().toFloatOrNull() ?: 0f }
                    if (p.size >= 3) return p.take(3).joinToString("") { (it.coerceIn(0f, 1f) * 255).toInt().toString(16).padStart(2, '0') }.uppercase()
                }
                "RGB" -> {
                    val p = c.split(",").map { it.trim().toIntOrNull() ?: 0 }
                    if (p.size >= 3) return p.take(3).joinToString("") { it.coerceIn(0, 255).toString(16).padStart(2, '0') }.uppercase()
                }
            }
        }
        c = c.removeSurrounding("{", "}").removePrefix("#").trim()
        NAMED_COLORS[c.lowercase()]?.let { return it }
        if (Regex("^[0-9a-fA-F]{6}$").matches(c)) return c.uppercase()
        if (Regex("^[0-9a-fA-F]{3}$").matches(c)) return c.map { "$it$it" }.joinToString("").uppercase()
        return "000000"
    }

    /** 读取可选 [model] 参数（如 [HTML]/[rgb]），返回 (模型串, 下一索引) */
    private fun readModel(s: String, start: Int): Pair<String, Int> {
        var i = start
        while (i < s.length && s[i].isWhitespace()) i++
        if (i < s.length && s[i] == '[') {
            val close = s.indexOf(']', i)
            if (close > i) return s.substring(i, close + 1) to (close + 1)
        }
        return "" to start
    }

    private fun rewriteColorCommands(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length && s[i + 1].isLetter()) {
                val (cmd, next) = readCmd(s, i)
                when (cmd) {
                    "textcolor", "colorbox", "fcolorbox" -> {
                        val (model, afterModel) = readModel(s, next)
                        val n = if (cmd == "fcolorbox") 3 else 2
                        val parsed = readArgs(s, afterModel, n)
                        if (parsed != null) {
                            val (args, end) = parsed
                            val inner = rewriteColorCommands(args.last())
                            when (cmd) {
                                "textcolor" -> sb.append("\\fgcolor{${colorToHex(model + args[0])}}{$inner}")
                                "colorbox" -> sb.append("\\bgcolor{${colorToHex(model + args[0])}}{$inner}")
                                "fcolorbox" -> sb.append("\\bgcolor{${colorToHex(model + args[1])}}{\\fgcolor{${colorToHex(model + args[0])}}{$inner}}")
                            }
                            i = end
                            continue
                        }
                    }
                }
                sb.append('\\').append(cmd)
                i = next
            } else {
                sb.append(s[i])
                i++
            }
        }
        return sb.toString()
    }

    /**
     * JLatexMath 不支持/命名不同的几个常用命令，提前改成它认识的原生命令：
     * \texttt -> \mathtt，\dfrac -> \frac，\blacksquare -> \rule，
     * \color{name}{body} -> \fgcolor{#RRGGBB}{body}（正文里常见的按组上色写法）。
     * 仅处理公式正文；代码块由 upper caller 先保护或用不到这条路径。
     */
    private fun rewriteJLatexCompat(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            if (s[i] == '\\' && i + 1 < s.length && s[i + 1].isLetter()) {
                val (cmd, next) = readCmd(s, i)
                when (cmd) {
                    "texttt" -> { sb.append("\\mathtt"); i = next; continue }
                    "textbf" -> { sb.append("\\mathbf"); i = next; continue }
                    "textit" -> { sb.append("\\mathit"); i = next; continue }
                    "textsf" -> { sb.append("\\mathsf"); i = next; continue }
                    "dfrac", "tfrac" -> { sb.append("\\frac"); i = next; continue }
                    "blacksquare" -> { sb.append("\\rule{0.78em}{0.78em}"); i = next; continue }
                    "color" -> {
                        val parsed = readArgs(s, next, 1)
                        if (parsed != null) {
                            val (args, end) = parsed
                            val body = readArgs(s, end, 1)
                            if (body != null) {
                                val (inner, bodyEnd) = body
                                sb.append("\\fgcolor{").append(colorToHex(args[0])).append("}{")
                                sb.append(rewriteJLatexCompat(inner[0])).append('}')
                                i = bodyEnd
                                continue
                            }
                        }
                        sb.append('\\').append(cmd); i = next; continue
                    }
                    else -> { sb.append('\\').append(cmd); i = next; continue }
                }
            }
            sb.append(s[i]); i++
        }
        return sb.toString()
    }

    /**
     * JLatexMath 的分组矩阵写法用 array 环境最稳；模型常用 pmatrix/bmatrix 包裹多行向量。
     * 这里把环境开始/结束替换为 \left(... \begin{array}{c} ... \end{array}\right) 等。
     */
    private fun rewriteMatrixEnvironments(s: String): String {
        var out = s
        val envs = mapOf(
            "pmatrix" to ("\\left(" to "\\right)"),
            "bmatrix" to ("\\left[" to "\\right]"),
            "Bmatrix" to ("\\left\\{" to "\\right\\}"),
            "vmatrix" to ("\\left|" to "\\right|"),
            "Vmatrix" to ("\\left\\|" to "\\right\\|"),
        )
        for ((env, brackets) in envs) {
            val begin = "\\begin{$env}"
            val end = "\\end{$env}"
            var from = 0
            while (true) {
                val start = out.indexOf(begin, from)
                if (start < 0) break
                val close = out.indexOf(end, start + begin.length)
                if (close < 0) break
                val body = out.substring(start + begin.length, close)
                val replacement = brackets.first + "\\begin{array}{c}" + body + "\\end{array}" + brackets.second
                out = out.replaceRange(start, close + end.length, replacement)
                from = start + replacement.length
            }
        }
        return out
    }
}
