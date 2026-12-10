package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.domain.parser.RgbColor
import com.example.domain.parser.WcagColorAdapter
import org.json.JSONObject

/**
 * 5 Curated Eye-Care Reading Themes engineered for zero-eyestrain multi-hour study.
 */
enum class ReadingTheme(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean,
    val bgHex: String,
    val inkHex: String,
    val mutedInkHex: String,
    val accentHex: String,
    val secondaryAccentHex: String,
    val surfaceCardHex: String,
    val borderRgba: String,
    val tableHeaderRgba: String,
    val bgColor: Color,
    val inkColor: Color,
    val mutedInkColor: Color,
    val accentColor: Color,
    val secondaryAccentColor: Color,
    val surfaceCardColor: Color,
    val surfaceElevatedColor: Color,
    val outlineColor: Color
) {
    PAPER_DAYLIGHT(
        id = "paper_daylight",
        displayName = "Paper Daylight",
        subtitle = "Warm crisp paper",
        isDark = false,
        bgHex = "#FAF9F6",
        inkHex = "#1C1E21",
        mutedInkHex = "#5A606B",
        accentHex = "#0F3460",
        secondaryAccentHex = "#B42828",
        surfaceCardHex = "#F1EFE9",
        borderRgba = "rgba(28, 30, 33, 0.12)",
        tableHeaderRgba = "rgba(15, 52, 96, 0.08)",
        bgColor = Color(0xFFFAF9F6),
        inkColor = Color(0xFF1C1E21),
        mutedInkColor = Color(0xFF5A606B),
        accentColor = Color(0xFF0F3460),
        secondaryAccentColor = Color(0xFFB42828),
        surfaceCardColor = Color(0xFFF1EFE9),
        surfaceElevatedColor = Color(0xFFFFFFFF),
        outlineColor = Color(0xFFD5D2CA)
    ),
    WARM_SEPIA(
        id = "warm_sepia",
        displayName = "Warm Sepia",
        subtitle = "Low-glare book mode",
        isDark = false,
        bgHex = "#F4ECD8",
        inkHex = "#2B2118",
        mutedInkHex = "#6B5847",
        accentHex = "#8C2D19",
        secondaryAccentHex = "#5D4037",
        surfaceCardHex = "#EADFC4",
        borderRgba = "rgba(43, 33, 24, 0.14)",
        tableHeaderRgba = "rgba(140, 45, 25, 0.09)",
        bgColor = Color(0xFFF4ECD8),
        inkColor = Color(0xFF2B2118),
        mutedInkColor = Color(0xFF6B5847),
        accentColor = Color(0xFF8C2D19),
        secondaryAccentColor = Color(0xFF5D4037),
        surfaceCardColor = Color(0xFFEADFC4),
        surfaceElevatedColor = Color(0xFFF9F3E4),
        outlineColor = Color(0xFFD2C3A3)
    ),
    SAGE_EYE_REST(
        id = "sage_eye_rest",
        displayName = "Sage Eye-Rest",
        subtitle = "Botanical soft tint",
        isDark = false,
        bgHex = "#EBF1EC",
        inkHex = "#1B2620",
        mutedInkHex = "#4E6156",
        accentHex = "#2D5A43",
        secondaryAccentHex = "#9E3B33",
        surfaceCardHex = "#DFEAE1",
        borderRgba = "rgba(27, 38, 32, 0.13)",
        tableHeaderRgba = "rgba(45, 90, 67, 0.10)",
        bgColor = Color(0xFFEBF1EC),
        inkColor = Color(0xFF1B2620),
        mutedInkColor = Color(0xFF4E6156),
        accentColor = Color(0xFF2D5A43),
        secondaryAccentColor = Color(0xFF9E3B33),
        surfaceCardColor = Color(0xFFDFEAE1),
        surfaceElevatedColor = Color(0xFFF4F8F5),
        outlineColor = Color(0xFFC2D2C6)
    ),
    CHARCOAL_NIGHT(
        id = "charcoal_night",
        displayName = "Charcoal Night",
        subtitle = "Low-halation matte",
        isDark = true,
        bgHex = "#16181D",
        inkHex = "#D5D9E2",
        mutedInkHex = "#8E96A6",
        accentHex = "#7FA9E3",
        secondaryAccentHex = "#E07A7A",
        surfaceCardHex = "#20242C",
        borderRgba = "rgba(213, 217, 226, 0.13)",
        tableHeaderRgba = "rgba(127, 169, 227, 0.14)",
        bgColor = Color(0xFF16181D),
        inkColor = Color(0xFFD5D9E2),
        mutedInkColor = Color(0xFF8E96A6),
        accentColor = Color(0xFF7FA9E3),
        secondaryAccentColor = Color(0xFFE07A7A),
        surfaceCardColor = Color(0xFF20242C),
        surfaceElevatedColor = Color(0xFF262B35),
        outlineColor = Color(0xFF343A46)
    ),
    AMOLED_MIDNIGHT(
        id = "amoled_midnight",
        displayName = "AMOLED Midnight",
        subtitle = "True black dark-room",
        isDark = true,
        bgHex = "#000000",
        inkHex = "#C4C9D4",
        mutedInkHex = "#7E8594",
        accentHex = "#739FD8",
        secondaryAccentHex = "#D67272",
        surfaceCardHex = "#101216",
        borderRgba = "rgba(196, 201, 212, 0.14)",
        tableHeaderRgba = "rgba(115, 159, 216, 0.14)",
        bgColor = Color(0xFF000000),
        inkColor = Color(0xFFC4C9D4),
        mutedInkColor = Color(0xFF7E8594),
        accentColor = Color(0xFF739FD8),
        secondaryAccentColor = Color(0xFFD67272),
        surfaceCardColor = Color(0xFF101216),
        surfaceElevatedColor = Color(0xFF161920),
        outlineColor = Color(0xFF262A34)
    );

    fun toColorScheme(): ColorScheme {
        return if (isDark) {
            darkColorScheme(
                primary = accentColor,
                onPrimary = Color(0xFF0D1420),
                primaryContainer = surfaceElevatedColor,
                onPrimaryContainer = inkColor,
                secondary = secondaryAccentColor,
                onSecondary = Color(0xFF1A0D0D),
                secondaryContainer = surfaceCardColor,
                onSecondaryContainer = inkColor,
                background = bgColor,
                onBackground = inkColor,
                surface = bgColor,
                onSurface = inkColor,
                surfaceVariant = surfaceCardColor,
                onSurfaceVariant = mutedInkColor,
                surfaceContainerLowest = bgColor,
                surfaceContainerLow = surfaceCardColor,
                surfaceContainer = surfaceCardColor,
                surfaceContainerHigh = surfaceElevatedColor,
                surfaceContainerHighest = surfaceElevatedColor,
                outline = outlineColor,
                outlineVariant = outlineColor.copy(alpha = 0.55f)
            )
        } else {
            lightColorScheme(
                primary = accentColor,
                onPrimary = Color(0xFFFAF9F6),
                primaryContainer = accentColor.copy(alpha = 0.12f),
                onPrimaryContainer = accentColor,
                secondary = secondaryAccentColor,
                onSecondary = Color(0xFFFAF9F6),
                secondaryContainer = secondaryAccentColor.copy(alpha = 0.12f),
                onSecondaryContainer = secondaryAccentColor,
                background = bgColor,
                onBackground = inkColor,
                surface = bgColor,
                onSurface = inkColor,
                surfaceVariant = surfaceCardColor,
                onSurfaceVariant = mutedInkColor,
                surfaceContainerLowest = surfaceElevatedColor,
                surfaceContainerLow = surfaceCardColor,
                surfaceContainer = surfaceCardColor,
                surfaceContainerHigh = surfaceElevatedColor,
                surfaceContainerHighest = surfaceCardColor,
                outline = outlineColor,
                outlineVariant = outlineColor.copy(alpha = 0.65f)
            )
        }
    }

    companion object {
        fun fromId(id: String?): ReadingTheme =
            entries.firstOrNull { it.id == id } ?: PAPER_DAYLIGHT
    }
}

