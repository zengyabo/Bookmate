/**
 * Retrofit API 服务接口定义
 *
 * 该接口定义了 BookMate 应用与后端 Spring Boot 服务之间的所有 HTTP API 端点。
 * Retrofit 在运行时通过动态代理生成实现类，将接口方法调用转换为 HTTP 请求。
 *
 * 接口设计特点：
 * - 使用 Retrofit 注解声明式定义 HTTP 方法、路径、请求体、查询参数等
 * - 所有返回值使用 [ApiResponse<T>] 包装，统一处理成功/失败语义
 * - 所有方法使用 suspend 修饰，支持 Kotlin 协程的挂起调用
 * - API 按照功能模块分组，便于维护
 *
 * 使用方式示例：
 *   val service = retrofit.create(ApiService::class.java)
 *   val response = service.login(LoginRequest("user@example.com", "password123"))
 *   if (response.success) { val user = response.data }
 */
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

    // =========================================================================
    // 认证模块（Auth）
    // =========================================================================

    /** 用户登录，成功后返回包含 JWT token 的用户信息 */
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<UserDto>

    /** 用户注册，成功后自动登录并返回用户信息 */
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): ApiResponse<UserDto>

    /** 忘记密码，通过用户名和账号验证身份后重置密码 */
    @POST("api/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): ApiResponse<Void>

    /** 修改登录密码，需要验证旧密码 */
    @POST("api/auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): ApiResponse<Void>

    // =========================================================================
    // 图书模块（Books）
    // =========================================================================

    /** 获取所有图书列表 */
    @GET("api/books")
    suspend fun getBooks(): ApiResponse<List<BookDto>>

    /** 按关键词搜索图书，支持分类过滤和分页 */
    @GET("api/books/search")
    suspend fun searchBooks(
        @Query("keyword") keyword: String,
        @Query("category") category: String? = null,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<BookPageDto>

    /** 获取图书的全文内容，返回字符串列表（每页一个元素） */
    @GET("api/books/{id}/content")
    suspend fun getBookContent(@Path("id") id: Long): ApiResponse<List<String>>

    // =========================================================================
    // 书架模块（Bookshelf）
    // =========================================================================

    /** 获取用户书架上的所有图书及其阅读状态 */
    @GET("api/bookshelf")
    suspend fun getBookshelf(@Query("userId") userId: Long): ApiResponse<List<BookshelfItemDto>>

    /** 将图书添加到用户书架（开始阅读/标记想读） */
    @POST("api/bookshelf")
    suspend fun addToBookshelf(@Query("userId") userId: Long, @Body request: BookshelfItemDto): ApiResponse<Void>

    /** 更新用户在指定图书上的阅读进度 */
    @PUT("api/bookshelf/{bookId}")
    suspend fun updateBookshelfProgress(@Query("userId") userId: Long, @Path("bookId") bookId: Long, @Body request: ProgressUpdateRequest): ApiResponse<Void>

    /** 从书架上移除指定图书 */
    @DELETE("api/bookshelf/{bookId}")
    suspend fun removeFromBookshelf(@Path("bookId") bookId: Long): ApiResponse<Void>

    // =========================================================================
    // 社区帖子模块（Posts）——核心模块
    // =========================================================================

    /** 获取全部帖子列表（不分页） */
    @GET("api/posts")
    suspend fun getPosts(): ApiResponse<List<PostDto>>

    /** 按 ID 获取单条帖子详情 */
    @GET("api/posts/{id}")
    suspend fun getPostById(@Path("id") id: Long): ApiResponse<PostDto>

    /** 分页获取帖子列表，支持排序模式：latest（最新）、hot（热门） */
    @GET("api/posts/page")
    suspend fun getPostsPage(
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
        @Query("mode") mode: String = "latest"
    ): ApiResponse<PostPageDto>

    /** 分页获取已关注作者的帖子（关注流/动态流） */
    @GET("api/posts/following")
    suspend fun getFollowingPostsPage(
        @Query("userId") userId: Long,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<PostPageDto>

    /** 获取指定用户发布的所有帖子 */
    @GET("api/posts/user/{userId}")
    suspend fun getUserPosts(@Path("userId") userId: Long): ApiResponse<List<PostDto>>

    /** 发布新帖子 */
    @POST("api/posts")
    suspend fun createPost(@Body request: CreatePostRequest): ApiResponse<PostDto>

    /** 编辑已有帖子（仅内容） */
    @PUT("api/posts/{id}")
    suspend fun updatePost(@Path("id") id: Long, @Body request: UpdatePostRequest): ApiResponse<PostDto>

    /** 上传帖子配图，返回图片 URL */
    @POST("api/posts/upload-image")
    suspend fun uploadImage(@Body request: UploadImageRequest): ApiResponse<String>

    /** 删除帖子 */
    @DELETE("api/posts/{id}")
    suspend fun deletePost(@Path("id") id: Long): ApiResponse<Void>

    /** 点赞帖子，X-Action-Id 防重复操作 */
    @POST("api/posts/{id}/like")
    suspend fun likePost(@Path("id") id: Long, @Header("X-Action-Id") actionId: String? = null): ApiResponse<PostDto>

    /** 取消点赞 */
    @POST("api/posts/{id}/unlike")
    suspend fun unlikePost(@Path("id") id: Long, @Header("X-Action-Id") actionId: String? = null): ApiResponse<PostDto>

    /** 评论帖子，返回更新后的帖子（含评论数） */
    @POST("api/posts/{id}/comment")
    suspend fun commentPost(@Path("id") id: Long, @Body request: CommentRequest, @Header("X-Action-Id") actionId: String? = null): ApiResponse<PostDto>

    /** 收藏帖子（书签） */
    @POST("api/posts/{id}/bookmark")
    suspend fun bookmarkPost(@Path("id") id: Long, @Query("userId") userId: Long, @Header("X-Action-Id") actionId: String? = null): ApiResponse<Void>

    /** 取消收藏 */
    @DELETE("api/posts/{id}/bookmark")
    suspend fun unbookmarkPost(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    /** 获取用户已收藏的帖子 ID 列表 */
    @GET("api/posts/bookmarks")
    suspend fun getBookmarkedPostIds(@Query("userId") userId: Long): ApiResponse<List<Long>>

    /** 分享帖子（记录分享行为） */
    @POST("api/posts/{id}/share")
    suspend fun sharePost(@Path("id") id: Long, @Header("X-Action-Id") actionId: String? = null): ApiResponse<Void>

    /** 举报帖子 */
    @POST("api/posts/{id}/report")
    suspend fun reportPost(@Path("id") id: Long, @Body request: ReportRequest): ApiResponse<Void>

    // =========================================================================
    // 评论模块（Comments）
    // =========================================================================

    /** 获取帖子的评论列表（平铺结构） */
    @GET("api/comments/post/{postId}")
    suspend fun getPostComments(@Path("postId") postId: Long): ApiResponse<List<CommentDto>>

    /** 获取帖子的评论树（嵌套结构，主评论 + 回复） */
    @GET("api/comments/post/{postId}/tree")
    suspend fun getPostCommentTree(@Path("postId") postId: Long): ApiResponse<List<CommentTreeDto>>

    /** 回复某条评论 */
    @POST("api/comments/{commentId}/reply")
    suspend fun replyComment(@Path("commentId") commentId: Long, @Body request: ReplyCommentRequest): ApiResponse<CommentDto>

    /** 点赞评论 */
    @POST("api/comments/{id}/like")
    suspend fun likeComment(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<CommentDto>

    /** 取消点赞评论 */
    @POST("api/comments/{id}/unlike")
    suspend fun unlikeComment(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<CommentDto>

    // =========================================================================
    // 个人资料与收藏模块（Profile）
    // =========================================================================

    /** 获取用户的收藏列表 */
    @GET("api/profile/favorites")
    suspend fun getFavorites(@Query("userId") userId: Long): ApiResponse<List<FavoriteItemDto>>

    /** 删除指定收藏条目 */
    @DELETE("api/profile/favorites/{id}")
    suspend fun deleteFavorite(@Path("id") id: Long): ApiResponse<Void>

    /** 更新收藏条目的标题和备注 */
    @PUT("api/profile/favorites/{id}")
    suspend fun updateFavorite(@Path("id") id: Long, @Body request: UpdateFavoriteRequest): ApiResponse<FavoriteItemDto>

    /** 获取用户阅读历史列表 */
    @GET("api/profile/history")
    suspend fun getHistory(@Query("userId") userId: Long): ApiResponse<List<ReadingHistoryDto>>

    /** 删除指定阅读历史记录 */
    @DELETE("api/profile/history/{id}")
    suspend fun deleteHistory(@Path("id") id: Long): ApiResponse<Void>

    /** 更新阅读历史记录的标题和进度 */
    @PUT("api/profile/history/{id}")
    suspend fun updateHistory(@Path("id") id: Long, @Body request: UpdateHistoryRequest): ApiResponse<ReadingHistoryDto>

    // =========================================================================
    // AI 模块
    // =========================================================================

    /** 与 AI 进行多轮对话（非流式） */
    @POST("api/ai/chat")
    suspend fun chat(@Body request: AiChatRequest): ApiResponse<String>

    /** 获取用户书架的整体 AI 总结（基于已读书籍生成阅读偏好分析） */
    @GET("api/ai/shelf-summary")
    suspend fun getShelfSummary(@Query("userId") userId: Long): ApiResponse<String>

    /** 生成指定图书的内容摘要 */
    @POST("api/ai/book-summary")
    suspend fun bookSummary(@Query("bookId") bookId: Long): ApiResponse<String>

    /** 生成指定图书的 AI 书评，可选风格（如 "文艺"、"严肃"、"幽默"） */
    @POST("api/ai/book-review")
    suspend fun bookReview(@Query("bookId") bookId: Long, @Query("style") style: String = "文艺"): ApiResponse<String>

    // =========================================================================
    // AI 聊天历史模块
    // =========================================================================

    /** 获取用户所有的 AI 聊天会话列表 */
    @GET("api/ai/history")
    suspend fun getChatHistory(@Query("userId") userId: Long): ApiResponse<List<AiChatHistoryDto>>

    /** 获取指定会话的完整聊天记录 */
    @GET("api/ai/history/{sessionId}")
    suspend fun getChatSession(@Path("sessionId") sessionId: String, @Query("userId") userId: Long): ApiResponse<AiChatHistoryDto>

    /** 保存新的聊天会话或更新已有会话 */
    @POST("api/ai/history")
    suspend fun saveChatHistory(@Body request: SaveChatHistoryRequest): ApiResponse<AiChatHistoryDto>

    /** 删除指定聊天会话 */
    @DELETE("api/ai/history/{sessionId}")
    suspend fun deleteChatHistory(@Path("sessionId") sessionId: String, @Query("userId") userId: Long): ApiResponse<Void>

    // =========================================================================
    // 书签笔记模块（Bookmarks）
    // =========================================================================

    /** 获取用户的书签笔记列表，可按图书筛选 */
    @GET("api/bookmarks")
    suspend fun getBookmarkNotes(
        @Query("userId") userId: Long,
        @Query("bookId") bookId: Long? = null
    ): ApiResponse<List<BookmarkNoteDto>>

    /** 创建新的书签或读书笔记 */
    @POST("api/bookmarks")
    suspend fun createBookmarkNote(@Body request: BookmarkNoteRequest): ApiResponse<BookmarkNoteDto>

    /** 删除指定书签笔记 */
    @DELETE("api/bookmarks/{id}")
    suspend fun deleteBookmarkNote(@Path("id") id: Long): ApiResponse<Void>

    // =========================================================================
    // 通知模块（Notifications）
    // =========================================================================

    /** 获取用户的所有通知 */
    @GET("api/notifications")
    suspend fun getNotifications(@Query("userId") userId: Long): ApiResponse<List<NotificationDto>>

    /** 标记单条通知为已读 */
    @PUT("api/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: Long): ApiResponse<Void>

    /** 一键标记所有通知为已读 */
    @PUT("api/notifications/read-all")
    suspend fun markAllNotificationsRead(@Query("userId") userId: Long): ApiResponse<Void>

    /** 删除单条通知 */
    @DELETE("api/notifications/{id}")
    suspend fun deleteNotification(@Path("id") id: Long): ApiResponse<Void>

    // =========================================================================
    // 用户模块（Users）
    // =========================================================================

    /** 获取用户公开资料 */
    @GET("api/users/{userId}")
    suspend fun getUserProfile(@Path("userId") userId: Long): ApiResponse<UserDto>

    /** 编辑用户个人资料 */
    @PUT("api/users/{userId}")
    suspend fun updateUserProfile(@Path("userId") userId: Long, @Body request: UpdateProfileRequest): ApiResponse<UserDto>

    // =========================================================================
    // 阅读统计模块（Reading Stats）
    // =========================================================================

    /** 获取用户综合阅读统计数据 */
    @GET("api/reading-stats/{userId}")
    suspend fun getReadingStats(@Path("userId") userId: Long): ApiResponse<ReadingStatsDto>

    /** 记录一次阅读会话，后端据此更新统计和成就进度 */
    @POST("api/reading-stats/session")
    suspend fun recordSession(@Body request: RecordSessionRequest): ApiResponse<Void>

    /** 获取用户每日阅读数据（热力图、时段分布、分类统计） */
    @GET("api/reading-stats/{userId}/daily")
    suspend fun getDailyReadingStats(@Path("userId") userId: Long): ApiResponse<Map<String, List<DailyReadingItem>>>

    // =========================================================================
    // 关注模块（Follow）
    // =========================================================================

    /** 关注指定用户 */
    @POST("api/follow/{userId}")
    suspend fun followUser(@Path("userId") userId: Long, @Body request: FollowRequest): ApiResponse<FollowResponse>

    /** 取消关注 */
    @DELETE("api/follow/{userId}")
    suspend fun unfollowUser(@Path("userId") userId: Long, @Body request: FollowRequest): ApiResponse<FollowResponse>

    /** 获取用户正在关注的人列表 */
    @GET("api/follow/{userId}/following")
    suspend fun getFollowing(@Path("userId") userId: Long): ApiResponse<List<UserDto>>

    /** 获取用户的粉丝列表 */
    @GET("api/follow/{userId}/followers")
    suspend fun getFollowers(@Path("userId") userId: Long): ApiResponse<List<UserDto>>

    /** 获取关注数 */
    @GET("api/follow/{userId}/following/count")
    suspend fun getFollowingCount(@Path("userId") userId: Long): ApiResponse<Map<String, Long>>

    /** 获取粉丝数 */
    @GET("api/follow/{userId}/followers/count")
    suspend fun getFollowersCount(@Path("userId") userId: Long): ApiResponse<Map<String, Long>>

    /** 检查当前用户是否关注了目标用户 */
    @GET("api/follow/{userId}/check/{targetUserId}")
    suspend fun checkFollowing(@Path("userId") userId: Long, @Path("targetUserId") targetUserId: Long): ApiResponse<Map<String, Boolean>>

    /** 获取为用户推荐的关注对象列表（基于阅读偏好、共同好友等） */
    @GET("api/follow/{userId}/recommendations")
    suspend fun getFollowRecommendations(@Path("userId") userId: Long, @Query("limit") limit: Int = 10): ApiResponse<List<UserDto>>

    /** 获取两个用户互相关注的共同好友 */
    @GET("api/follow/{userId}/mutual/{targetUserId}")
    suspend fun getMutualFollowing(@Path("userId") userId: Long, @Path("targetUserId") targetUserId: Long): ApiResponse<List<UserDto>>

    /** 批量关注多个用户（新用户注册引导时使用） */
    @POST("api/follow/{userId}/batch")
    suspend fun batchFollow(@Path("userId") userId: Long, @Body request: BatchFollowRequest): ApiResponse<Map<String, Any>>

    // =========================================================================
    // 成就模块（Achievements）
    // =========================================================================

    /** 获取所有成就列表，可附带指定用户的解锁状态 */
    @GET("api/achievements")
    suspend fun getAchievements(@Query("userId") userId: Long? = null): ApiResponse<List<AchievementDto>>

    /** 获取指定用户已解锁的成就列表 */
    @GET("api/achievements/user/{userId}")
    suspend fun getUserAchievements(@Path("userId") userId: Long): ApiResponse<List<AchievementDto>>

    /** 手动触发成就检测（通常在完成一次阅读后调用） */
    @POST("api/achievements/check/{userId}")
    suspend fun checkAchievements(@Path("userId") userId: Long): ApiResponse<Void>

    // =========================================================================
    // 排行榜模块（Leaderboard）
    // =========================================================================

    /** 获取排行榜，limit 控制返回人数，type 控制排行维度 */
    @GET("api/leaderboard")
    suspend fun getLeaderboard(
        @Query("limit") limit: Int = 20,
        @Query("type") type: String? = null
    ): ApiResponse<List<LeaderboardEntryDto>>

    /** 获取指定用户在排行榜中的排名 */
    @GET("api/leaderboard/user/{userId}")
    suspend fun getUserLeaderboardRank(@Path("userId") userId: Long): ApiResponse<LeaderboardEntryDto>

    // =========================================================================
    // 读书小组模块（Book Groups）
    // =========================================================================

    /** 获取所有读书小组列表 */
    @GET("api/bookgroups")
    suspend fun getBookGroups(): ApiResponse<List<BookGroupDto>>

    /** 获取单个小组详情 */
    @GET("api/bookgroups/{id}")
    suspend fun getBookGroup(@Path("id") id: Long): ApiResponse<BookGroupDto>

    /** 加入读书小组 */
    @POST("api/bookgroups/{id}/join")
    suspend fun joinBookGroup(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    /** 退出读书小组 */
    @DELETE("api/bookgroups/{id}/leave")
    suspend fun leaveBookGroup(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    /** 获取用户已加入的小组 ID 列表 */
    @GET("api/bookgroups/joined")
    suspend fun getJoinedGroupIds(@Query("userId") userId: Long): ApiResponse<List<Long>>

    /** 获取小组的帖子列表 */
    @GET("api/bookgroups/{id}/posts")
    suspend fun getGroupPosts(@Path("id") id: Long): ApiResponse<List<GroupPostDto>>

    /** 在小组内发帖 */
    @POST("api/bookgroups/{id}/posts")
    suspend fun createGroupPost(@Path("id") id: Long, @Body request: GroupPostRequest): ApiResponse<GroupPostDto>

    /** 删除小组内的帖子 */
    @DELETE("api/bookgroups/{id}/posts/{postId}")
    suspend fun deleteGroupPost(@Path("id") id: Long, @Path("postId") postId: Long, @Query("userId") userId: Long): ApiResponse<Void>

    /** 创建新的读书小组 */
    @POST("api/bookgroups")
    suspend fun createBookGroup(@Body request: CreateBookGroupRequest): ApiResponse<BookGroupDto>

    // =========================================================================
    // 阅读挑战模块（Reading Challenges）
    // =========================================================================

    /** 获取所有阅读挑战列表，可附带用户参与状态 */
    @GET("api/challenges")
    suspend fun getReadingChallenges(@Query("userId") userId: Long? = null): ApiResponse<List<ReadingChallengeDto>>

    /** 创建新的阅读挑战 */
    @POST("api/challenges")
    suspend fun createChallenge(@Body request: CreateChallengeRequest): ApiResponse<ReadingChallengeDto>

    /** 加入指定阅读挑战 */
    @POST("api/challenges/{id}/join")
    suspend fun joinChallenge(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<ReadingChallengeDto>

    // =========================================================================
    // 推荐模块（Recommendation）
    // =========================================================================

    /** 获取图书推荐，type 控制推荐算法：hot（热门）、similar（相似）、personalized（个性化） */
    @GET("api/recommend")
    suspend fun getRecommendations(
        @Query("type") type: String = "hot",
        @Query("bookId") bookId: Long? = null,
        @Query("limit") limit: Int = 10
    ): ApiResponse<List<BookDto>>

    // =========================================================================
    // 书评模块（Reviews）
    // =========================================================================

    /** 获取图书的所有书评 */
    @GET("api/reviews/book/{bookId}")
    suspend fun getBookReviews(@Path("bookId") bookId: Long): ApiResponse<List<ReviewDto>>

    /** 获取图书的评分统计（平均分、评论数） */
    @GET("api/reviews/book/{bookId}/stats")
    suspend fun getBookReviewStats(@Path("bookId") bookId: Long): ApiResponse<ReviewStats>

    /** 发布书评 */
    @POST("api/reviews")
    suspend fun createReview(@Body request: ReviewCreateRequest): ApiResponse<ReviewDto>

    /** 删除自己的书评 */
    @DELETE("api/reviews/{id}")
    suspend fun deleteReview(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    // =========================================================================
    // 共读模块（Buddy Read）
    // =========================================================================

    /** 获取用户的所有共读伙伴列表 */
    @GET("api/buddy/{userId}")
    suspend fun getMyBuddies(@Path("userId") userId: Long): ApiResponse<List<BuddyReadDto>>

    /** 获取待处理的共读请求 */
    @GET("api/buddy/{userId}/pending-requests")
    suspend fun getPendingBuddyRequests(@Path("userId") userId: Long): ApiResponse<List<BuddyReadDto>>

    /** 发起共读邀请 */
    @POST("api/buddy/request")
    suspend fun requestBuddy(@Body request: BuddyRequest): ApiResponse<BuddyReadDto>

    /** 接受共读邀请 */
    @POST("api/buddy/{id}/accept")
    suspend fun acceptBuddy(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<BuddyReadDto>

    /** 拒绝共读邀请 */
    @POST("api/buddy/{id}/decline")
    suspend fun declineBuddy(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    /** 获取共读伙伴的阅读进度 */
    @GET("api/buddy/{bookId}/partner-progress")
    suspend fun getPartnerProgress(@Path("bookId") bookId: Long, @Query("userId") userId: Long): ApiResponse<BuddyProgressDto>

    // =========================================================================
    // 搜索模块（Search）
    // =========================================================================

    /** 搜索帖子 */
    @GET("api/search/posts")
    suspend fun searchPosts(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<SearchPostsResult>

    /** 搜索用户 */
    @GET("api/search/users")
    suspend fun searchUsers(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<List<UserDto>>

    /** 全文搜索（同时返回帖子和用户的结果） */
    @GET("api/search/all")
    suspend fun searchAll(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): ApiResponse<SearchAllResult>

    // =========================================================================
    // 管理员模块（Admin）
    // =========================================================================

    /** 获取管理后台统计数据 */
    @GET("api/admin/stats")
    suspend fun getAdminStats(@Query("userId") userId: Long): ApiResponse<Map<String, Any>>

    /** 获取举报列表，可按状态过滤 */
    @GET("api/admin/reports")
    suspend fun getAdminReports(@Query("userId") userId: Long, @Query("status") status: String = "pending"): ApiResponse<List<Map<String, Any>>>

    /** 处理举报（标记为已解决或驳回） */
    @PUT("api/admin/reports/{id}/resolve")
    suspend fun resolveReport(@Path("id") id: Long, @Query("userId") userId: Long, @Query("action") action: String = "resolved"): ApiResponse<Void>

    /** 获取所有用户列表（管理员视角） */
    @GET("api/admin/users")
    suspend fun getAdminUsers(@Query("userId") userId: Long): ApiResponse<List<Map<String, Any>>>

    /** 设置用户角色（管理员/普通用户） */
    @PUT("api/admin/users/{id}/role")
    suspend fun setUserRole(@Path("id") id: Long, @Query("adminUserId") adminUserId: Long, @Query("role") role: String): ApiResponse<Void>

    /** 管理员删除用户 */
    @DELETE("api/admin/users/{id}")
    suspend fun deleteUserAdmin(@Path("id") id: Long, @Query("adminUserId") adminUserId: Long): ApiResponse<Void>

    /** 管理员删除帖子 */
    @DELETE("api/admin/posts/{id}")
    suspend fun deletePostAdmin(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    /** 管理员获取帖子列表 */
    @GET("api/admin/posts")
    suspend fun getAdminPosts(@Query("userId") userId: Long, @Query("page") page: Int = 0, @Query("size") size: Int = 20): ApiResponse<List<Map<String, Any>>>

    /** 管理员获取评论列表 */
    @GET("api/admin/comments")
    suspend fun getAdminComments(@Query("userId") userId: Long, @Query("page") page: Int = 0, @Query("size") size: Int = 20): ApiResponse<List<Map<String, Any>>>

    /** 管理员删除评论 */
    @DELETE("api/admin/comments/{id}")
    suspend fun deleteCommentAdmin(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    /** 管理员获取图书列表 */
    @GET("api/admin/books")
    suspend fun getAdminBooks(@Query("userId") userId: Long, @Query("page") page: Int = 0, @Query("size") size: Int = 20): ApiResponse<List<Map<String, Any>>>

    /** 管理员删除图书 */
    @DELETE("api/admin/books/{id}")
    suspend fun deleteBookAdmin(@Path("id") id: Long, @Query("userId") userId: Long): ApiResponse<Void>

    /** 管理员添加图书 */
    @POST("api/admin/books")
    suspend fun addBookAdmin(@Query("userId") userId: Long, @Body body: Map<String, Any>): ApiResponse<Map<String, Any>>

    /** 获取系统配置项列表 */
    @GET("api/admin/config")
    suspend fun getSystemConfig(@Query("userId") userId: Long): ApiResponse<List<Map<String, Any>>>

    /** 更新指定系统配置项 */
    @PUT("api/admin/config/{key}")
    suspend fun updateSystemConfig(@Path("key") key: String, @Query("userId") userId: Long, @Body body: Map<String, String>): ApiResponse<Map<String, Any>>

    // =========================================================================
    // 书籍对战模块（Book Battles）
    // =========================================================================

    /** 获取当前正在进行中的书籍对战，refresh=true 强制刷新 */
    @GET("api/battles/current")
    suspend fun getCurrentBattles(@Query("refresh") refresh: Boolean = false): ApiResponse<List<Map<String, Any>>>

    /** 获取书籍对战的排行榜 */
    @GET("api/battles/leaderboard")
    suspend fun getBattleLeaderboard(): ApiResponse<List<Map<String, Any>>>

    /** 为书籍对战中的一方投票 */
    @POST("api/battles/vote/{battleId}/{side}")
    suspend fun voteBattle(@Path("battleId") battleId: Long, @Path("side") side: String): ApiResponse<Map<String, Any>>

    /** 查询用户在指定对战中投给了哪一方 */
    @GET("api/battles/my-vote/{battleId}")
    suspend fun getMyBattleVote(@Path("battleId") battleId: Long): ApiResponse<Map<String, String>>

    // =========================================================================
    // 私信模块（Messages）
    // =========================================================================

    /** 获取用户的会话列表 */
    @GET("api/messages/conversations")
    suspend fun getConversations(@Query("userId") userId: Long): ApiResponse<List<Map<String, Any>>>

    /** 获取与指定用户的私信记录 */
    @GET("api/messages")
    suspend fun getMessages(@Query("userId") userId: Long, @Query("partnerId") partnerId: Long): ApiResponse<List<Map<String, Any>>>

    /** 发送私信 */
    @POST("api/messages")
    suspend fun sendMessage(@Body body: Map<String, @JvmSuppressWildcards Any>): ApiResponse<Map<String, Any>>

    /** 标记与指定用户的私信为已读 */
    @PUT("api/messages/read")
    suspend fun markMessagesRead(@Query("userId") userId: Long, @Query("partnerId") partnerId: Long): ApiResponse<Void>

    /** 获取未读私信总数 */
    @GET("api/messages/unread-count")
    suspend fun getUnreadMessageCount(@Query("userId") userId: Long): ApiResponse<Map<String, Any>>

    // =========================================================================
    // FCM 推送令牌模块
    // =========================================================================

    /** 向服务端注册 FCM 推送令牌，用于离线推送通知 */
    @POST("api/notifications/fcm-token")
    suspend fun registerFcmToken(@Body body: Map<String, String>): ApiResponse<Void>
}

// =============================================================================
// 以下为 ApiService 中引用的请求/响应数据类定义
// =============================================================================

/**
 * 关注请求体
 * @property targetUserId 要关注的用户 ID
 */
data class FollowRequest(
    val targetUserId: Long
)

/**
 * 关注操作响应
 * @property followed 操作后是否处于关注状态
 * @property targetUserId 被操作的用户 ID
 */
data class FollowResponse(
    val followed: Boolean,
    val targetUserId: Long
)

/**
 * 批量关注请求体
 * @property targetUserIds 要关注的用户 ID 列表
 */
data class BatchFollowRequest(
    val targetUserIds: List<Long>
)

/**
 * 创建书签/笔记请求体
 *
 * @property userId 用户 ID
 * @property bookId 图书 ID
 * @property bookTitle 书名，可为空（后端可通过 bookId 反查）
 * @property content 摘录的原文或标记内容
 * @property note 用户的个人笔记/想法
 * @property page 所在页码
 * @property type 类型："bookmark" / "note" / "highlight"
 */
data class BookmarkNoteRequest(
    val userId: Long,
    val bookId: Long,
    val bookTitle: String?,
    val content: String,
    val note: String?,
    val page: Int?,
    val type: String
)

/**
 * 更新用户资料请求体
 * 所有字段均可为空，仅更新非空字段
 */
data class UpdateProfileRequest(
    val username: String?,
    val avatarUrl: String?,
    val bio: String?,
    val tags: String? = null
)

/**
 * 评论请求体
 *
 * @property content 评论正文
 * @property userId 评论者用户 ID，可为空时后端从 token 中获取
 * @property authorName 评论者昵称，可为空
 */
data class CommentRequest(
    val content: String,
    val userId: Long? = null,
    val authorName: String? = null
)

/**
 * 回复评论请求体
 *
 * @property userId 回复者用户 ID
 * @property authorName 回复者昵称
 * @property content 回复正文
 */
data class ReplyCommentRequest(
    val userId: Long? = null,
    val authorName: String? = null,
    val content: String
)

/**
 * 修改密码请求体
 *
 * @property account 登录账号
 * @property oldPassword 旧密码（用于验证身份）
 * @property newPassword 新密码
 */
data class ChangePasswordRequest(
    val account: String,
    val oldPassword: String,
    val newPassword: String
)

/**
 * 创建阅读挑战请求体
 *
 * @property title 挑战标题
 * @property description 挑战描述
 * @property targetBooks 目标阅读数量
 * @property startDate 开始日期
 * @property endDate 结束日期
 * @property category 分类
 * @property challengeType 挑战类型
 * @property creatorId 创建者用户 ID
 */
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

/**
 * 创建读书小组请求体
 *
 * @property name 小组名称
 * @property description 小组简介
 * @property coverUrl 封面图片 URL
 * @property currentBook 当前共读书籍
 * @property creatorId 创建者用户 ID
 */
data class CreateBookGroupRequest(
    val name: String,
    val description: String? = null,
    val coverUrl: String? = null,
    val currentBook: String? = null,
    val creatorId: Long? = null
)

// =============================================================================
// 书评相关数据模型
// =============================================================================

/**
 * 书评传输对象
 *
 * @property id 书评 ID
 * @property userId 作者用户 ID
 * @property username 作者昵称
 * @property bookId 被评图书 ID
 * @property rating 评分（1-5 星）
 * @property content 书评正文
 * @property pros 优点分析
 * @property cons 缺点/不足之处
 * @property suitableFor 适合阅读人群
 * @property createdAt 创建时间
 */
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

/**
 * 图书评分统计数据
 *
 * @property count 评价总数
 * @property avgRating 平均评分
 */
data class ReviewStats(
    val count: Int,
    val avgRating: Double
)

/**
 * 创建书评请求体
 *
 * @property userId 评论者用户 ID
 * @property bookId 图书 ID
 * @property rating 评分（1-5）
 * @property content 书评正文
 * @property pros 优点
 * @property cons 缺点
 * @property suitableFor 适合人群
 */
data class ReviewCreateRequest(
    val userId: Long,
    val bookId: Long,
    val rating: Int,
    val content: String?,
    val pros: String?,
    val cons: String?,
    val suitableFor: String?
)

// =============================================================================
// 每日阅读数据模型
// =============================================================================

/**
 * 每日阅读条目
 *
 * 用于阅读热力图和统计图表的日维度数据。
 *
 * @property date 日期字符串（如 "2024-01-15"）
 * @property minutes 当日阅读总时长（分钟）
 */
data class DailyReadingItem(
    val date: String,
    val minutes: Int
)

// =============================================================================
// 共读（Buddy Read）相关数据模型
// =============================================================================

/**
 * 共读关系传输对象
 *
 * @property id 共读关系 ID
 * @property bookId 共读图书 ID
 * @property bookTitle 书名
 * @property user1Id 发起方用户 ID
 * @property user1Name 发起方昵称
 * @property user2Id 接受方用户 ID
 * @property user2Name 接受方昵称
 * @property status 状态："pending"（等待确认）、"accepted"（已接受）、"declined"（已拒绝）
 * @property createdAt 创建时间
 */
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

/**
 * 共读邀请请求体
 *
 * @property bookId 共读图书 ID
 * @property bookTitle 书名
 * @property userId 发起方用户 ID
 * @property targetUserId 邀请对象用户 ID
 */
data class BuddyRequest(
    val bookId: Long,
    val bookTitle: String?,
    val userId: Long,
    val targetUserId: Long
)

/**
 * 共读伙伴进度传输对象
 *
 * @property partnerId 伙伴用户 ID
 * @property username 伙伴昵称
 * @property progress 阅读进度百分比
 * @property currentPage 当前页码
 */
data class BuddyProgressDto(
    val partnerId: Long,
    val username: String,
    val progress: Int,
    val currentPage: Int
)

// =============================================================================
// AI 聊天历史数据模型
// =============================================================================

/**
 * AI 聊天历史会话传输对象
 *
 * @property id 会话数据库主键
 * @property sessionId 会话唯一标识（UUID 字符串）
 * @property title 会话标题（通常由 AI 根据首条消息自动生成）
 * @property messages 消息 JSON 字符串（整个会话的完整消息列表序列化）
 * @property createdAt 会话创建时间
 * @property updatedAt 最后更新时间
 */
data class AiChatHistoryDto(
    val id: Long,
    val sessionId: String,
    val title: String?,
    val messages: String,
    val createdAt: String,
    val updatedAt: String
)

/**
 * 保存 AI 聊天历史请求体
 *
 * @property userId 用户 ID
 * @property sessionId 会话标识
 * @property title 会话标题
 * @property messages 消息 JSON
 */
data class SaveChatHistoryRequest(
    val userId: Long,
    val sessionId: String,
    val title: String?,
    val messages: String
)

// =============================================================================
// 搜索结果数据模型
// =============================================================================

/**
 * 帖子搜索结果
 *
 * @property items 搜索到的帖子列表
 * @property total 匹配总数
 * @property hasNext 是否有下一页
 */
data class SearchPostsResult(
    val items: List<com.bookmate.app.data.model.PostDto>,
    val total: Long,
    val hasNext: Boolean
)

/**
 * 全站搜索结果（同时包含帖子和用户）
 *
 * @property posts 帖子搜索结果
 * @property users 用户搜索结果
 */
data class SearchAllResult(
    val posts: SearchPostsResult?,
    val users: List<UserDto>?
)
