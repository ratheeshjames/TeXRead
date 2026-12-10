package com.example.domain.parser

/**
 * Structured heading entry extracted from LaTeX \section, \subsection, \subsubsection commands.
 */
data class TocEntry(
    val id: String,
    val titleHtml: String,
    val plainTitle: String,
    val level: Int // 1 = section, 2 = subsection, 3 = subsubsection
)

/**
 * Complete output of the mobile-first LaTeX reflow engine.
 */
data class ParsedLatexDocument(
    val htmlBody: String,
    val toc: List<TocEntry>,
    val customColors: Map<String, RgbColor>,
    val suggestedTitle: String,
    val sectionCount: Int,
    val equationCount: Int,
    val plainTextPreview: String,
    val searchableText: String
)

/**
 * Mobile-First LaTeX Reflow Engine.
 *
 * Treats raw .tex documents (including dense A4 3-column print cheat sheets) as structured inputs:
 * 1. Extracts \definecolor RGB/HTML/rgb/gray definitions for WCAG theme adaptation.
 * 2. Strips desktop print constraints (multicols*, geometry, font sizes, spacing macros).
 * 3. Protects inline & block math delimiters before HTML escaping & macro expansion.
 * 4. Converts \colorbox{\parbox{...}} banners, hierarchical headings with TOC anchors,
 *    responsive scrollable tabular/tabularx/booktabs tables, nested itemize/enumerate lists,
 *    and inline typography/links into clean semantic HTML ready for offline KaTeX rendering.
 */
object LatexReflowParser {

    private data class MathToken(
        val latex: String,
        val isDisplay: Boolean,
        val countsAsEquation: Boolean
    )

    private val SYMBOL_ONLY_MATH = setOf(
        "\\star", "\\bullet", "\\rightarrow", "\\Rightarrow", "\\to", "\\leftrightarrow",
        "\\Leftarrow", "\\Leftrightarrow", "\\cdot", "\\times", "\\circ", "\\ast", "\\dagger",
        "\\checkmark", "\\diamond", "\\triangle", "\\blacktriangleright", "\\implies"
    )

    private val NAMED_STANDARD_COLORS = mapOf(
        "black" to RgbColor(28, 30, 33),
        "white" to RgbColor(250, 249, 246),
        "red" to RgbColor(186, 42, 42),
        "blue" to RgbColor(25, 76, 150),
        "green" to RgbColor(34, 118, 66),
        "teal" to RgbColor(18, 110, 118),
        "purple" to RgbColor(112, 48, 148),
        "orange" to RgbColor(196, 98, 22),
        "brown" to RgbColor(128, 74, 42),
        "gray" to RgbColor(102, 108, 118),
        "darkgray" to RgbColor(68, 72, 80),
        "lightgray" to RgbColor(228, 231, 236),
        "navy" to RgbColor(15, 52, 96),
        "crimson" to RgbColor(180, 40, 40)
    )

    private val DISPLAY_MATH_ENVS = setOf(
        "equation", "equation*",
        "align", "align*",
        "gather", "gather*",
        "multline", "multline*",
        "eqnarray", "eqnarray*",
        "flalign", "flalign*"
    )

    fun parse(rawLatex: String): ParsedLatexDocument {
        val normalized = rawLatex.replace("\r\n", "\n").replace("\r", "\n")
        val withoutComments = stripLatexComments(normalized)

        // 1. Extract custom colors from entire document (primarily preamble)
        val customColors = extractCustomColors(withoutComments)

        // Extract explicit \title{...} if present
        val preambleTitle = extractCommandArg(withoutComments, "title")

        // 2. Isolate document body if \begin{document} exists
        var body = extractDocumentBody(withoutComments)

        // 3. Strip desktop print constraints and layout commands
        body = stripDesktopPrintConstraints(body)

        // 4. Protect math blocks & inline math before HTML escaping or macro parsing
        val mathTokens = mutableListOf<MathToken>()
        body = protectMathExpressions(body, mathTokens)

        // 5. Parse structural blocks (banners, headings, tables, lists, callouts, paragraphs)
        val tocEntries = mutableListOf<TocEntry>()
        var bannerTitle: String? = null

        val renderedHtml = parseBlockStream(
            input = body,
            mathTokens = mathTokens,
            tocEntries = tocEntries,
            onBannerTitleFound = { found ->
                if (bannerTitle == null && found.isNotBlank()) {
                    bannerTitle = found
                }
            }
        )

        // 6. Restore math expressions cleanly (HTML-escaped so browser parser preserves <, >, &)
        val finalHtml = restoreMathTokens(renderedHtml, mathTokens)

        // 7. Compute suggested title and searchable plain text
        val suggestedTitle = buildSuggestedTitle(preambleTitle, bannerTitle, tocEntries)
        val equationCount = mathTokens.count { it.countsAsEquation }
        val plainText = extractPlainSearchableText(finalHtml)
        val preview = plainText.take(240).trim()

        return ParsedLatexDocument(
            htmlBody = finalHtml,
            toc = tocEntries,
            customColors = customColors,
            suggestedTitle = suggestedTitle,
            sectionCount = tocEntries.size,
            equationCount = equationCount,
            plainTextPreview = preview,
            searchableText = plainText
        )
    }

    /**
     * Quick lightweight analysis for live editor feedback (sections, equations, suggested title).
     */
    fun quickAnalyze(rawLatex: String): Triple<String, Int, Int> {
        val parsed = parse(rawLatex)
        return Triple(parsed.suggestedTitle, parsed.sectionCount, parsed.equationCount)
    }

    private fun stripLatexComments(input: String): String {
        val sb = StringBuilder(input.length)
        val lines = input.split('\n')
        for ((lineIdx, line) in lines.withIndex()) {
            var i = 0
            while (i < line.length) {
                if (line[i] == '%') {
                    // Count preceding backslashes
                    var bsCount = 0
                    var k = i - 1
                    while (k >= 0 && line[k] == '\\') {
                        bsCount++
                        k--
                    }
                    if (bsCount % 2 == 0) {
                        // Real LaTeX comment — stop reading this line
                        break
                    }
                }
                sb.append(line[i])
                i++
            }
            if (lineIdx < lines.lastIndex) sb.append('\n')
        }
        return sb.toString()
    }

