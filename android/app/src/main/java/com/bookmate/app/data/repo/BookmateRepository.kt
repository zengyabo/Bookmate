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
    private val streamClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(600, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    // Helper: returns data on success, null on server rejection, throws on network error
    private suspend fun <T> safeApiCall(call: suspend () -> ApiResponse<T>): T? {
        val response = call()
        if (!response.success) {
            Log.w(TAG, "API rejected: ${response.message}")
        }
        return if (response.success) response.data else null
    }

    suspend fun login(account: String, password: String): UserDto? {
        return runCatching { ApiClient.api.login(LoginRequest(account, password)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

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

    suspend fun forgotPassword(username: String, account: String, newPassword: String): Boolean {
        return runCatching { ApiClient.api.forgotPassword(ForgotPasswordRequest(username, account, newPassword)).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun getBooks(): List<BookDto> {
        return runCatching { ApiClient.api.getBooks().data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun searchBooks(keyword: String, category: String? = null, page: Int = 0, size: Int = 10): BookPageDto? {
        return runCatching { safeApiCall { ApiClient.api.searchBooks(keyword, category, page, size) } }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun getBookshelf(userId: Long): List<BookshelfItemDto> {
        return runCatching { ApiClient.api.getBookshelf(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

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

    suspend fun updateReadingProgress(userId: Long, bookId: Long, progress: Int, currentPage: Int): Boolean {
        return runCatching {
            ApiClient.api.updateBookshelfProgress(userId, bookId, ProgressUpdateRequest(progress, currentPage)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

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

    suspend fun checkAchievements(userId: Long) {
        runCatching { ApiClient.api.checkAchievements(userId) }
    }

    suspend fun removeFromBookshelf(bookId: Long): Boolean {
        val response = ApiClient.api.removeFromBookshelf(bookId)
        if (!response.success) {
            Log.w(TAG, "removeFromBookshelf rejected: ${response.message}")
        }
        return response.success
    }

    suspend fun getPosts(): List<PostDto> {
        return runCatching { ApiClient.api.getPosts().data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getPostsPage(page: Int = 0, size: Int = 10, mode: String = "latest"): PostPageDto? {
        return runCatching { ApiClient.api.getPostsPage(page, size, mode).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun getFollowingPostsPage(userId: Long, page: Int = 0, size: Int = 10): PostPageDto? {
        return runCatching { ApiClient.api.getFollowingPostsPage(userId, page, size).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun getUserPosts(userId: Long): List<PostDto> {
        return runCatching { ApiClient.api.getUserPosts(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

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

    suspend fun getBookContent(bookId: Long): List<String> {
        return runCatching { safeApiCall { ApiClient.api.getBookContent(bookId) } ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun updatePost(postId: Long, content: String): PostDto? {
        return runCatching { ApiClient.api.updatePost(postId, UpdatePostRequest(content)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun uploadImage(fileName: String, mimeType: String, base64Data: String): String? {
        return runCatching { ApiClient.api.uploadImage(UploadImageRequest(fileName, mimeType, base64Data)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun deletePost(postId: Long): Boolean {
        return runCatching { ApiClient.api.deletePost(postId).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun likePost(postId: Long, actionId: String? = null): ApiResponse<PostDto> {
        return runCatching { ApiClient.api.likePost(postId, actionId) }
            .onFailure { Log.e(TAG, "Like network error", it) }
            .getOrDefault(ApiResponse(false, null, "网络异常"))
    }

    suspend fun unlikePost(postId: Long, actionId: String? = null): ApiResponse<PostDto> {
        return runCatching { ApiClient.api.unlikePost(postId, actionId) }
            .onFailure { Log.e(TAG, "Unlike network error", it) }
            .getOrDefault(ApiResponse(false, null, "网络异常"))
    }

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

    suspend fun getPostComments(postId: Long): List<CommentDto> {
        return runCatching { ApiClient.api.getPostComments(postId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getPostCommentTree(postId: Long): List<CommentTreeDto> {
        return runCatching { ApiClient.api.getPostCommentTree(postId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun replyComment(commentId: Long, content: String, userId: Long? = null, authorName: String? = null): CommentDto? {
        return runCatching {
            ApiClient.api.replyComment(
                commentId,
                com.bookmate.app.data.remote.ReplyCommentRequest(userId, authorName, content)
            ).data
        }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun likeComment(commentId: Long, userId: Long): CommentDto? {
        return runCatching { ApiClient.api.likeComment(commentId, userId).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun unlikeComment(commentId: Long, userId: Long): CommentDto? {
        return runCatching { ApiClient.api.unlikeComment(commentId, userId).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun bookmarkPost(postId: Long, userId: Long, actionId: String? = null): Boolean {
        return runCatching { ApiClient.api.bookmarkPost(postId, userId, actionId).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun unbookmarkPost(postId: Long, userId: Long): Boolean {
        return runCatching { ApiClient.api.unbookmarkPost(postId, userId).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun getBookmarkedPostIds(userId: Long): List<Long> {
        return runCatching { ApiClient.api.getBookmarkedPostIds(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(emptyList())
    }

    suspend fun sharePost(postId: Long, actionId: String? = null): Boolean {
        return runCatching { ApiClient.api.sharePost(postId, actionId).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun reportPost(postId: Long, reporterUserId: Long, reason: String): Boolean {
        return runCatching {
            ApiClient.api.reportPost(postId, ReportRequest(reporterUserId, reason)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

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

    suspend fun getPostById(postId: Long): PostDto? {
        return runCatching { ApiClient.api.getPostById(postId).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun chat(message: String, history: List<AiMessage>): String? {
        return runCatching { ApiClient.api.chat(AiChatRequest(message = message, history = history)).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun bookSummary(bookId: Long): String? {
        return runCatching { ApiClient.api.bookSummary(bookId).data }
            .onFailure { Log.e(TAG, "bookSummary error", it) }.getOrNull()
    }

    suspend fun bookReview(bookId: Long, style: String = "文艺"): String? {
        return runCatching { ApiClient.api.bookReview(bookId, style).data }
            .onFailure { Log.e(TAG, "bookReview error", it) }.getOrNull()
    }

    fun chatStream(message: String, history: List<AiMessage>, onDelta: (String) -> Unit): String? {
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
                    if (line.startsWith("data:")) {
                        val delta = line.removePrefix("data:").trim()
                        if (delta.isNotBlank() && delta != "[DONE]") {
                            sb.append(delta)
                            onDelta(delta)
                        }
                    }
                }
            }
            sb.toString().ifBlank { null }
        }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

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

    suspend fun getBookmarkNotes(userId: Long, bookId: Long? = null): List<BookmarkNoteDto> {
        return runCatching {
            ApiClient.api.getBookmarkNotes(userId, bookId).data ?: emptyList()
        }.onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun deleteBookmarkNote(id: Long): Boolean {
        return runCatching { ApiClient.api.deleteBookmarkNote(id).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun getNotifications(userId: Long): List<NotificationDto> {
        return runCatching { ApiClient.api.getNotifications(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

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

    suspend fun markNotificationRead(id: Long): Boolean {
        return runCatching { ApiClient.api.markNotificationRead(id).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun deleteNotification(id: Long): Boolean {
        return runCatching { ApiClient.api.deleteNotification(id).success }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun getUserProfile(userId: Long): UserDto? {
        return runCatching { ApiClient.api.getUserProfile(userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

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

    suspend fun getReadingStats(userId: Long): ReadingStatsDto? {
        return runCatching { ApiClient.api.getReadingStats(userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun markAllNotificationsAsRead(userId: Long): Boolean {
        return runCatching {
            ApiClient.api.markAllNotificationsRead(userId).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun markNotificationAsRead(id: Long): Boolean {
        return markNotificationRead(id)
    }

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

    suspend fun checkFollowing(userId: Long, targetUserId: Long): Boolean {
        return runCatching { ApiClient.api.checkFollowing(userId, targetUserId).data?.get("isFollowing") ?: false }
            .onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun getFollowRecommendations(userId: Long, limit: Int = 10): List<UserDto> {
        return runCatching { ApiClient.api.getFollowRecommendations(userId, limit).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getMutualFollowing(userId: Long, targetUserId: Long): List<UserDto> {
        return runCatching { ApiClient.api.getMutualFollowing(userId, targetUserId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun batchFollow(userId: Long, targetUserIds: List<Long>): Boolean {
        return runCatching {
            ApiClient.api.batchFollow(userId, com.bookmate.app.data.remote.BatchFollowRequest(targetUserIds)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // ---- Achievements ----
    suspend fun getAchievements(userId: Long? = null): List<AchievementDto> {
        return runCatching { ApiClient.api.getAchievements(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getUserAchievements(userId: Long): List<AchievementDto> {
        return runCatching { ApiClient.api.getUserAchievements(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    // ---- Leaderboard ----
    suspend fun getLeaderboard(limit: Int = 20, type: String? = null): List<LeaderboardEntryDto> {
        return runCatching { ApiClient.api.getLeaderboard(limit, type).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getUserLeaderboardRank(userId: Long): LeaderboardEntryDto? {
        return runCatching { ApiClient.api.getUserLeaderboardRank(userId).data }
            .onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // ---- Book Groups ----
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

    // ---- Reading Challenges ----
    suspend fun getReadingChallenges(userId: Long? = null): List<ReadingChallengeDto> {
        return runCatching { ApiClient.api.getReadingChallenges(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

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

    // ---- Recommendation ----
    suspend fun getRecommendations(type: String = "hot", bookId: Long? = null, limit: Int = 10): List<BookDto> {
        return runCatching { ApiClient.api.getRecommendations(type, bookId, limit).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    // ---- Change Password ----
    suspend fun changePassword(account: String, oldPassword: String, newPassword: String): Boolean {
        return runCatching {
            ApiClient.api.changePassword(ChangePasswordRequest(account, oldPassword, newPassword)).success
        }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    // ---- Create Challenge ----
    suspend fun createChallenge(request: CreateChallengeRequest): ReadingChallengeDto? {
        return runCatching { ApiClient.api.createChallenge(request).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // ---- Create Book Group ----
    suspend fun createBookGroup(request: CreateBookGroupRequest): BookGroupDto? {
        return runCatching { ApiClient.api.createBookGroup(request).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // ---- AI Shelf Summary ----
    suspend fun getShelfSummary(userId: Long): String? {
        return runCatching { ApiClient.api.getShelfSummary(userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // ---- AI Chat History ----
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

    // ---- Reviews ----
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

    // ---- Daily Reading Stats ----
    data class DailyStatsData(
        val daily: List<DailyReadingItem> = emptyList(),
        val categories: List<DailyReadingItem> = emptyList(),
        val timePeriods: List<DailyReadingItem> = emptyList()
    )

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

    // ---- Buddy Read ----
    suspend fun getMyBuddies(userId: Long): List<BuddyReadDto> {
        return runCatching { ApiClient.api.getMyBuddies(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun getPendingBuddyRequests(userId: Long): List<BuddyReadDto> {
        return runCatching { ApiClient.api.getPendingBuddyRequests(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun requestBuddy(request: BuddyRequest): BuddyReadDto? {
        return runCatching { ApiClient.api.requestBuddy(request).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun acceptBuddy(id: Long, userId: Long): BuddyReadDto? {
        return runCatching { ApiClient.api.acceptBuddy(id, userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun declineBuddy(id: Long, userId: Long): Boolean {
        return runCatching { ApiClient.api.declineBuddy(id, userId).success }.onFailure { Log.e(TAG, "API error", it) }.getOrDefault(false)
    }

    suspend fun getPartnerProgress(bookId: Long, userId: Long): BuddyProgressDto? {
        return runCatching { ApiClient.api.getPartnerProgress(bookId, userId).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // ---- Search ----
    suspend fun searchPosts(keyword: String, page: Int = 0, size: Int = 10): com.bookmate.app.data.remote.SearchPostsResult? {
        return runCatching { ApiClient.api.searchPosts(keyword, page, size).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    suspend fun searchUsers(keyword: String, page: Int = 0, size: Int = 10): List<UserDto> {
        return runCatching { ApiClient.api.searchUsers(keyword, page, size).data ?: emptyList() }
            .onFailure { Log.e(TAG, "API error", it) }.getOrElse { emptyList() }
    }

    suspend fun searchAll(keyword: String, page: Int = 0, size: Int = 10): com.bookmate.app.data.remote.SearchAllResult? {
        return runCatching { ApiClient.api.searchAll(keyword, page, size).data }.onFailure { Log.e(TAG, "API error", it) }.getOrNull()
    }

    // Sync locally saved reading progress to server after reconnecting.
    // Returns true only when ALL entries synced successfully.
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

    // ---- Admin ----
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

    // ---- Book Battles ----
    suspend fun getCurrentBattles(): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getCurrentBattles().data ?: emptyList() }.onFailure { Log.e(TAG, "Battle error", it) }.getOrDefault(emptyList())
    }

    suspend fun refreshBattles(): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getCurrentBattles(refresh = true).data ?: emptyList() }.onFailure { Log.e(TAG, "Battle refresh error", it) }.getOrDefault(emptyList())
    }

    suspend fun voteBattle(battleId: Long, side: String): Map<String, Any>? {
        return runCatching { ApiClient.api.voteBattle(battleId, side).data }.onFailure { Log.e(TAG, "Vote error", it) }.getOrNull()
    }

    suspend fun getMyBattleVote(battleId: Long): Map<String, String>? {
        return runCatching { ApiClient.api.getMyBattleVote(battleId).data }.onFailure { Log.e(TAG, "MyVote error", it) }.getOrNull()
    }

    // ---- Messages ----
    suspend fun getConversations(userId: Long): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getConversations(userId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "Conversations error", it) }.getOrElse { emptyList() }
    }

    suspend fun getMessages(userId: Long, partnerId: Long): List<Map<String, Any>> {
        return runCatching { ApiClient.api.getMessages(userId, partnerId).data ?: emptyList() }
            .onFailure { Log.e(TAG, "Messages error", it) }.getOrElse { emptyList() }
    }

    suspend fun sendMessage(senderId: Long, receiverId: Long, content: String): Map<String, Any>? {
        return runCatching {
            ApiClient.api.sendMessage(mapOf("senderId" to senderId, "receiverId" to receiverId, "content" to content)).data
        }.onFailure { Log.e(TAG, "Send msg error", it) }.getOrNull()
    }

    suspend fun markMessagesRead(userId: Long, partnerId: Long): Boolean {
        return runCatching { ApiClient.api.markMessagesRead(userId, partnerId).success }
            .onFailure { Log.e(TAG, "Mark read error", it) }.getOrDefault(false)
    }

    suspend fun getUnreadMessageCount(userId: Long): Long {
        return runCatching {
            (ApiClient.api.getUnreadMessageCount(userId).data?.get("count") as? Number)?.toLong() ?: 0L
        }.onFailure { Log.e(TAG, "Unread count error", it) }.getOrDefault(0L)
    }

    // ---- FCM ----
    suspend fun registerFcmToken(userId: Long, token: String): Boolean {
        return runCatching {
            ApiClient.api.registerFcmToken(mapOf("userId" to userId.toString(), "token" to token)).success
        }.onFailure { Log.e(TAG, "FCM register error", it) }.getOrDefault(false)
    }
}
