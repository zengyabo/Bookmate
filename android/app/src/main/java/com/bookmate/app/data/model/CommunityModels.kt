package com.bookmate.app.data.model

data class CommunityPostUi(
    val id: Long,
    val author: String,
    val authorId: Long = 0L,
    val content: String,
    val aiSummary: String,
    val likes: Int,
    val comments: Int,
    val createdAtLabel: String,
    val bookId: Long? = null,
    val authorAvatarUrl: String? = null
)

data class CommentItem(
    val id: Long,
    val postId: Long,
    val userId: Long,
    val author: String,
    val content: String,
    val createdAt: String,
    val likes: Int = 0
)
