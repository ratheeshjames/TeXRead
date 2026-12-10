package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val SwissSignalRed = Color(0xFFC82820)
val SwissCobalt = Color(0xFF0F3460)
val SwissForest = Color(0xFF23533D)
val SwissOchre = Color(0xFFA66B1F)
val SwissGraphite = Color(0xFF3A434E)
val SwissPlum = Color(0xFF6B3A63)

/**
 * Restrained Swiss archival color accents for subject folders.
 */
val FolderAccentPalette = listOf(
    "#0F3460" to "Cobalt",
    "#C82820" to "Signal Red",
    "#23533D" to "Botanical",
    "#3A434E" to "Graphite",
    "#A66B1F" to "Ochre",
    "#6B3A63" to "Plum"
)

fun parseComposeColor(hex: String, fallback: Color = SwissCobalt): Color {
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000 or value)
            8 -> Color(value)
            else -> fallback
        }
    }.getOrElse { fallback }
}