    private fun extractCustomColors(source: String): Map<String, RgbColor> {
        val colors = LinkedHashMap<String, RgbColor>(NAMED_STANDARD_COLORS)

        // \definecolor{name}{RGB}{r, g, b}
        val rgbIntRegex = Regex("""\\definecolor\{([^}]+)\}\{RGB\}\{\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*\}""")
        rgbIntRegex.findAll(source).forEach { match ->
            val name = match.groupValues[1].trim().lowercase()
            val r = match.groupValues[2].toIntOrNull() ?: return@forEach
            val g = match.groupValues[3].toIntOrNull() ?: return@forEach
            val b = match.groupValues[4].toIntOrNull() ?: return@forEach
            colors[name] = RgbColor(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
        }

        // \definecolor{name}{rgb}{0.1, 0.2, 0.3}
        val rgbFloatRegex = Regex("""\\definecolor\{([^}]+)\}\{rgb\}\{\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*\}""")
        rgbFloatRegex.findAll(source).forEach { match ->
            val name = match.groupValues[1].trim().lowercase()
            val r = ((match.groupValues[2].toDoubleOrNull() ?: return@forEach) * 255).toInt()
            val g = ((match.groupValues[3].toDoubleOrNull() ?: return@forEach) * 255).toInt()
            val b = ((match.groupValues[4].toDoubleOrNull() ?: return@forEach) * 255).toInt()
            colors[name] = RgbColor(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
        }

        // \definecolor{name}{HTML}{RRGGBB}
        val htmlRegex = Regex("""\\definecolor\{([^}]+)\}\{HTML\}\{\s*#?([0-9A-Fa-f]{6})\s*\}""")
        htmlRegex.findAll(source).forEach { match ->
            val name = match.groupValues[1].trim().lowercase()
            RgbColor.fromHex(match.groupValues[2])?.let { colors[name] = it }
        }

        // \definecolor{name}{gray}{0.5}
        val grayRegex = Regex("""\\definecolor\{([^}]+)\}\{gray\}\{\s*([\d.]+)\s*\}""")
        grayRegex.findAll(source).forEach { match ->
            val name = match.groupValues[1].trim().lowercase()
            val v = ((match.groupValues[2].toDoubleOrNull() ?: return@forEach) * 255).toInt().coerceIn(0, 255)
            colors[name] = RgbColor(v, v, v)
        }

        return colors
    }

    private fun extractDocumentBody(source: String): String {
        val beginIdx = source.indexOf("\\begin{document}")
        val start = if (beginIdx >= 0) beginIdx + "\\begin{document}".length else 0
        val endIdx = source.indexOf("\\end{document}", start)
        val end = if (endIdx >= 0) endIdx else source.length
        return source.substring(start, end)
    }

    private fun stripDesktopPrintConstraints(input: String): String {
        var s = input

        // Strip preamble directives if pasted without \begin{document}
        val preambleLineCommands = listOf(
            "documentclass", "usepackage", "geometry", "babelprovide", "babelfont",
            "definecolor", "setlist", "pagestyle", "thispagestyle", "hypersetup",
            "author", "date", "title", "bibliographystyle"
        )
        for (cmd in preambleLineCommands) {
            s = removeCommandWithArgs(s, cmd, optionalCount = 1, requiredCount = if (cmd == "definecolor") 3 else if (cmd == "babelfont") 2 else 1)
        }

        // Multi-argument layout/print constraints
        s = removeCommandWithArgs(s, "setlength", optionalCount = 0, requiredCount = 2)
        s = removeCommandWithArgs(s, "addtolength", optionalCount = 0, requiredCount = 2)
        s = removeCommandWithArgs(s, "renewcommand", optionalCount = 1, requiredCount = 2)
        s = removeCommandWithArgs(s, "titleformat", optionalCount = 1, requiredCount = 5, trailingOptional = true)
        s = removeCommandWithArgs(s, "titlespacing*", optionalCount = 0, requiredCount = 4)
        s = removeCommandWithArgs(s, "titlespacing", optionalCount = 0, requiredCount = 4)
        s = removeCommandWithArgs(s, "linespread", optionalCount = 0, requiredCount = 1)
        s = removeCommandWithArgs(s, "vspace*", optionalCount = 0, requiredCount = 1)
        s = removeCommandWithArgs(s, "vspace", optionalCount = 0, requiredCount = 1)
        s = removeCommandWithArgs(s, "hspace*", optionalCount = 0, requiredCount = 1)
        s = removeCommandWithArgs(s, "hspace", optionalCount = 0, requiredCount = 1)

        // Strip multicols / multicols* wrappers while preserving all interior content
        s = s.replace(Regex("""\\begin\{multicols\*?\}\{[^}]*\}(?:\[[^\]]*\])?"""), "\n")
        s = s.replace(Regex("""\\end\{multicols\*?\}"""), "\n")

        // Unwrap center / flushleft / flushright / minipage wrappers
        s = s.replace(Regex("""\\begin\{(?:center|flushleft|flushright)\}"""), "\n")
        s = s.replace(Regex("""\\end\{(?:center|flushleft|flushright)\}"""), "\n")
        s = s.replace(Regex("""\\begin\{minipage\}(?:\[[^\]]*\])?\{[^}]*\}"""), "\n")
        s = s.replace(Regex("""\\end\{minipage\}"""), "\n")

        // Strip print font-size and spacing switches
        val sizeSwitches = Regex(
            """\\(?:tiny|scriptsize|footnotesize|small|normalsize|large|Large|LARGE|huge|Huge|selectfont|noindent|centering|raggedright|raggedleft|newpage|clearpage|cleardoublepage|pagebreak|columnbreak|maketitle|tableofcontents|medskip|bigskip|smallskip|normalfont)(?![a-zA-Z])"""
        )
        s = s.replace(sizeSwitches, "")

        return s
    }

    private fun protectMathExpressions(input: String, tokens: MutableList<MathToken>): String {
        val out = StringBuilder(input.length)
        var i = 0
        val n = input.length

        while (i < n) {
            // 1. Display math environments: \begin{equation*}, \begin{align*}, etc.
            if (input.startsWith("\\begin{", i)) {
                val closeBrace = input.indexOf('}', i + 7)
                if (closeBrace > i + 7) {
                    val envName = input.substring(i + 7, closeBrace).trim()
                    if (envName in DISPLAY_MATH_ENVS) {
                        val endTag = "\\end{$envName}"
                        val endPos = input.indexOf(endTag, closeBrace + 1)
                        if (endPos != -1) {
                            val inner = input.substring(closeBrace + 1, endPos).trim()
                            val katexInner = when {
                                envName.startsWith("align") || envName.startsWith("flalign") || envName.startsWith("eqnarray") ->
                                    "\\begin{aligned}\n$inner\n\\end{aligned}"
                                envName.startsWith("gather") ->
                                    "\\begin{gathered}\n$inner\n\\end{gathered}"
                                else -> inner
                            }
                            val idx = tokens.size
                            tokens.add(MathToken(katexInner, isDisplay = true, countsAsEquation = true))
                            out.append("\n\nTEXMATHBLOCK").append(idx).append("END\n\n")
                            i = endPos + endTag.length
                            continue
                        }
                    }
                }
            }

            // 2. \[ ... \] display math
            if (i + 1 < n && input[i] == '\\' && input[i + 1] == '[') {
                val endPos = input.indexOf("\\]", i + 2)
                if (endPos != -1) {
                    val inner = input.substring(i + 2, endPos).trim()
                    val idx = tokens.size
                    tokens.add(MathToken(inner, isDisplay = true, countsAsEquation = true))
                    out.append("\n\nTEXMATHBLOCK").append(idx).append("END\n\n")
                    i = endPos + 2
                    continue
                }
            }

            // 3. \( ... \) inline math
            if (i + 1 < n && input[i] == '\\' && input[i + 1] == '(') {
                val endPos = input.indexOf("\\)", i + 2)
                if (endPos != -1) {
                    val inner = input.substring(i + 2, endPos).trim()
                    val idx = tokens.size
                    tokens.add(MathToken(inner, isDisplay = false, countsAsEquation = isMeaningfulEquation(inner)))
                    out.append("TEXMATHINLINE").append(idx).append("END")
                    i = endPos + 2
                    continue
                }
            }

            // 4. Escaped \$ -> leave untouched for inline processor
            if (i + 1 < n && input[i] == '\\' && input[i + 1] == '$') {
                out.append("\\$")
                i += 2
                continue
            }

            // 5. $$ ... $$ display math
            if (i + 1 < n && input[i] == '$' && input[i + 1] == '$') {
                val endPos = findUnescapedDelimiter(input, "$$", i + 2)
                if (endPos != -1) {
                    val inner = input.substring(i + 2, endPos).trim()
                    val idx = tokens.size
                    tokens.add(MathToken(inner, isDisplay = true, countsAsEquation = true))
                    out.append("\n\nTEXMATHBLOCK").append(idx).append("END\n\n")
                    i = endPos + 2
                    continue
                }
            }

            // 6. $ ... $ inline math
            if (input[i] == '$') {
                val endPos = findInlineDollarEnd(input, i + 1)
                if (endPos != -1) {
                    val inner = input.substring(i + 1, endPos).trim()
                    val idx = tokens.size
                    tokens.add(MathToken(inner, isDisplay = false, countsAsEquation = isMeaningfulEquation(inner)))
                    out.append("TEXMATHINLINE").append(idx).append("END")
                    i = endPos + 1
                    continue
                }
            }

            out.append(input[i])
            i++
        }

        return out.toString()
    }

    private fun isMeaningfulEquation(latex: String): Boolean {
        val trimmed = latex.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed in SYMBOL_ONLY_MATH) return false
        // Plain single number like $60$ or $3$ without operators/commands isn't a formula
        if (trimmed.matches(Regex("""^\d+(?:\.\d+)?$"""))) return false
        return true
    }

    private fun findUnescapedDelimiter(input: String, delimiter: String, start: Int): Int {
        var i = start
        while (i <= input.length - delimiter.length) {
            if (input.startsWith(delimiter, i) && !isEscaped(input, i)) {
                return i
            }
            i++
        }
        return -1
    }

    private fun findInlineDollarEnd(input: String, start: Int): Int {
        var i = start
        while (i < input.length) {
            if (input[i] == '\n' && i + 1 < input.length && input[i + 1] == '\n') {
                // Do not span across paragraph breaks for stray single $
                return -1
            }
            if (input[i] == '$' && !isEscaped(input, i)) {
                return i
            }
            i++
        }
        return -1
    }

    private fun isEscaped(input: String, index: Int): Boolean {
        var bs = 0
        var k = index - 1
        while (k >= 0 && input[k] == '\\') {
            bs++
            k--
        }
        return bs % 2 == 1
    }

    /**
     * Parses top-level and nested structural blocks into semantic HTML.
     */
    private fun parseBlockStream(
        input: String,
        mathTokens: List<MathToken>,
        tocEntries: MutableList<TocEntry>,
        onBannerTitleFound: (String) -> Unit
    ): String {
        val html = StringBuilder()
        val paraBuffer = StringBuilder()
        var i = 0
        val n = input.length

        fun flushParagraph() {
            val raw = paraBuffer.toString().trim()
            paraBuffer.clear()
            if (raw.isEmpty()) return

            // Split on blank lines into clean paragraphs
            val parts = raw.split(Regex("""\n\s*\n+"""))
            for (part in parts) {
                val trimmed = part.trim()
                if (trimmed.isEmpty()) continue
                // Check if this paragraph is exclusively a single display math placeholder
                if (trimmed.matches(Regex("""^TEXMATHBLOCK\d+END$"""))) {
                    html.append(trimmed).append('\n')
                } else {
                    val formatted = formatInline(trimmed)
                    if (formatted.isNotBlank()) {
                        html.append(wrapSemanticParagraph(formatted)).append('\n')
                    }
                }
            }
        }

        while (i < n) {
            // Check for block-level constructs at current position (skipping leading spaces on a line)
            val lineStart = i == 0 || input[i - 1] == '\n'
            val scanIdx = if (lineStart) skipHorizontalWhitespace(input, i) else i

            // 1. \colorbox{bg}{\parbox{...}{...}} Header Banner
            if (input.startsWith("\\colorbox{", scanIdx) || input.startsWith("\\fcolorbox{", scanIdx)) {
                val bannerResult = tryParseBanner(input, scanIdx, mathTokens)
                if (bannerResult != null) {
                    flushParagraph()
                    html.append(bannerResult.html).append('\n')
                    onBannerTitleFound(bannerResult.plainTitle)
                    i = bannerResult.nextIndex
                    continue
                }
            }

            // 2. Headings: \section, \subsection, \subsubsection
            val headingMatch = tryParseHeading(input, scanIdx, mathTokens, tocEntries)
            if (headingMatch != null) {
                flushParagraph()
                html.append(headingMatch.first).append('\n')
                i = headingMatch.second
                continue
            }

            // 3. Environments: tabular, tabularx, longtable, itemize, enumerate, description, tcolorbox, quote, abstract, verbatim
            if (input.startsWith("\\begin{", scanIdx)) {
                val closeBrace = input.indexOf('}', scanIdx + 7)
                if (closeBrace > scanIdx + 7) {
                    val envName = input.substring(scanIdx + 7, closeBrace).trim()
                    when (envName) {
                        "tabularx", "tabular", "longtable" -> {
                            val endInfo = findMatchingEndEnv(input, envName, closeBrace + 1)
                            if (endInfo != null) {
                                flushParagraph()
                                val envBody = input.substring(closeBrace + 1, endInfo.first)
                                html.append(parseTableEnvironment(envName, envBody)).append('\n')
                                i = endInfo.second
                                continue
                            }
                        }
                        "itemize", "enumerate", "description" -> {
                            val endInfo = findMatchingEndEnv(input, envName, closeBrace + 1)
                            if (endInfo != null) {
                                flushParagraph()
                                val envBody = input.substring(closeBrace + 1, endInfo.first)
                                html.append(
                                    parseListEnvironment(
                                        envName = envName,
                                        envBody = envBody,
                                        mathTokens = mathTokens,
                                        tocEntries = tocEntries,
                                        onBannerTitleFound = onBannerTitleFound
                                    )
                                ).append('\n')
                                i = endInfo.second
                                continue
                            }
                        }
                        "tcolorbox", "quote", "quotation", "abstract" -> {
                            val endInfo = findMatchingEndEnv(input, envName, closeBrace + 1)
                            if (endInfo != null) {
                                flushParagraph()
                                var inner = input.substring(closeBrace + 1, endInfo.first).trim()
                                var boxTitle: String? = null
                                if (inner.startsWith("[")) {
                                    val opt = readOptionalBracket(inner, 0)
                                    if (opt != null) {
                                        val titleMatch = Regex("""title\s*=\s*\{?([^,\]]+)\}?""").find(opt.first)
                                        boxTitle = titleMatch?.groupValues?.get(1)?.trim()
                                        inner = inner.substring(opt.second).trim()
                                    }
                                }
                                val innerHtml = parseBlockStream(inner, mathTokens, tocEntries, onBannerTitleFound)
                                html.append("<div class=\"tex-callout\">")
                                if (!boxTitle.isNullOrBlank()) {
                                    html.append("<div class=\"tex-callout-title\">")
                                        .append(formatInline(boxTitle))
                                        .append("</div>")
                                }
                                html.append(innerHtml).append("</div>\n")
                                i = endInfo.second
                                continue
                            }
                        }
                        "verbatim", "lstlisting" -> {
                            val endInfo = findMatchingEndEnv(input, envName, closeBrace + 1)
                            if (endInfo != null) {
                                flushParagraph()
                                val rawCode = input.substring(closeBrace + 1, endInfo.first).trim('\n')
                                html.append("<pre class=\"tex-pre\"><code>")
                                    .append(escapeHtml(rawCode))
                                    .append("</code></pre>\n")
                                i = endInfo.second
                                continue
                            }
                        }
                    }
                }
            }

            // 4. Standalone horizontal rule
            if (lineStart && (input.startsWith("\\hrule", scanIdx) || input.startsWith("\\rule{", scanIdx))) {
                val endOfRule = if (input.startsWith("\\hrule", scanIdx)) {
                    scanIdx + 6
                } else {
                    val g1 = readBracedGroup(input, scanIdx + 5)
                    val g2 = g1?.let { readBracedGroup(input, skipWhitespace(input, it.second)) }
                    g2?.second ?: (scanIdx + 5)
                }
                flushParagraph()
                html.append("<hr class=\"tex-rule\"/>\n")
                i = endOfRule
                continue
            }

            // Regular character goes into paragraph buffer
            paraBuffer.append(input[i])
            i++
        }

        flushParagraph()
        return html.toString()
    }

    private data class BannerResult(val html: String, val plainTitle: String, val nextIndex: Int)

    private fun tryParseBanner(
        input: String,
        startIdx: Int,
        mathTokens: List<MathToken>
    ): BannerResult? {
        val isFColorBox = input.startsWith("\\fcolorbox{", startIdx)
        var cursor = startIdx + if (isFColorBox) "\\fcolorbox".length else "\\colorbox".length
        val bgGroup = readBracedGroup(input, cursor) ?: return null
        val bgName = bgGroup.first.trim().lowercase()
        cursor = skipWhitespace(input, bgGroup.second)
        if (isFColorBox) {
            // \fcolorbox{frame}{bg}{content}
            val realBgGroup = readBracedGroup(input, cursor) ?: return null
            cursor = skipWhitespace(input, realBgGroup.second)
            val contentGroup = readBracedGroup(input, cursor) ?: return null
            return buildBannerIfBlock(realBgGroup.first.trim().lowercase(), contentGroup.first, contentGroup.second, mathTokens)
        }
        val contentGroup = readBracedGroup(input, cursor) ?: return null
        return buildBannerIfBlock(bgName, contentGroup.first, contentGroup.second, mathTokens)
    }

    private fun buildBannerIfBlock(
        bgName: String,
        rawContent: String,
        nextIdx: Int,
        mathTokens: List<MathToken>
    ): BannerResult? {
        // Only elevate to a full-width header banner card if it wraps a \parbox or contains \hfill
        if (!rawContent.contains("\\parbox") && !rawContent.contains("\\hfill")) {
            return null
        }
        var inner = rawContent.trim()
        val parboxIdx = inner.indexOf("\\parbox")
        if (parboxIdx >= 0) {
            var c = parboxIdx + "\\parbox".length
            c = skipWhitespace(inner, c)
            if (c < inner.length && inner[c] == '[') {
                readOptionalBracket(inner, c)?.let { c = skipWhitespace(inner, it.second) }
            }
            val widthGroup = readBracedGroup(inner, c)
            if (widthGroup != null) {
                val bodyGroup = readBracedGroup(inner, skipWhitespace(inner, widthGroup.second))
                if (bodyGroup != null) {
                    inner = bodyGroup.first.trim()
                }
            }
        }

        // Remove explicit \color{white} inside banner since the card handles high-contrast ink
        inner = removeCommandWithArgs(inner, "color", optionalCount = 0, requiredCount = 1).trim()

        val parts = inner.split("\\hfill", limit = 2)
        val leftRaw = parts[0].trim()
        val rightRaw = parts.getOrNull(1)?.trim().orEmpty()

        val leftHtml = formatInline(leftRaw)
        val rightHtml = if (rightRaw.isNotEmpty()) formatInline(rightRaw) else ""
        val plainTitle = cleanPlainLabel(leftRaw, mathTokens)

        val safeColorKey = bgName.replace(Regex("[^a-z0-9_-]"), "")
        val html = buildString {
            append("<header class=\"tex-banner\" data-banner-color=\"").append(safeColorKey).append("\">")
            append("<div class=\"tex-banner-title\">").append(leftHtml).append("</div>")
            if (rightHtml.isNotEmpty()) {
                append("<div class=\"tex-banner-chip\">").append(rightHtml).append("</div>")
            }
            append("</header>")
        }
        return BannerResult(html, plainTitle, nextIdx)
    }

    private fun tryParseHeading(
        input: String,
        startIdx: Int,
        mathTokens: List<MathToken>,
        tocEntries: MutableList<TocEntry>
    ): Pair<String, Int>? {
        val candidates = listOf(
            "\\subsubsection*" to 3,
            "\\subsubsection" to 3,
            "\\subsection*" to 2,
            "\\subsection" to 2,
            "\\section*" to 1,
            "\\section" to 1
        )
        for ((cmd, level) in candidates) {
            if (input.startsWith(cmd, startIdx)) {
                val afterCmd = startIdx + cmd.length
                if (afterCmd < input.length && input[afterCmd].isLetter()) continue
                var c = skipWhitespace(input, afterCmd)
                if (c < input.length && input[c] == '[') {
                    readOptionalBracket(input, c)?.let { c = skipWhitespace(input, it.second) }
                }
                val arg = readBracedGroup(input, c) ?: return null
                val rawTitle = arg.first.trim()
                val secId = "sec_${tocEntries.size}"
                val titleHtml = formatInline(rawTitle)
                val plainTitle = cleanPlainLabel(rawTitle, mathTokens)

                tocEntries.add(
                    TocEntry(
                        id = secId,
                        titleHtml = titleHtml,
                        plainTitle = plainTitle,
                        level = level
                    )
                )

                val tag = when (level) {
                    1 -> "h1"
                    2 -> "h2"
                    else -> "h3"
                }
                val html = "<$tag id=\"$secId\" class=\"tex-heading tex-h$level\" data-sec-id=\"$secId\">$titleHtml</$tag>"
                return html to arg.second
            }
        }
        return null
    }

    private fun parseTableEnvironment(envName: String, envBody: String): String {
        var cursor = skipWhitespace(envBody, 0)

        // tabularx takes {width} before {colspec}
        if (envName == "tabularx") {
            readBracedGroup(envBody, cursor)?.let { cursor = skipWhitespace(envBody, it.second) }
        }
        // Optional vertical alignment [t]/[c]/[b]
        if (cursor < envBody.length && envBody[cursor] == '[') {
            readOptionalBracket(envBody, cursor)?.let { cursor = skipWhitespace(envBody, it.second) }
        }
        // Column specification { ... }
        val colSpecGroup = readBracedGroup(envBody, cursor)
        val colAlignments = if (colSpecGroup != null) {
            cursor = colSpecGroup.second
            parseColumnAlignments(colSpecGroup.first)
        } else {
            emptyList()
        }

        val tableBodyRaw = envBody.substring(cursor).trim()

        // Track whether \midrule separates header rows from body rows
        val hasMidrule = tableBodyRaw.contains("\\midrule")
        val normalizedBody = tableBodyRaw
            .replace("\\toprule", "")
            .replace("\\bottomrule", "")
            .replace(Regex("""\\cline\{[^}]*\}"""), "")
            .replace(Regex("""\\cmidrule(?:\([^)]*\))?\{[^}]*\}"""), "")

        val headerRows = mutableListOf<List<String>>()
        val bodyRows = mutableListOf<List<String>>()

        if (hasMidrule) {
            val split = normalizedBody.split("\\midrule", limit = 2)
            headerRows.addAll(extractTableRows(split[0]))
            bodyRows.addAll(extractTableRows(split.getOrElse(1) { "" }))
        } else {
            val allRows = extractTableRows(normalizedBody)
            if (allRows.isNotEmpty()) {
                headerRows.add(allRows.first())
                if (allRows.size > 1) bodyRows.addAll(allRows.drop(1))
            }
        }

        return buildString {
            append("<div class=\"table-scroll-wrapper\"><table class=\"tex-table\">")
            if (headerRows.isNotEmpty()) {
                append("<thead>")
                for (row in headerRows) {
                    append("<tr>")
                    row.forEachIndexed { colIdx, cell ->
                        val align = colAlignments.getOrElse(colIdx) { "left" }
                        append("<th class=\"align-").append(align).append("\">")
                            .append(formatInline(cell.trim()))
                            .append("</th>")
                    }
                    append("</tr>")
                }
                append("</thead>")
            }
            if (bodyRows.isNotEmpty()) {
                append("<tbody>")
                for (row in bodyRows) {
                    append("<tr>")
                    row.forEachIndexed { colIdx, cell ->
                        val align = colAlignments.getOrElse(colIdx) { "left" }
                        append("<td class=\"align-").append(align).append("\">")
                            .append(formatInline(cell.trim()))
                            .append("</td>")
                    }
                    append("</tr>")
                }
                append("</tbody>")
            }
            append("</table></div>")
        }
    }

    private fun parseColumnAlignments(spec: String): List<String> {
        val alignments = mutableListOf<String>()
        var i = 0
        while (i < spec.length) {
            when (val ch = spec[i]) {
                '@', '>', '<', '!' -> {
                    i++
                    readBracedGroup(spec, i)?.let { i = it.second }
                }
                'p', 'm', 'b' -> {
                    alignments.add("left")
                    i++
                    readBracedGroup(spec, i)?.let { i = it.second }
                }
                'l', 'X' -> {
                    alignments.add("left")
                    i++
                }
                'c' -> {
                    alignments.add("center")
                    i++
                }
                'r' -> {
                    alignments.add("right")
                    i++
                }
                else -> i++
            }
        }
        return alignments
    }

    private fun extractTableRows(section: String): List<List<String>> {
        val cleaned = section
            .replace("\\hline", "")
            .replace(Regex("""\\rowcolor\{[^}]*\}"""), "")
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        // Split rows on \\ (ignoring optional [spacing] after \\)
        val rawRows = splitTopLevelRowBreaks(cleaned)
        val rows = mutableListOf<List<String>>()
        for (rawRow in rawRows) {
            val trimmed = rawRow.trim()
            if (trimmed.isEmpty()) continue
            val cells = splitTopLevelAmpersands(trimmed)
            if (cells.any { it.isNotBlank() }) {
                rows.add(cells)
            }
        }
        return rows
    }

    private fun splitTopLevelRowBreaks(input: String): List<String> {
        val rows = mutableListOf<String>()
        val current = StringBuilder()
        var braceDepth = 0
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '{' && !isEscaped(input, i)) {
                braceDepth++
                current.append(ch)
                i++
            } else if (ch == '}' && !isEscaped(input, i)) {
                braceDepth = (braceDepth - 1).coerceAtLeast(0)
                current.append(ch)
                i++
            } else if (braceDepth == 0 && i + 1 < input.length && ch == '\\' && input[i + 1] == '\\') {
                rows.add(current.toString())
                current.clear()
                i += 2
                // Skip optional [2pt] row spacing
                val ws = skipHorizontalWhitespace(input, i)
                if (ws < input.length && input[ws] == '[') {
                    readOptionalBracket(input, ws)?.let { i = it.second }
                }
            } else {
                current.append(ch)
                i++
            }
        }
        if (current.isNotBlank()) rows.add(current.toString())
        return rows
    }

    private fun splitTopLevelAmpersands(row: String): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var braceDepth = 0
        var i = 0
        while (i < row.length) {
            val ch = row[i]
            if (ch == '{' && !isEscaped(row, i)) {
                braceDepth++
                current.append(ch)
            } else if (ch == '}' && !isEscaped(row, i)) {
                braceDepth = (braceDepth - 1).coerceAtLeast(0)
                current.append(ch)
            } else if (ch == '&' && braceDepth == 0 && !isEscaped(row, i)) {
                cells.add(current.toString())
                current.clear()
            } else {
                current.append(ch)
            }
            i++
        }
        cells.add(current.toString())
        return cells
    }

    private fun parseListEnvironment(
        envName: String,
        envBody: String,
        mathTokens: List<MathToken>,
        tocEntries: MutableList<TocEntry>,
        onBannerTitleFound: (String) -> Unit
    ): String {
        var body = envBody.trim()
        // Strip optional enumitem options e.g. [leftmargin=*, label=...]
        if (body.startsWith("[")) {
            readOptionalBracket(body, 0)?.let { body = body.substring(it.second).trim() }
        }

        // Split top-level \item occurrences while respecting nested list environments
        val items = splitTopLevelItems(body)
        val tag = if (envName == "enumerate") "ol" else "ul"
        val cssClass = "tex-list tex-$envName"

        return buildString {
            append("<$tag class=\"$cssClass\">")
            for ((optLabel, itemBody) in items) {
                append("<li>")
                if (!optLabel.isNullOrBlank()) {
                    append("<strong class=\"tex-item-label\">")
                        .append(formatInline(optLabel))
                        .append("</strong> ")
                }
                val containsNestedBlock = itemBody.contains("\\begin{")
                if (containsNestedBlock) {
                    append(parseBlockStream(itemBody, mathTokens, tocEntries, onBannerTitleFound))
                } else {
                    append(highlightAnswerBadges(formatInline(itemBody.trim())))
                }
                append("</li>")
            }
            append("</$tag>")
        }
    }

    private fun splitTopLevelItems(body: String): List<Pair<String?, String>> {
        val result = mutableListOf<Pair<String?, String>>()
        var envDepth = 0
        var currentLabel: String? = null
        val currentContent = StringBuilder()
        var started = false
        var i = 0
        val n = body.length

        while (i < n) {
            if (body.startsWith("\\begin{", i)) {
                envDepth++
                currentContent.append("\\begin{")
                i += 7
                continue
            }
            if (body.startsWith("\\end{", i)) {
                envDepth = (envDepth - 1).coerceAtLeast(0)
                currentContent.append("\\end{")
                i += 5
                continue
            }
            if (envDepth == 0 && body.startsWith("\\item", i)) {
                val after = i + 5
                if (after >= n || !body[after].isLetter()) {
                    if (started) {
                        result.add(currentLabel to currentContent.toString().trim())
                        currentContent.clear()
                    }
                    started = true
                    var next = skipHorizontalWhitespace(body, after)
                    currentLabel = null
                    if (next < n && body[next] == '[') {
                        readOptionalBracket(body, next)?.let {
                            currentLabel = it.first.trim()
                            next = it.second
                        }
                    }
                    i = next
                    continue
                }
            }
            if (started) {
                currentContent.append(body[i])
            }
            i++
        }
        if (started && (currentContent.isNotBlank() || !currentLabel.isNullOrBlank())) {
            result.add(currentLabel to currentContent.toString().trim())
        }
        return result
    }

    /**
     * Converts inline LaTeX formatting macros and typography into safe, clean HTML.
     */
    private fun formatInline(raw: String): String {
        val sb = StringBuilder(raw.length + 32)
        var i = 0
        val n = raw.length

        while (i < n) {
            val ch = raw[i]

            if (ch == '\\') {
                // Escaped single-char symbols
                if (i + 1 < n) {
                    val next = raw[i + 1]
                    when (next) {
                        '&' -> { sb.append("&amp;"); i += 2; continue }
                        '%' -> { sb.append('%'); i += 2; continue }
                        '$' -> { sb.append('$'); i += 2; continue }
                        '_' -> { sb.append('_'); i += 2; continue }
                        '#' -> { sb.append('#'); i += 2; continue }
                        '{' -> { sb.append('{'); i += 2; continue }
                        '}' -> { sb.append('}'); i += 2; continue }
                        '\\' -> {
                            sb.append("<br/>")
                            i += 2
                            val ws = skipHorizontalWhitespace(raw, i)
                            if (ws < n && raw[ws] == '[') {
                                readOptionalBracket(raw, ws)?.let { i = it.second }
                            }
                            continue
                        }
                        ',' , ';', ':', ' ' -> { sb.append(' '); i += 2; continue }
                        '~' -> { sb.append('~'); i += 2; continue }
                        '-' -> { i += 2; continue } // discretionary hyphen \-
                    }
                }

                // Read command name
                var cmdEnd = i + 1
                while (cmdEnd < n && raw[cmdEnd].isLetter()) cmdEnd++
                val cmd = raw.substring(i + 1, cmdEnd)
                if (cmd.isEmpty()) {
                    i++
                    continue
                }

                when (cmd) {
                    "textbf", "mathbf" -> {
                        val g = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        if (g != null) {
                            sb.append("<strong>").append(formatInline(g.first)).append("</strong>")
                            i = g.second
                            continue
                        }
                    }
                    "textit", "emph", "textsl" -> {
                        val g = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        if (g != null) {
                            sb.append("<em>").append(formatInline(g.first)).append("</em>")
                            i = g.second
                            continue
                        }
                    }
                    "texttt" -> {
                        val g = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        if (g != null) {
                            sb.append("<code class=\"tex-code\">").append(formatInline(g.first)).append("</code>")
                            i = g.second
                            continue
                        }
                    }
                    "underline" -> {
                        val g = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        if (g != null) {
                            sb.append("<u>").append(formatInline(g.first)).append("</u>")
                            i = g.second
                            continue
                        }
                    }
                    "textsc" -> {
                        val g = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        if (g != null) {
                            sb.append("<span class=\"small-caps\">").append(formatInline(g.first)).append("</span>")
                            i = g.second
                            continue
                        }
                    }
                    "text", "textrm", "textsf", "mbox" -> {
                        val g = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        if (g != null) {
                            sb.append(formatInline(g.first))
                            i = g.second
                            continue
                        }
                    }
                    "textcolor" -> {
                        val colorGroup = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        val textGroup = colorGroup?.let { readBracedGroup(raw, skipWhitespace(raw, it.second)) }
                        if (colorGroup != null && textGroup != null) {
                            val safeColor = colorGroup.first.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "")
                            sb.append("<span class=\"tex-colored\" data-tex-color=\"")
                                .append(safeColor)
                                .append("\">")
                                .append(formatInline(textGroup.first))
                                .append("</span>")
                            i = textGroup.second
                            continue
                        }
                    }
                    "colorbox" -> {
                        val colorGroup = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        val textGroup = colorGroup?.let { readBracedGroup(raw, skipWhitespace(raw, it.second)) }
                        if (colorGroup != null && textGroup != null) {
                            val safeColor = colorGroup.first.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "")
                            sb.append("<span class=\"tex-inline-badge\" data-bg-color=\"")
                                .append(safeColor)
                                .append("\">")
                                .append(formatInline(textGroup.first))
                                .append("</span>")
                            i = textGroup.second
                            continue
                        }
                    }
                    "href" -> {
                        val urlGroup = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        val labelGroup = urlGroup?.let { readBracedGroup(raw, skipWhitespace(raw, it.second)) }
                        if (urlGroup != null && labelGroup != null) {
                            val safeUrl = sanitizeUrl(urlGroup.first.trim())
                            if (safeUrl != null) {
                                sb.append("<a class=\"tex-link\" href=\"")
                                    .append(escapeHtml(safeUrl))
                                    .append("\">")
                                    .append(formatInline(labelGroup.first))
                                    .append("</a>")
                            } else {
                                sb.append(formatInline(labelGroup.first))
                            }
                            i = labelGroup.second
                            continue
                        }
                    }
                    "url" -> {
                        val urlGroup = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        if (urlGroup != null) {
                            val rawUrl = urlGroup.first.trim()
                            val safeUrl = sanitizeUrl(rawUrl)
                            if (safeUrl != null) {
                                sb.append("<a class=\"tex-link\" href=\"")
                                    .append(escapeHtml(safeUrl))
                                    .append("\">")
                                    .append(escapeHtml(rawUrl))
                                    .append("</a>")
                            } else {
                                sb.append(escapeHtml(rawUrl))
                            }
                            i = urlGroup.second
                            continue
                        }
                    }
                    "footnote" -> {
                        val g = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        if (g != null) {
                            sb.append("<span class=\"tex-footnote\">(")
                                .append(formatInline(g.first))
                                .append(")</span>")
                            i = g.second
                            continue
                        }
                    }
                    "color" -> {
                        // Standalone \color{...} switch — consume argument quietly
                        val g = readBracedGroup(raw, skipWhitespace(raw, cmdEnd))
                        i = g?.second ?: cmdEnd
                        continue
                    }
                    "hfill", "newline" -> {
                        sb.append(' ')
                        i = cmdEnd
                        continue
                    }
                    "dots", "ldots" -> { sb.append("&hellip;"); i = cmdEnd; continue }
                    "textdegree" -> { sb.append("&deg;"); i = cmdEnd; continue }
                    "texttimes" -> { sb.append("&times;"); i = cmdEnd; continue }
                    "textendash" -> { sb.append("&ndash;"); i = cmdEnd; continue }
                    "textemdash" -> { sb.append("&mdash;"); i = cmdEnd; continue }
                    "LaTeX" -> { sb.append("LaTeX"); i = cmdEnd; continue }
                    "TeX" -> { sb.append("TeX"); i = cmdEnd; continue }
                    "par" -> { sb.append("<br/>"); i = cmdEnd; continue }
                    else -> {
                        // Unknown command: if followed by braced argument, gracefully unwrap its text
                        val ws = skipWhitespace(raw, cmdEnd)
                        if (ws < n && raw[ws] == '{') {
                            val g = readBracedGroup(raw, ws)
                            if (g != null) {
                                sb.append(formatInline(g.first))
                                i = g.second
                                continue
                            }
                        }
                        i = cmdEnd
                        continue
                    }
                }
            }

            // Grouping braces `{ ... }` in prose — unwrap cleanly
            if (ch == '{') {
                val g = readBracedGroup(raw, i)
                if (g != null) {
                    sb.append(formatInline(g.first))
                    i = g.second
                    continue
                }
            }
            if (ch == '}') {
                i++
                continue
            }

            // Typography ligatures
            if (raw.startsWith("---", i)) { sb.append("&mdash;"); i += 3; continue }
            if (raw.startsWith("--", i)) { sb.append("&ndash;"); i += 2; continue }
            if (raw.startsWith("``", i)) { sb.append("&ldquo;"); i += 2; continue }
            if (raw.startsWith("''", i)) { sb.append("&rdquo;"); i += 2; continue }
            if (ch == '~') { sb.append("&nbsp;"); i++; continue }

            // Safe HTML escaping
            when (ch) {
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '&' -> sb.append("&amp;")
                '\n' -> sb.append(' ')
                else -> sb.append(ch)
            }
            i++
        }

        return sb.toString().replace(Regex(" {2,}"), " ").trim()
    }

    private fun wrapSemanticParagraph(formattedHtml: String): String {
        val withAnswers = highlightAnswerBadges(formattedHtml)

        val bracketTagMatch = STUDY_BRACKET_TAG_REGEX.matchEntire(withAnswers)
        if (bracketTagMatch != null) {
            val tag = bracketTagMatch.groupValues[1].trim()
            val body = bracketTagMatch.groupValues[2].trim()
            return "<article class=\"tex-study-item\"><span class=\"tex-study-tag\">$tag</span><div class=\"tex-study-body\">$body</div></article>"
        }

        val namedTagMatch = STUDY_NAMED_TAG_REGEX.matchEntire(withAnswers)
        if (namedTagMatch != null) {
            val tag = namedTagMatch.groupValues[1].trim().trimEnd(':', '.')
            val body = namedTagMatch.groupValues[2].trim()
            return "<article class=\"tex-study-item\"><span class=\"tex-study-tag\">$tag</span><div class=\"tex-study-body\">$body</div></article>"
        }

        return "<p class=\"tex-para\">$withAnswers</p>"
    }

    private fun highlightAnswerBadges(html: String): String {
        var out = BOLD_ANSWER_REGEX.replace(html) { match ->
            val label = match.groupValues[1].trim()
            "<span class=\"tex-answer-badge\">$label</span>"
        }
        // Catch unbolded inline "Ans: (A)" patterns not already wrapped in a badge
        if (!out.contains("tex-answer-badge")) {
            out = PLAIN_ANSWER_REGEX.replace(out) { match ->
                val label = match.groupValues[1].trim()
                "<span class=\"tex-answer-badge\">$label</span>"
            }
        }
        return out
    }

    private fun restoreMathTokens(html: String, tokens: List<MathToken>): String {
        var result = html
        val blockRegex = Regex("""TEXMATHBLOCK(\d+)END""")
        result = blockRegex.replace(result) { match ->
            val idx = match.groupValues[1].toInt()
            val token = tokens[idx]
            val escapedMath = escapeHtml(token.latex)
            "<div class=\"math-block-scroll\"><div class=\"math-block\">\$\$${escapedMath}\$\$</div></div>"
        }
        val inlineRegex = Regex("""TEXMATHINLINE(\d+)END""")
        result = inlineRegex.replace(result) { match ->
            val idx = match.groupValues[1].toInt()
            val token = tokens[idx]
            val escapedMath = escapeHtml(token.latex)
            val isSymbolOnly = token.latex.trim() in SYMBOL_ONLY_MATH
            val cssClass = if (isSymbolOnly) "math-inline math-sym" else "math-inline math-eq"
            "<span class=\"$cssClass\">\$${escapedMath}\$</span>"
        }
        return result
    }

    private val STUDY_BRACKET_TAG_REGEX = Regex(
        """^<strong>(\[[A-Za-z0-9\-_/.]+\])</strong>\s*(.+)$""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    private val STUDY_NAMED_TAG_REGEX = Regex(
        """^<strong>((?:Example|Problem|Question|Exercise|Case|Q)\s*\d+[:.]?)</strong>\s*(.+)$""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    private val BOLD_ANSWER_REGEX = Regex(
        """<strong>((?:Ans|Answer)\s*:\s*[^<]+?)</strong>""",
        setOf(RegexOption.IGNORE_CASE)
    )

    private val PLAIN_ANSWER_REGEX = Regex(
        """\b((?:Ans|Answer)\s*:\s*\([A-Za-z0-9]+\))""",
        setOf(RegexOption.IGNORE_CASE)
    )

    private fun buildSuggestedTitle(
        preambleTitle: String?,
        bannerTitle: String?,
        tocEntries: List<TocEntry>
    ): String {
        val candidate = listOfNotNull(
            preambleTitle?.takeIf { it.isNotBlank() },
            bannerTitle?.takeIf { it.isNotBlank() },
            tocEntries.firstOrNull()?.plainTitle?.takeIf { it.isNotBlank() }
        ).firstOrNull() ?: "Untitled LaTeX Note"

        return candidate
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(80)
    }

    private fun cleanPlainLabel(raw: String, mathTokens: List<MathToken>): String {
        var s = raw
        // Restore inline math into lightweight human-readable form for TOC labels
        s = Regex("""TEXMATHINLINE(\d+)END""").replace(s) { m ->
            val idx = m.groupValues[1].toIntOrNull()
            val latex = idx?.let { mathTokens.getOrNull(it)?.latex } ?: ""
            latex
                .replace(Regex("""\\(?:text|mathrm|mathbf|mathit)\{([^}]*)\}"""), "$1")
                .replace("\\rightarrow", "→")
                .replace("\\Rightarrow", "⇒")
                .replace("\\to", "→")
                .replace("\\star", "★")
                .replace("\\bullet", "•")
                .replace("{", "")
                .replace("}", "")
                .replace("\\", "")
        }
        s = s
            .replace("\\&", "&")
            .replace("\\%", "%")
            .replace("\\$", "$")
            .replace("\\_", "_")
            .replace("---", "—")
            .replace("--", "–")
            .replace(Regex("""\\[a-zA-Z]+\*?"""), "")
            .replace("{", "")
            .replace("}", "")
            .replace(Regex("\\s+"), " ")
            .trim()
        return s
    }

    private fun extractPlainSearchableText(html: String): String {
        return html
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&ndash;", "–")
            .replace("&mdash;", "—")
            .replace("&nbsp;", " ")
            .replace("&ldquo;", "\"")
            .replace("&rdquo;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun extractCommandArg(source: String, command: String): String? {
        val marker = "\\$command"
        var idx = source.indexOf(marker)
        while (idx != -1) {
            val after = idx + marker.length
            if (after < source.length && !source[after].isLetter()) {
                val g = readBracedGroup(source, skipWhitespace(source, after))
                if (g != null) return cleanPlainLabel(g.first, emptyList())
            }
            idx = source.indexOf(marker, after)
        }
        return null
    }

    private fun removeCommandWithArgs(
        input: String,
        command: String,
        optionalCount: Int,
        requiredCount: Int,
        trailingOptional: Boolean = false
    ): String {
        val marker = "\\$command"
        val out = StringBuilder(input.length)
        var i = 0
        val n = input.length
        while (i < n) {
            if (input.startsWith(marker, i)) {
                val after = i + marker.length
                val validBoundary = after >= n || (!input[after].isLetter() && input[after] != '*')
                if (validBoundary) {
                    var c = after
                    repeat(optionalCount) {
                        val ws = skipWhitespace(input, c)
                        if (ws < n && input[ws] == '[') {
                            readOptionalBracket(input, ws)?.let { c = it.second }
                        }
                    }
                    repeat(requiredCount) {
                        val ws = skipWhitespace(input, c)
                        if (ws < n && input[ws] == '{') {
                            readBracedGroup(input, ws)?.let { c = it.second }
                        }
                    }
                    if (trailingOptional) {
                        val ws = skipWhitespace(input, c)
                        if (ws < n && input[ws] == '[') {
                            readOptionalBracket(input, ws)?.let { c = it.second }
                        }
                    }
                    i = c
                    continue
                }
            }
            out.append(input[i])
            i++
        }
        return out.toString()
    }

    private fun findMatchingEndEnv(input: String, envName: String, startFrom: Int): Pair<Int, Int>? {
        val beginToken = "\\begin{$envName}"
        val endToken = "\\end{$envName}"
        var depth = 1
        var i = startFrom
        while (i < input.length) {
            val nextBegin = input.indexOf(beginToken, i)
            val nextEnd = input.indexOf(endToken, i)
            if (nextEnd == -1) return null
            if (nextBegin != -1 && nextBegin < nextEnd) {
                depth++
                i = nextBegin + beginToken.length
            } else {
                depth--
                if (depth == 0) {
                    return nextEnd to (nextEnd + endToken.length)
                }
                i = nextEnd + endToken.length
            }
        }
        return null
    }

    private fun readBracedGroup(input: String, startIdx: Int): Pair<String, Int>? {
        if (startIdx >= input.length || input[startIdx] != '{') return null
        var depth = 0
        var i = startIdx
        while (i < input.length) {
            val ch = input[i]
            if (ch == '{' && !isEscaped(input, i)) {
                depth++
            } else if (ch == '}' && !isEscaped(input, i)) {
                depth--
                if (depth == 0) {
                    return input.substring(startIdx + 1, i) to (i + 1)
                }
            }
            i++
        }
        return null
    }

    private fun readOptionalBracket(input: String, startIdx: Int): Pair<String, Int>? {
        if (startIdx >= input.length || input[startIdx] != '[') return null
        var depth = 0
        var i = startIdx
        while (i < input.length) {
            val ch = input[i]
            if (ch == '[' && !isEscaped(input, i)) {
                depth++
            } else if (ch == ']' && !isEscaped(input, i)) {
                depth--
                if (depth == 0) {
                    return input.substring(startIdx + 1, i) to (i + 1)
                }
            }
            i++
        }
        return null
    }

    private fun skipWhitespace(input: String, startIdx: Int): Int {
        var i = startIdx
        while (i < input.length && input[i].isWhitespace()) i++
        return i
    }

    private fun skipHorizontalWhitespace(input: String, startIdx: Int): Int {
        var i = startIdx
        while (i < input.length && (input[i] == ' ' || input[i] == '\t')) i++
        return i
    }

    private fun sanitizeUrl(url: String): String? {
        val lower = url.lowercase()
        return if (lower.startsWith("https://") || lower.startsWith("http://") || lower.startsWith("mailto:")) {
            url
        } else {
            null
        }
    }

    private fun escapeHtml(text: String): String {
        val sb = StringBuilder(text.length + 16)
        for (ch in text) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
