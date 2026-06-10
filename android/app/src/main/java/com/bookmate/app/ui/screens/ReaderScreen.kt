/**
 * ReaderScreen.kt — BookMate 电子书阅读器页面
 *
 * 本文件实现了 BookMate 核心的电子书阅读器 UI，是用户阅读体验的关键界面。
 * 提供了完整的阅读功能：翻页、进度控制、书签笔记、主题切换、TTS 朗读和专注模式。
 *
 * 页面结构（从上到下）：
 * 1. 顶部应用栏（返回按钮、书名、页码、书签/笔记按钮、专注模式入口）
 * 2. 阅读内容区（支持手势翻页的文本展示，带 AnimatedContent 翻页动画）
 * 3. 页码指示器
 * 4. 底部控制栏（进度条滑块、上/下页按钮、TTS 听书、主题切换、字体设置）
 * 5. 设置面板（主题/字体/行高调整）
 * 6. 书签/笔记添加对话框
 * 7. 专注模式计时器
 * 8. 更多菜单（主题选择下拉）
 *
 * 设计理念：
 * - 支持水平滑动手势翻页：向左滑动跳转下一页，向右滑动回退上一页
 * - 使用 AnimatedContent 实现页面过渡动画（根据翻页方向决定滑入方向）
 * - 进度自动保存（每次翻页后回调 onProgressChange）
 * - TTS 朗读功能（利用 Android TextToSpeech 引擎，支持中文朗读）
 * - 多种阅读主题（日间/夜间/护眼等）通过 ReaderThemes 管理
 * - 离线模式支持（isOffline 标志控制 UI 状态显示）
 * - 触觉反馈增强交互体验（长按操作触发）
 */

package com.bookmate.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.ui.components.*
import com.bookmate.app.ui.theme.AppGradients
import java.util.Locale

