/**
 * ReaderComponents.kt — BookMate 社交阅读平台
 *
 * 本文件包含阅读器界面的核心设置组件，涵盖：
 *
 * - ReaderTheme: 阅读主题数据类，定义背景色、文字色、深色模式标识
 * - ReaderThemes: 预设主题单例对象，提供 5 种阅读主题：
 *   暖白 (Default)、夜间 (Night)、羊皮纸 (Sepia)、薄荷 (Mint)、淡紫 (Lavender)
 * - ReaderThemeSelector: 阅读主题选择器，横排展示所有主题选项
 * - ReaderThemeItem: 单个主题选项（颜色预览块 + 名称标签 + 选中状态边框）
 * - FontSizeSlider: 字体大小调节滑块（12sp ~ 24sp）
 * - LineHeightSlider: 行距调节滑块（1.0 ~ 2.5 倍）
 * - ReaderSettingsPanel: 阅读设置面板（聚合主题、字号、行距三个调节器）
 *
 * 设计理念：阅读设置面板使用 ModernCard 作为容器，
 * 提供直观的视觉预览（每个主题通过色块展示效果），
 * 用户可一键切换阅读主题、拖拽滑块调整字号和行距。
 */
package com.bookmate.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 阅读主题数据类
 *
 * 定义一个阅读主题的完整信息：
 * - 主题名称（如"暖白""夜间"）
 * - 背景色
 * - 文字色
 * - 是否为深色模式（影响状态栏样式等）
 *
 * @param name 主题名称，用于 UI 显示
 * @param backgroundColor 阅读页面的背景颜色
 * @param textColor 阅读页面的文字颜色
 * @param isDark 是否为深色主题（默认 false）
 */
data class ReaderTheme(
    val name: String,
    val backgroundColor: Color,
    val textColor: Color,
    val isDark: Boolean = false
)

/**
 * 预设阅读主题集合
 *
 * 提供 5 种精心设计的阅读主题配色方案：
 * - Default (暖白): 接近纸张的暖白色背景，深棕色文字，适合日间阅读
 * - Night (夜间): 深色背景 + 浅米色文字，减少夜间阅读的眼睛疲劳
 * - Sepia (羊皮纸): 仿古旧纸张的暖黄色调，营造经典纸质书阅读氛围
 * - Mint (薄荷): 淡绿色调，清新舒适，适合长时间阅读
 * - Lavender (淡紫): 淡紫色调，柔和优雅，给人以静谧感
 *
 * 所有主题均以降低视觉疲劳为核心目标，避免纯白/纯黑的高对比度配色。
 */
object ReaderThemes {
    val Default = ReaderTheme(
        name = "暖白",
        backgroundColor = Color(0xFFFDFBF7),
        textColor = Color(0xFF2C2416)
    )

    val Night = ReaderTheme(
        name = "夜间",
        backgroundColor = Color(0xFF1A1814),
        textColor = Color(0xFFD4C8B0),
        isDark = true
    )

    val Sepia = ReaderTheme(
        name = "羊皮纸",
        backgroundColor = Color(0xFFF4ECD8),
        textColor = Color(0xFF3D2E1A)
    )

    val Mint = ReaderTheme(
        name = "薄荷",
        backgroundColor = Color(0xFFEAF4EE),
        textColor = Color(0xFF2E4036)
    )

    val Lavender = ReaderTheme(
        name = "淡紫",
        backgroundColor = Color(0xFFF2EAF4),
        textColor = Color(0xFF3D2E4A)
    )

    // 所有主题的列表，便于遍历和展示
    val all = listOf(Default, Night, Sepia, Mint, Lavender)
}

/**
 * 阅读主题选择器
 *
 * 横向滚动展示所有预设主题选项，每个选项为一个色块预览 + 主题名称。
 * 选中的主题色块会显示主色边框。
 *
 * @param selectedTheme 当前选中的主题
 * @param onThemeSelected 选择主题的回调
 * @param modifier 应用于容器的 Modifier
 */
@Composable
fun ReaderThemeSelector(
    selectedTheme: ReaderTheme,
    onThemeSelected: (ReaderTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 标签文字
        Text(
            text = "阅读主题",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )

        // 横向滚动的主题列表
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(ReaderThemes.all) { theme ->
                ReaderThemeItem(
                    theme = theme,
                    isSelected = selectedTheme.name == theme.name, // 按名称判断是否选中
                    onClick = { onThemeSelected(theme) }
                )
            }
        }
    }
}

