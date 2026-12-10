package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalReadingTheme = staticCompositionLocalOf { ReadingTheme.PAPER_DAYLIGHT }

/**
 * Swiss geometric sharpness: minimal crisp corners (0–4dp) with zero bubbly pill softness.
 */
private val SwissShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(4.dp)
)

@Composable
fun TeXReadTheme(
    readingTheme: ReadingTheme = ReadingTheme.PAPER_DAYLIGHT,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !readingTheme.isDark
            insetsController.isAppearanceLightNavigationBars = !readingTheme.isDark
        }
    }

    CompositionLocalProvider(LocalReadingTheme provides readingTheme) {
        MaterialTheme(
            colorScheme = readingTheme.toColorScheme(),
            typography = TeXReadTypography,
            shapes = SwissShapes,
            content = content
        )
    }
}
