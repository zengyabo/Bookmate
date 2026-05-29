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

object AppGradients {
    val Primary = listOf(Color(0xFFC56A3C), Color(0xFFE8A87C))
    val WarmSunset = listOf(Color(0xFFC56A3C), Color(0xFFD4845A), Color(0xFFE8A87C))
    val LiteraryGold = listOf(Color(0xFF8B6914), Color(0xFFC56A3C), Color(0xFFD4A84B))
    val CoolBlue = listOf(Color(0xFF3A7DB5), Color(0xFF5A9EC8))
    val DeepPurple = listOf(Color(0xFF6B4E8A), Color(0xFF8E6BB8))
    val ForestGreen = listOf(Color(0xFF5A8A6A), Color(0xFF7BAB8A))
    val HeroGradient = listOf(Color(0xFF3A1C0E), Color(0xFF6B3520), Color(0xFF2C1608))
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

// Category-based accent colors for dynamic theming
object CategoryColors {
    val literary = Color(0xFFB5653A)       // 文学 - warm brown
    val scifi = Color(0xFF3A7DB5)          // 科幻 - cool blue
    val history = Color(0xFFB8863A)        // 历史 - bronze
    val psychology = Color(0xFF8E6BB8)     // 心理 - soft purple
    val philosophy = Color(0xFF5A8A6A)     // 哲学 - deep green
    val business = Color(0xFF3A5A8A)       // 商业 - navy blue
    val novel = Color(0xFFC55A6A)          // 小说 - rose
    val humanities = Color(0xFF4A8A8A)     // 人文 - teal

    fun forCategory(category: String?): Color = when {
        category == null -> LightColors.primary
        category.contains("文学") -> literary
        category.contains("科幻") -> scifi
        category.contains("历史") -> history
        category.contains("心理") -> psychology
        category.contains("哲学") -> philosophy
        category.contains("商业") -> business
        category.contains("小说") -> novel
        category.contains("人文") -> humanities
        else -> LightColors.primary
    }
}

fun categoryColorScheme(category: String?, dark: Boolean): androidx.compose.material3.ColorScheme {
    val accent = CategoryColors.forCategory(category)
    val base = if (dark) DarkColors else LightColors
    return base.copy(
        primary = accent,
        primaryContainer = accent.copy(alpha = 0.12f),
        secondary = accent.copy(alpha = 0.7f),
        secondaryContainer = accent.copy(alpha = 0.08f)
    )
}

@Composable
fun CategoryThemed(
    category: String?,
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = categoryColorScheme(category, darkTheme),
        typography = MaterialTheme.typography,
        content = content
    )
}

@Composable
fun BookmateTheme(
    darkTheme: Boolean = false,
    fontScale: Float = 1.0f,
    useEnglishFont: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = bookmateTypography(fontScale.coerceIn(0.85f, 1.3f), useEnglishFont),
        content = content
    )
}
