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
)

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
