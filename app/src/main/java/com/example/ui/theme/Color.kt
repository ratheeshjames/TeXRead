package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val ScholarlyNavy = Color(0xFF0F3460)
val ScholarlyCrimson = Color(0xFFB42828)
val BotanicalSage = Color(0xFF2D5A43)
val WarmTerracotta = Color(0xFF8C2D19)
val SlateBlue = Color(0xFF3E5C76)
val AmberOchre = Color(0xFFA66B1F)
val PlumInk = Color(0xFF6B3A63)

val FolderAccentPalette = listOf(
    "#0F3460" to "Oxford Navy",
    "#8C2D19" to "Terracotta",
    "#2D5A43" to "Botanical Sage",
    "#3E5C76" to "Slate Blue",
    "#A66B1F" to "Amber Ochre",
    "#6B3A63" to "Scholarly Plum"
)

fun parseComposeColor(hex: String, fallback: Color = ScholarlyNavy): Color {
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
