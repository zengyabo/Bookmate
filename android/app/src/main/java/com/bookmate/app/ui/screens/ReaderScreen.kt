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
    val fallbackContent = remember {
        listOf(
            "正在加载内容，请稍候...",
            "",
            ""
        )
    }
    val pages = remember(contentList) { if (contentList.isNotEmpty()) contentList else fallbackContent }
    val needsRetry = contentList.isEmpty() || (contentList.size <= 1 && contentList.firstOrNull()?.startsWith("正在加载") == true)
    val initialProgress = remember(progress) { progress }
    var currentPageIndex by remember { mutableIntStateOf(((initialProgress / 100f) * (pages.size - 1).coerceAtLeast(0)).toInt().coerceIn(0, (pages.size - 1).coerceAtLeast(0))) }
    var sliderProgress by remember { mutableStateOf(progress.toFloat()) }

    // Recalculate page index from the original progress when real content loads
    // (pages grow from fallback 3 items to actual content, which would otherwise
    // leave currentPageIndex at 0 and trigger a spurious onProgressChange(0))
    LaunchedEffect(contentList) {
        if (contentList.isNotEmpty() && contentList.size > fallbackContent.size) {
            val realPages = contentList
            currentPageIndex = ((initialProgress / 100f) * (realPages.size - 1).coerceAtLeast(0)).toInt().coerceIn(0, (realPages.size - 1).coerceAtLeast(0))
            sliderProgress = initialProgress.toFloat()
        }
    }

    // Auto-save progress on each page turn (skip while fallback content is showing —
    // otherwise the coarse page count leads to spurious onProgressChange(0) that overwrites real progress)
    val isRealContent = contentList.size > fallbackContent.size
    LaunchedEffect(currentPageIndex, isRealContent) {
        if (isRealContent && pages.size > 1) {
            val autoProgress = if (pages.size <= 1) 100 else ((currentPageIndex.toFloat() / (pages.size - 1).toFloat()) * 100f).toInt()
            onProgressChange(autoProgress)
        }
    }

    val currentReaderPage = currentPageIndex + 1
    val context = LocalContext.current
    val sessionStore = remember { com.bookmate.app.data.local.SessionStore(context) }
    val haptic = LocalHapticFeedback.current

    var showSettings by remember { mutableStateOf(false) }
    var showAddBookmarkNoteDialog by remember { mutableStateOf(false) }
    var fontSize by remember { mutableStateOf(sessionStore.getReaderFontSize()) }
    var currentTheme by remember { mutableStateOf(ReaderThemes.all.getOrElse(sessionStore.getReaderThemeIndex()) { ReaderThemes.Default }) }
    var lineHeight by remember { mutableStateOf(sessionStore.getReaderLineHeight()) }
    var bookmarkNoteText by remember { mutableStateOf("") }
    var bookmarkNoteType by remember { mutableStateOf("bookmark") }
    var showFocusTimer by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var isSpeaking by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.CHINESE
            }
        }
    }
    DisposableEffect(Unit) {
        onDispose { tts?.shutdown() }
    }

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

    LaunchedEffect(targetPage, pages.size) {
        if (targetPage != null && targetPage > 0) {
            currentPageIndex = (targetPage - 1).coerceIn(0, pages.lastIndex.coerceAtLeast(0))
            sliderProgress = if (pages.size <= 1) 100f else currentPageIndex * 100f / (pages.size - 1)
            onProgressChange(sliderProgress.toInt())
        }
    }

    Column(modifier.fillMaxSize().background(currentTheme.backgroundColor)) {
        TopAppBar(
            title = { Text(title, fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold, fontSize = 22.sp) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) } },
            actions = {
                if (isOffline) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WifiOff, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("离线", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                Text("第 $currentReaderPage 页", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontFamily = FontFamily.Default, fontStyle = FontStyle.Italic, fontSize = 12.sp)
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); showAddBookmarkNoteDialog = true }) {
                    Icon(Icons.Outlined.BookmarkAdd, "添加书签", tint = MaterialTheme.colorScheme.primary)
                }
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
                IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); showFocusTimer = true }) {
                    Icon(Icons.Outlined.Timer, "专注模式", tint = MaterialTheme.colorScheme.primary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = currentTheme.backgroundColor)
        )

        Column(
            Modifier
                .weight(1f)
                .pointerInput(pages.size) {
                    var dragSum = 0f
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val newIndex = when {
                                dragSum < -100f && currentPageIndex < pages.lastIndex -> currentPageIndex + 1
                                dragSum > 100f && currentPageIndex > 0 -> currentPageIndex - 1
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
                AnimatedContent(
                    targetState = currentPageIndex,
                    transitionSpec = {
                        pageTurnTransitionSpec(targetState > initialState).invoke(this)
                    },
                    label = "pageTurn"
                ) { pageIdx ->
                    Text(
                        pages.getOrElse(pageIdx) { pages.firstOrNull().orEmpty() },
                        lineHeight = (fontSize * lineHeight).sp,
                        fontFamily = FontFamily.Default,
                        fontSize = fontSize.sp,
                        color = currentTheme.textColor
                    )
                }
            }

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

        Box(
            Modifier
                .fillMaxWidth()
                .height(110.dp)
                .background(currentTheme.backgroundColor.copy(alpha = 0.92f))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("0%", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontFamily = FontFamily.Default)
                        Text("${sliderProgress.toInt()}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text("100%", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontFamily = FontFamily.Default)
                    }
                    Slider(
                        value = sliderProgress,
                        onValueChange = {
                            sliderProgress = it
                            currentPageIndex = if (pages.size <= 1) 0 else ((it / 100f) * (pages.size - 1)).toInt().coerceIn(0, pages.lastIndex)
                        },
                        onValueChangeFinished = {
                            onProgressChange(sliderProgress.toInt())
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

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                    // 上一页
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
                    // TTS 听书按钮
                    IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); speakCurrentPage() }) {
                        Icon(
                            if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.Headphones,
                            null,
                            tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    IconButton(onClick = {
                        val themeIndex = ReaderThemes.all.indexOf(currentTheme)
                        val nextIndex = (themeIndex + 1) % ReaderThemes.all.size
                        currentTheme = ReaderThemes.all[nextIndex]
                        sessionStore.saveReaderTheme(nextIndex)
                    }) {
                        Icon(Icons.Outlined.DarkMode, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Outlined.TextFields, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    }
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
                    // 下一页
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
                // Sync to global font scale (18sp default → 1.0 scale)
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

    FocusTimerOverlay(
        isActive = showFocusTimer,
        onDismiss = { showFocusTimer = false },
        onSessionEnd = { minutes ->
            showFocusTimer = false
            onProgressChange(sliderProgress.toInt())
        }
    )
}

