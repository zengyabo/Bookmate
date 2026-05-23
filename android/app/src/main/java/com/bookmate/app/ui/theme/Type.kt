package com.bookmate.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private fun TextUnit.scaleBy(factor: Float): TextUnit = (this.value * factor).sp

fun bookmateTypography(scale: Float, useEnglishFont: Boolean, useSansSerif: Boolean = false): Typography {
    val selectedFamily = when {
        useSansSerif -> FontFamily.SansSerif
        useEnglishFont -> FontFamily.Serif
        else -> FontFamily.Default
    }
    val uiFamily = FontFamily.Default

    return Typography(
        headlineLarge = TextStyle(
            fontFamily = selectedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp.scaleBy(scale),
            lineHeight = 36.sp.scaleBy(scale),
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = uiFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp.scaleBy(scale),
            lineHeight = 28.sp.scaleBy(scale),
            letterSpacing = 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = uiFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp.scaleBy(scale),
            lineHeight = 26.sp.scaleBy(scale),
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = uiFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp.scaleBy(scale),
            lineHeight = 22.sp.scaleBy(scale),
            letterSpacing = 0.15.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = selectedFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp.scaleBy(scale),
            lineHeight = 28.sp.scaleBy(scale),
            letterSpacing = 0.5.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = uiFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp.scaleBy(scale),
            lineHeight = 22.sp.scaleBy(scale),
            letterSpacing = 0.25.sp
        ),
        bodySmall = TextStyle(
            fontFamily = uiFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp.scaleBy(scale),
            lineHeight = 18.sp.scaleBy(scale),
            letterSpacing = 0.4.sp
        ),
        labelLarge = TextStyle(
            fontFamily = uiFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp.scaleBy(scale),
            lineHeight = 20.sp.scaleBy(scale),
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = uiFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp.scaleBy(scale),
            lineHeight = 16.sp.scaleBy(scale),
            letterSpacing = 0.5.sp
        ),
        labelSmall = TextStyle(
            fontFamily = uiFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp.scaleBy(scale),
            lineHeight = 16.sp.scaleBy(scale),
            letterSpacing = 0.5.sp
        )
    )
}
