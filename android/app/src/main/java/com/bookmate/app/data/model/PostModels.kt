package com.bookmate.app.data.model

data class PostDto(
    val id: Long,
    val userId: Long,
    val authorName: String?,
    val bookId: Long?,
    val content: String,
    val aiSummary: String?,
    val likes: Int,
    val comments: Int,
    val createdAt: String,
    val authorAvatarUrl: String? = null
) {
    fun toUi(): CommunityPostUi = CommunityPostUi(
        id = id,
        author = authorName?.takeIf { it.isNotBlank() } ?: "书友 $userId",
        authorId = userId,
        content = content,
        aiSummary = aiSummary ?: "暂无 AI 总结",
        likes = likes,
        comments = comments,
        createdAtLabel = createdAt.toRelativeTime(),
        bookId = bookId,
        authorAvatarUrl = authorAvatarUrl
    )
}

private fun String.toRelativeTime(): String {
    return try {
        val created = java.time.LocalDateTime.parse(this)
        val now = java.time.LocalDateTime.now()
        val d = java.time.Duration.between(created, now)
        when {
            d.toMinutes() < 1 -> "刚刚"
            d.toMinutes() < 60 -> "${d.toMinutes()} 分钟前"
            d.toHours() < 24 -> "${d.toHours()} 小时前"
            d.toDays() < 7 -> "${d.toDays()} 天前"
            else -> "较早"
        }
    } catch (_: java.time.format.DateTimeParseException) {
        this.take(10)
    }
}

data class CreatePostRequest(
    val userId: Long,
    val authorName: String,
    val bookId: Long? = null,
    val content: String
)

data class UpdatePostRequest(
    val content: String
)

data class UploadImageRequest(
    val fileName: String,
    val mimeType: String,
    val base64Data: String
)

data class FavoriteItemDto(
    val id: Long,
    val title: String,
    val note: String,
    val type: String = "favorite",
    val sourceId: Long? = null
)

data class ReadingHistoryDto(
    val id: Long,
    val title: String,
    val progress: String
)

data class UpdateFavoriteRequest(
    val title: String,
    val note: String
)

data class UpdateHistoryRequest(
    val title: String,
    val progress: String
)

data class CommentDto(
    val id: Long,
    val postId: Long,
    val userId: Long,
    val authorName: String?,
    val content: String,
    val parentId: Long? = null,
    val createdAt: String,
    val likes: Int = 0,
    val authorAvatarUrl: String? = null
)

data class CommentTreeDto(
    val comment: CommentDto,
    val replies: List<CommentDto>
)

data class PostPageDto(
    val items: List<PostDto>,
    val total: Long,
    val page: Int,
    val size: Int,
    val hasNext: Boolean
)

data class GroupPostDto(
    val id: Long,
    val groupId: Long,
    val userId: Long,
    val username: String,
    val content: String,
    val createdAt: String
)

data class GroupPostRequest(
    val userId: Long,
    val content: String
)

data class ReportRequest(
    val reporterUserId: Long,
    val reason: String
)

data class RecordSessionRequest(
    val userId: Long,
    val bookId: Long,
    val minutes: Int,
    val pagesRead: Int,
    val timePeriod: String = "evening"
)
