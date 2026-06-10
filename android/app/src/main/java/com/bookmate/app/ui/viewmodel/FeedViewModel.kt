/**
 * 首页 Feed 信息流的 ViewModel 层
 *
 * 本文件管理应用主页（首页/发现页）的所有数据状态和业务逻辑，包括：
 * - 书籍列表的获取与展示（推荐/热门/精选/最新等多种排序）
 * - 用户书架数据的获取与本地进度合并
 * - 社区动态（帖子）的分页加载与刷新
 * - 关注模式的动态流切换
 * - 书架项的移除、进度更新、点赞数更新等局部状态变更
 *
 * 核心设计思路：
 * - "本地优先"的进度合并策略：书架进度以本地存储、前次状态、服务端数据三者的最大值优先
 * - 分页加载：帖子列表支持"加载更多"，通过 page/hasNext 控制
 * - 乐观更新：书架移除、进度更新等操作先更新 UI，再异步同步服务端
 *
 * 注意：此 ViewModel 使用了 init 块自动触发首次数据加载，确保进入首页即有数据展示。
 */

package com.bookmate.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookmate.app.data.model.BookDto
import com.bookmate.app.data.model.BookshelfItemDto
import com.bookmate.app.data.model.CommunityPostUi
import com.bookmate.app.data.repo.BookmateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeParseException

/**
 * Feed（首页信息流）的 UI 状态
 *
 * @property books 推荐的书籍列表，展示在首页"推荐"区域
 * @property shelf 当前用户的书架数据（含阅读进度），展示在"书架"Tab
 * @property posts 社区动态帖子列表，展示在"发现"Tab
 * @property loading 首次加载中标记，用于展示全屏 loading
 * @property postsLoading 帖子加载更多时的局部 loading
 * @property postsError 帖子加载的错误信息或提示（如关注列表为空时的引导文案）
 * @property postsPage 当前帖子分页页码
 * @property postsHasNext 是否还有更多帖子可加载
 * @property followEmptyHint 关注动态列表为空时的提示标记
 */
data class FeedUiState(
    val books: List<BookDto> = emptyList(),
    val shelf: List<BookshelfItemDto> = emptyList(),
    val posts: List<CommunityPostUi> = emptyList(),
    val loading: Boolean = true,
    val postsLoading: Boolean = false,
    val postsError: String? = null,
    val postsPage: Int = 0,
    val postsHasNext: Boolean = true,
    val followEmptyHint: Boolean = false
)

/**
 * 首页信息流 ViewModel
 *
 * 负责管理首页/发现页的核心数据流：
 * - 书籍推荐与分类展示
 * - 书架状态与阅读进度
 * - 社区动态的分页加载
 * - 关注流与推荐流的切换
 *
 * @param repository 后端 API 数据仓库
 * @param localProgressMap 本地离线保存的阅读进度映射表，用于在服务端数据同步前保护用户进度不丢失
 *   key: bookId, value: Triple(progress百分比, currentPage页码, timestamp时间戳)
 */
