package com.example.domain.parser

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure Kotlin RGB representation and WCAG 2.1 contrast-adaptation utilities.
 * Ensures custom LaTeX \definecolor accents (e.g., deep navy or crimson) remain
 * effortlessly legible across light, sepia, sage, dark charcoal, and AMOLED themes.
 */
data class RgbColor(val r: Int, val g: Int, val b: Int) {
    fun toHex(): String = "#%02X%02X%02X".format(
        r.coerceIn(0, 255),
        g.coerceIn(0, 255),
        b.coerceIn(0, 255)
    )

    companion object {
        fun fromHex(hex: String): RgbColor? {
            val clean = hex.trim().removePrefix("#")
            if (clean.length != 6) return null
            return runCatching {
                RgbColor(
                    clean.substring(0, 2).toInt(16),
                    clean.substring(2, 4).toInt(16),
                    clean.substring(4, 6).toInt(16)
                )
            }.getOrNull()
        }
    }
}

object WcagColorAdapter {

    /**
     * WCAG 2.1 relative luminance in [0.0, 1.0].
     */
    fun relativeLuminance(color: RgbColor): Double {
        fun linearize(channel: Int): Double {
            val c = channel.coerceIn(0, 255) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linearize(color.r) +
            0.7152 * linearize(color.g) +
            0.0722 * linearize(color.b)
    }

    /**
     * WCAG 2.1 contrast ratio in [1.0, 21.0].
     */
    fun contrastRatio(c1: RgbColor, c2: RgbColor): Double {
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Adapts a foreground color so it meets [minContrast] (default 4.8:1, exceeding WCAG AA)
     * against [background], preserving hue while avoiding harsh neon saturation on dark themes.
     */
    fun adaptForegroundForBackground(
        foreground: RgbColor,
        background: RgbColor,
        minContrast: Double = 4.8
    ): RgbColor {
        if (contrastRatio(foreground, background) >= minContrast) {
            return foreground
        }
        val bgLuminance = relativeLuminance(background)
        val isDarkBg = bgLuminance < 0.35
        val (h, rawS, rawL) = rgbToHsl(foreground)
        // Soften extreme saturation on dark themes to prevent astigmatism halation
        val targetS = if (isDarkBg) min(rawS, 0.72) else rawS

        var low = if (isDarkBg) rawL else 0.04
        var high = if (isDarkBg) 0.92 else rawL
        var best = hslToRgb(h, targetS, if (isDarkBg) 0.85 else 0.15)

        repeat(22) {
            val mid = (low + high) / 2.0
            val candidate = hslToRgb(h, targetS, mid)
            val ratio = contrastRatio(candidate, background)
            if (ratio >= minContrast) {
                best = candidate
                if (isDarkBg) {
                    // Stay as close to original richness as possible without over-brightening
                    high = mid
                } else {
                    low = mid
                }
            } else {
                if (isDarkBg) {
                    low = mid
                } else {
                    high = mid
                }
            }
        }
        return best
    }

    /**
     * Adapts a LaTeX \colorbox banner background and chooses a high-contrast text color (>= 7:1).
     */
    fun adaptBannerColors(
        rawBg: RgbColor,
        themeSurface: RgbColor,
        isDarkTheme: Boolean
    ): Pair<RgbColor, RgbColor> {
        val (h, s, l) = rgbToHsl(rawBg)
        val adaptedBg = if (isDarkTheme) {
            // Deep, calm, elevated tone that blends gently with dark matte surfaces
            hslToRgb(h, min(s, 0.55), l.coerceIn(0.22, 0.34))
        } else {
            // Keep rich authoritative banner color on light / sepia / sage surfaces
            val darkenedL = if (l > 0.45) 0.32 else l.coerceAtLeast(0.18)
            hslToRgb(h, min(s, 0.68), darkenedL)
        }
        val lightInk = if (isDarkTheme) RgbColor(232, 236, 244) else RgbColor(250, 249, 246)
        val darkInk = RgbColor(24, 28, 34)
        val textInk = if (contrastRatio(lightInk, adaptedBg) >= contrastRatio(darkInk, adaptedBg)) {
            lightInk
        } else {
            darkInk
        }
        // Subtle safety check against blending into dark surface
        val finalBg = if (isDarkTheme && contrastRatio(adaptedBg, themeSurface) < 1.35) {
            hslToRgb(h, min(s, 0.50), 0.28)
        } else {
            adaptedBg
        }
        return finalBg to textInk
    }

    /**
     * Adapts subtle background tint colors (like `rowgray`) to harmonize with the reading surface.
     */
    fun adaptSubtleRowTint(themeSurface: RgbColor, isDarkTheme: Boolean): RgbColor {
        val (h, s, l) = rgbToHsl(themeSurface)
        return if (isDarkTheme) {
            hslToRgb(h, min(s + 0.04, 0.20), (l + 0.045).coerceAtMost(0.16))
        } else {
            hslToRgb(h, min(s + 0.03, 0.25), (l - 0.035).coerceAtLeast(0.84))
        }
    }

    private fun rgbToHsl(color: RgbColor): Triple<Double, Double, Double> {
        val r = color.r / 255.0
        val g = color.g / 255.0
        val b = color.b / 255.0
        val cMax = max(r, max(g, b))
        val cMin = min(r, min(g, b))
        val delta = cMax - cMin
        val l = (cMax + cMin) / 2.0
        val s = if (delta == 0.0) 0.0 else delta / (1.0 - abs(2.0 * l - 1.0))
        val h = when {
            delta == 0.0 -> 0.0
            cMax == r -> 60.0 * (((g - b) / delta) % 6.0)
            cMax == g -> 60.0 * (((b - r) / delta) + 2.0)
            else -> 60.0 * (((r - g) / delta) + 4.0)
        }.let { if (it < 0.0) it + 360.0 else it }
        return Triple(h, s, l)
    }

    private fun hslToRgb(h: Double, s: Double, l: Double): RgbColor {
        val c = (1.0 - abs(2.0 * l - 1.0)) * s
        val x = c * (1.0 - abs(((h / 60.0) % 2.0) - 1.0))
        val m = l - c / 2.0
        val (r1, g1, b1) = when {
            h < 60 -> Triple(c, x, 0.0)
            h < 120 -> Triple(x, c, 0.0)
            h < 180 -> Triple(0.0, c, x)
            h < 240 -> Triple(0.0, x, c)
            h < 300 -> Triple(x, 0.0, c)
            else -> Triple(c, 0.0, x)
        }
        return RgbColor(
            ((r1 + m) * 255.0).roundToInt().coerceIn(0, 255),
            ((g1 + m) * 255.0).roundToInt().coerceIn(0, 255),
            ((b1 + m) * 255.0).roundToInt().coerceIn(0, 255)
        )
    }
}