enum class SpacingPreset(
    val id: String,
    val label: String,
    val blockSpacingPx: Int,
    val listSpacingPx: Int
) {
    COMPACT("compact", "Compact", 10, 5),
    BALANCED("balanced", "Balanced", 15, 9),
    RELAXED("relaxed", "Relaxed", 21, 13);

    companion object {
        fun fromId(id: String?): SpacingPreset =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class ReaderFontFamily(
    val id: String,
    val label: String,
    val sampleText: String,
    val cssStack: String
) {
    SANS(
        id = "sans",
        label = "Noto Sans",
        sampleText = "Clean Sans",
        cssStack = "'NotoSansLocal', -apple-system, BlinkMacSystemFont, sans-serif"
    ),
    SERIF(
        id = "serif",
        label = "Noto Serif",
        sampleText = "Academic Serif",
        cssStack = "'NotoSerifLocal', Georgia, serif"
    ),
    MONO_SANS(
        id = "mono_sans",
        label = "Mono-Sans",
        sampleText = "High-Legibility",
        cssStack = "'JetBrainsMonoLocal', 'NotoSansLocal', monospace"
    );

    companion object {
        fun fromId(id: String?): ReaderFontFamily =
            entries.firstOrNull { it.id == id } ?: SANS
    }
}

data class ReaderSettings(
    val theme: ReadingTheme = ReadingTheme.PAPER_DAYLIGHT,
    val fontSizeSp: Float = 16.5f,
    val lineHeight: Float = 1.60f,
    val spacingPreset: SpacingPreset = SpacingPreset.BALANCED,
    val fontFamily: ReaderFontFamily = ReaderFontFamily.SANS,
    val horizontalMarginDp: Int = 18
) {
    /**
     * Produces the JSON payload injected directly into WebView's `window.applyReaderStyle(...)`
     * with WCAG 2.1 contrast-adapted colors for any \definecolor entries in the LaTeX document.
     */
    fun toWebViewStyleJson(customColors: Map<String, RgbColor>): String {
        val bgRgb = RgbColor.fromHex(theme.bgHex) ?: RgbColor(250, 249, 246)
        val accentRgb = RgbColor.fromHex(theme.accentHex) ?: RgbColor(15, 52, 96)
        val stripeRgb = WcagColorAdapter.adaptSubtleRowTint(bgRgb, theme.isDark)

        // Default banner colors adapted to the active reading theme
        val defaultBannerPair = WcagColorAdapter.adaptBannerColors(
            rawBg = customColors["primary"] ?: accentRgb,
            themeSurface = bgRgb,
            isDarkTheme = theme.isDark
        )

        val adaptedColorsJson = JSONObject()
        val adaptedBannersJson = JSONObject()
        customColors.forEach { (name, rawRgb) ->
            val adaptedFg = WcagColorAdapter.adaptForegroundForBackground(
                foreground = rawRgb,
                background = bgRgb,
                minContrast = if (theme.isDark) 5.2 else 4.6
            )
            adaptedColorsJson.put(name, adaptedFg.toHex())

            val (bBg, bText) = WcagColorAdapter.adaptBannerColors(
                rawBg = rawRgb,
                themeSurface = bgRgb,
                isDarkTheme = theme.isDark
            )
            adaptedBannersJson.put(
                name,
                JSONObject().apply {
                    put("bg", bBg.toHex())
                    put("text", bText.toHex())
                }
            )
        }

        // Adapt document's primary/accent overrides if defined while staying true to theme comfort
        val resolvedHeadingAccent = customColors["primary"]?.let {
            if (theme == ReadingTheme.PAPER_DAYLIGHT) {
                WcagColorAdapter.adaptForegroundForBackground(it, bgRgb, 5.0).toHex()
            } else {
                theme.accentHex
            }
        } ?: theme.accentHex

        val resolvedSubAccent = customColors["accent"]?.let {
            if (theme == ReadingTheme.PAPER_DAYLIGHT) {
                WcagColorAdapter.adaptForegroundForBackground(it, bgRgb, 4.8).toHex()
            } else {
                theme.secondaryAccentHex
            }
        } ?: theme.secondaryAccentHex

        return JSONObject().apply {
            put("bgColor", theme.bgHex)
            put("textColor", theme.inkHex)
            put("textMuted", theme.mutedInkHex)
            put("accentColor", resolvedHeadingAccent)
            put("secondaryAccent", resolvedSubAccent)
            put("surfaceCard", theme.surfaceCardHex)
            put("borderColor", theme.borderRgba)
            put("tableHeaderBg", theme.tableHeaderRgba)
            put("tableStripeBg", stripeRgb.toHex())
            put("bannerBg", defaultBannerPair.first.toHex())
            put("bannerText", defaultBannerPair.second.toHex())
            put("fontSizePx", fontSizeSp.toDouble())
            put("lineHeight", lineHeight.toDouble())
            put("blockSpacingPx", spacingPreset.blockSpacingPx)
            put("listSpacingPx", spacingPreset.listSpacingPx)
            put("pageMarginPx", horizontalMarginDp)
            put("fontFamily", fontFamily.cssStack)
            put("customColors", adaptedColorsJson)
            put("customBanners", adaptedBannersJson)
        }.toString()
    }
}
