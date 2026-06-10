/**
 * 搜索模块的 ViewModel 层
 *
 * 本文件管理全局搜索功能的 UI 状态和搜索逻辑，包括：
 * - 多类型搜索：书籍、帖子、用户三类结果的同时查询
 * - 搜索 Tab 切换：全部/书籍/帖子/用户四个 Tab
 * - 搜索状态的清空与重置
 *
 * 核心设计思路：
 * - 并发搜索：三类搜索通过三个独立的协程并行发起，减少总等待时间
 * - Tab 切换不触发重新搜索：切换 Tab 只改变 activeTab 状态，不重新请求，结果已在内存中
 * - 错误处理：仅在三类搜索结果都为空时才显示"未找到相关内容"，单类结果为空不报错
 *
 * 注意：此 ViewModel 不维护搜索历史，搜索历史的保存/清除由调用方（MainActivity）通过 SessionStore 管理。
 */

package com.bookmate.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookmate.app.data.model.BookDto
import com.bookmate.app.data.model.PostDto
import com.bookmate.app.data.model.UserDto
import com.bookmate.app.data.repo.BookmateRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * 搜索 Tab 枚举
 *
 * ALL: 展示所有类型的搜索结果（书籍 + 帖子 + 用户）
 * BOOKS: 仅展示书籍搜索结果
 * POSTS: 仅展示帖子搜索结果
 * USERS: 仅展示用户搜索结果
 */
enum class SearchTab { ALL, BOOKS, POSTS, USERS }

/**
 * 搜索界面的 UI 状态
 *
 * @property query 当前搜索关键词
 * @property bookResults 书籍搜索结果列表
 * @property postResults 帖子搜索结果列表
 * @property userResults 用户搜索结果列表
 * @property postTotal 帖子搜索结果总数（用于展示"共 N 条结果"）
 * @property postHasNext 帖子搜索结果是否还有下一页
 * @property loading 是否正在搜索中（控制 loading 动画）
 * @property error 搜索错误信息（如无结果时的提示）
 * @property activeTab 当前激活的搜索 Tab（决定 UI 展示哪类结果）
 */
data class SearchUiState(
    val query: String = "",
    val bookResults: List<BookDto> = emptyList(),
    val postResults: List<PostDto> = emptyList(),
    val userResults: List<UserDto> = emptyList(),
    val postTotal: Long = 0,
    val postHasNext: Boolean = false,
    val loading: Boolean = false,
    val error: String? = null,
    val activeTab: SearchTab = SearchTab.ALL
)

/**
 * 搜索 ViewModel
 *
 * 负责管理全局搜索的全流程：
 * - 接收搜索关键词，同时并发搜索书籍、帖子、用户
 * - 管理 Tab 切换状态
 * - 管理搜索状态的重置
 *
 * @param repository 后端 API 的数据仓库
 */
class SearchViewModel(
    private val repository: BookmateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    /**
     * 切换搜索 Tab
     *
     * 只改变 UI 当前展示的 Tab，不重新发起搜索请求。
     * 搜索结果已在内存中，切换 Tab 仅改变过滤视图。
     *
     * @param tab 目标 Tab
     */
    fun setTab(tab: SearchTab) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    /**
     * 执行搜索
     *
     * 如果关键词为空（仅含空白字符），直接忽略，防止无效请求。
     * 搜索时重置整个 UI 状态（清空旧结果），然后并发发起三类搜索：
     * - searchBooks：搜索书籍
     * - searchPosts：搜索帖子
     * - searchUsers：搜索用户
     *
     * 三个搜索通过 launch 创建独立的子协程并行执行，使用 join() 等待全部完成。
     * 只有在三类结果全部为空时，才设置 error 提示"未找到相关内容"。
     *
     * @param query 搜索关键词
     */
    fun search(query: String) {
        // 空白关键词不搜索，避免无效请求
        if (query.isBlank()) return
        viewModelScope.launch {
            // 重置状态：清空旧结果，设置 loading 和新的 query，保留当前 Tab
            _uiState.value = SearchUiState(query = query, loading = true, activeTab = _uiState.value.activeTab)

            // 并行发起三类搜索，减少总等待时间
            val booksDeferred = launch { searchBooks(query) }
            val postsDeferred = launch { searchPosts(query) }
            val usersDeferred = launch { searchUsers(query) }
            booksDeferred.join()
            postsDeferred.join()
            usersDeferred.join()
        }
    }

    /**
     * 搜索书籍
     *
     * 调用 repository.searchBooks 获取分页结果（默认取前 30 条）。
     * 搜索完成后更新 bookResults 并清除 loading 标记。
     * 仅在其他两类结果也为空时才设置"未找到相关内容"提示。
     */
    private suspend fun searchBooks(query: String) {
        val result = repository.searchBooks(query, page = 0, size = 30)
        _uiState.value = _uiState.value.copy(
            bookResults = result?.items ?: emptyList(),
            loading = false,
            error = if (result == null && _uiState.value.bookResults.isEmpty()
                && _uiState.value.postResults.isEmpty()
                && _uiState.value.userResults.isEmpty()) "未找到相关内容" else null
        )
    }

    /**
     * 搜索帖子
     *
     * 调用 repository.searchPosts 获取分页结果（默认取前 30 条）。
     * 同时更新帖子总数和是否有更多页的标记，供"加载更多"功能使用。
     */
    private suspend fun searchPosts(query: String) {
        val result = repository.searchPosts(query, page = 0, size = 30)
        _uiState.value = _uiState.value.copy(
            postResults = result?.items ?: emptyList(),
            postTotal = result?.total ?: 0,
            postHasNext = result?.hasNext ?: false
        )
    }

    /**
     * 搜索用户
     *
     * 调用 repository.searchUsers 获取搜索结果。
     * 与其他搜索不同，此接口返回的是普通列表（非分页结构）。
     */
    private suspend fun searchUsers(query: String) {
        val result = repository.searchUsers(query, page = 0, size = 30)
        _uiState.value = _uiState.value.copy(
            userResults = result
        )
    }

    /**
     * 清空搜索状态
     *
     * 将 UI 状态重置为初始值，清除所有搜索结果和关键词。
     * 典型调用场景：用户点击返回按钮退出搜索页面时。
     */
    fun clear() {
        _uiState.value = SearchUiState()
    }
}

/**
 * SearchViewModel 的工厂类
 *
 * 用于在 Compose 中通过 viewModel() 创建带依赖注入的 SearchViewModel。
 * SearchViewModel 依赖 BookmateRepository 进行搜索请求。
 *
 * @param repository 后端 API 数据仓库实例
 */
class SearchViewModelFactory(
    private val repository: BookmateRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SearchViewModel::class.java)) {
            return SearchViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
