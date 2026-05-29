package com.bookmate.app.data.remote

import com.bookmate.app.data.model.*
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<UserDto>

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): ApiResponse<UserDto>

    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): ApiResponse<Void>

    @GET("api/books")
    suspend fun getBooks(): ApiResponse<List<BookDto>>

    @GET("api/books/search")
    suspend fun searchBooks(
        @Query("keyword") keyword: String,
        @Query("category") category: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<BookPageDto>

    @GET("api/bookshelf")
    suspend fun getBookshelf(@Query("userId") userId: Long): ApiResponse<List<BookshelfItemDto>>

    @POST("api/bookshelf")
    suspend fun addToBookshelf(@Query("userId") userId: Long, @Body request: BookshelfItemDto): ApiResponse<Void>

    @PUT("api/bookshelf/{bookId}")
    suspend fun updateBookshelfProgress(@Query("userId") userId: Long, @Path("bookId") bookId: Long, @Body request: ProgressUpdateRequest): ApiResponse<Void>

    @DELETE("api/bookshelf/{bookId}")
    suspend fun removeFromBookshelf(@Path("bookId") bookId: Long): ApiResponse<Void>

    @GET("api/posts")
    suspend fun getPosts(): ApiResponse<List<PostDto>>

    @GET("api/posts/{id}")
    suspend fun getPostById(@Path("id") id: Long): ApiResponse<PostDto>

    @GET("api/posts/page")
    suspend fun getPostsPage(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
        @Query("mode") mode: String = "latest"
    ): ApiResponse<PostPageDto>

    @GET("api/posts/following")
    suspend fun getFollowingPostsPage(
        @Query("userId") userId: Long,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<PostPageDto>

    @GET("api/posts/user/{userId}")
    suspend fun getUserPosts(@Path("userId") userId: Long): ApiResponse<List<PostDto>>

    @POST("api/posts")
    suspend fun createPost(@Body request: CreatePostRequest): ApiResponse<PostDto>

    @PUT("api/posts/{id}")
    suspend fun updatePost(@Path("id") id: Long, @Body request: UpdatePostRequest): ApiResponse<PostDto>

    @POST("api/posts/upload-image")
    suspend fun uploadImage(@Body request: UploadImageRequest): ApiResponse<String>

    @DELETE("api/posts/{id}")
    suspend fun deletePost(@Path("id") id: Long): ApiResponse<Void>

    @POST("api/posts/{id}/like")
    suspend fun likePost(@Path("id") id: Long, @Header("X-Action-Id") actionId: String? = null): ApiResponse<PostDto>

    @POST("api/posts/{id}/unlike")
    suspend fun unlikePost(@Path("id") id: Long, @Header("X-Action-Id") actionId: String? = null): ApiResponse<PostDto>

    @POST("api/posts/{id}/comment")
    suspend fun commentPost(@Path("id") id: Long, @Body request: CommentRequest, @Header("X-Action-Id") actionId: String? = null): ApiResponse<PostDto>

    @GET("api/comments/post/{postId}")
    suspend fun getPostComments(@Path("postId") postId: Long): ApiResponse<List<CommentDto>>

    @GET("api/comments/post/{postId}/tree")
    suspend fun getPostCommentTree(@Path("postId") postId: Long): ApiResponse<List<CommentTreeDto>>

    @POST("api/comments/{commentId}/reply")
    suspend fun replyComment(@Path("commentId") commentId: Long, @Body request: ReplyCommentRequest): ApiResponse<CommentDto>

    @POST("api/comments/{id}/like")
    suspend fun likeComment(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<CommentDto>

    @POST("api/comments/{id}/unlike")
    suspend fun unlikeComment(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<CommentDto>

    @POST("api/posts/{id}/bookmark")
    suspend fun bookmarkPost(@Path("id") id: Long, @Query("userId") userId: Long, @Header("X-Action-Id") actionId: String? = null): ApiResponse<Void>

    @DELETE("api/posts/{id}/bookmark")
    suspend fun unbookmarkPost(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    @GET("api/posts/bookmarks")
    suspend fun getBookmarkedPostIds(@Query("userId") userId: Long): ApiResponse<List<Long>>

    @POST("api/posts/{id}/share")
    suspend fun sharePost(@Path("id") id: Long, @Header("X-Action-Id") actionId: String? = null): ApiResponse<Void>

    @POST("api/posts/{id}/report")
    suspend fun reportPost(@Path("id") id: Long, @Body request: ReportRequest): ApiResponse<Void>

    @GET("api/profile/favorites")
    suspend fun getFavorites(@Query("userId") userId: Long): ApiResponse<List<FavoriteItemDto>>

    @DELETE("api/profile/favorites/{id}")
    suspend fun deleteFavorite(@Path("id") id: Long): ApiResponse<Void>

    @PUT("api/profile/favorites/{id}")
    suspend fun updateFavorite(@Path("id") id: Long, @Body request: UpdateFavoriteRequest): ApiResponse<FavoriteItemDto>

    @GET("api/profile/history")
    suspend fun getHistory(@Query("userId") userId: Long): ApiResponse<List<ReadingHistoryDto>>

    @DELETE("api/profile/history/{id}")
    suspend fun deleteHistory(@Path("id") id: Long): ApiResponse<Void>

    @PUT("api/profile/history/{id}")
    suspend fun updateHistory(@Path("id") id: Long, @Body request: UpdateHistoryRequest): ApiResponse<ReadingHistoryDto>

    @POST("api/ai/chat")
    suspend fun chat(@Body request: AiChatRequest): ApiResponse<String>

    @GET("api/bookmarks")
    suspend fun getBookmarkNotes(
        @Query("userId") userId: Long,
        @Query("bookId") bookId: Long? = null
    ): ApiResponse<List<BookmarkNoteDto>>

    @POST("api/bookmarks")
    suspend fun createBookmarkNote(@Body request: BookmarkNoteRequest): ApiResponse<BookmarkNoteDto>

    @DELETE("api/bookmarks/{id}")
    suspend fun deleteBookmarkNote(@Path("id") id: Long): ApiResponse<Void>

    @GET("api/notifications")
    suspend fun getNotifications(@Query("userId") userId: Long): ApiResponse<List<NotificationDto>>

    @PUT("api/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: Long): ApiResponse<Void>

    @PUT("api/notifications/read-all")
    suspend fun markAllNotificationsRead(@Query("userId") userId: Long): ApiResponse<Void>

    @DELETE("api/notifications/{id}")
    suspend fun deleteNotification(@Path("id") id: Long): ApiResponse<Void>

    @GET("api/users/{userId}")
    suspend fun getUserProfile(@Path("userId") userId: Long): ApiResponse<UserDto>

    @PUT("api/users/{userId}")
    suspend fun updateUserProfile(@Path("userId") userId: Long, @Body request: UpdateProfileRequest): ApiResponse<UserDto>

    @GET("api/reading-stats/{userId}")
    suspend fun getReadingStats(@Path("userId") userId: Long): ApiResponse<ReadingStatsDto>

    @POST("api/reading-stats/session")
    suspend fun recordSession(@Body request: RecordSessionRequest): ApiResponse<Void>

    @POST("api/follow/{userId}")
    suspend fun followUser(@Path("userId") userId: Long, @Body request: FollowRequest): ApiResponse<FollowResponse>

    @DELETE("api/follow/{userId}")
    suspend fun unfollowUser(@Path("userId") userId: Long, @Body request: FollowRequest): ApiResponse<FollowResponse>

    @GET("api/follow/{userId}/following")
    suspend fun getFollowing(@Path("userId") userId: Long): ApiResponse<List<UserDto>>

    @GET("api/follow/{userId}/followers")
    suspend fun getFollowers(@Path("userId") userId: Long): ApiResponse<List<UserDto>>

    @GET("api/follow/{userId}/following/count")
    suspend fun getFollowingCount(@Path("userId") userId: Long): ApiResponse<Map<String, Long>>

    @GET("api/follow/{userId}/followers/count")
    suspend fun getFollowersCount(@Path("userId") userId: Long): ApiResponse<Map<String, Long>>

    @GET("api/follow/{userId}/check/{targetUserId}")
    suspend fun checkFollowing(@Path("userId") userId: Long, @Path("targetUserId") targetUserId: Long): ApiResponse<Map<String, Boolean>>

    @GET("api/follow/{userId}/recommendations")
    suspend fun getFollowRecommendations(@Path("userId") userId: Long, @Query("limit") limit: Int = 10): ApiResponse<List<UserDto>>

    @GET("api/follow/{userId}/mutual/{targetUserId}")
    suspend fun getMutualFollowing(@Path("userId") userId: Long, @Path("targetUserId") targetUserId: Long): ApiResponse<List<UserDto>>

    @POST("api/follow/{userId}/batch")
    suspend fun batchFollow(@Path("userId") userId: Long, @Body request: BatchFollowRequest): ApiResponse<Map<String, Any>>

    // ---- Achievements ----
    @GET("api/achievements")
    suspend fun getAchievements(@Query("userId") userId: Long? = null): ApiResponse<List<AchievementDto>>

    @GET("api/achievements/user/{userId}")
    suspend fun getUserAchievements(@Path("userId") userId: Long): ApiResponse<List<AchievementDto>>

    @POST("api/achievements/check/{userId}")
    suspend fun checkAchievements(@Path("userId") userId: Long): ApiResponse<Void>

    // ---- Leaderboard ----
    @GET("api/leaderboard")
    suspend fun getLeaderboard(
        @Query("limit") limit: Int = 20,
        @Query("type") type: String? = null
    ): ApiResponse<List<LeaderboardEntryDto>>

    @GET("api/leaderboard/user/{userId}")
    suspend fun getUserLeaderboardRank(@Path("userId") userId: Long): ApiResponse<LeaderboardEntryDto>

    // ---- Book Groups ----
    @GET("api/bookgroups")
    suspend fun getBookGroups(): ApiResponse<List<BookGroupDto>>

    @GET("api/bookgroups/{id}")
    suspend fun getBookGroup(@Path("id") id: Long): ApiResponse<BookGroupDto>

    @POST("api/bookgroups/{id}/join")
    suspend fun joinBookGroup(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    @DELETE("api/bookgroups/{id}/leave")
    suspend fun leaveBookGroup(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    @GET("api/bookgroups/joined")
    suspend fun getJoinedGroupIds(@Query("userId") userId: Long): ApiResponse<List<Long>>

    @GET("api/bookgroups/{id}/posts")
    suspend fun getGroupPosts(@Path("id") id: Long): ApiResponse<List<GroupPostDto>>

    @POST("api/bookgroups/{id}/posts")
    suspend fun createGroupPost(@Path("id") id: Long, @Body request: GroupPostRequest): ApiResponse<GroupPostDto>

    @DELETE("api/bookgroups/{id}/posts/{postId}")
    suspend fun deleteGroupPost(@Path("id") id: Long, @Path("postId") postId: Long, @Query("userId") userId: Long): ApiResponse<Void>

    // ---- Reading Challenges ----
    @GET("api/challenges")
    suspend fun getReadingChallenges(@Query("userId") userId: Long? = null): ApiResponse<List<ReadingChallengeDto>>

    @GET("api/books/{id}/content")
    suspend fun getBookContent(@Path("id") id: Long): ApiResponse<List<String>>

    // ---- Recommendation ----
    @GET("api/recommend")
    suspend fun getRecommendations(
        @Query("type") type: String = "hot",
        @Query("bookId") bookId: Long? = null,
        @Query("limit") limit: Int = 10
    ): ApiResponse<List<BookDto>>

    // ---- Auth ----
    @POST("api/auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): ApiResponse<Void>

    // ---- AI ----
    @GET("api/ai/shelf-summary")
    suspend fun getShelfSummary(@Query("userId") userId: Long): ApiResponse<String>

    @POST("api/ai/book-summary")
    suspend fun bookSummary(@Query("bookId") bookId: Long): ApiResponse<String>

    @POST("api/ai/book-review")
    suspend fun bookReview(@Query("bookId") bookId: Long, @Query("style") style: String = "文艺"): ApiResponse<String>

    // ---- AI Chat History ----
    @GET("api/ai/history")
    suspend fun getChatHistory(@Query("userId") userId: Long): ApiResponse<List<AiChatHistoryDto>>

    @GET("api/ai/history/{sessionId}")
    suspend fun getChatSession(@Path("sessionId") sessionId: String, @Query("userId") userId: Long): ApiResponse<AiChatHistoryDto>

    @POST("api/ai/history")
    suspend fun saveChatHistory(@Body request: SaveChatHistoryRequest): ApiResponse<AiChatHistoryDto>

    @DELETE("api/ai/history/{sessionId}")
    suspend fun deleteChatHistory(@Path("sessionId") sessionId: String, @Query("userId") userId: Long): ApiResponse<Void>

    // ---- Create Challenge ----
    @POST("api/challenges")
    suspend fun createChallenge(@Body request: CreateChallengeRequest): ApiResponse<ReadingChallengeDto>

    @POST("api/challenges/{id}/join")
    suspend fun joinChallenge(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<ReadingChallengeDto>

    // ---- Create Book Group ----
    @POST("api/bookgroups")
    suspend fun createBookGroup(@Body request: CreateBookGroupRequest): ApiResponse<BookGroupDto>

    // ---- Reviews ----
    @GET("api/reviews/book/{bookId}")
    suspend fun getBookReviews(@Path("bookId") bookId: Long): ApiResponse<List<ReviewDto>>

    @GET("api/reviews/book/{bookId}/stats")
    suspend fun getBookReviewStats(@Path("bookId") bookId: Long): ApiResponse<ReviewStats>

    @POST("api/reviews")
    suspend fun createReview(@Body request: ReviewCreateRequest): ApiResponse<ReviewDto>

    @DELETE("api/reviews/{id}")
    suspend fun deleteReview(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    // ---- Reading Stats Daily ----
    @GET("api/reading-stats/{userId}/daily")
    suspend fun getDailyReadingStats(@Path("userId") userId: Long): ApiResponse<Map<String, List<DailyReadingItem>>>

    // ---- Buddy Read ----
    @GET("api/buddy/{userId}")
    suspend fun getMyBuddies(@Path("userId") userId: Long): ApiResponse<List<BuddyReadDto>>

    @GET("api/buddy/{userId}/pending-requests")
    suspend fun getPendingBuddyRequests(@Path("userId") userId: Long): ApiResponse<List<BuddyReadDto>>

    @POST("api/buddy/request")
    suspend fun requestBuddy(@Body request: BuddyRequest): ApiResponse<BuddyReadDto>

    @POST("api/buddy/{id}/accept")
    suspend fun acceptBuddy(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<BuddyReadDto>

    @POST("api/buddy/{id}/decline")
    suspend fun declineBuddy(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    @GET("api/buddy/{bookId}/partner-progress")
    suspend fun getPartnerProgress(@Path("bookId") bookId: Long, @Query("userId") userId: Long): ApiResponse<BuddyProgressDto>

    // ---- Search ----
    @GET("api/search/posts")
    suspend fun searchPosts(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<SearchPostsResult>

    @GET("api/search/users")
    suspend fun searchUsers(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<List<UserDto>>

    @GET("api/search/all")
    suspend fun searchAll(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<SearchAllResult>

    // ---- Admin ----
    @GET("api/admin/stats")
    suspend fun getAdminStats(@Query("userId") userId: Long): ApiResponse<Map<String, Any>>

    @GET("api/admin/reports")
    suspend fun getAdminReports(@Query("userId") userId: Long, @Query("status") status: String = "pending"): ApiResponse<List<Map<String, Any>>>

    @PUT("api/admin/reports/{id}/resolve")
    suspend fun resolveReport(@Path("id") id: Long, @Query("userId") userId: Long, @Query("action") action: String = "resolved"): ApiResponse<Void>

    @GET("api/admin/users")
    suspend fun getAdminUsers(@Query("userId") userId: Long): ApiResponse<List<Map<String, Any>>>

    @PUT("api/admin/users/{id}/role")
    suspend fun setUserRole(@Path("id") id: Long, @Query("adminUserId") adminUserId: Long, @Query("role") role: String): ApiResponse<Void>

    @DELETE("api/admin/users/{id}")
    suspend fun deleteUserAdmin(@Path("id") id: Long, @Query("adminUserId") adminUserId: Long): ApiResponse<Void>

    @DELETE("api/admin/posts/{id}")
    suspend fun deletePostAdmin(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    @GET("api/admin/posts")
    suspend fun getAdminPosts(@Query("userId") userId: Long, @Query("page") page: Int = 0, @Query("size") size: Int = 20): ApiResponse<List<Map<String, Any>>>

    @GET("api/admin/comments")
    suspend fun getAdminComments(@Query("userId") userId: Long, @Query("page") page: Int = 0, @Query("size") size: Int = 20): ApiResponse<List<Map<String, Any>>>

    @DELETE("api/admin/comments/{id}")
    suspend fun deleteCommentAdmin(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    @GET("api/admin/books")
    suspend fun getAdminBooks(@Query("userId") userId: Long, @Query("page") page: Int = 0, @Query("size") size: Int = 20): ApiResponse<List<Map<String, Any>>>

    @DELETE("api/admin/books/{id}")
    suspend fun deleteBookAdmin(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    @POST("api/admin/books")
    suspend fun addBookAdmin(@Query("userId") userId: Long, @Body body: Map<String, Any>): ApiResponse<Map<String, Any>>

    @GET("api/admin/config")
    suspend fun getSystemConfig(@Query("userId") userId: Long): ApiResponse<List<Map<String, Any>>>

    @PUT("api/admin/config/{key}")
    suspend fun updateSystemConfig(@Path("key") key: String, @Query("userId") userId: Long, @Body body: Map<String, String>): ApiResponse<Map<String, Any>>

    // ---- Book Battles ----
    @GET("api/battles/current")
    suspend fun getCurrentBattles(@Query("refresh") refresh: Boolean = false): ApiResponse<List<Map<String, Any>>>

    @GET("api/battles/leaderboard")
    suspend fun getBattleLeaderboard(): ApiResponse<List<Map<String, Any>>>

    @POST("api/battles/vote/{battleId}/{side}")
    suspend fun voteBattle(@Path("battleId") battleId: Long, @Path("side") side: String): ApiResponse<Map<String, Any>>

    @GET("api/battles/my-vote/{battleId}")
    suspend fun getMyBattleVote(@Path("battleId") battleId: Long): ApiResponse<Map<String, String>>

    // ---- Messages ----
    @GET("api/messages/conversations")
    suspend fun getConversations(@Query("userId") userId: Long): ApiResponse<List<Map<String, Any>>>

    @GET("api/messages")
    suspend fun getMessages(@Query("userId") userId: Long, @Query("partnerId") partnerId: Long): ApiResponse<List<Map<String, Any>>>

    @POST("api/messages")
    suspend fun sendMessage(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiResponse<Map<String, Any>>

    @PUT("api/messages/read")
    suspend fun markMessagesRead(@Query("userId") userId: Long, @Query("partnerId") partnerId: Long): ApiResponse<Void>

    @GET("api/messages/unread-count")
    suspend fun getUnreadMessageCount(@Query("userId") userId: Long): ApiResponse<Map<String, Any>>

    // ---- FCM ----
    @POST("api/notifications/fcm-token")
    suspend fun registerFcmToken(@Body body: Map<String, String>): ApiResponse<Void>
}

data class FollowRequest(
    val targetUserId: Long
)

data class FollowResponse(
    val followed: Boolean,
    val targetUserId: Long
)

data class BatchFollowRequest(
    val targetUserIds: List<Long>
)

data class BookmarkNoteRequest(
    val userId: Long,
    val bookId: Long,
    val bookTitle: String?,
    val content: String,
    val note: String?,
    val page: Int?,
    val type: String
)

data class UpdateProfileRequest(
    val username: String?,
    val avatarUrl: String?,
    val bio: String?,
    val tags: String? = null
)

data class CommentRequest(
    val content: String,
    val userId: Long? = null,
    val authorName: String? = null
)

data class ReplyCommentRequest(
    val userId: Long? = null,
    val authorName: String? = null,
    val content: String
)

data class ChangePasswordRequest(
    val account: String,
    val oldPassword: String,
    val newPassword: String
)

data class CreateChallengeRequest(
    val title: String,
    val description: String? = null,
    val targetBooks: Int,
    val startDate: String,
    val endDate: String,
    val category: String? = null,
    val challengeType: String? = null,
    val creatorId: Long? = null
)

data class CreateBookGroupRequest(
    val name: String,
    val description: String? = null,
    val coverUrl: String? = null,
    val currentBook: String? = null,
    val creatorId: Long? = null
)

// ---- Review models ----
data class ReviewDto(
    val id: Long,
    val userId: Long,
    val username: String,
    val bookId: Long,
    val rating: Int,
    val content: String,
    val pros: String?,
    val cons: String?,
    val suitableFor: String?,
    val createdAt: String
)

data class ReviewStats(
    val count: Int,
    val avgRating: Double
)

data class ReviewCreateRequest(
    val userId: Long,
    val bookId: Long,
    val rating: Int,
    val content: String?,
    val pros: String?,
    val cons: String?,
    val suitableFor: String?
)

// ---- Daily Reading ----
data class DailyReadingItem(
    val date: String,
    val minutes: Int
)

// ---- Buddy Read ----
data class BuddyReadDto(
    val id: Long,
    val bookId: Long,
    val bookTitle: String,
    val user1Id: Long,
    val user1Name: String,
    val user2Id: Long,
    val user2Name: String,
    val status: String,
    val createdAt: String
)

data class BuddyRequest(
    val bookId: Long,
    val bookTitle: String?,
    val userId: Long,
    val targetUserId: Long
)

data class BuddyProgressDto(
    val partnerId: Long,
    val username: String,
    val progress: Int,
    val currentPage: Int
)

data class AiChatHistoryDto(
    val id: Long,
    val sessionId: String,
    val title: String?,
    val messages: String,
    val createdAt: String,
    val updatedAt: String
)

data class SaveChatHistoryRequest(
    val userId: Long,
    val sessionId: String,
    val title: String?,
    val messages: String
)

data class SearchPostsResult(
    val items: List<com.bookmate.app.data.model.PostDto>,
    val total: Long,
    val hasNext: Boolean
)

data class SearchAllResult(
    val posts: SearchPostsResult?,
    val users: List<UserDto>?
)
