/**
 * 社区（Community）相关 UI 数据模型
 *
 * 该文件定义了社区功能中前端展示层使用的数据类，
 * 包括社区帖子卡片 UI 和评论列表项。
 * 这些模型从后端 DTO 转换而来，专门适配 UI 渲染需求。
 */
package com.bookmate.app.data.model

/**
 * 社区帖子 UI 展示数据类
 *
 * 社区帖子列表中的单条帖子卡片所需数据。
 * 包含作者信息、帖子内容、AI 摘要、互动统计以及关联的书籍信息。
 * 时间已格式化为相对时间文本（如 "3小时前"），可直接显示。
 *
 * @property id 帖子唯一标识
 * @property author 发帖人昵称
 * @property authorId 发帖人用户 ID，默认为 0 表示未知，用于点击头像跳转到个人主页
 * @property content 帖子正文内容
 * @property aiSummary AI 自动生成的帖子摘要，方便读者快速了解帖子大意
 * @property likes 点赞数
 * @property comments 评论数
 * @property createdAtLabel 格式化的相对时间标签，如 "刚刚"、"3小时前"、"5天前"
 * @property bookId 关联的图书 ID，可为空表示非书评类帖子
 * @property authorAvatarUrl 发帖人头像 URL，可为空表示使用默认头像
 */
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

/**
 * 评论列表项 UI 展示数据类
 *
 * 帖子详情页中单条评论的数据模型。
 *
 * @property id 评论唯一标识
 * @property postId 所属帖子的 ID
 * @property userId 评论者用户 ID
 * @property author 评论者昵称
 * @property content 评论的文本内容
 * @property createdAt 评论创建时间（原始字符串格式，由 UI 层转换为相对时间显示）
 * @property likes 评论获得的点赞数，默认为 0
 */
data class CommentItem(
    val id: Long,
    val postId: Long,
    val userId: Long,
    val author: String,
    val content: String,
    val createdAt: String,
    val likes: Int = 0
)
