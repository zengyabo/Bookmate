package com.bookmate.app.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color

// BookMate warm literary palette
// Strategy: Committed — warm amber/terracotta accent carries ~40% of UI
// Physical scene: student reading in bed at 10pm under warm lamp light

private val LightColors = lightColorScheme(
    primary = Color(0xFFC56A3C),
    primaryContainer = Color(0xFFF5E6D8),
    secondary = Color(0xFF6B8E7B),
    secondaryContainer = Color(0xFFE4EFE8),
    tertiary = Color(0xFF8B5E75),
    tertiaryContainer = Color(0xFFF2E4EC),
    background = Color(0xFFFAF7F2),
    surface = Color(0xFFFFFCF8),
    surfaceVariant = Color(0xFFF2EDE5),
    onSurface = Color(0xFF2C2416),
    onSurfaceVariant = Color(0xFF6B5E4E),
    outline = Color(0xFFD4CFC6),
    outlineVariant = Color(0xFFEAE4DA),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    onPrimary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE8A87C),
    primaryContainer = Color(0xFF5C3A24),
    secondary = Color(0xFF8CB89F),
    secondaryContainer = Color(0xFF2E4036),
    tertiary = Color(0xFFC49DB3),
    tertiaryContainer = Color(0xFF4A3440),
    background = Color(0xFF1E1B16),
    surface = Color(0xFF282420),
    surfaceVariant = Color(0xFF3A3530),
    onSurface = Color(0xFFF0EAE0),
    onSurfaceVariant = Color(0xFFBFB8AC),
    outline = Color(0xFF5C5650),
    outlineVariant = Color(0xFF3D3832),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    onPrimary = Color(0xFF3D2010),
    onSecondary = Color(0xFF0A2018),
)

// Legacy compatibility — GradientText uses AppGradients.Primary as single accent color.
// Other named gradients are vestigial; only Primary is referenced across the codebase.
object AppGradients {
    val Primary = listOf(Color(0xFFC56A3C))
}

// Reading surface colors — independent of app chrome
object ReadingColors {
    val DayBackground = Color(0xFFFDFBF7)
    val DayText = Color(0xFF2C2416)
    val SepiaBackground = Color(0xFFF4ECD8)
    val SepiaText = Color(0xFF3D2E1A)
    val NightBackground = Color(0xFF1A1814)
    val NightText = Color(0xFFD4C8B0)
}

@Composable
fun BookmateTheme(
    darkTheme: Boolean = false,
    fontScale: Float = 1.0f,
    useEnglishFont: Boolean = false,
    useSansSerif: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = bookmateTypography(fontScale.coerceIn(0.85f, 1.3f), useEnglishFont, useSansSerif),
        content = content
    )
}
