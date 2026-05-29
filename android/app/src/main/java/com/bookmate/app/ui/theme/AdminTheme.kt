package com.bookmate.app.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Admin dashboard color scheme — cool-toned, professional,
// deliberately distinct from the warm literary palette used by readers.

private val AdminLightColors = lightColorScheme(
    primary = Color(0xFF1A73E8),           // Google-blue, authoritative
    primaryContainer = Color(0xFFD2E3FC),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF5F6368),
    secondaryContainer = Color(0xFFE8EAED),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF188038),
    tertiaryContainer = Color(0xFFCEEAD6),
    background = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1F3F4),
    onSurface = Color(0xFF202124),
    onSurfaceVariant = Color(0xFF5F6368),
    outline = Color(0xFFDADCE0),
    outlineVariant = Color(0xFFE8EAED),
    error = Color(0xFFD93025),
    onError = Color(0xFFFFFFFF),
)

private val AdminDarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    primaryContainer = Color(0xFF174EA6),
    onPrimary = Color(0xFF062E6F),
    secondary = Color(0xFF9AA0A6),
    secondaryContainer = Color(0xFF3C4043),
    onSecondary = Color(0xFF202124),
    tertiary = Color(0xFF81C995),
    tertiaryContainer = Color(0xFF0D652D),
    background = Color(0xFF1E1E1E),
    surface = Color(0xFF2D2D2D),
    surfaceVariant = Color(0xFF3C3C3C),
    onSurface = Color(0xFFE8EAED),
    onSurfaceVariant = Color(0xFF9AA0A6),
    outline = Color(0xFF5F6368),
    outlineVariant = Color(0xFF3C4043),
    error = Color(0xFFF28B82),
    onError = Color(0xFF601410),
)

object AdminColors {
    val statBlue = Color(0xFF1A73E8)
    val statGreen = Color(0xFF34A853)
    val statOrange = Color(0xFFF9AB00)
    val statRed = Color(0xFFEA4335)
    val badgeAdmin = Color(0xFF1A73E8)
    val badgeMod = Color(0xFF188038)
    val badgeUser = Color(0xFF5F6368)
    val borderSubtle = Color(0xFFDADCE0)
    val borderDark = Color(0xFF3C4043)
}

@Composable
fun AdminTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) AdminDarkColors else AdminLightColors,
        content = content
    )
}
