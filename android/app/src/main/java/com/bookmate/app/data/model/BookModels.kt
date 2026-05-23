package com.bookmate.app.data.model

data class BookDto(
    val id: Long,
    val title: String,
    val author: String,
    val coverUrl: String,
    val description: String,
    val category: String,
    val rating: Double,
    val pageCount: Int,
    val readerCount: Int
)

data class BookPageDto(
    val items: List<BookDto>,
    val total: Long,
    val page: Int,
    val size: Int
)

data class BookshelfItemDto(
    val userId: Long = 0L,
    val bookId: Long,
    val title: String,
    val coverUrl: String,
    val progress: Int,
    val currentPage: Int,
    val status: String
)
