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

enum class SearchTab { ALL, BOOKS, POSTS, USERS }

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

class SearchViewModel(
    private val repository: BookmateRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    fun setTab(tab: SearchTab) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun search(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.value = SearchUiState(query = query, loading = true, activeTab = _uiState.value.activeTab)

            // Search all types in parallel
            val booksDeferred = launch { searchBooks(query) }
            val postsDeferred = launch { searchPosts(query) }
            val usersDeferred = launch { searchUsers(query) }
            booksDeferred.join()
            postsDeferred.join()
            usersDeferred.join()
        }
    }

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

    private suspend fun searchPosts(query: String) {
        val result = repository.searchPosts(query, page = 0, size = 30)
        _uiState.value = _uiState.value.copy(
            postResults = result?.items ?: emptyList(),
            postTotal = result?.total ?: 0,
            postHasNext = result?.hasNext ?: false
        )
    }

    private suspend fun searchUsers(query: String) {
        val result = repository.searchUsers(query, page = 0, size = 30)
        _uiState.value = _uiState.value.copy(
            userResults = result
        )
    }

    fun clear() {
        _uiState.value = SearchUiState()
    }
}

class SearchViewModelFactory(
    private val repository: BookmateRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SearchViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SearchViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
