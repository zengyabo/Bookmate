/**
 * Type.kt — BookMate 社交阅读平台字体排版系统
 *
 * 本文件定义了 App 的 Material 3 Typography 配置。
 *
 * 核心功能：
 * - bookmateTypography(): 根据全局缩放因子 [scale] 和英文字体开关 [useEnglishFont]
 *   生成完整的 Typography 对象
 * - TextUnit.scaleBy(): 扩展函数，将 TextUnit 值乘以缩放因子
 *
 * 字体策略：
 * - 默认使用 FontFamily.Default（系统无衬线体，适合中文阅读）
 * - useEnglishFont=true 时使用 FontFamily.Serif（衬线体，营造经典英文书籍排版感）
 *
 * 缩放范围限制在 0.85x ~ 1.3x（由 Theme.kt 的 BookmateTheme 确保），
 * 防止极端缩放导致排版崩溃。
 *
 * 支持的 Material 3 文本样式：
 * - headlineLarge / headlineMedium: 大标题（28sp / 22sp）
 * - titleLarge / titleMedium: 标题（20sp / 17sp）
 * - bodyLarge / bodyMedium / bodySmall: 正文（17sp / 15sp / 13sp）
 * - labelLarge / labelMedium / labelSmall: 标签（14sp / 12sp / 11sp）
 */
package com.bookmate.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * TextUnit 缩放扩展函数
 *
 * 用于统一给所有字体大小应用全局缩放因子。
 * 将 TextUnit (sp) 的值乘以 [factor] 后返回新的 TextUnit。
 *
 * 示例: 28.sp.scaleBy(1.2f) 返回 28 * 1.2 = 33.6.sp
 *
 * @param factor 缩放因子（如 1.2 = 放大 20%，0.85 = 缩小 15%）
 * @return 缩放后的 TextUnit
 */
private fun TextUnit.scaleBy(factor: Float): TextUnit = (this.value * factor).sp

/**
 * 生成 BookMate 字体排版配置
 *
 * 根据缩放因子和字体选择生成 Material 3 Typography 对象。
 *
 * 排版层次：
 * - headline: 页面主标题，加粗 (Bold/SemiBold)
 * - title: 区块标题，中等加粗 (Bold/Medium)
 * - body: 正文，常规字重 (Normal)，bodyLarge 有较大行高 (28sp) 提高可读性
 * - label: 标签/按钮文字，中等加粗 (Medium)
 *
 * @param scale 全局字体缩放因子
 * @param useEnglishFont 是否使用英文衬线字体
 * @return 配置好的 Typography 对象
 */
fun bookmateTypography(scale: Float, useEnglishFont: Boolean): Typography {
    // 根据英文字体开关选择字体族
    val family = if (useEnglishFont) FontFamily.Serif else FontFamily.Default

    return Typography(
        // ── Headline: 页面级大标题 ──
        headlineLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp.scaleBy(scale),
            lineHeight = 36.sp.scaleBy(scale),
            letterSpacing = 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp.scaleBy(scale),
            lineHeight = 28.sp.scaleBy(scale),
            letterSpacing = 0.sp
        ),

        // ── Title: 区块标题 ──
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp.scaleBy(scale),
            lineHeight = 26.sp.scaleBy(scale),
            letterSpacing = 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp.scaleBy(scale),
            lineHeight = 22.sp.scaleBy(scale),
            letterSpacing = 0.15.sp
        ),

        // ── Body: 正文 ──
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp.scaleBy(scale),
            lineHeight = 28.sp.scaleBy(scale), // 大行高提升长文本可读性
            letterSpacing = 0.5.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp.scaleBy(scale),
            lineHeight = 22.sp.scaleBy(scale),
            letterSpacing = 0.25.sp
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp.scaleBy(scale),
            lineHeight = 18.sp.scaleBy(scale),
            letterSpacing = 0.4.sp
        ),

        // ── Label: 标签/按钮 ──
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp.scaleBy(scale),
            lineHeight = 20.sp.scaleBy(scale),
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp.scaleBy(scale),
            lineHeight = 16.sp.scaleBy(scale),
            letterSpacing = 0.5.sp
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp.scaleBy(scale),
            lineHeight = 16.sp.scaleBy(scale),
            letterSpacing = 0.5.sp
        )
    )
}
