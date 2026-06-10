/**
 * 扩展数据模型
 *
 * 该文件涵盖了图书社交平台除基础 CRUD 之外的高级功能的数据模型，
 * 包括：通知、书签笔记、阅读统计、成就系统、排行榜、读书小组、阅读挑战等。
 * 这些功能共同构成了 BookMate 社交阅读的核心体验。
 */
package com.bookmate.app.data.model

/**
 * 通知传输对象
 *
 * 系统中的各类通知（点赞、评论、关注、系统消息等）的数据模型。
 *
 * @property id 通知唯一标识
 * @property userId 接收通知的用户 ID
 * @property type 通知类型：如 "like"（点赞）、"comment"（评论）、"follow"（关注）、"system"（系统消息）
 * @property content 通知正文内容
 * @property fromUserId 触发通知的用户 ID，可为空（如系统消息没有触发者）
 * @property relatedType 关联内容的类型：如 "post"（帖子）、"comment"（评论）、"book"（图书）
 * @property relatedId 关联内容的具体 ID，用于点击通知后跳转到对应页面
 * @property createdAt 通知创建时间
 * @property isRead 用户是否已读，用于控制红点/未读标记的显示
 */
data class NotificationDto(
    val id: Long,
    val userId: Long,
    val type: String,
    val content: String,
    val fromUserId: Long?,
    val relatedType: String?,
    val relatedId: Long? = null,
    val createdAt: String,
    val isRead: Boolean
)

/**
 * 书签/笔记传输对象
 *
 * 用户在阅读过程中添加的书签和读书笔记。
 * 与书架上的简单进度标记不同，书签笔记包含用户的具体想法和摘录内容。
 *
 * @property id 书签/笔记唯一标识
 * @property userId 所属用户 ID
 * @property bookId 所属图书 ID
 * @property bookTitle 书名（冗余存储，方便列表展示）
 * @property content 摘录的原文内容或标记的关键段落
 * @property note 用户针对该段内容写下的个人笔记/想法
 * @property page 所在页码，用于快速定位原文位置
 * @property type 类型："bookmark"（书签）、"note"（笔记）、"highlight"（高亮划线）
 * @property createdAt 创建时间
 */
data class BookmarkNoteDto(
    val id: Long,
    val userId: Long,
    val bookId: Long,
    val bookTitle: String?,
    val content: String,
    val note: String?,
    val page: Int?,
    val type: String,
    val createdAt: String
)

/**
 * 阅读统计数据传输对象
 *
 * 用户的整体阅读统计信息，用于个人主页的阅读数据展示和成就评估。
 * 包含总量统计和连续阅读天数（激发用户坚持阅读）。
 *
 * @property userId 用户 ID
 * @property totalBooksRead 累计阅读书籍总数
 * @property totalPagesRead 累计阅读页数
 * @property totalMinutesRead 累计阅读时长（分钟）
 * @property currentStreak 当前连续阅读天数（今天有阅读则为 >= 1，中断则重置为 0）
 * @property longestStreak 历史最长连续阅读天数（用于激励用户打破记录）
 */
data class ReadingStatsDto(
    val userId: Long,
    val totalBooksRead: Int,
    val totalPagesRead: Int,
    val totalMinutesRead: Int,
    val currentStreak: Int,
    val longestStreak: Int
)

/**
 * 成就传输对象
 *
 * 阅读成就系统的数据模型，包含成就的定义信息和用户的解锁状态。
 * 成就系统通过游戏化机制激励用户完成阅读目标和参与社区互动。
 *
 * @property id 成就唯一标识
 * @property name 成就名称，如 "初出茅庐"、"阅读达人"、"评论家"
 * @property description 成就描述，说明解锁条件
 * @property iconUrl 成就图标 URL，可为空
 * @property category 成就类别：如 "reading"（阅读类）、"social"（社交类）、"streak"（坚持类）
 * @property thresholdValue 解锁阈值，需与该成就定义的目标数值进行比较
 * @property thresholdUnit 阈值单位："books"（本）、"pages"（页）、"minutes"（分钟）、"days"（天）
 * @property unlocked 当前用户是否已解锁
 * @property unlockedAt 解锁时间，未解锁时为 null
 */
data class AchievementDto(
    val id: Long,
    val name: String,
    val description: String,
    val iconUrl: String?,
    val category: String = "",
    val thresholdValue: Int = 0,
    val thresholdUnit: String = "",
    val unlocked: Boolean = false,
    val unlockedAt: String? = null
)

/**
 * 排行榜条目传输对象
 *
 * 用户排行榜中的单条记录，支持多种排行维度（积分、读书数量、阅读时长）。
 *
 * @property userId 用户 ID
 * @property username 用户昵称
 * @property avatarUrl 头像 URL，可为空
 * @property rank 用户排名（从 1 开始）
 * @property score 综合评分
 * @property booksRead 已读书籍数量（用于"读书达人"类型排行）
 * @property minutesRead 阅读总时长（用于"阅读时长"类型排行）
 */
data class LeaderboardEntryDto(
    val userId: Long,
    val username: String,
    val avatarUrl: String?,
    val rank: Int,
    val score: Long,
    val booksRead: Int = 0,
    val minutesRead: Int = 0
)

/**
 * 读书小组传输对象
 *
 * 书友可加入的读书小组信息，小组围绕特定主题或书籍组织讨论和共读活动。
 *
 * @property id 小组唯一标识
 * @property name 小组名称
 * @property description 小组简介，可为空
 * @property coverUrl 小组封面图片 URL，可为空
 * @property memberCount 小组成员人数
 * @property currentBook 当前共读书籍名称，可为空
 * @property status 小组状态，默认 "活跃"
 */
data class BookGroupDto(
    val id: Long,
    val name: String,
    val description: String?,
    val coverUrl: String?,
    val memberCount: Int,
    val currentBook: String = "",
    val status: String = "活跃"
)

/**
 * 阅读挑战传输对象
 *
 * 用户可以参与的阅读挑战活动，按时间段设定目标（如 "本月读完 4 本书"）。
 * 挑战功能利用游戏化和社交压力来激励用户完成阅读计划。
 *
 * @property id 挑战唯一标识
 * @property title 挑战标题，如 "五月阅读挑战"
 * @property description 挑战详细描述，可为空
 * @property targetBooks 目标阅读数量（本）
 * @property currentBooks 用户当前已读完成的数量
 * @property startDate 挑战开始日期
 * @property endDate 挑战结束日期
 * @property category 挑战分类，可为空
 * @property challengeType 挑战类型，可为空
 * @property completed 用户是否已完成该挑战
 * @property participantCount 参与该挑战的总人数
 * @property joined 当前用户是否已加入此挑战
 */
data class ReadingChallengeDto(
    val id: Long,
    val title: String,
    val description: String?,
    val targetBooks: Int,
    val currentBooks: Int,
    val startDate: String,
    val endDate: String,
    val category: String? = null,
    val challengeType: String? = null,
    val completed: Boolean,
    val participantCount: Int = 0,
    val joined: Boolean = false
)
