/**
 * Theme.kt — BookMate 社交阅读平台主题配置
 *
 * 本文件定义了 App 的 Material 3 色彩方案和主题入口，包含：
 *
 * 1. LightColors / DarkColors — 浅色/深色模式的颜色方案
 *    - 设计策略 (Strategy): Committed — 温暖琥珀/陶土色 (C56A3C) 作为主色，
 *      约承担页面 40% 的色彩占比
 *    - 物理场景 (Physical scene): 模拟晚上 10 点学生在床上开着暖灯阅读的状态
 *
 * 2. AppGradients — 预定义的渐变色组合
 *    - 用于首页 Hero 区、按钮、卡片等需要渐变的区域
 *
 * 3. ReadingColors — 阅读界面专用色彩
 *    - 独立于 App 导航栏/底栏的 chrome 色彩
 *    - 日间、羊皮纸、夜间三种阅读背景/文字配色方案
 *
 * 4. CategoryColors — 图书类别动态主题色
 *    - 根据书籍分类（文学/科幻/历史/心理学等）返回对应的强调色
 *    - 通过 forCategory() 函数按中文类别名匹配颜色
 *
 * 5. categoryColorScheme — 根据类别和深色模式生成完整的 ColorScheme
 *    - 动态替换 primary、primaryContainer、secondary、secondaryContainer
 *
 * 6. CategoryThemed / BookmateTheme — 主题 Composable 入口
 *    - CategoryThemed: 按类别动态主题
 *    - BookmateTheme: 全局主题（支持深色模式、字体缩放、英文字体切换）
 *
 * 整体色彩体系以温暖、舒适、文学感为核心理念，
 * 避免高饱和度刺激色，营造沉浸式阅读氛围。
 */
package com.bookmate.app.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color

// ── 浅色模式色彩方案 ──
// 设计理念：温暖文学风，模拟暖灯下阅读纸质书的视觉感受

private val LightColors = lightColorScheme(
    primary = Color(0xFFC56A3C),           // 主色：温暖陶土橙，用于主要按钮、链接、强调文字
    primaryContainer = Color(0xFFF5E6D8),  // 主色容器：浅米色背景，用于选中状态、标签
    secondary = Color(0xFF6B8E7B),          // 次要色：青灰绿，用于次要按钮、分类标签
    secondaryContainer = Color(0xFFE4EFE8), // 次要色容器：淡绿背景
    tertiary = Color(0xFF8B5E75),           // 第三色：暗紫红，用于补充强调
    tertiaryContainer = Color(0xFFF2E4EC),  // 第三色容器：淡紫背景
    background = Color(0xFFFAF7F2),         // 页面背景：奶油米白
    surface = Color(0xFFFFFCF8),            // 卡片表面：纯白偏暖
    surfaceVariant = Color(0xFFF2EDE5),     // 表面变体：暖灰，用于分割线、次要背景
    onSurface = Color(0xFF2C2416),          // 表面文字：深棕，接近黑色但更温暖
    onSurfaceVariant = Color(0xFF6B5E4E),   // 表面变体文字：中棕灰
    outline = Color(0xFFD4CFC6),            // 轮廓线：浅棕灰
    outlineVariant = Color(0xFFEAE4DA),     // 轮廓变体：更浅的棕灰，用于 hairline 边框
    error = Color(0xFFBA1A1A),              // 错误色：标准红
    onError = Color(0xFFFFFFFF),            // 错误表面文字：白色
    onPrimary = Color(0xFFFFFFFF),          // 主色表面文字：白色
    onSecondary = Color(0xFFFFFFFF),         // 次要色表面文字：白色
)

// ── 深色模式色彩方案 ──
// 设计理念：模拟夜间开台灯阅读的视觉感受，降低蓝光，保护眼睛

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE8A87C),           // 主色：温暖浅橙，在深色背景上更柔和
    primaryContainer = Color(0xFF5C3A24),  // 主色容器：深棕
    secondary = Color(0xFF8CB89F),          // 次要色：淡绿
    secondaryContainer = Color(0xFF2E4036), // 次要色容器：暗绿
    tertiary = Color(0xFFC49DB3),           // 第三色：柔和粉紫
    tertiaryContainer = Color(0xFF4A3440),  // 第三色容器：暗紫
    background = Color(0xFF1E1B16),        // 页面背景：深棕黑
    surface = Color(0xFF282420),           // 卡片表面：略亮的深棕
    surfaceVariant = Color(0xFF3A3530),    // 表面变体：中深棕
    onSurface = Color(0xFFF0EAE0),         // 表面文字：暖米白
    onSurfaceVariant = Color(0xFFBFB8AC),  // 表面变体文字：暖灰
    outline = Color(0xFF5C5650),           // 轮廓线：深灰棕
    outlineVariant = Color(0xFF3D3832),    // 轮廓变体：更深灰棕
    error = Color(0xFFFFB4AB),             // 错误色：柔和红
    onError = Color(0xFF690005),           // 错误表面文字：深红
    onPrimary = Color(0xFF3D2010),         // 主色表面文字：深棕
    onSecondary = Color(0xFF0A2018),        // 次要色表面文字：深绿
)

