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
 * 2026 阅读主题数据类
 */
data class ReaderTheme(
    val name: String,
    val backgroundColor: Color,
    val textColor: Color,
    val isDark: Boolean = false
)

/**
 * 2026 预设阅读主题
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

    val all = listOf(Default, Night, Sepia, Mint, Lavender)
}

/**
 * 2026 阅读主题选择器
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
        Text(
            text = "阅读主题",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(ReaderThemes.all) { theme ->
                ReaderThemeItem(
                    theme = theme,
                    isSelected = selectedTheme.name == theme.name,
                    onClick = { onThemeSelected(theme) }
                )
            }
        }
    }
}

/**
 * 2026 阅读主题选项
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
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(theme.backgroundColor)
                .then(
                    if (isSelected) {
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
            Text(
                text = "A",
                fontSize = 24.sp,
                color = theme.textColor,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = theme.name,
            fontSize = 12.sp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 2026 字体大小调节器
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("A", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            Text("A", fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurface)
        }
        
        Slider(
            value = currentSize,
            onValueChange = onSizeChanged,
            valueRange = 12f..24f,
            steps = 11
        )
    }
}

/**
 * 2026 行距调节器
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("紧凑", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            Text("宽松", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        }
        
        Slider(
            value = currentLineHeight,
            onValueChange = onLineHeightChanged,
            valueRange = 1.0f..2.5f,
            steps = 14
        )
    }
}

/**
 * 2026 阅读设置面板
 */
@Composable
fun ReaderSettingsPanel(
    currentTheme: ReaderTheme,
    onThemeSelected: (ReaderTheme) -> Unit,
    currentFontSize: Float,
    onFontSizeChanged: (Float) -> Unit,
    currentLineHeight: Float,
    onLineHeightChanged: (Float) -> Unit,
    useSansSerif: Boolean = false,
    onFontFamilyChanged: (Boolean) -> Unit = {},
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

            ReaderThemeSelector(
                selectedTheme = currentTheme,
                onThemeSelected = onThemeSelected
            )

            // Font family toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("字体风格", fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    Text(
                        if (useSansSerif) "无衬线体（黑体）" else "衬线体（宋体）",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = useSansSerif,
                    onCheckedChange = onFontFamilyChanged
                )
            }

            FontSizeSlider(
                currentSize = currentFontSize,
                onSizeChanged = onFontSizeChanged
            )

            LineHeightSlider(
                currentLineHeight = currentLineHeight,
                onLineHeightChanged = onLineHeightChanged
            )
        }
    }
}
