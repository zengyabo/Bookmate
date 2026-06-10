/**
 * 首页与书架入口屏幕（薄包装层）
 *
 * 该文件定义了 BookMate 应用中首页（HomeScreen）和书架（ShelfScreen）的
 * 顶层 Composable 函数。这两个函数作为薄包装层，将参数透传给实际实现
 * HomeScreenContent 和 ShelfScreenContent。
 *
 * 这种设计模式允许在顶层统一处理导航逻辑和状态管理，
 * 而将具体的 UI 渲染逻辑放在独立的 Content 组件中。
 */
package com.bookmate.app.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookmate.app.data.model.BookDto
import com.bookmate.app.data.model.BookshelfItemDto

/**
 * 首页入口组件
 *
 * 将 HomeScreen 的所有参数透传给 HomeScreenContent 实现。
 *
 * @param books 书籍列表数据
 * @param loading 是否首次加载中
 * @param isRefreshing 是否下拉刷新中
 * @param onRefresh 下拉刷新回调
 * @param selectedCategory 当前选中的书籍分类
 * @param categories 所有分类列表
 * @param onBookClick 点击书籍的回调
 * @param onViewAll 查看全部的回调
 * @param onSearchClick 点击搜索按钮的回调
 * @param onNotifications 点击通知按钮的回调
 * @param onRecommendClick 点击推荐的��调，参数为推荐类型
 * @param onFavoriteClick 点击收藏的回调
 * @param onCategoryClick 点击分类标签的回调
 * @param onBattleClick 点击书籍对决的回调
 * @param modifier 应用于根布局的 Modifier
 */
@Composable
fun HomeScreen(
    books: List<BookDto>,
    loading: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    selectedCategory: String = "全部",
    categories: List<String> = listOf("全部", "小说", "文学", "历史", "科幻", "哲学", "经济"),
    onBookClick: (BookDto) -> Unit,
    onViewAll: () -> Unit,
    onSearchClick: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onRecommendClick: (Int) -> Unit = {},
    onFavoriteClick: (BookDto) -> Unit = {},
    onCategoryClick: (String) -> Unit = {},
    onBattleClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    HomeScreenContent(
        books = books,
        loading = loading,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        onBookClick = onBookClick,
        onViewAll = onViewAll,
        selectedCategory = selectedCategory,
        categories = categories,
        onCategoryClick = onCategoryClick,
        onSearchClick = onSearchClick,
        onNotifications = onNotifications,
        onRecommendClick = onRecommendClick,
        onFavoriteClick = onFavoriteClick,
        onBattleClick = onBattleClick,
        modifier = modifier
    )
}

/**
 * 书架入口组件
 *
 * 将 ShelfScreen 的所有参数透传给 ShelfScreenContent 实现。
 *
 * @param shelf 书架中的书籍列表
 * @param listMode 是否使用列表模式（false 为网格模式）
 * @param onToggleMode 切换显示模式（网格/列表）的回调
 * @param onStartReader 开始阅读的回调，参数为书籍（null 表示默认）
 * @param onBookClick 点击书籍的回调
 * @param onRemoveBook 从书架移除书籍的回调，参数为书籍 ID
 * @param onAddBook 添加书籍到书架的回调
 * @param loading 是否首次加载中
 * @param isRefreshing 是否下拉刷新中
 * @param onRefresh 下拉刷新回调
 * @param modifier 应用于根布局的 Modifier
 */
@Composable
fun ShelfScreen(
    shelf: List<BookshelfItemDto>,
    listMode: Boolean,
    onToggleMode: () -> Unit,
    onStartReader: (BookshelfItemDto?) -> Unit,
    onBookClick: (BookshelfItemDto) -> Unit,
    onRemoveBook: (Long) -> Unit = {},
    onAddBook: () -> Unit = {},
    loading: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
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
        loading = loading,
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
    )
}
