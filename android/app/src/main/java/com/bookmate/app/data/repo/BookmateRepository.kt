/**
 * BookMate 数据仓库层
 *
 * 这是应用的**核心数据访问层**，遵循 Repository 模式。
 * 所有数据访问（API 调用、SSE 流、离线同步等）都通过此类统一管理，
 * ViewModel 不直接调用 ApiService，而是通过 Repository 获取数据。
 *
 * 设计理念：
 * - **统一错误处理**：所有 API 调用使用 runCatching 包裹，错误通过 Log 记录后返回 null/empty
 * - **安全 API 调用辅助**：[safeApiCall] 处理业务层面的 success 判断
 * - **双通道支持**：普通 HTTP 请求 + SSE 流式请求（chatStream、streamNotifications）
 * - **离线进度同步**：[syncOfflineProgress] 支持弱网环境下的本地进度暂存与恢复
 *
 * 所有公开方法均为 suspend 函数，在 ViewModel 的 viewModelScope 中调用。
 * 数据获取失败时返回安全的默认值（null、false、emptyList()），不会抛出异常。
 */
package com.bookmate.app.data.repo

import com.bookmate.app.data.model.*
import com.bookmate.app.data.remote.ApiClient
import com.bookmate.app.data.remote.BookmarkNoteRequest
import com.bookmate.app.data.remote.ChangePasswordRequest
import com.bookmate.app.data.remote.CommentRequest
import com.bookmate.app.data.remote.CreateBookGroupRequest
import com.bookmate.app.data.remote.CreateChallengeRequest
import com.bookmate.app.data.remote.UpdateProfileRequest
import com.bookmate.app.data.remote.ReviewDto
import com.bookmate.app.data.remote.ReviewStats
import com.bookmate.app.data.remote.ReviewCreateRequest
import com.bookmate.app.data.remote.DailyReadingItem
import com.bookmate.app.data.remote.BuddyReadDto
import com.bookmate.app.data.remote.BuddyRequest
import com.bookmate.app.data.remote.BuddyProgressDto
import okhttp3.MediaType.Companion.toMediaType
import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import java.lang.StringBuilder
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


class BookmateRepository {
    companion object {
        private const val TAG = "BookmateRepo"
    }

    /**
     * 流式请求专用 OkHttp 客户端
     *
     * 与 ApiClient 中的客户端区别在于 readTimeout 设为 600 秒，
     * 这是因为流式请求（SSE/长连接）需要长时间保持连接以接收分块数据。
     */
    private val streamClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(600, TimeUnit.SECONDS) // 流式响应需要长读取超时
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * 安全 API 调用辅助函数
     *
     * 对 ApiService 返回的 [ApiResponse] 进行业务层面的判断：
     * 仅当 success 为 true 时才返回 data，否则返回 null 并记录警告日志。
     * 网络异常仍由外层的 runCatching 捕获。
     *
     * @param call 一个返回 ApiResponse<T> 的挂起函数
     * @return 成功时的业务数据，或 null（业务拒绝或网络失败）
     */
    private suspend fun <T> safeApiCall(call: suspend () -> ApiResponse<T>): T? {
        val response = call()
        if (!response.success) {
            Log.w(TAG, "API rejected: ${response.message}")
        }
        return if (response.success) response.data else null
    }

    // =========================================================================
    // 认证模块
    // =========================================================================

