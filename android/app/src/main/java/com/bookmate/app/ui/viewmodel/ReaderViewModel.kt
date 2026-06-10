/**
 * 阅读器模块的 ViewModel 层
 *
 * 本文件管理阅读器界面的 UI 状态和核心阅读逻辑，包括：
 * - 阅读器的打开/关闭生命周期管理
 * - 在线内容与离线内容的加载与切换
 * - 阅读进度的计算与本地/远程同步
 * - 内容加载失败时的重试机制
 *
 * 核心设计思路：
 * - 离线优先：打开书籍时先检查是否已下载，已下载则直接加载离线内容，无需网络请求
 * - 在线兜底：未下载的书籍通过 API 获取内容
 * - 进度计算：根据百分比和总页数反算当前页码，保证进度与页码的一致性
 * - 内容完整性检查：needsRetry 计算属性用于判断是否需要重新加载（如内容为空或仅含加载占位文本）
 *
 * 注意：此 ViewModel 不维护书籍列表，只管理当前打开的单个阅读会话。
 */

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

/**
 * 阅读器的 UI 状态
 *
 * @property item 当前阅读的书籍信息（含阅读进度、当前页码等）
 * @property isOpen 阅读器是否处于打开状态
 * @property targetPage 跳转目标页码（用于书签/笔记跳转，跳转后置 null）
 * @property offlineContent 离线缓存的书籍内容（按页拆分的字符串列表）
 * @property onlineContent 在线获取的书籍内容（按页拆分的字符串列表）
 * @property isOfflineMode 当前是否处于离线阅读模式
 * @property contentLoading 是否正在加载内容（在线模式）
 * @property contentFailed 内容加载是否失败
 */
data class ReaderUiState(
    val item: BookshelfItemDto? = null,
    val isOpen: Boolean = false,
    val targetPage: Int? = null,
    val offlineContent: List<String> = emptyList(),
    val onlineContent: List<String> = emptyList(),
    val isOfflineMode: Boolean = false,
    val contentLoading: Boolean = false,
    val contentFailed: Boolean = false
) {
    /**
     * 当前可用的内容页列表（计算属性）
     *
     * 根据阅读模式自动选择对应的内容源：
     * - 离线模式：使用 offlineContent
     * - 在线模式：使用 onlineContent
     */
    val contentPages: List<String> get() = if (isOfflineMode) offlineContent else onlineContent

    /**
     * 是否需要重试加载（计算属性）
     *
     * 判定条件：
     * - 内容列表为空
     * - 或内容只有一页且以"正在加载"开头（说明上次加载未完成）
     *
     * 此标记用于 UI 层展示"重试"按钮。
     */
    val needsRetry: Boolean get() = contentPages.isEmpty() || (contentPages.size <= 1 && contentPages.firstOrNull()?.startsWith("正在加载") == true)
}

/**
 * 阅读器 ViewModel
 *
 * 管理单个阅读会话的全生命周期，包括：
 * - 打开/关闭阅读器
 * - 内容加载（在线/离线）
 * - 阅读进度的本地更新与远程同步
 * - 重试加载
 *
 * @param repository 后端 API 数据仓库
 * @param downloadManager 离线下载管理器，负责书籍内容的本地缓存
 */
