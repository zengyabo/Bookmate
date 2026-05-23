package com.bookmate.app.data.model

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

data class ReadingStatsDto(
    val userId: Long,
    val totalBooksRead: Int,
    val totalPagesRead: Int,
    val totalMinutesRead: Int,
    val currentStreak: Int,
    val longestStreak: Int
)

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

data class LeaderboardEntryDto(
    val userId: Long,
    val username: String,
    val avatarUrl: String?,
    val rank: Int,
    val score: Long,
    val booksRead: Int = 0,
    val minutesRead: Int = 0
)

data class BookGroupDto(
    val id: Long,
    val name: String,
    val description: String?,
    val coverUrl: String?,
    val memberCount: Int,
    val currentBook: String = "",
    val status: String = "活跃"
)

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