/**
 * 单个阅读主题选项
 *
 * 显示一个 60x60dp 的主题色预览块（带选中边框）+ 主题名称标签。
 * 预览块中央显示示例字母 "A"，让用户直观感受该主题的文字展示效果。
 *
 * @param theme 阅读主题数据
 * @param isSelected 当前是否被选中
 * @param onClick 点击回调
 */
@Composable
private fun ReaderThemeItem(
    theme: ReaderTheme,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 色块预览
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(theme.backgroundColor) // 使用主题背景色
                .then(
                    if (isSelected) {
                        // 选中时显示主色边框
                        Modifier.border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            // 示例字母，直观展示该主题的文字颜色
            Text(
                text = "A",
                fontSize = 24.sp,
                color = theme.textColor,
                fontWeight = FontWeight.Bold
            )
        }
        // 主题名称标签
        Text(
            text = theme.name,
            fontSize = 12.sp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 字体大小调节滑块
 *
 * 在 12sp 到 24sp 之间调节阅读文字的字体大小。
 * 左侧显示最小字号 "A"，右侧显示当前设置的字号 "A"（随值变化）。
 * 共 12 个步骤（12sp + 11 步 = 每步约 1.09sp）。
 *
 * @param currentSize 当前字体大小（sp）
 * @param onSizeChanged 字号变化回调
 * @param modifier 应用于容器的 Modifier
 */
@Composable
fun FontSizeSlider(
    currentSize: Float,
    onSizeChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 字号范围标识：左侧小 A，右侧当前字号大 A
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("A", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            // 右侧 A 以当前字号显示，让用户直观看到实际大小效果
            Text("A", fontSize = currentSize.sp, color = MaterialTheme.colorScheme.onSurface)
        }

        // 滑动条：12sp ~ 24sp，共 12 个刻度步骤
        Slider(
            value = currentSize,
            onValueChange = onSizeChanged,
            valueRange = 12f..24f,
            steps = 11 // 24 - 12 - 1 = 11 个中间步
        )
    }
}

/**
 * 行距调节滑块
 *
 * 在 1.0 倍到 2.5 倍之间调节行距倍数。
 * 左侧标签"紧凑"，右侧标签"宽松"，表示行距的两种极端风格。
 * 共 15 个步骤（2.5 - 1.0 - 1 = 14 步）。
 *
 * @param currentLineHeight 当前行高倍数
 * @param onLineHeightChanged 行高变化回调
 * @param modifier 应用于容器的 Modifier
 */
@Composable
fun LineHeightSlider(
    currentLineHeight: Float,
    onLineHeightChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 行距风格标识：紧凑 vs 宽松
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("紧凑", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            Text("宽松", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        }

        // 滑动条：1.0 ~ 2.5 倍，共 15 个刻度步骤
        Slider(
            value = currentLineHeight,
            onValueChange = onLineHeightChanged,
            valueRange = 1.0f..2.5f,
            steps = 14 // (2.5 - 1.0) * 10 - 1 = 14 个中间步
        )
    }
}

/**
 * 阅读设置面板
 *
 * 聚合了主题选择器、字号滑块、行距滑块三个阅读设置控件。
 * 使用 ModernCard 作为面板容器，顶部包含标题和关闭按钮。
 * 各设置项之间垂直间距为 20dp。
 *
 * 典型的使用场景：点击阅读器工具栏的"设置"图标后弹出此面板。
 *
 * @param currentTheme 当前选中的阅读主题
 * @param onThemeSelected 选择主题的回调
 * @param currentFontSize 当前字体大小（sp）
 * @param onFontSizeChanged 字号变化回调
 * @param currentLineHeight 当前行距倍数
 * @param onLineHeightChanged 行距变化回调
 * @param onDismiss 关闭面板的回调
 * @param modifier 应用于面板的 Modifier
 */
@Composable
fun ReaderSettingsPanel(
    currentTheme: ReaderTheme,
    onThemeSelected: (ReaderTheme) -> Unit,
    currentFontSize: Float,
    onFontSizeChanged: (Float) -> Unit,
    currentLineHeight: Float,
    onLineHeightChanged: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModernCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        elevation = CardElevation.Large
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 顶部标题栏：标题 + 关闭按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "阅读设置",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, null)
                }
            }

            // 主题选择器
            ReaderThemeSelector(
                selectedTheme = currentTheme,
                onThemeSelected = onThemeSelected
            )

            // 字体大小滑块
            FontSizeSlider(
                currentSize = currentFontSize,
                onSizeChanged = onFontSizeChanged
            )

            // 行距滑块
            LineHeightSlider(
                currentLineHeight = currentLineHeight,
                onLineHeightChanged = onLineHeightChanged
            )
        }
    }
}
