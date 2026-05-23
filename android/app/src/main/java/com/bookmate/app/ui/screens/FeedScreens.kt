package com.bookmate.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookmate.app.data.model.BookDto
import com.bookmate.app.data.model.BookshelfItemDto

@Composable
fun HomeScreen(
    books: List<BookDto>,
    selectedCategory: String = "全部",
    categories: List<String> = listOf("全部", "小说", "文学", "历史", "科幻", "哲学", "经济"),
    onBookClick: (BookDto) -> Unit,
    onViewAll: () -> Unit,
    onSearchClick: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onRecommendClick: (Int) -> Unit = {},
    onFavoriteClick: (BookDto) -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    HomeScreenContent(
        books = books,
        onBookClick = onBookClick,
        onViewAll = onViewAll,
        selectedCategory = selectedCategory,
        categories = categories,
        onCategoryClick = onCategoryClick,
        onSearchClick = onSearchClick,
        onNotifications = onNotifications,
        onRecommendClick = onRecommendClick,
        onFavoriteClick = onFavoriteClick,
        modifier = modifier
    )
}

@Composable
fun ShelfScreen(
    shelf: List<BookshelfItemDto>,
    listMode: Boolean,
    onToggleMode: () -> Unit,
    onStartReader: (BookshelfItemDto?) -> Unit,
    onBookClick: (BookshelfItemDto) -> Unit,
    onRemoveBook: (Long) -> Unit = {},
    onAddBook: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    ShelfScreenContent(
        shelf = shelf,
        listMode = listMode,
        onToggleMode = onToggleMode,
        onStartReader = onStartReader,
        onBookClick = onBookClick,
        onRemoveBook = onRemoveBook,
        onAddBook = onAddBook,
        modifier = modifier
    )
}