class FeedViewModel(
    private val repository: BookmateRepository,
    private val localProgressMap: Map<Long, Triple<Int, Int, Long>> = emptyMap()
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    // 当前信息流模式（推荐/热门/精选/最新/关注）
    private var currentFeedMode: String = "推荐"
    // 当前登录用户的 ID，用于关注流等需要用户身份的请求
    private var currentUserId: Long = 0L

    /**
     * 将前端展示的 feed 模式名称映射为后端 API 的 sort 参数
     *
     * 映射关系：
     * - "推荐" -> "recommend"（后端推荐算法排序）
     * - "热门" -> "hot"（按热度排序）
     * - "精选" -> "featured"（编辑精选）
     * - "最新" -> "latest"（按发布时间倒序）
     *
     * @param mode 前端展示的 feed 模式名称
     * @return 后端 API 接受的排序参数值
     */
    private fun modeToSort(mode: String): String = when (mode) {
        "推荐" -> "recommend"
        "热门" -> "hot"
        "精选" -> "featured"
        "最新" -> "latest"
        else -> "latest" // 默认按最新排序
    }

    init {
        refresh() // ViewModel 创建后立即加载初始数据
    }

    /**
     * 设置信息流展示模式并刷新数据
     *
     * 典型场景：
     * - 用户切换"推荐/热门/精选/最新"Tab
     * - 用户切换到"关注"Tab 查看关注用户的动态
     *
     * @param mode 新的 feed 模式名称（"推荐"、"热门"、"精选"、"最新"、"关注"）
     * @param userId 当前用户 ID，关注模式需要此参数来获取关注列表的动态
     */
    fun setFeedMode(mode: String, userId: Long = currentUserId) {
        currentFeedMode = mode
        currentUserId = userId
        refresh()
    }

    /**
     * 刷新全部数据（书籍、书架、帖子）
     *
     * 这是核心数据加载方法，每次模式切换、下拉刷新时调用。
     * 同时并发请求书籍列表、书架数据和帖子列表。
     *
     * 书架数据的进度合并策略（本地优先）：
     * 1. 取服务端进度、上次 UI 状态中的进度、本地离线存档进度三者的最大值
     * 2. 对应的 currentPage 也取进度最高的来源
     * 3. 这样确保即使在网络不佳时用户的最新阅读进度也不会被服务端旧数据覆盖
     */
    fun refresh() {
        viewModelScope.launch {
            val prevShelf = _uiState.value.shelf // 保存上次的书架状态用于进度合并
            _uiState.value = _uiState.value.copy(loading = true, postsLoading = true, postsError = null, postsPage = 0)

            // 并发获取书籍列表和书架数据（由 ViewModel scope 管理）
            val books = repository.getBooks()
            val serverShelf = repository.getBookshelf(currentUserId)

            // Merge: 合并本地和服务端的阅读进度，取最大值保留用户最新进度
            val shelf = serverShelf.map { serverItem ->
                val prevItem = prevShelf.find { it.bookId == serverItem.bookId }
                val localSaved = localProgressMap[serverItem.bookId]
                // 从三个来源（服务端、上次 UI 状态、本地离线存档）中取最大进度值
                val bestProgress = listOfNotNull(
                    serverItem.progress,
                    prevItem?.progress,
                    localSaved?.first
                ).maxOrNull() ?: serverItem.progress
                // 根据最佳进度值的来源确定对应的页码
                val bestPage = when (bestProgress) {
                    localSaved?.first -> localSaved.second
                    prevItem?.progress -> prevItem.currentPage
                    else -> serverItem.currentPage
                }
                serverItem.copy(progress = bestProgress, currentPage = bestPage)
            }

            // 根据当前模式获取帖子列表（关注流 vs 推荐流）
            val pageData = if (currentFeedMode == "关注" && currentUserId > 0L) {
                repository.getFollowingPostsPage(currentUserId, page = 0, size = 10)
            } else {
                repository.getPostsPage(page = 0, size = 10, mode = modeToSort(currentFeedMode))
            }
            // 分页接口失败时的兜底：使用不分页的全量帖子接口
            val fallbackPosts = if (currentFeedMode != "关注") repository.getPosts() else emptyList()
            val posts = (pageData?.items ?: fallbackPosts).map { it.toUi() }

            // 关注流为空时的引导提示
            val followEmpty = currentFeedMode == "关注" && currentUserId > 0L && posts.isEmpty()
            val hint = when {
                currentFeedMode == "关注" && currentUserId <= 0L -> null
                followEmpty -> "你还没有关注任何用户，关注后这里将展示他们的最新动态"
                else -> null
            }
            _uiState.value = FeedUiState(
                books = books,
                shelf = shelf,
                posts = posts,
                loading = false,
                postsLoading = false,
                postsError = hint,
                postsPage = pageData?.page ?: 0,
                postsHasNext = pageData?.hasNext ?: false,
                followEmptyHint = followEmpty
            )
        }
    }

    /**
     * 从书架中移除一本书（乐观更新 UI）
     *
     * 先立即从本地状态中移除该书，稍后由调用方异步通知服务端。
     * 如果服务端移除失败，调用方应调用 refresh() 恢复状态。
     *
     * @param bookId 要移除的书籍 ID
     */
    fun removeShelfItem(bookId: Long) {
        val current = _uiState.value
        _uiState.value = current.copy(
            shelf = current.shelf.filter { it.bookId != bookId }
        )
    }

    /**
     * 更新某条帖子的点赞数（乐观更新 UI）
     *
     * 在用户点赞/取消点赞后，调用此方法立即更新 UI，无需等待列表刷新
     *
     * @param postId 帖子 ID
     * @param newLikes 新的点赞总数（服务端返回的最新值）
     */
    fun updatePostLikes(postId: Long, newLikes: Int) {
        val current = _uiState.value
        _uiState.value = current.copy(
            posts = current.posts.map { if (it.id == postId) it.copy(likes = newLikes) else it }
        )
    }

    /**
     * 更新书架上某本书的阅读进度（乐观更新 UI）
     *
     * 在用户阅读过程中或退出阅读器时调用，确保书架列表上的进度条实时反映最新阅读位置
     *
     * @param bookId 书籍 ID
     * @param progress 新的阅读进度百分比（0-100）
     * @param currentPage 当前页码
     */
    fun updateShelfItemProgress(bookId: Long, progress: Int, currentPage: Int) {
        val current = _uiState.value
        _uiState.value = current.copy(
            shelf = current.shelf.map { item ->
                if (item.bookId == bookId) item.copy(progress = progress, currentPage = currentPage)
                else item
            }
        )
    }

    /**
     * 加载更多帖子（分页加载）
     *
     * 在列表滚动到底部时调用。通过 postsLoading 和 postsHasNext 两个标记防止重复请求。
     * 加载完成后将新帖子追加到列表末尾，并通过 distinctBy 去重。
     */
    fun loadMorePosts() {
        val current = _uiState.value
        // 防止重复加载：正在加载中 或 已无更多数据 时直接返回
        if (current.postsLoading || !current.postsHasNext) return
        viewModelScope.launch {
            _uiState.value = current.copy(postsLoading = true)
            val nextPage = current.postsPage + 1
            // 根据当前模式调用对应的分页接口
            val pageData = if (currentFeedMode == "关注" && currentUserId > 0L) {
                repository.getFollowingPostsPage(currentUserId, page = nextPage, size = 10)
            } else {
                repository.getPostsPage(page = nextPage, size = 10, mode = modeToSort(currentFeedMode))
            }
            if (pageData != null) {
                _uiState.value = _uiState.value.copy(
                    // 合并新旧帖子并去重（通过 distinctBy id）
                    posts = (current.posts + pageData.items.map { it.toUi() }).distinctBy { it.id },
                    postsLoading = false,
                    postsPage = pageData.page,
                    postsHasNext = pageData.hasNext
                )
            } else {
                _uiState.value = _uiState.value.copy(postsLoading = false, postsError = "加载更多失败")
            }
        }
    }
}

/**
 * FeedViewModel 的工厂类
 *
 * 用于在 Compose 中通过 viewModel() 创建带依赖注入的 FeedViewModel。
 * 因为 FeedViewModel 需要 BookmateRepository 和本地阅读进度映射表作为构造参数。
 *
 * @param repository 后端 API 数据仓库实例
 * @param localProgressMap 本地离线保存的阅读进度映射表
 */
class FeedViewModelFactory(
    private val repository: BookmateRepository,
    private val localProgressMap: Map<Long, Triple<Int, Int, Long>> = emptyMap()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FeedViewModel::class.java)) {
            return FeedViewModel(repository, localProgressMap) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