class ReaderViewModel(
    private val repository: BookmateRepository,
    private val downloadManager: DownloadManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReaderUiState())
    val uiState: StateFlow<ReaderUiState> = _uiState.asStateFlow()

    /**
     * 打开一本书进入阅读器
     *
     * 重置状态为全新的阅读会话，设置书籍信息和可选的目标跳转页码。
     * 注意：此方法不加载内容，内容由调用方在 LaunchedEffect 中观察 item 变化后调用 loadContent()。
     *
     * @param item 要打开的书籍信息（包含书名、进度、封面等）
     * @param targetPage 可选的跳转目标页码，用于书签/笔记的页面跳转
     */
    fun open(item: BookshelfItemDto, targetPage: Int? = null) {
        _uiState.value = ReaderUiState(
            item = item,
            isOpen = true,
            targetPage = targetPage
        )
    }

    /**
     * 关闭阅读器
     *
     * 将 isOpen 置为 false，targetPage 重置为 null。
     * 关闭前调用方应先保存进度（调用 saveProgress）。
     */
    fun close() {
        _uiState.value = _uiState.value.copy(isOpen = false, targetPage = null)
    }

    /**
     * 加载书籍内容
     *
     * 策略：
     * 1. 先检查该书是否已通过 DownloadManager 离线下载
     * 2. 如果已下载，直接读取本地缓存内容，切换为离线模式
     * 3. 如果未下载，通过 API 在线获取内容，显示 loading 状态
     *
     * 加载完成后，contentFailed 标记会指示内容是否为空（加载失败）。
     */
    fun loadContent() {
        val item = _uiState.value.item ?: return
        val isDownloaded = downloadManager.isBookDownloaded(item.bookId)
        if (isDownloaded) {
            // 离线模式：直接从本地读取
            val content = downloadManager.getBookContent(item.bookId)
            _uiState.value = _uiState.value.copy(
                offlineContent = content,
                isOfflineMode = true,
                contentFailed = content.isEmpty()
            )
        } else {
            // 在线模式：通过网络请求获取
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(contentLoading = true, contentFailed = false)
                val content = repository.getBookContent(item.bookId)
                _uiState.value = _uiState.value.copy(
                    onlineContent = content,
                    contentLoading = false,
                    contentFailed = content.isEmpty() // 内容为空视为加载失败
                )
            }
        }
    }

    /**
     * 重试加载内容
     *
     * 将模式重置为在线模式并清除失败标记，然后重新执行 loadContent()。
     * 典型场景：用户点击"重试"按钮，或网络恢复后自动重试。
     */
    fun retryLoad() {
        _uiState.value = _uiState.value.copy(isOfflineMode = false, contentFailed = false)
        loadContent()
    }

    /**
     * 更新当前阅读进度
     *
     * 根据进度百分比（0-100）和内容总页数计算当前页码。
     * 页码至少为 1，保护边界情况（如总页数为 0）。
     *
     * 典型调用场景：用户在阅读器中翻页或拖动进度条时
     *
     * @param progress 新的阅读进度百分比（0-100）
     */
    fun updateProgress(progress: Int) {
        val item = _uiState.value.item ?: return
        // 根据百分比和总页数反算当前页码，至少为第 1 页
        val totalPages = _uiState.value.contentPages.size.coerceAtLeast(1)
        val newPage = ((progress / 100f) * totalPages).toInt().coerceAtLeast(1)
        _uiState.value = _uiState.value.copy(
            item = item.copy(progress = progress, currentPage = newPage)
        )
    }

    /**
     * 保存当前阅读进度到服务端
     *
     * 调用 repository.updateReadingProgress 将进度同步到后端，
     * 同时通过 onBuddySync 回调通知共读伙伴进度更新（通过 WebSocket）。
     *
     * 典型调用场景：
     * - 用户退出阅读器时
     * - 自动保存定时器触发时
     *
     * @param userId 当前用户 ID
     * @param onBuddySync 可选的共读伙伴进度同步回调，接收 bookId、userId、progress、currentPage
     */
    fun saveProgress(userId: Long, onBuddySync: ((bookId: Long, userId: Long, progress: Int, currentPage: Int) -> Unit)? = null) {
        val state = _uiState.value
        val item = state.item ?: return
        viewModelScope.launch {
            repository.updateReadingProgress(userId, item.bookId, item.progress, item.currentPage)
            onBuddySync?.invoke(item.bookId, userId, item.progress, item.currentPage)
        }
    }
}

/**
 * ReaderViewModel 的工厂类
 *
 * 用于在 Compose 中通过 viewModel() 创建带依赖注入的 ReaderViewModel。
 * ReaderViewModel 依赖 BookmateRepository 和 DownloadManager。
 *
 * @param repository 后端 API 数据仓库实例
 * @param downloadManager 离线下载管理器实例
 */
class ReaderViewModelFactory(
    private val repository: BookmateRepository,
    private val downloadManager: DownloadManager
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ReaderViewModel::class.java)) {
            return ReaderViewModel(repository, downloadManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