    /**
     * 用户登录
     * @return 登录成功返回用户信息（含 token），失败返回 null
     */
    suspend fun login(account: String, password: String): UserDto? {
        return runCatching { ApiClient.api.login(LoginRequest(account, password)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /**
     * 用户注册
     * @return Pair<UserDto?, String?> 注册成功返回 (用户信息, null)，失败返回 (null, 错误信息)
     */
    suspend fun register(username: String, account: String, password: String): Pair<UserDto?, String?> {
        return runCatching {
            val response = ApiClient.api.register(RegisterRequest(username, account, password))
            if (response.success) {
                Pair(response.data, null)
            } else {
                Pair(null, response.message)
            }
        }.getOrElse { e ->
            Pair(null, "网络错误: ${e.message}")
        }
    }

    /** 找回/重置密码 */
    suspend fun forgotPassword(username: String, account: String, newPassword: String): Boolean {
        return runCatching { ApiClient.api.forgotPassword(ForgotPasswordRequest(username, account, newPassword)).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // =========================================================================
    // 图书模块
    // =========================================================================

    /** 获取全部图书列表 */
    suspend fun getBooks(): List<BookDto> {
        return runCatching { ApiClient.api.getBooks().data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 搜索图书，支持关键词、分类过滤和分页 */
    suspend fun searchBooks(keyword: String, category: String? = null, page: Int = 0, size: Int = 10): BookPageDto? {
        return runCatching { safeApiCall { ApiClient.api.searchBooks(keyword, category, page, size) } }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 获取图书全文内容 */
    suspend fun getBookContent(bookId: Long): List<String> {
        return runCatching { safeApiCall { ApiClient.api.getBookContent(bookId) } ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    // =========================================================================
    // 书架模块
    // =========================================================================

    /** 获取用户书架 */
    suspend fun getBookshelf(userId: Long): List<BookshelfItemDto> {
        return runCatching { ApiClient.api.getBookshelf(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /**
     * 添加图书到书架
     *
     * 初始状态设为 "reading"（在读），progress 为 0，currentPage 为 1。
     */
    suspend fun addToBookshelf(userId: Long, book: BookDto): Boolean {
        val req = BookshelfItemDto(
            userId = userId,
            bookId = book.id,
            title = book.title,
            coverUrl = book.coverUrl,
            progress = 0,
            currentPage = 1,
            status = "reading"
        )
        return runCatching { ApiClient.api.addToBookshelf(userId, req).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 更新阅读进度 */
    suspend fun updateReadingProgress(userId: Long, bookId: Long, progress: Int, currentPage: Int): Boolean {
        return runCatching {
            ApiClient.api.updateBookshelfProgress(userId, bookId, ProgressUpdateRequest(progress, currentPage)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /**
     * 记录一次阅读会话
     *
     * 根据当前时间段自动判断 timePeriod：
     *   - 6:00-11:59 → morning（上午）
     *   - 12:00-17:59 → afternoon（下午）
     *   - 18:00-次日5:59 → evening（晚上）
     */
    suspend fun recordSession(userId: Long, bookId: Long, minutes: Int, pagesRead: Int): Boolean {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val timePeriod = when {
            hour in 6..11 -> "morning"
            hour in 12..17 -> "afternoon"
            else -> "evening"
        }
        return runCatching {
            ApiClient.api.recordSession(RecordSessionRequest(userId, bookId, minutes, pagesRead, timePeriod)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 触发成就检测（通常在阅读会话记录后调用） */
    suspend fun checkAchievements(userId: Long) {
        runCatching { ApiClient.api.checkAchievements(userId) }
    }

    /** 从书架移除图书 */
    suspend fun removeFromBookshelf(bookId: Long): Boolean {
        val response = ApiClient.api.removeFromBookshelf(bookId)
        if (!response.success) {
            Log.w(TAG, "removeFromBookshelf rejected: ${response.message}")
        }
        return response.success
    }

    // =========================================================================
    // 社区帖子模块
    // =========================================================================

    /** 获取全部帖子（不分页） */
    suspend fun getPosts(): List<PostDto> {
        return runCatching { ApiClient.api.getPosts().data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 分页获取帖子，支持排序模式 */
    suspend fun getPostsPage(page: Int = 0, size: Int = 10, mode: String = "latest"): PostPageDto? {
        return runCatching { ApiClient.api.getPostsPage(page, size, mode).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 分页获取关注用户的帖子（关注流） */
    suspend fun getFollowingPostsPage(userId: Long, page: Int = 0, size: Int = 10): PostPageDto? {
        return runCatching { ApiClient.api.getFollowingPostsPage(userId, page, size).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 获取指定用户的帖子 */
    suspend fun getUserPosts(userId: Long): List<PostDto> {
        return runCatching { ApiClient.api.getUserPosts(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 发布新帖子 */
    suspend fun createPost(content: String, userId: Long, bookId: Long? = null, authorName: String = "书友"): PostDto? {
        val req = CreatePostRequest(
            userId = userId,
            authorName = authorName,
            bookId = bookId,
            content = content
        )
        return runCatching { ApiClient.api.createPost(req).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 编辑帖子 */
    suspend fun updatePost(postId: Long, content: String): PostDto? {
        return runCatching { ApiClient.api.updatePost(postId, UpdatePostRequest(content)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 上传图片并返回图片 URL */
    suspend fun uploadImage(fileName: String, mimeType: String, base64Data: String): String? {
        return runCatching { ApiClient.api.uploadImage(UploadImageRequest(fileName, mimeType, base64Data)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 删除帖子 */
    suspend fun deletePost(postId: Long): Boolean {
        return runCatching { ApiClient.api.deletePost(postId).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 点赞帖子（返回完整响应体以便 UI 区分防重复状态） */
    suspend fun likePost(postId: Long, actionId: String? = null): ApiResponse<PostDto> {
        return runCatching { ApiClient.api.likePost(postId, actionId) }
            .onFailure { Log.e(TAG, "Like network error", it) }
            .getOrDefault(ApiResponse(false, null, "网络异常"))
    }

    /** 取消点赞 */
    suspend fun unlikePost(postId: Long, actionId: String? = null): ApiResponse<PostDto> {
        return runCatching { ApiClient.api.unlikePost(postId, actionId) }
            .onFailure { Log.e(TAG, "Unlike network error", it) }
            .getOrDefault(ApiResponse(false, null, "网络异常"))
    }

    /** 评论帖子 */
    suspend fun commentPost(
        postId: Long,
        content: String,
        userId: Long? = null,
        authorName: String? = null,
        actionId: String? = null
    ): PostDto? {
        return runCatching { ApiClient.api.commentPost(postId, CommentRequest(content, userId, authorName), actionId).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 获取帖子的平铺评论列表 */
    suspend fun getPostComments(postId: Long): List<CommentDto> {
        return runCatching { ApiClient.api.getPostComments(postId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 获取帖子的树状评论（带回复的嵌套结构） */
    suspend fun getPostCommentTree(postId: Long): List<CommentTreeDto> {
        return runCatching { ApiClient.api.getPostCommentTree(postId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 回复评论 */
    suspend fun replyComment(commentId: Long, content: String, userId: Long? = null, authorName: String? = null): CommentDto? {
        return runCatching {
            ApiClient.api.replyComment(
                commentId,
                com.bookmate.app.data.remote.ReplyCommentRequest(userId, authorName, content)
            ).data
        }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 点赞评论 */
    suspend fun likeComment(commentId: Long, userId: Long): CommentDto? {
        return runCatching { ApiClient.api.likeComment(commentId, userId).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 取消点赞评论 */
    suspend fun unlikeComment(commentId: Long, userId: Long): CommentDto? {
        return runCatching { ApiClient.api.unlikeComment(commentId, userId).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // ---- 帖子收藏 ----

    /** 收藏帖子（书签） */
    suspend fun bookmarkPost(postId: Long, userId: Long, actionId: String? = null): Boolean {
        return runCatching { ApiClient.api.bookmarkPost(postId, userId, actionId).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 取消收藏帖子 */
    suspend fun unbookmarkPost(postId: Long, userId: Long): Boolean {
        return runCatching { ApiClient.api.unbookmarkPost(postId, userId).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 获取当前用户已收藏的帖子 ID 列表（用于 UI 显示收藏状态） */
    suspend fun getBookmarkedPostIds(userId: Long): List<Long> {
        return runCatching { ApiClient.api.getBookmarkedPostIds(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(emptyList())
    }

    /** 分享帖子 */
    suspend fun sharePost(postId: Long, actionId: String? = null): Boolean {
        return runCatching { ApiClient.api.sharePost(postId, actionId).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 举报帖子 */
    suspend fun reportPost(postId: Long, reporterUserId: Long, reason: String): Boolean {
        return runCatching {
            ApiClient.api.reportPost(postId, ReportRequest(reporterUserId, reason)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // =========================================================================
    // 个人收藏与阅读历史模块
    // =========================================================================

    suspend fun getFavorites(userId: Long): List<FavoriteItemDto> {
        return runCatching { ApiClient.api.getFavorites(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun deleteFavorite(id: Long): Boolean {
        return runCatching { ApiClient.api.deleteFavorite(id).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun updateFavorite(id: Long, title: String, note: String): FavoriteItemDto? {
        return runCatching { ApiClient.api.updateFavorite(id, UpdateFavoriteRequest(title, note)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun getHistory(userId: Long): List<ReadingHistoryDto> {
        return runCatching { ApiClient.api.getHistory(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun deleteHistory(id: Long): Boolean {
        return runCatching { ApiClient.api.deleteHistory(id).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun updateHistory(id: Long, title: String, progress: String): ReadingHistoryDto? {
        return runCatching { ApiClient.api.updateHistory(id, UpdateHistoryRequest(title, progress)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 获取单条帖子详情（按 ID） */
    suspend fun getPostById(postId: Long): PostDto? {
        return runCatching { ApiClient.api.getPostById(postId).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // =========================================================================
    // AI 聊天模块
    // =========================================================================

    /** 非流式 AI 聊天 */
    suspend fun chat(message: String, history: List<AiMessage>): String? {
        return runCatching { ApiClient.api.chat(AiChatRequest(message = message, history = history)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 获取 AI 生成的图书摘要 */
    suspend fun bookSummary(bookId: Long): String? {
        return runCatching { ApiClient.api.bookSummary(bookId).data }
            .onFailure { Log.e(TAG, "bookSummary error", it) }.getOrNull()
    }

    /** 获取 AI 生成的图书评论（可选风格） */
    suspend fun bookReview(bookId: Long, style: String = "文艺"): String? {
        return runCatching { ApiClient.api.bookReview(bookId, style).data }
            .onFailure { Log.e(TAG, "bookReview error", it) }.getOrNull()
    }

    /**
     * 流式 AI 聊天（SSE，Server-Sent Events）
     *
     * 使用独立的 streamClient 发送请求并逐行解析 SSE 响应。
     * 每收到一行 "data:xxx" 就通过 onDelta 回调将增量文本传递给 UI 层，
     * 实现打字机效果的逐字显示。
     *
     * @param message 用户输入的当前消息
     * @param history 历史对话消息列表
     * @param onDelta 每收到一个增量文本块时回调的 lambda
     * @return 合并后的完整响应文本，空文本返回 null
     */
    fun chatStream(message: String, history: List<AiMessage>, onDelta: (String) -> Unit): String? {
        // 手动构建 JSON 请求体（不使用 Retrofit，因 SSE 需要原始流处理）
        val json = JSONObject().apply {
            put("message", message)
            put("history", org.json.JSONArray().apply {
                history.forEach {
                    put(JSONObject().apply {
                        put("role", it.role)
                        put("content", it.content)
                    })
                }
            })
        }

        val base = com.bookmate.app.data.remote.ServerConfig.BASE_URL.trimEnd('/')
        val requestBuilder = Request.Builder()
            .url("$base/api/ai/chat/stream")
            .post(json.toString().toRequestBody("application/json".toMediaType()))
        // 手动附加认证头
        com.bookmate.app.data.remote.ApiClient.authToken?.let {
            requestBuilder.header("Authorization", "Bearer $it")
        }
        val request = requestBuilder.build()

        val sb = StringBuilder()
        return runCatching {
            streamClient.newCall(request).execute().use { resp ->
                val source = resp.body?.source() ?: return@runCatching null
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: continue
                    // SSE 格式：每行以 "data:" 开头，后面是增量文本
                    if (line.startsWith("data:")) {
                        val delta = line.removePrefix("data:").trim()
                        if (delta.isNotBlank() && delta != "[DONE]") {
                            sb.append(delta)
                            onDelta(delta) // 实时回调增量文本
                        }
                    }
                }
            }
            // 返回完整文本，空字符串视为失败
            sb.toString().ifBlank { null }
        }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // =========================================================================
    // 书签笔记模块
    // =========================================================================

    /** 创建书签或读书笔记 */
    suspend fun createBookmarkNote(
        userId: Long,
        bookId: Long,
        bookTitle: String?,
        content: String,
        note: String?,
        page: Int?,
        type: String
    ): BookmarkNoteDto? {
        return runCatching {
            ApiClient.api.createBookmarkNote(
                BookmarkNoteRequest(userId, bookId, bookTitle, content, note, page, type)
            ).data
        }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 获取用户的书签笔记列表，可按图书筛选 */
    suspend fun getBookmarkNotes(userId: Long, bookId: Long? = null): List<BookmarkNoteDto> {
        return runCatching {
            ApiClient.api.getBookmarkNotes(userId, bookId).data ?: emptyList()
        }.onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 删除书签笔记 */
    suspend fun deleteBookmarkNote(id: Long): Boolean {
        return runCatching { ApiClient.api.deleteBookmarkNote(id).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // =========================================================================
    // 通知模块
    // =========================================================================

    /** 获取用户通知列表 */
    suspend fun getNotifications(userId: Long): List<NotificationDto> {
        return runCatching { ApiClient.api.getNotifications(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /**
     * SSE 流式监听通知
     *
     * 通过 SSE 长连接实时接收通知推送（作为 WebSocket 的备选方案）。
     * 服务端发送 "event: notification" 事件时触发回调。
     *
     * @param userId 用户 ID
     * @param onMessage 收到通知事件时回调，UI 层在此刷新通知列表
     */
    suspend fun streamNotifications(userId: Long, onMessage: () -> Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                val base = com.bookmate.app.data.remote.ServerConfig.BASE_URL.trimEnd('/')
                val reqBuilder = Request.Builder().url("$base/api/notifications/stream?userId=$userId")
                com.bookmate.app.data.remote.ApiClient.authToken?.let {
                    reqBuilder.header("Authorization", "Bearer $it")
                }
                val req = reqBuilder.build()
                streamClient.newCall(req).execute().use { resp ->
                    val src = resp.body?.source() ?: return@use
                    while (!src.exhausted()) {
                        val line = src.readUtf8Line() ?: continue
                        if (line.startsWith("event: notification")) {
                            onMessage()
                        }
                    }
                }
            }
        }
    }

    /** 标记单条通知为已读 */
    suspend fun markNotificationRead(id: Long): Boolean {
        return runCatching { ApiClient.api.markNotificationRead(id).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 删除单条通知 */
    suspend fun deleteNotification(id: Long): Boolean {
        return runCatching { ApiClient.api.deleteNotification(id).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // =========================================================================
    // 用户资料模块
    // =========================================================================

    /** 获取用户公开资料 */
    suspend fun getUserProfile(userId: Long): UserDto? {
        return runCatching { ApiClient.api.getUserProfile(userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 更新用户个人资料 */
    suspend fun updateUserProfile(
        userId: Long,
        username: String? = null,
        avatarUrl: String? = null,
        bio: String? = null,
        tags: String? = null
    ): UserDto? {
        return runCatching {
            ApiClient.api.updateUserProfile(userId, UpdateProfileRequest(username, avatarUrl, bio, tags)).data
        }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 获取用户阅读统计数据 */
    suspend fun getReadingStats(userId: Long): ReadingStatsDto? {
        return runCatching { ApiClient.api.getReadingStats(userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 一键标记所有通知为已读 */
    suspend fun markAllNotificationsAsRead(userId: Long): Boolean {
        return runCatching {
            ApiClient.api.markAllNotificationsRead(userId).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 标记单条通知已读（alias） */
    suspend fun markNotificationAsRead(id: Long): Boolean {
        return markNotificationRead(id)
    }

    // =========================================================================
    // 关注模块
    // =========================================================================

    suspend fun followUser(userId: Long, targetUserId: Long): Boolean {
        return runCatching {
            ApiClient.api.followUser(userId, com.bookmate.app.data.remote.FollowRequest(targetUserId)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun unfollowUser(userId: Long, targetUserId: Long): Boolean {
        return runCatching {
            ApiClient.api.unfollowUser(userId, com.bookmate.app.data.remote.FollowRequest(targetUserId)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun getFollowing(userId: Long): List<UserDto> {
        return runCatching { ApiClient.api.getFollowing(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getFollowers(userId: Long): List<UserDto> {
        return runCatching { ApiClient.api.getFollowers(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getFollowingCount(userId: Long): Long {
        return runCatching { ApiClient.api.getFollowingCount(userId).data?.get("count") ?: 0L }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(0L)
    }

    suspend fun getFollowersCount(userId: Long): Long {
        return runCatching { ApiClient.api.getFollowersCount(userId).data?.get("count") ?: 0L }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(0L)
    }

    /** 检查关注状态 */
    suspend fun checkFollowing(userId: Long, targetUserId: Long): Boolean {
        return runCatching { ApiClient.api.checkFollowing(userId, targetUserId).data?.get("isFollowing") ?: false }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 获取关注推荐列表 */
    suspend fun getFollowRecommendations(userId: Long, limit: Int = 10): List<UserDto> {
        return runCatching { ApiClient.api.getFollowRecommendations(userId, limit).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 获取共同关注 */
    suspend fun getMutualFollowing(userId: Long, targetUserId: Long): List<UserDto> {
        return runCatching { ApiClient.api.getMutualFollowing(userId, targetUserId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 批量关注（新用户引导关注推荐用户） */
    suspend fun batchFollow(userId: Long, targetUserIds: List<Long>): Boolean {
        return runCatching {
            ApiClient.api.batchFollow(userId, com.bookmate.app.data.remote.BatchFollowRequest(targetUserIds)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // =========================================================================
    // 成就系统模块
    // =========================================================================

    /** 获取所有成就列表 */
    suspend fun getAchievements(userId: Long? = null): List<AchievementDto> {
        return runCatching { ApiClient.api.getAchievements(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 获取用户已解锁的成就 */
    suspend fun getUserAchievements(userId: Long): List<AchievementDto> {
        return runCatching { ApiClient.api.getUserAchievements(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    // =========================================================================
    // 排行榜模块
    // =========================================================================

    suspend fun getLeaderboard(limit: Int = 20, type: String? = null): List<LeaderboardEntryDto> {
        return runCatching { ApiClient.api.getLeaderboard(limit, type).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 获取当前用户在排行榜中的排名 */
    suspend fun getUserLeaderboardRank(userId: Long): LeaderboardEntryDto? {
        return runCatching { ApiClient.api.getUserLeaderboardRank(userId).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // =========================================================================
    // 读书小组模块
    // =========================================================================

    suspend fun getBookGroups(): List<BookGroupDto> {
        return runCatching { ApiClient.api.getBookGroups().data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun joinBookGroup(id: Long, userId: Long): Boolean {
        return try {
            val response = ApiClient.api.joinBookGroup(id, userId)
            response.success
        } catch (e: Exception) {
            Log.e(TAG, "joinBookGroup error", e)
            false
        }
    }

    suspend fun leaveBookGroup(id: Long, userId: Long): Boolean {
        return try {
            val response = ApiClient.api.leaveBookGroup(id, userId)
            response.success
        } catch (e: Exception) {
            Log.e(TAG, "leaveBookGroup error", e)
            false
        }
    }

    /** 获取用户已加入的小组 ID 列表（用于 UI 显示加入状态） */
    suspend fun getJoinedGroupIds(userId: Long): List<Long> {
        return runCatching { ApiClient.api.getJoinedGroupIds(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "getJoinedGroupIds error", it) }.getOrDefault(emptyList())
    }

    suspend fun getGroupPosts(groupId: Long): List<com.bookmate.app.data.model.GroupPostDto> {
        return runCatching { ApiClient.api.getGroupPosts(groupId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun createGroupPost(groupId: Long, userId: Long, content: String): com.bookmate.app.data.model.GroupPostDto? {
        return runCatching {
            ApiClient.api.createGroupPost(groupId, com.bookmate.app.data.model.GroupPostRequest(userId, content)).data
        }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun deleteGroupPost(groupId: Long, postId: Long, userId: Long): Boolean {
        return runCatching { ApiClient.api.deleteGroupPost(groupId, postId, userId).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // =========================================================================
    // 阅读挑战模块
    // =========================================================================

    /** 获取阅读挑战列表，传入 userId 可获取用户参与状态 */
    suspend fun getReadingChallenges(userId: Long? = null): List<ReadingChallengeDto> {
        return runCatching { ApiClient.api.getReadingChallenges(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 加入阅读挑战，返回更新后的挑战信息或错误提示 */
    suspend fun joinChallenge(challengeId: Long, userId: Long): Pair<ReadingChallengeDto?, String?> {
        return try {
            val response = ApiClient.api.joinChallenge(challengeId, userId)
            if (response.success) Pair(response.data, response.message)
            else Pair(null, response.message)
        } catch (e: Exception) {
            Log.e(TAG, "joinChallenge error", e)
            Pair(null, e.message ?: "网络错误")
        }
    }

    // =========================================================================
    // 推荐模块
    // =========================================================================

    /** 获取图书推荐 */
    suspend fun getRecommendations(type: String = "hot", bookId: Long? = null, limit: Int = 10): List<BookDto> {
        return runCatching { ApiClient.api.getRecommendations(type, bookId, limit).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    // =========================================================================
    // 修改密码
    // =========================================================================

    suspend fun changePassword(account: String, oldPassword: String, newPassword: String): Boolean {
        return runCatching {
            ApiClient.api.changePassword(ChangePasswordRequest(account, oldPassword, newPassword)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // =========================================================================
    // 创建挑战/小组
    // =========================================================================

    suspend fun createChallenge(request: CreateChallengeRequest): ReadingChallengeDto? {
        return runCatching { ApiClient.api.createChallenge(request).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun createBookGroup(request: CreateBookGroupRequest): BookGroupDto? {
        return runCatching { ApiClient.api.createBookGroup(request).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // =========================================================================
    // AI 书架总结与聊天历史
    // =========================================================================

    /** 获取基于用户书架的 AI 个性化阅读总结 */
    suspend fun getShelfSummary(userId: Long): String? {
        return runCatching { ApiClient.api.getShelfSummary(userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun getChatHistory(userId: Long): List<com.bookmate.app.data.remote.AiChatHistoryDto> {
        return runCatching { ApiClient.api.getChatHistory(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getChatSession(sessionId: String, userId: Long): com.bookmate.app.data.remote.AiChatHistoryDto? {
        return runCatching { ApiClient.api.getChatSession(sessionId, userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun saveChatHistory(request: com.bookmate.app.data.remote.SaveChatHistoryRequest): com.bookmate.app.data.remote.AiChatHistoryDto? {
        return runCatching { ApiClient.api.saveChatHistory(request).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun deleteChatHistory(sessionId: String, userId: Long): Boolean {
        return runCatching { ApiClient.api.deleteChatHistory(sessionId, userId).success }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // =========================================================================
    // 书评模块
    // =========================================================================

    suspend fun getBookReviews(bookId: Long): List<ReviewDto> {
        return runCatching { ApiClient.api.getBookReviews(bookId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getBookReviewStats(bookId: Long): ReviewStats? {
        return runCatching { ApiClient.api.getBookReviewStats(bookId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun createReview(request: ReviewCreateRequest): ReviewDto? {
        return runCatching { ApiClient.api.createReview(request).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun deleteReview(id: Long, userId: Long): Boolean {
        return runCatching { ApiClient.api.deleteReview(id, userId).success }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // =========================================================================
    // 每日阅读统计
    // =========================================================================

    /**
     * 每日阅读统计数据结构
     *
     * 聚合了三类日维度数据：
     *   - daily：每日阅读时长列表（用于热力图）
     *   - categories：按图书分类的阅读时长分布
     *   - timePeriods：按时段的阅读时长分布（上午/下午/晚上）
     */
    data class DailyStatsData(
        val daily: List<DailyReadingItem> = emptyList(),
        val categories: List<DailyReadingItem> = emptyList(),
        val timePeriods: List<DailyReadingItem> = emptyList()
    )

    /** 获取用户每日阅读统计数据，按 daily/categories/timePeriods 拆分 */
    suspend fun getDailyReadingStats(userId: Long): DailyStatsData {
        return runCatching {
            val map = ApiClient.api.getDailyReadingStats(userId).data ?: emptyMap()
            DailyStatsData(
                daily = map["daily"] ?: emptyList(),
                categories = map["categories"] ?: emptyList(),
                timePeriods = map["timePeriods"] ?: emptyList()
            )
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(DailyStatsData())
    }

    // =========================================================================
    // 共读（Buddy Read）模块
    // =========================================================================

    suspend fun getMyBuddies(userId: Long): List<BuddyReadDto> {
        return runCatching { ApiClient.api.getMyBuddies(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 获取待处理的共读请求 */
    suspend fun getPendingBuddyRequests(userId: Long): List<BuddyReadDto> {
        return runCatching { ApiClient.api.getPendingBuddyRequests(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 发起共读邀请 */
    suspend fun requestBuddy(request: BuddyRequest): BuddyReadDto? {
        return runCatching { ApiClient.api.requestBuddy(request).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 接受共读邀请 */
    suspend fun acceptBuddy(id: Long, userId: Long): BuddyReadDto? {
        return runCatching { ApiClient.api.acceptBuddy(id, userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    /** 拒绝共读邀请 */
    suspend fun declineBuddy(id: Long, userId: Long): Boolean {
        return runCatching { ApiClient.api.declineBuddy(id, userId).success }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    /** 获取共读伙伴的阅读进度 */
    suspend fun getPartnerProgress(bookId: Long, userId: Long): BuddyProgressDto? {
        return runCatching { ApiClient.api.getPartnerProgress(bookId, userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // =========================================================================
    // 搜索模块
    // =========================================================================

    suspend fun searchPosts(keyword: String, page: Int = 0, size: Int = 10): com.bookmate.app.data.remote.SearchPostsResult? {
        return runCatching { ApiClient.api.searchPosts(keyword, page, size).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun searchUsers(keyword: String, page: Int = 0, size: Int = 10): List<UserDto> {
        return runCatching { ApiClient.api.searchUsers(keyword, page, size).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    /** 全站搜索（同时返回帖子和用户） */
    suspend fun searchAll(keyword: String, page: Int = 0, size: Int = 10): com.bookmate.app.data.remote.SearchAllResult? {
        return runCatching { ApiClient.api.searchAll(keyword, page, size).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // =========================================================================
    // 离线进度同步
    // =========================================================================

    /**
     * 将本地暂存的阅读进度同步到服务器
     *
     * 场景：弱网环境下用户阅读时进度仅保存在本地 SharedPreferences，
     * 网络恢复后调用此方法批量上传。任一同步失败仅记录警告，不影响其他同步。
     *
     * @param userId 用户 ID
     * @param progressMap 本地进度映射，key=bookId，value=Triple(progress, currentPage, updatedAt)
     * @return 是否全部同步成功
     */
    suspend fun syncOfflineProgress(userId: Long, progressMap: Map<Long, Triple<Int, Int, Long>>): Boolean {
        if (progressMap.isEmpty()) return true
        var allOk = true
        progressMap.forEach { (bookId, triple) ->
            val (progress, currentPage, _) = triple
            val response = runCatching {
                ApiClient.api.updateBookshelfProgress(userId, bookId, ProgressUpdateRequest(progress, currentPage))
            }.getOrNull()
            if (response == null || !response.success) {
                Log.w(TAG, "Sync progress failed for book $bookId")
                allOk = false
            }
        }
        return allOk
    }

    // =========================================================================
    // 管理员模块
    // =========================================================================

    suspend fun getAdminStats(userId: Long): Map<String, Any>? {
        return runCatching { ApiClient.api.getAdminStats(userId).data }.onFailure { Log.e(TAG, "Admin stats error", it) }.getOrNull()
    }

    suspend fun getAdminReports(userId: Long, status: String = "pending"): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getAdminReports(userId, status).data ?: emptyList() }.onFailure { Log.e(TAG, "Admin reports error", it) }.getOrElse { emptyList() }
    }

    suspend fun resolveReport(id: Long, userId: Long, action: String = "resolved"): Boolean {
        return runCatching { ApiClient.api.resolveReport(id, userId, action).success }.onFailure { Log.e(TAG, "Admin resolve error", it) }.getOrDefault(false)
    }

    suspend fun getAdminUsers(userId: Long): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getAdminUsers(userId).data ?: emptyList() }.onFailure { Log.e(TAG, "Admin users error", it) }.getOrElse { emptyList() }
    }

    suspend fun setUserRole(id: Long, adminUserId: Long, role: String): Boolean {
        return runCatching { ApiClient.api.setUserRole(id, adminUserId, role).success }.onFailure { Log.e(TAG, "Admin role error", it) }.getOrDefault(false)
    }

    suspend fun deleteUserAdmin(id: Long, adminUserId: Long): Boolean {
        return runCatching { ApiClient.api.deleteUserAdmin(id, adminUserId).success }.onFailure { Log.e(TAG, "Admin delete user error", it) }.getOrDefault(false)
    }

    suspend fun deletePostAdmin(id: Long, userId: Long): Boolean {
        return runCatching { ApiClient.api.deletePostAdmin(id, userId).success }.onFailure { Log.e(TAG, "Admin delete post error", it) }.getOrDefault(false)
    }

    suspend fun getAdminPosts(userId: Long, page: Int = 0): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getAdminPosts(userId, page).data ?: emptyList() }.onFailure { Log.e(TAG, "Admin get posts error", it) }.getOrDefault(emptyList())
    }

    suspend fun getAdminComments(userId: Long, page: Int = 0): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getAdminComments(userId, page).data ?: emptyList() }.onFailure { Log.e(TAG, "Admin get comments error", it) }.getOrDefault(emptyList())
    }

    suspend fun deleteCommentAdmin(id: Long, userId: Long): Boolean {
        return runCatching { ApiClient.api.deleteCommentAdmin(id, userId).success }.onFailure { Log.e(TAG, "Admin delete comment error", it) }.getOrDefault(false)
    }

    suspend fun getAdminBooks(userId: Long, page: Int = 0): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getAdminBooks(userId, page).data ?: emptyList() }.onFailure { Log.e(TAG, "Admin get books error", it) }.getOrDefault(emptyList())
    }

    suspend fun deleteBookAdmin(id: Long, userId: Long): Boolean {
        return runCatching { ApiClient.api.deleteBookAdmin(id, userId).success }.onFailure { Log.e(TAG, "Admin delete book error", it) }.getOrDefault(false)
    }

    suspend fun addBookAdmin(userId: Long, body: Map<String, Any>): Map<String, Any>? {
        return runCatching { ApiClient.api.addBookAdmin(userId, body).data }.onFailure { Log.e(TAG, "Admin add book error", it) }.getOrNull()
    }

    suspend fun getSystemConfig(userId: Long): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getSystemConfig(userId).data ?: emptyList() }.onFailure { Log.e(TAG, "Admin get config error", it) }.getOrDefault(emptyList())
    }

    suspend fun updateSystemConfig(key: String, userId: Long, value: String): Map<String, Any>? {
        return runCatching { ApiClient.api.updateSystemConfig(key, userId, mapOf("configValue" to value)).data }.onFailure { Log.e(TAG, "Admin update config error", it) }.getOrNull()
    }

    // =========================================================================
    // 书籍对战模块
    // =========================================================================

    /** 获取当前进行中的书籍对战 */
    suspend fun getCurrentBattles(): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getCurrentBattles().data ?: emptyList() }.onFailure { Log.e(TAG, "Battle error", it) }.getOrDefault(emptyList())
    }

    /** 强制刷新书籍对战列表 */
    suspend fun refreshBattles(): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getCurrentBattles(refresh = true).data ?: emptyList() }.onFailure { Log.e(TAG, "Battle refresh error", it) }.getOrDefault(emptyList())
    }

    /** 为书籍对战的一方投票 */
    suspend fun voteBattle(battleId: Long, side: String): Map<String, Any>? {
        return runCatching { ApiClient.api.voteBattle(battleId, side).data }.onFailure { Log.e(TAG, "Vote error", it) }.getOrNull()
    }

    /** 查询用户在某场对战中的投票选择 */
    suspend fun getMyBattleVote(battleId: Long): Map<String, String>? {
        return runCatching { ApiClient.api.getMyBattleVote(battleId).data }.onFailure { Log.e(TAG, "MyVote error", it) }.getOrNull()
    }

    // =========================================================================
    // 私信模块
    // =========================================================================

    /** 获取用户的私信会话列表 */
    suspend fun getConversations(userId: Long): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getConversations(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "Conversations error", it) }.getOrElse { emptyList() }
    }

    /** 获取与指定用户的私信记录 */
    suspend fun getMessages(userId: Long, partnerId: Long): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getMessages(userId, partnerId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "Messages error", it) }.getOrElse { emptyList() }
    }

    /** 发送私信 */
    suspend fun sendMessage(senderId: Long, receiverId: Long, content: String): Map<String, Any>? {
        return runCatching {
            ApiClient.api.sendMessage(mapOf("senderId" to senderId, "receiverId" to receiverId, "content" to content)).data
        }.onFailure { Log.e(TAG, "Send msg error", it) }.getOrNull()
    }

    /** 标记与指定用户的私信为已读 */
    suspend fun markMessagesRead(userId: Long, partnerId: Long): Boolean {
        return runCatching { ApiClient.api.markMessagesRead(userId, partnerId).success }
            .onFailure { Log.e(TAG, "Mark read error", it) }.getOrDefault(false)
    }

    /** 获取未读私信总数（用于底部导航栏消息角标） */
    suspend fun getUnreadMessageCount(userId: Long): Long {
        return runCatching {
            (ApiClient.api.getUnreadMessageCount(userId).data?.get("count") as? Number)?.toLong() ?: 0L
        }.onFailure { Log.e(TAG, "Unread count error", it) }.getOrDefault(0L)
    }

    // =========================================================================
    // FCM 令牌注册
    // =========================================================================

    /**
     * 向服务端注册 FCM 推送令牌
     *
     * 服务端需要知道设备的 FCM 令牌才能通过 Firebase Admin SDK
     * 向此设备发送离线推送通知。注册后服务端将 userId 与 token 绑定。
     *
     * @param userId 当前用户 ID
     * @param token FCM 设备令牌
     * @return 是否注册成功
     */
    suspend fun registerFcmToken(userId: Long, token: String): Boolean {
        return runCatching {
            ApiClient.api.registerFcmToken(mapOf("userId" to userId.toString(), "token" to token)).success
        }.onFailure { Log.e(TAG, "FCM register error", it) }.getOrDefault(false)
    }
}
