package com.bookmate.app.data.model

data class BookDetailUi(
    val id: Long,
    val title: String,
    val author: String,
    val coverUrl: String,
    val ratingLabel: String,
    val readerLabel: String,
    val pageLabel: String,
    val pageCount: Int,
    val aiSummary: String,
    val category: String = ""
)
