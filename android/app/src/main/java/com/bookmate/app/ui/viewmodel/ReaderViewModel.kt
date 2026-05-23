package com.bookmate.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookmate.app.data.model.BookshelfItemDto
import com.bookmate.app.data.repo.BookmateRepository
import com.bookmate.app.data.repo.DownloadManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ReaderUiState(
    val item: BookshelfItemDto? = null,
    val isOpen: Boolean = false,
    val targetPage: Int? = null,
    val offlineContent: List<String> = emptyList(),
    val onlineContent: List<String> = emptyList(),
    val isOfflineMode: Boolean = false,
    val contentLoading: Boolean = false,
    val contentFailed: Boolean = false,
    val sessionStartMs: Long = 0L
) {
    val contentPages: List<String> get() = if (isOfflineMode) offlineContent else onlineContent
    val needsRetry: Boolean get() = contentPages.isEmpty() || (contentPages.size <= 1 && contentPages.firstOrNull()?.startsWith("正在加载") == true)
}

class ReaderViewModel(
    private val repository: BookmateRepository,
    private val downloadManager: DownloadManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    fun open(item: BookshelfItemDto, targetPage: Int? = null) {
        _uiState.value = ReaderUiState(
            item = item,
            isOpen = true,
            targetPage = targetPage,
            sessionStartMs = System.currentTimeMillis()
        )
    }

    fun close() {
        _uiState.value = _uiState.value.copy(isOpen = false, targetPage = null)
    }

    fun loadContent() {
        val item = _uiState.value.item ?: return
        val isDownloaded = downloadManager.isBookDownloaded(item.bookId)
        if (isDownloaded) {
            val content = downloadManager.getBookContent(item.bookId)
            _uiState.value = _uiState.value.copy(
                offlineContent = content,
                isOfflineMode = true,
                contentFailed = content.isEmpty()
            )
        } else {
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(contentLoading = true, contentFailed = false)
                val content = repository.getBookContent(item.bookId)
                _uiState.value = _uiState.value.copy(
                    onlineContent = content,
                    contentLoading = false,
                    contentFailed = content.isEmpty()
                )
            }
        }
    }

    fun retryLoad() {
        _uiState.value = _uiState.value.copy(isOfflineMode = false, contentFailed = false)
        loadContent()
    }

    fun updateProgress(progress: Int) {
        val item = _uiState.value.item ?: return
        val totalPages = _uiState.value.contentPages.size.coerceAtLeast(1)
        val newPage = ((progress / 100f) * totalPages).toInt().coerceAtLeast(1)
        _uiState.value = _uiState.value.copy(
            item = item.copy(progress = progress, currentPage = newPage)
        )
    }

    fun saveProgress(userId: Long, onBuddySync: ((bookId: Long, userId: Long, progress: Int, currentPage: Int) -> Unit)? = null) {
        val state = _uiState.value
        val item = state.item ?: return
        viewModelScope.launch {
            // Persist reading progress
            repository.updateReadingProgress(userId, item.bookId, item.progress, item.currentPage)

            // Record reading session (compute elapsed minutes)
            val elapsedMs = System.currentTimeMillis() - state.sessionStartMs
            val minutes = ((elapsedMs / 60000).toInt()).coerceIn(1, 240)
            val totalPages = state.contentPages.size.coerceAtLeast(1)
            val estimatedPagesRead = if (totalPages <= 1) 1
                else ((item.progress / 100f) * totalPages).toInt().coerceAtLeast(1)
            repository.recordSession(userId, item.bookId, minutes, estimatedPagesRead)

            // Buddy read real-time sync
            onBuddySync?.invoke(item.bookId, userId, item.progress, item.currentPage)
        }
    }
}

class ReaderViewModelFactory(
    private val repository: BookmateRepository,
    private val downloadManager: DownloadManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReaderViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ReaderViewModel(repository, downloadManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
