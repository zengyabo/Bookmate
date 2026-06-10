/**
 * 帖子（Post）相关数据模型
 *
 * 该文件集中定义了与社区帖子功能相关的所有数据类，
 * 包括帖子的数据传输对象、评论、收藏、阅读历史、举报、
 * 阅读记录等功能的请求/响应模型。
 * 是整个应用中最核心的模型文件之一。
 */
package com.bookmate.app.data.model

/**
 * 帖子数据传输对象
 *
 * 从服务端返回的帖子完整数据，对应后端 Post 实体。
 * 提供了 [toUi] 转换方法，方便将后端数据转为前端 UI 展示模型。
 *
 * @property id 帖子唯一标识
 * @property userId 发帖人用户 ID
 * @property authorName 发帖人昵称，可为空则使用默认显示名
 * @property bookId 关联的图书 ID，可为空（非书评类帖子）
 * @property content 帖子正文内容
 * @property aiSummary AI 自动生成的内容摘要，用于列表预览
 * @property likes 点赞数
 * @property comments 评论数
 * @property createdAt 创建时间，ISO 格式字符串
 * @property authorAvatarUrl 发帖人头像 URL，可为空
 */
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
    /**
     * 将后端 DTO 转换为前端 UI 展示模型 [CommunityPostUi]
     *
     * 转换过程中做了以下处理：
     * - 作者名为空时使用 "书友 + 用户ID" 作为默认显示名
     * - AI 摘要为空时使用 "暂无 AI 总结" 占位文本
     * - 将 ISO 时间字符串转换为相对时间格式（如 "3小时前"）
     */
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

/**
 * 将 ISO 格式的时间字符串转换为相对时间描述
 *
 * 使用 Java 8 时间 API 计算时间差，返回适合 UI 展示的相对时间。
 * 如果解析失败（非标准格式），回退为截取前 10 个字符（通常是日期部分）。
 *
 * @receiver ISO 格式的时间字符串，如 "2024-01-15T14:30:00"
 * @return 相对时间文本：刚刚 / X分钟前 / X小时前 / X天前 / 较早
 */
private fun String.toRelativeTime(): String {
    return try {
        val created = java.time.LocalDateTime.parse(this)
        val now = java.time.LocalDateTime.now()
        val d = java.time.Duration.between(created, now)
        when {
            d.toMinutes() < 1 -> "刚刚"       // 小于1分钟
            d.toMinutes() < 60 -> "${d.toMinutes()} 分钟前" // 1分钟到60分钟
            d.toHours() < 24 -> "${d.toHours()} 小时前"      // 1小时到24小时
            d.toDays() < 7 -> "${d.toDays()} 天前"          // 1天到7天
            else -> "较早"                                   // 超过7天
        }
    } catch (_: java.time.format.DateTimeParseException) {
        this.take(10) // 解析失败时返回日期部分（前10个字符）
    }
}

/**
 * 创建帖子请求体
 *
 * 用户发布新帖子时提交的数据。
 *
 * @property userId 发帖人用户 ID
 * @property authorName 发帖人昵称
 * @property bookId 关联的图书 ID，可为空（如纯文字分享）
 * @property content 帖子正文内容
 */
data class CreatePostRequest(
    val userId: Long,
    val authorName: String,
    val bookId: Long? = null,
    val content: String
)

/**
 * 编辑帖子请求体
 *
 * 用户编辑已有帖子时提交的数据，目前仅支持修改正文内容。
 *
 * @property content 修改后的帖子正文内容
 */
data class UpdatePostRequest(
    val content: String
)

/**
 * 上传图片请求体
 *
 * 在帖子中插入图片时，先将图片转为 Base64 编码后跟元信息一起上传。
 *
 * @property fileName 图片文件名（含扩展名）
 * @property mimeType 图片 MIME 类型，如 "image/png"、"image/jpeg"
 * @property base64Data 图片的 Base64 编码字符串（不含 data URI 前缀）
 */
data class UploadImageRequest(
    val fileName: String,
    val mimeType: String,
    val base64Data: String
)

/**
 * 个人收藏条目传输对象
 *
 * 用户收藏的书籍、文章或笔记条目。
 *
 * @property id 收藏条目唯一标识
 * @property title 收藏条目的标题
 * @property note 用户添加的收藏备注
 * @property type 收藏类型："favorite"（收藏）、"like"（点赞）、"bookmark"（书签）等
 * @property sourceId 被收藏内容的源 ID，可为空
 */
