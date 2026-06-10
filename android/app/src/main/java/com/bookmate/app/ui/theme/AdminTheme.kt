/**
 * AdminTheme.kt — BookMate 社交阅读平台管理后台主题
 *
 * 本文件定义了管理员仪表板专用的 Material 3 色彩方案和主题入口。
 *
 * 设计理念：
 * - 管理后台采用冷色调（Google 蓝为主色）、专业、权威的视觉风格
 * - 刻意与普通用户的温暖文学风主题区分开，从视觉上明确"管理员"与"读者"的身份差异
 * - 信息密度更高，色彩更克制，降低装饰感
 *
 * 包含：
 * 1. AdminLightColors / AdminDarkColors — 管理后台浅/深色方案
 *    - 主色: #1A73E8 (Google Blue)，传递专业、可靠、权威感
 *    - 次要色: #5F6368 (中性灰)，用于辅助信息和边框
 *    - 第三色: #188038 (深绿)，用于成功/活跃状态
 *
 * 2. AdminColors — 管理后台专用色彩常量
 *    - 统计卡片四色 (蓝/绿/橙/红): 区分不同统计指标
 *    - 角色徽章三色 (管理员蓝/版主绿/用户灰): 区分用户角色层级
 *    - 边框色 (浅/深): 适配浅色和深色模式
 *
 * 3. AdminTheme — 管理后台主题 Composable 入口
 *    - 参数简单：仅 darkTheme 开关，不需要字体缩放等个性化设置
 */
package com.bookmate.app.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ── 管理后台浅色色彩方案 ──
// 冷调专业风格，区别于普通用户温暖的文学风

private val AdminLightColors = lightColorScheme(
    primary = Color(0xFF1A73E8),           // 主色：Google 蓝，代表权威和专业
    primaryContainer = Color(0xFFD2E3FC),  // 主色容器：浅蓝背景
    onPrimary = Color(0xFFFFFFFF),          // 主色表面文字：白色
    secondary = Color(0xFF5F6368),          // 次要色：中性灰
    secondaryContainer = Color(0xFFE8EAED), // 次要色容器：浅灰背景
    onSecondary = Color(0xFFFFFFFF),        // 次要色表面文字：白色
    tertiary = Color(0xFF188038),           // 第三色：深绿（用于成功状态）
    tertiaryContainer = Color(0xFFCEEAD6),  // 第三色容器：浅绿背景
    background = Color(0xFFF8F9FA),         // 页面背景：极浅灰
    surface = Color(0xFFFFFFFF),            // 卡片表面：纯白
    surfaceVariant = Color(0xFFF1F3F4),     // 表面变体：浅灰
    onSurface = Color(0xFF202124),          // 表面文字：近黑
    onSurfaceVariant = Color(0xFF5F6368),   // 表面变体文字：中灰
    outline = Color(0xFFDADCE0),            // 轮廓线：浅灰
    outlineVariant = Color(0xFFE8EAED),     // 轮廓变体：更浅灰
    error = Color(0xFFD93025),              // 错误色：标准红
    onError = Color(0xFFFFFFFF),            // 错误表面文字：白色
)

// ── 管理后台深色色彩方案 ──
// 深色模式下保持冷调专业风格

private val AdminDarkColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),           // 主色：柔和蓝（深色模式提亮）
    primaryContainer = Color(0xFF174EA6),  // 主色容器：深蓝
    onPrimary = Color(0xFF062E6F),         // 主色表面文字：深蓝
    secondary = Color(0xFF9AA0A6),          // 次要色：浅灰
    secondaryContainer = Color(0xFF3C4043), // 次要色容器：暗灰
    onSecondary = Color(0xFF202124),        // 次要色表面文字
    tertiary = Color(0xFF81C995),           // 第三色：淡绿（深色模式提亮）
    tertiaryContainer = Color(0xFF0D652D),  // 第三色容器：暗绿
    background = Color(0xFF1E1E1E),        // 页面背景：深灰
    surface = Color(0xFF2D2D2D),           // 卡片表面：中深灰
    surfaceVariant = Color(0xFF3C3C3C),    // 表面变体：深灰
    onSurface = Color(0xFFE8EAED),         // 表面文字：浅灰白
    onSurfaceVariant = Color(0xFF9AA0A6),  // 表面变体文字：中灰
    outline = Color(0xFF5F6368),           // 轮廓线：灰
    outlineVariant = Color(0xFF3C4043),    // 轮廓变体：深灰
    error = Color(0xFFF28B82),             // 错误色：柔和红（深色模式）
    onError = Color(0xFF601410),           // 错误表面文字：暗红
)

/**
 * 管理后台专用色彩常量
 *
 * 提供统计卡片、角色徽章、边框等 UI 元素的专用色彩。
 * 这些颜色不包含在 Material ColorScheme 中，
 * 但在后台界面的具体组件中广泛使用。
 */
object AdminColors {
    // ── 统计卡片四色 ──
    // 用于仪表板不同统计指标的颜色区分
    val statBlue = Color(0xFF1A73E8)    // 蓝色：总用户数、总书籍数
    val statGreen = Color(0xFF34A853)   // 绿色：活跃用户、增长指标
    val statOrange = Color(0xFFF9AB00)  // 橙色：待审核、警告指标
    val statRed = Color(0xFFEA4335)     // 红色：违规、异常指标

    // ── 角色徽章三色 ──
    // 用于区分管理员、版主、普通用户的身份标识
    val badgeAdmin = Color(0xFF1A73E8)  // 管理员徽章：蓝
    val badgeMod = Color(0xFF188038)    // 版主徽章：绿
    val badgeUser = Color(0xFF5F6368)   // 普通用户徽章：灰

    // ── 边框色 ──
    // 浅色和深色模式下的微妙边框线
    val borderSubtle = Color(0xFFDADCE0) // 浅色模式边框
    val borderDark = Color(0xFF3C4043)   // 深色模式边框
}

/**
 * 管理后台主题 Composable 入口
 *
 * 根据 [darkTheme] 参数选择对应的管理后台色彩方案，
 * 并应用到子内容树中。
 *
 * 与 BookmateTheme 不同的是，AdminTheme 不需要字体缩放、
 * 英文字体切换等个性化设置——管理后台追求一致性和可预测性。
 *
 * @param darkTheme 是否使用深色模式，默认 false
 * @param content 子内容
 */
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