/**
 * 电子书阅读器主页面组件
 *
 * 实现完整的电子书阅读体验，包括分页阅读、手势翻页、进度管理、
 * 书签/笔记添加、TTS 语音朗读、主题切换和专注模式等功能。
 *
 * @param onBack              返回上一页的回调
 * @param title               当前书籍标题（显示在顶栏）
 * @param progress            当前阅读进度百分比（0-100）
 * @param currentPage         当前页码（1-based，用于顶栏显示和外部同步）
 * @param onProgressChange    进度变化回调（翻页或拖动进度条时触发），传入新的百分比
 * @param onShowBookmarks     查看书签笔记列表的回调
 * @param targetPage          目标页码（用于从外部跳转到指定页面），null 表示无跳转
 * @param onAddBookmark       添加书签的回调，传入页码和备注内容
 * @param onAddNote           添加笔记的回调，传入页码、页面内容摘要和笔记文本
 * @param contentList         分页后的内容列表（每项为一页文本）
 * @param isOffline           是否处于离线模式（true 时显示离线标识）
 * @param contentLoading      内容是否正在加载中
 * @param onRetry             加载失败时重试的回调
 * @param onFontScaleChanged  字体大小变化回调（用于同步全局字体缩放）
 * @param modifier            可选的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    onBack: () -> Unit,
    title: String,
    progress: Int,
    currentPage: Int,
    onProgressChange: (Int) -> Unit = {},
    onShowBookmarks: () -> Unit = {},
    targetPage: Int? = null,
    onAddBookmark: ((Int, String) -> Unit)? = null,
    onAddNote: ((Int, String, String) -> Unit)? = null,
    contentList: List<String> = emptyList(),
    isOffline: Boolean = false,
    contentLoading: Boolean = false,
    onRetry: (() -> Unit)? = null,
    onFontScaleChanged: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // ── 兜底内容：真实内容加载前的占位文本 ──
    // 使用 3 页占位内容，确保翻页逻辑不会因空列表而出错
    val fallbackContent = remember {
        listOf(
            "正在加载内容，请稍候...",
            "",
            ""
        )
    }
    // 实际显示的内容：有真实内容则用真实内容，否则用兜底
    val pages = remember(contentList) { if (contentList.isNotEmpty()) contentList else fallbackContent }
    // 判断是否需要重试：内容为空或只有一条"正在加载"提示
    val needsRetry = contentList.isEmpty() || (contentList.size <= 1 && contentList.firstOrNull()?.startsWith("正在加载") == true)
    val initialProgress = remember(progress) { progress }
    // 当前页索引（0-based），通过进度百分比和页数计算
    var currentPageIndex by remember { mutableIntStateOf(((initialProgress / 100f) * (pages.size - 1).coerceAtLeast(0)).toInt().coerceIn(0, (pages.size - 1).coerceAtLeast(0))) }
    // 进度条滑块值（0-100f）
    var sliderProgress by remember { mutableStateOf(progress.toFloat()) }

    // ── 真实内容加载后重新计算页码 ──
    // 防止从兜底内容（3页）切换到真实内容（多页）后页码停留在 0 的 bug
    LaunchedEffect(contentList) {
        if (contentList.isNotEmpty() && contentList.size > fallbackContent.size) {
            val realPages = contentList
            currentPageIndex = ((initialProgress / 100f) * (realPages.size - 1).coerceAtLeast(0)).toInt().coerceIn(0, (realPages.size - 1).coerceAtLeast(0))
            sliderProgress = initialProgress.toFloat()
        }
    }

    // ── 翻页时自动保存进度 ──
    // 仅在真实内容且有多页时触发自动保存，避免兜底内容阶段误覆盖
    val isRealContent = contentList.size > fallbackContent.size
    LaunchedEffect(currentPageIndex, isRealContent) {
        if (isRealContent && pages.size > 1) {
            val autoProgress = if (pages.size <= 1) 100 else ((currentPageIndex.toFloat() / (pages.size - 1).toFloat()) * 100f).toInt()
            onProgressChange(autoProgress)
        }
    }

    val currentReaderPage = currentPageIndex + 1  // 1-based 页码显示
    val context = LocalContext.current
    val sessionStore = remember { com.bookmate.app.data.local.SessionStore(context) }  // 本地设置持久化
    val haptic = LocalHapticFeedback.current

    // ── 阅读器设置状态 ──
    var showSettings by remember { mutableStateOf(false) }          // 是否显示设置面板
    var showAddBookmarkNoteDialog by remember { mutableStateOf(false) }  // 是否显示书签/笔记对话框
    var fontSize by remember { mutableStateOf(sessionStore.getReaderFontSize()) }  // 字体大小
    var currentTheme by remember { mutableStateOf(ReaderThemes.all.getOrElse(sessionStore.getReaderThemeIndex()) { ReaderThemes.Default }) }  // 当前主题
    var lineHeight by remember { mutableStateOf(sessionStore.getReaderLineHeight()) }  // 行高倍率
    var bookmarkNoteText by remember { mutableStateOf("") }        // 书签/笔记输入文本
    var bookmarkNoteType by remember { mutableStateOf("bookmark") }  // "bookmark" 或 "note"
    var showFocusTimer by remember { mutableStateOf(false) }       // 是否显示专注计时器
    var showMoreMenu by remember { mutableStateOf(false) }          // 是否显示更多菜单
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }    // TTS 引擎实例
    var isSpeaking by remember { mutableStateOf(false) }           // 是否正在朗读

    // ── 初始化 TTS 引擎：设置为中文 ──
    LaunchedEffect(Unit) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.CHINESE
            }
        }
    }
    // 页面销毁时关闭 TTS 引擎，释放资源
    DisposableEffect(Unit) {
        onDispose { tts?.shutdown() }
    }

    /**
     * 朗读当前页内容
     * 通过 TTS 引擎将当前页文本转为语音输出。
     * 如果正在朗读中则停止；否则开始朗读当前页。
     */
    fun speakCurrentPage() {
        val text = pages.getOrElse(currentPageIndex) { "" }
        if (text.isBlank()) return
        tts?.let { engine ->
            if (isSpeaking) {
                engine.stop()
                isSpeaking = false
            } else {
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onDone(utteranceId: String?) { isSpeaking = false }
                    override fun onError(utteranceId: String?) { isSpeaking = false }
                    @Deprecated("...") override fun onStart(utteranceId: String?) {}
                })
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reader_${currentPageIndex}")
                isSpeaking = true
            }
        }
    }

    // ── 监听 targetPage 变化：从外部（如书签列表）跳转到指定页 ──
    LaunchedEffect(targetPage, pages.size) {
        if (targetPage != null && targetPage > 0) {
            currentPageIndex = (targetPage - 1).coerceIn(0, pages.lastIndex.coerceAtLeast(0))
            sliderProgress = if (pages.size <= 1) 100f else currentPageIndex * 100f / (pages.size - 1)
            onProgressChange(sliderProgress.toInt())
        }
    }

    Column(modifier.fillMaxSize().background(currentTheme.backgroundColor)) {
        // ── 顶部应用栏 ──
        TopAppBar(
            title = { Text(title, fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 22.sp) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) } },
            actions = {
                // 离线状态标识
                if (isOffline) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WifiOff, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("离线", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                // 当前页码显示
                Text("第 $currentReaderPage 页", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontFamily = FontFamily.Default, fontStyle = FontStyle.Italic, fontSize = 12.sp)
                Spacer(Modifier.width(4.dp))
                // 添加书签按钮：长按触觉反馈
                IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); showAddBookmarkNoteDialog = true }) {
                    Icon(Icons.Outlined.BookmarkAdd, "添加书签", tint = MaterialTheme.colorScheme.primary)
                }
                // 书签笔记查看按钮
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)).clickable { onShowBookmarks() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Outlined.LibraryBooks, "书签笔记", tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.width(4.dp))
                // 专注模式按钮
                IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); showFocusTimer = true }) {
                    Icon(Icons.Outlined.Timer, "专注模式", tint = MaterialTheme.colorScheme.primary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = currentTheme.backgroundColor)  // 顶栏背景跟随阅读主题
        )

        // ── 阅读内容区 ──
        Column(
            Modifier
                .weight(1f)
                // 水平滑动手势检测：左滑翻下一页，右滑回退上一页
                .pointerInput(pages.size) {
                    var dragSum = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val newIndex = when {
                                dragSum < -100f && currentPageIndex < pages.lastIndex -> currentPageIndex + 1  // 左滑足够距离 → 下一页
                                dragSum > 100f && currentPageIndex > 0 -> currentPageIndex - 1                  // 右滑足够距离 → 上一页
                                else -> currentPageIndex
                            }
                            if (newIndex != currentPageIndex) {
                                currentPageIndex = newIndex
                                sliderProgress = if (pages.size <= 1) 100f else currentPageIndex * 100f / (pages.size - 1)
                                onProgressChange(sliderProgress.toInt())
                            }
                            dragSum = 0f
                        }
                    ) { _, amount ->
                        dragSum += amount
                    }
                }
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (needsRetry && onRetry != null) {
                // ── 加载失败/离线状态 ──
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(
                            if (isOffline) Icons.Outlined.WifiOff else Icons.Outlined.CloudOff,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            if (isOffline) "离线内容不可用，请联网后重试" else "内容加载失败",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                        if (contentLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        } else {
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("重新加载")
                            }
                        }
                    }
                }
            } else {
                // ── 翻页动画内容 ──
                // 使用 AnimatedContent 实现翻页过渡：向前翻时从右侧滑入，向后翻时从左侧滑入
                AnimatedContent(
                    targetState = currentPageIndex,
                    transitionSpec = {
                        pageTurnTransitionSpec(targetState > initialState).invoke(this)
                    },
                    label = "pageTurn"
                ) { pageIdx ->
                    Text(
                        pages.getOrElse(pageIdx) { pages.firstOrNull().orEmpty() },
                        lineHeight = (fontSize * lineHeight).sp,  // 行高根据字体大小和倍率动态计算
                        fontFamily = FontFamily.Default,
                        fontSize = fontSize.sp,
                        color = currentTheme.textColor  // 文字颜色跟随主题
                    )
                }
            }

            // ── 页码指示器 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("第 $currentReaderPage / ${pages.size} 页", color = MaterialTheme.colorScheme.inverseOnSurface, fontSize = 12.sp)
                    }
                }
            }
        }

        // ── 底部控制栏 ──
        // 半透明背景 + 进度条 + 翻页/功能按钮
        Box(
            Modifier
                .fillMaxWidth()
                .height(110.dp)
                .background(currentTheme.backgroundColor.copy(alpha = 0.92f))  // 半透明背景
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    // 进度百分比标签（0% / 当前% / 100%）
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("0%", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontFamily = FontFamily.Default)
                        Text("${sliderProgress.toInt()}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text("100%", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontFamily = FontFamily.Default)
                    }
                    // 进度条滑块：拖动时实时更新页码，松开后保存进度
                    Slider(
                        value = sliderProgress,
                        onValueChange = {
                            sliderProgress = it
                            // 拖拽过程中实时更新当前页索引
                            currentPageIndex = if (pages.size <= 1) 0 else ((it / 100f) * (pages.size - 1)).toInt().coerceIn(0, pages.lastIndex)
                        },
                        onValueChangeFinished = {
                            onProgressChange(sliderProgress.toInt())  // 松手后保存进度
                        },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // ── 底部按钮行：上/下页 + TTS + 主题切换 + 字体设置 + 更多菜单 ──
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                    // 上一页按钮：到达首页时禁用变灰
                    IconButton(
                        onClick = {
                            if (currentPageIndex > 0) {
                                currentPageIndex--
                                sliderProgress = if (pages.size <= 1) 100f else currentPageIndex * 100f / (pages.size - 1)
                                onProgressChange(sliderProgress.toInt())
                            }
                        },
                        enabled = currentPageIndex > 0
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null,
                            tint = if (currentPageIndex > 0) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                   else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                    }
                    // TTS 听书按钮：朗读当前页，朗读中显示停止图标
                    IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); speakCurrentPage() }) {
                        Icon(
                            if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.Headphones,
                            null,
                            tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    // 主题循环切换按钮：每次点击切换到下一个主题
                    IconButton(onClick = {
                        val themeIndex = ReaderThemes.all.indexOf(currentTheme)
                        val nextIndex = (themeIndex + 1) % ReaderThemes.all.size
                        currentTheme = ReaderThemes.all[nextIndex]
                        sessionStore.saveReaderTheme(nextIndex)
                    }) {
                        Icon(Icons.Outlined.DarkMode, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
                    // 字体设置按钮
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Outlined.TextFields, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
                    // 更多菜单：下拉显示所有主题选项
                    Box {
                        Icon(
                            Icons.Outlined.MoreHoriz,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.clickable { showMoreMenu = true }
                        )
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            ReaderThemes.all.forEach { theme ->
                                DropdownMenuItem(
                                    text = { Text(theme.name) },
                                    onClick = {
                                        currentTheme = theme
                                        sessionStore.saveReaderTheme(ReaderThemes.all.indexOf(theme))
                                        showMoreMenu = false
                                    },
                                    leadingIcon = {
                                        // 主题颜色预览圆点
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(theme.backgroundColor)
                                        )
                                    }
                                )
                            }
                        }
                    }
                    // 下一页按钮：到达末页时禁用变灰
                    IconButton(
                        onClick = {
                            if (currentPageIndex < pages.lastIndex) {
                                currentPageIndex++
                                sliderProgress = if (pages.size <= 1) 100f else currentPageIndex * 100f / (pages.size - 1)
                                onProgressChange(sliderProgress.toInt())
                            }
                        },
                        enabled = currentPageIndex < pages.lastIndex
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null,
                            tint = if (currentPageIndex < pages.lastIndex) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                   else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                    }
                }
            }
        }

        // ── 底部渐变装饰线 ──
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, MaterialTheme.colorScheme.outline.copy(alpha = 0.06f))
                    )
                )
        )
    }

    // ── 阅读设置面板（弹窗） ──
    if (showSettings) {
        ReaderSettingsPanel(
            currentTheme = currentTheme,
            onThemeSelected = {
                currentTheme = it
                sessionStore.saveReaderTheme(ReaderThemes.all.indexOf(it))
            },
            currentFontSize = fontSize,
            onFontSizeChanged = {
                fontSize = it
                sessionStore.saveReaderFontSize(it)
                // 同步全局字体缩放比例（以 18sp 为默认值，比例映射为 it/18）
                onFontScaleChanged?.invoke(it / 18f)
            },
            currentLineHeight = lineHeight,
            onLineHeightChanged = {
                lineHeight = it
                sessionStore.saveReaderLineHeight(it)
            },
            onDismiss = { showSettings = false }
        )
    }

    // ── 书签/笔记添加对话框 ──
    if (showAddBookmarkNoteDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddBookmarkNoteDialog = false
                bookmarkNoteText = ""
                bookmarkNoteType = "bookmark"
            },
            title = { Text("添加书签/笔记") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // 类型选择：书签 / 笔记
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilterChip(
                            selected = bookmarkNoteType == "bookmark",
                            onClick = { bookmarkNoteType = "bookmark" },
                            label = { Text("书签") }
                        )
                        FilterChip(
                            selected = bookmarkNoteType == "note",
                            onClick = { bookmarkNoteType = "note" },
                            label = { Text("笔记") }
                        )
                    }
                    OutlinedTextField(
                        value = bookmarkNoteText,
                        onValueChange = { bookmarkNoteText = it },
                        placeholder = { Text(if (bookmarkNoteType == "bookmark") "输入书签备注" else "输入笔记内容") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (bookmarkNoteText.isNotBlank()) {
                            if (bookmarkNoteType == "bookmark") {
                                onAddBookmark?.invoke(currentReaderPage, bookmarkNoteText)
                            } else {
                                // 笔记会附带当前页面内容供参考
                                onAddNote?.invoke(currentReaderPage, pages.getOrElse(currentPageIndex) { "当前页面内容" }, bookmarkNoteText)
                            }
                            showAddBookmarkNoteDialog = false
                            bookmarkNoteText = ""
                            bookmarkNoteType = "bookmark"
                        }
                    }
                ) {
                    Text("添加")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddBookmarkNoteDialog = false
                        bookmarkNoteText = ""
                        bookmarkNoteType = "bookmark"
                    }
                ) {
                    Text("取消")
                }
            }
        )
    }

    // ── 专注模式计时器弹窗 ──
    FocusTimerOverlay(
        isActive = showFocusTimer,
        onDismiss = { showFocusTimer = false },
        onSessionEnd = { minutes ->
            showFocusTimer = false
            onProgressChange(sliderProgress.toInt())
        }
    )
}
