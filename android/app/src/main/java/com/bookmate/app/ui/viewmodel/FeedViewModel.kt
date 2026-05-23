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

class FeedViewModel(
    private val repository: BookmateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private var currentFeedMode: String = "推荐"
    private var currentUserId: Long = 0L

    private fun modeToSort(mode: String): String = when (mode) {
        "推荐" -> "recommend"
        "热门" -> "hot"
        "精选" -> "featured"
        "最新" -> "latest"
        else -> "latest"
    }

    init {
        refresh()
    }

    fun setFeedMode(mode: String, userId: Long = currentUserId) {
        currentFeedMode = mode
        currentUserId = userId
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loading = true, postsLoading = true, postsError = null, postsPage = 0)
            val books = repository.searchBooks(keyword = "", page = 0, size = 20)?.items ?: repository.getBooks()
            val shelf = repository.getBookshelf(currentUserId)
            val pageData = if (currentFeedMode == "关注" && currentUserId > 0L) {
                repository.getFollowingPostsPage(currentUserId, page = 0, size = 10)
            } else {
                repository.getPostsPage(page = 0, size = 10, mode = modeToSort(currentFeedMode))
            }
            val fallbackPosts = if (currentFeedMode != "关注") repository.getPosts() else emptyList()
            val posts = (pageData?.items ?: fallbackPosts).map { it.toUi() }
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

    fun updateShelfItemProgress(bookId: Long, progress: Int, currentPage: Int) {
        val current = _uiState.value
        _uiState.value = current.copy(
            shelf = current.shelf.map { item ->
                if (item.bookId == bookId) item.copy(progress = progress, currentPage = currentPage)
                else item
            }
        )
    }

    fun loadMorePosts() {
        val current = _uiState.value
        if (current.postsLoading || !current.postsHasNext) return
        viewModelScope.launch {
            _uiState.value = current.copy(postsLoading = true)
            val nextPage = current.postsPage + 1
            val pageData = if (currentFeedMode == "关注" && currentUserId > 0L) {
                repository.getFollowingPostsPage(currentUserId, page = nextPage, size = 10)
            } else {
                repository.getPostsPage(page = nextPage, size = 10, mode = modeToSort(currentFeedMode))
            }
            if (pageData != null) {
                _uiState.value = _uiState.value.copy(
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

    private fun com.bookmate.app.data.model.PostDto.toUi(): CommunityPostUi {
        return CommunityPostUi(
            id = id,
            author = authorName?.takeIf { name -> name.isNotBlank() } ?: "书友 $userId",
            authorId = userId,
            content = content,
            aiSummary = aiSummary ?: "暂无 AI 总结",
            likes = likes,
            comments = comments,
            createdAtLabel = toRelativeTime(createdAt),
            bookId = bookId,
            authorAvatarUrl = authorAvatarUrl
        )
    }

    private fun toRelativeTime(createdAt: String): String {
        return try {
            val created = LocalDateTime.parse(createdAt)
            val now = LocalDateTime.now()
            val d = Duration.between(created, now)
            when {
                d.toMinutes() < 1 -> "刚刚"
                d.toMinutes() < 60 -> "${d.toMinutes()} 分钟前"
                d.toHours() < 24 -> "${d.toHours()} 小时前"
                d.toDays() < 7 -> "${d.toDays()} 天前"
                else -> "较早"
            }
        } catch (_: DateTimeParseException) {
            createdAt
        }
    }
}

class FeedViewModelFactory(
    private val repository: BookmateRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FeedViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return FeedViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