data class FavoriteItemDto(
    val id: Long,
    val title: String,
    val note: String,
    val type: String = "favorite",
    val sourceId: Long? = null
)

/**
 * 阅读历史记录传输对象
 *
 * 用户最近的阅读记录，用于历史回溯和阅读统计。
 *
 * @property id 历史记录唯一标识
 * @property title 书名
 * @property progress 阅读进度描述，如 "已读 45%"
 */
data class ReadingHistoryDto(
    val id: Long,
    val title: String,
    val progress: String
)

/**
 * 更新收藏条目请求体
 *
 * @property title 修改后的标题
 * @property note 修改后的备注内容
 */
data class UpdateFavoriteRequest(
    val title: String,
    val note: String
)

/**
 * 更新阅读历史请求体
 *
 * @property title 修改后的书名
 * @property progress 修改后的进度描述
 */
data class UpdateHistoryRequest(
    val title: String,
    val progress: String
)

/**
 * 评论数据传输对象
 *
 * 帖子下一条评论的完整数据，支持嵌套回复（通过 parentId 实现）。
 *
 * @property id 评论唯一标识
 * @property postId 所属帖子的 ID
 * @property userId 评论者用户 ID
 * @property authorName 评论者昵称，可为空
 * @property content 评论正文内容
 * @property parentId 父评论 ID，非空表示这是一条回复（嵌套评论）
 * @property createdAt 评论创建时间
 * @property likes 评论点赞数，默认为 0
 * @property authorAvatarUrl 评论者头像 URL，可为空
 */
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

/**
 * 评论树节点传输对象
 *
 * 将主评论及其所有回复打包为一个树节点，便于前端按层级渲染评论列表。
 *
 * @property comment 主评论
 * @property replies 该主评论下的所有回复列表
 */
data class CommentTreeDto(
    val comment: CommentDto,
    val replies: List<CommentDto>
)

/**
 * 帖子分页查询结果
 *
 * 支持社区帖子列表的无限滚动加载。
 *
 * @property items 当前页的帖子列表
 * @property total 符合条件的帖子总数
 * @property page 当前页码
 * @property size 每页大小
 * @property hasNext 是否有下一页，UI 据此决定是否显示加载更多
 */
data class PostPageDto(
    val items: List<PostDto>,
    val total: Long,
    val page: Int,
    val size: Int,
    val hasNext: Boolean
)

/**
 * 读书小组帖子传输对象
 *
 * 在读书小组内部发布的帖子，与社区主帖区分开。
 *
 * @property id 帖子唯一标识
 * @property groupId 所属小组 ID
 * @property userId 发帖人用户 ID
 * @property username 发帖人昵称
 * @property content 帖子内容
 * @property createdAt 创建时间
 */
data class GroupPostDto(
    val id: Long,
    val groupId: Long,
    val userId: Long,
    val username: String,
    val content: String,
    val createdAt: String
)

/**
 * 创建小组帖子请求体
 *
 * @property userId 发帖人用户 ID
 * @property content 帖子正文内容
 */
data class GroupPostRequest(
    val userId: Long,
    val content: String
)

/**
 * 举报请求体
 *
 * 用户举报违规帖子时提交的数据。
 *
 * @property reporterUserId 举报人用户 ID
 * @property reason 举报原因，如 "涉黄"、"广告骚扰"、"人身攻击" 等
 */
data class ReportRequest(
    val reporterUserId: Long,
    val reason: String
)

/**
 * 记录阅读会话请求体
 *
 * 用户完成一次阅读后，将本次阅读的统计数据上传到服务端。
 * 后端根据这些数据更新用户的阅读统计、成就进度和排行榜排名。
 *
 * @property userId 用户 ID
 * @property bookId 阅读的图书 ID
 * @property minutes 本次阅读时长（分钟）
 * @property pagesRead 本次阅读页数
 * @property timePeriod 阅读时段："morning"（上午）、"afternoon"（下午）、"evening"（晚上）
 */
data class RecordSessionRequest(
    val userId: Long,
    val bookId: Long,
    val minutes: Int,
    val pagesRead: Int,
    val timePeriod: String = "evening"
)