/**
 * App 全局渐变色彩组合
 *
 * 预定义的渐变色列表，用于：
 * - Primary / WarmSunset / LiteraryGold: 首页 Hero 区、按钮背景
 * - CoolBlue / DeepPurple: 科幻类、心理类书籍主题
 * - ForestGreen: 自然类、哲学类书籍主题
 * - HeroGradient: 首页顶部深色渐变背景
 */
object AppGradients {
    val Primary = listOf(Color(0xFFC56A3C), Color(0xFFE8A87C)) // 主色渐变：陶土->浅橙
    val WarmSunset = listOf(Color(0xFFC56A3C), Color(0xFFD4845A), Color(0xFFE8A87C)) // 暖日暮
    val LiteraryGold = listOf(Color(0xFF8B6914), Color(0xFFC56A3C), Color(0xFFD4A84B)) // 文学金秋
    val CoolBlue = listOf(Color(0xFF3A7DB5), Color(0xFF5A9EC8)) // 冷蓝
    val DeepPurple = listOf(Color(0xFF6B4E8A), Color(0xFF8E6BB8)) // 深紫
    val ForestGreen = listOf(Color(0xFF5A8A6A), Color(0xFF7BAB8A)) // 森林绿
    val HeroGradient = listOf(Color(0xFF3A1C0E), Color(0xFF6B3520), Color(0xFF2C1608)) // 首页 Hero 深色渐变
}

/**
 * 阅读界面专用色彩
 *
 * 与 App 导航栏/底栏等 chrome 元素的主题色解耦，
 * 专门为阅读页面提供更纯粹、更适合长时间阅读的配色。
 */
object ReadingColors {
    val DayBackground = Color(0xFFFDFBF7) // 日间背景：接近纯白但带暖色温
    val DayText = Color(0xFF2C2416)        // 日间文字：深棕
    val SepiaBackground = Color(0xFFF4ECD8) // 羊皮纸背景：仿古纸色调
    val SepiaText = Color(0xFF3D2E1A)       // 羊皮纸文字：暖棕
    val NightBackground = Color(0xFF1A1814) // 夜间背景：深黑带暖
    val NightText = Color(0xFFD4C8B0)       // 夜间文字：浅暖灰
}

/**
 * 图书类别动态主题色
 *
 * 根据中文类别名称（文学、科幻、历史等）返回对应的强调色。
 * 不同类别使用不同的颜色标识，增强视觉区分度。
 *
 * 颜色策略：
 * - 文学 -> 暖棕：体现纸质书的质感
 * - 科幻 -> 冷蓝：科技感
 * - 历史 -> 古铜：厚重感
 * - 心理 -> 柔和紫：心理学的理性与感性
 * - 哲学 -> 深绿：思考与自然
 * - 商业 -> 藏蓝：专业与可靠
 * - 小说 -> 玫瑰：情感与故事
 * - 人文 -> 青色：浪漫与理解
 */
object CategoryColors {
    val literary = Color(0xFFB5653A)       // 文学 - 暖棕
    val scifi = Color(0xFF3A7DB5)          // 科幻 - 冷蓝
    val history = Color(0xFFB8863A)        // 历史 - 古铜
    val psychology = Color(0xFF8E6BB8)     // 心理 - 柔和紫
    val philosophy = Color(0xFF5A8A6A)     // 哲学 - 深绿
    val business = Color(0xFF3A5A8A)       // 商业 - 藏蓝
    val novel = Color(0xFFC55A6A)          // 小说 - 玫瑰
    val humanities = Color(0xFF4A8A8A)     // 人文 - 青色

    /**
     * 根据类别名称返回对应的颜色
     *
     * 通过 contains 匹配中文类别名，支持模糊匹配。
     * 若没有匹配到任何类别，返回默认主色。
     *
     * @param category 类别名称字符串，可为 null
     * @return 对应的 Color
     */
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
        else -> LightColors.primary // 未匹配时使用默认主色
    }
}

/**
 * 根据类别和主题模式生成 ColorScheme
 *
 * 从基础 LightColors/DarkColors 出发，动态替换与类别相关的颜色变量：
 * - primary: 替换为类别对应色
 * - primaryContainer: 类别色 12% 透明
 * - secondary: 类别色 70% 透明
 * - secondaryContainer: 类别色 8% 透明
 *
 * @param category 图书类别名称，可为 null
 * @param dark 是否深色模式
 * @return 完整 ColorScheme
 */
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

/**
 * 按图书类别动态主题包装器
 *
 * 使用 [categoryColorScheme] 根据类别和深色模式生成主题，
 * 应用到子内容树中。用于书籍详情、分类列表等需要按类别配色 的页面。
 *
 * @param category 图书类别名称，可为 null
 * @param darkTheme 是否深色模式
 * @param content 子内容
 */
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

/**
 * BookMate 全局主题入口
 *
 * 应用的顶层主题 Composable，设置全局色彩方案和字体排版。
 * 支持：
 * - 深色/浅色模式切换 ([darkTheme])
 * - 全局字体缩放 ([fontScale], 限制在 0.85x ~ 1.3x 之间)
 * - 英文字体切换 ([useEnglishFont]: true=Serif 衬线体, false=系统默认)
 *
 * @param darkTheme 是否使用深色模式
 * @param fontScale 字体缩放倍数
 * @param useEnglishFont 是否使用英文衬线字体
 * @param content 子内容
 */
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
