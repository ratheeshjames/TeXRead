package com.example

import com.example.domain.parser.LatexReflowParser
import com.example.domain.parser.RgbColor
import com.example.domain.parser.WcagColorAdapter
import com.example.ui.theme.ReadingTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LatexReflowParserTest {

    @Test
    fun parsesStarterMechanicalEngineeringTexCleanly() {
        val sampleFile = File("src/main/assets/starter_dynamics.tex")
        assertTrue("starter_dynamics.tex should exist", sampleFile.exists())
        val raw = sampleFile.readText(Charsets.UTF_8)

        val parsed = LatexReflowParser.parse(raw)

        // 1. Custom colors extracted accurately
        assertEquals(RgbColor(15, 52, 96), parsed.customColors["primary"])
        assertEquals(RgbColor(180, 40, 40), parsed.customColors["accent"])
        assertEquals(RgbColor(246, 248, 250), parsed.customColors["rowgray"])

        // 2. Desktop print constraints stripped
        assertFalse(parsed.htmlBody.contains("\\begin{multicols"))
        assertFalse(parsed.htmlBody.contains("\\scriptsize"))
        assertFalse(parsed.htmlBody.contains("\\linespread"))
        assertFalse(parsed.htmlBody.contains("\\documentclass"))

        // 3. Banner & chip rendered
        assertTrue(parsed.htmlBody.contains("class=\"tex-banner\""))
        assertTrue(parsed.htmlBody.contains("class=\"tex-banner-chip\""))
        assertTrue(parsed.suggestedTitle.contains("DYNAMICS OF MACHINES"))

        // 4. TOC indexed across all subsections & PYQ subsubsections
        assertTrue("Expected > 20 TOC entries, got ${parsed.toc.size}", parsed.toc.size >= 25)
        assertEquals("sec_0", parsed.toc.first().id)

        // 5. Responsive scrollable table rendered with thead & tbody
        assertTrue(parsed.htmlBody.contains("class=\"table-scroll-wrapper\""))
        assertTrue(parsed.htmlBody.contains("<table class=\"tex-table\">"))
        assertTrue(parsed.htmlBody.contains("<thead>"))
        assertTrue(parsed.htmlBody.contains("<tbody>"))

        // 6. Lists & equations preserved with equation vs symbol highlighting classes
        assertTrue(parsed.htmlBody.contains("<ul class=\"tex-list tex-itemize\">"))
        assertTrue(parsed.htmlBody.contains("<ol class=\"tex-list tex-enumerate\">"))
        assertTrue("Expected > 50 equations, got ${parsed.equationCount}", parsed.equationCount >= 50)
        assertTrue(parsed.htmlBody.contains("class=\"math-inline math-eq\""))
        assertTrue(parsed.htmlBody.contains("class=\"math-inline math-sym\""))

        // 7. Structured PYQ study items & highlighted answer badges
        assertTrue(parsed.htmlBody.contains("class=\"tex-study-item\""))
        assertTrue(parsed.htmlBody.contains("<span class=\"tex-study-tag\">[21-Q25]</span>"))
        assertTrue(parsed.htmlBody.contains("<span class=\"tex-answer-badge\">Ans: (C)</span>"))
    }

    @Test
    fun formatsExampleBlocksAndDistinguishesMathEquationsFromSymbols() {
        val tex = """
            \textbf{Example 1:} Compute velocity ${'$'}v = \sqrt{2gh}${'$'} ${'$'}\rightarrow${'$'} \textbf{Ans: (B)}.
        """.trimIndent()

        val parsed = LatexReflowParser.parse(tex)
        assertTrue(parsed.htmlBody.contains("<article class=\"tex-study-item\">"))
        assertTrue(parsed.htmlBody.contains("<span class=\"tex-study-tag\">Example 1</span>"))
        assertTrue(parsed.htmlBody.contains("class=\"math-inline math-eq\""))
        assertTrue(parsed.htmlBody.contains("class=\"math-inline math-sym\""))
        assertTrue(parsed.htmlBody.contains("<span class=\"tex-answer-badge\">Ans: (B)</span>"))
    }

    @Test
    fun wcagColorAdapterLiftsDarkNavyAndCrimsonOnDarkBackgrounds() {
        val navy = RgbColor(15, 52, 96)
        val crimson = RgbColor(180, 40, 40)
        val charcoalBg = RgbColor(22, 24, 29)
        val amoledBg = RgbColor(0, 0, 0)

        val adaptedNavyCharcoal = WcagColorAdapter.adaptForegroundForBackground(navy, charcoalBg, 4.8)
        val adaptedCrimsonCharcoal = WcagColorAdapter.adaptForegroundForBackground(crimson, charcoalBg, 4.8)
        val adaptedNavyAmoled = WcagColorAdapter.adaptForegroundForBackground(navy, amoledBg, 4.8)

        assertTrue(WcagColorAdapter.contrastRatio(adaptedNavyCharcoal, charcoalBg) >= 4.8)
        assertTrue(WcagColorAdapter.contrastRatio(adaptedCrimsonCharcoal, charcoalBg) >= 4.8)
        assertTrue(WcagColorAdapter.contrastRatio(adaptedNavyAmoled, amoledBg) >= 4.8)
    }

    @Test
    fun allReadingThemesHaveAccessibleEquationAndAnswerContrast() {
        ReadingTheme.entries.forEach { theme ->
            val bg = RgbColor.fromHex(theme.bgHex)
            val mathInk = RgbColor.fromHex(theme.mathInkHex)
            val answerInk = RgbColor.fromHex(theme.answerInkHex)

            assertNotNull("Valid bgHex for ${theme.id}", bg)
            assertNotNull("Valid mathInkHex for ${theme.id}", mathInk)
            assertNotNull("Valid answerInkHex for ${theme.id}", answerInk)

            val mathContrast = WcagColorAdapter.contrastRatio(mathInk!!, bg!!)
            val answerContrast = WcagColorAdapter.contrastRatio(answerInk!!, bg)

            assertTrue(
                "Expected mathInk WCAG AA >= 4.5 for ${theme.id}, got $mathContrast",
                mathContrast >= 4.5
            )
            assertTrue(
                "Expected answerInk WCAG AA >= 4.5 for ${theme.id}, got $answerContrast",
                answerContrast >= 4.5
            )
        }
    }

    @Test
    fun protectsDisplayMathAndEscapesHtmlAngleBrackets() {
        val tex = """
            \section*{Inequalities & Alignment}
            Inline check: ${'$'}a < b${'$'} and ${'$'}N > 80${'$'}.
            \begin{align*}
            F &= m a \\
            E &= \frac{1}{2} m v^2
            \end{align*}
            Nested list:
            \begin{itemize}
              \item Outer item
              \begin{enumerate}
                \item Inner numbered
              \end{enumerate}
            \end{itemize}
        """.trimIndent()

        val parsed = LatexReflowParser.parse(tex)
        assertTrue(parsed.htmlBody.contains("a &lt; b"))
        assertTrue(parsed.htmlBody.contains("N &gt; 80"))
        assertTrue(parsed.htmlBody.contains("class=\"math-block-scroll\""))
        assertTrue(parsed.htmlBody.contains("\\begin{aligned}"))
        assertTrue(parsed.htmlBody.contains("<ol class=\"tex-list tex-enumerate\">"))
    }
}
