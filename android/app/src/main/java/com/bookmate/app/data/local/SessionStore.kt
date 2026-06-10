/**
 * 本地持久化存储管理器
 *
 * 基于 Android SharedPreferences 的 key-value 本地存储，
 * 管理用户会话、应用偏好设置、AI 聊天记录、阅读进度等数据的本地持久化。
 *
 * 核心职责：
 * - **认证信息**：JWT 令牌、用户 ID、服务器地址的存储与清除
 * - **用户偏好**：暗黑模式、字体大小、行高、阅读主题等个性化设置
 * - **AI 聊天**：聊天消息的本地暂存、会话列表管理、会话内消息的持久化
 * - **阅读进度**：离线环境下的本地进度缓存，支持后续同步到服务器
 * - **搜索历史**：用户搜索关键词的本地记录
 * - **AI 推荐缓存**：带 1 小时 TTL 的推荐内容缓存，减少重复 API 调用
 *
 * 每个 ViewModel 或 Service 应创建自己的 SessionStore 实例，
 * 传入 Application Context（避免 Activity Context 导致的泄漏）。
 */
package com.bookmate.app.data.local

import android.content.Context
import com.bookmate.app.data.model.AiChatUi
import com.bookmate.app.ui.screens.AiSessionUi
import org.json.JSONArray
import org.json.JSONObject

class SessionStore(context: Context) {
    /** SharedPreferences 实例，使用 "bookmate_session" 文件名 */
    private val prefs = context.getSharedPreferences("bookmate_session", Context.MODE_PRIVATE)

    // =========================================================================
    // FCM 推送令牌
    // =========================================================================

    /** 保存 FCM 推送令牌（未登录状态暂存，登录后补注册） */
    fun saveFcmToken(token: String) {
        prefs.edit().putString("fcm_token", token).apply()
    }

    /** 获取暂存的 FCM 令牌 */
    fun getFcmToken(): String? = prefs.getString("fcm_token", null)

    // =========================================================================
    // 字体设置
    // =========================================================================

    /** 保存是否使用英文衬线字体（literata/bookerly） */
    fun saveUseEnglishFont(useEnglish: Boolean) {
        prefs.edit().putBoolean("use_english_font", useEnglish).apply()
    }

    /** 获取是否使用英文衬线字体，默认 false（使用系统默认中文字体） */
    fun isUsingEnglishFont(): Boolean = prefs.getBoolean("use_english_font", false)

    /** 保存全局字体缩放比例 */
    fun saveFontScale(scale: Float) {
        prefs.edit().putFloat("font_scale", scale).apply()
    }

    /** 获取全局字体缩放比例，默认 1.0（不缩放） */
    fun getFontScale(): Float = prefs.getFloat("font_scale", 1.0f)

    // =========================================================================
    // AI 悬浮球位置
    // =========================================================================

    /** 保存 AI 助手悬浮球（FAB）在屏幕上的位置偏移 */
    fun saveAiFabOffset(x: Float, y: Float) {
        prefs.edit().putFloat("ai_fab_x", x).putFloat("ai_fab_y", y).apply()
    }

    fun getAiFabOffsetX(): Float = prefs.getFloat("ai_fab_x", 0f)
    fun getAiFabOffsetY(): Float = prefs.getFloat("ai_fab_y", 0f)

    // =========================================================================
    // 认证令牌与用户身份
    // =========================================================================

    /**
     * 保存 JWT 认证令牌
     *
     * 使用 commit() 而非 apply()，确保在登录流程中令牌即时写入磁盘，
     * 避免后续立即发起的 API 请求因令牌未持久化导致认证失败。
     */
    fun saveToken(token: String) {
        prefs.edit().putString("token", token).commit()
    }

    /** 清除认证信息（退出登录时调用） */
    fun clearToken() {
        prefs.edit().remove("token").remove("user_id").commit()
    }

    /** 获取 JWT 认证令牌 */
    fun getToken(): String? = prefs.getString("token", null)

    /** 保存当前登录用户 ID */
    fun saveUserId(userId: Long) {
        prefs.edit().putLong("user_id", userId).apply()
    }

    /** 获取当前登录用户 ID，未登录返回 0 */
    fun getUserId(): Long = prefs.getLong("user_id", 0L)

    // =========================================================================
    // 服务器地址
    // =========================================================================

    /** 保存用户自定义的服务器地址（用于开发/测试环境切换） */
    fun saveServerAddress(address: String) {
        prefs.edit().putString("server_address", address).apply()
    }

    /** 获取自定义服务器地址 */
    fun getServerAddress(): String? = prefs.getString("server_address", null)

    // =========================================================================
    // 暗黑模式
    // =========================================================================

    /** 保存暗黑模式开关状态 */
    fun saveDarkMode(isDark: Boolean) {
        prefs.edit().putBoolean("dark_mode", isDark).apply()
    }

    /** 获取暗黑模式状态，默认 false（浅色模式） */
    fun isDarkMode(): Boolean = prefs.getBoolean("dark_mode", false)

    // =========================================================================
    // 搜索历史
    // =========================================================================

    /** 保存搜索历史关键词列表（序列化为 JSON 数组） */
    fun saveSearchHistory(history: List<String>) {
        val arr = JSONArray()
        history.forEach { arr.put(it) }
        prefs.edit().putString("search_history", arr.toString()).apply()
    }

    /** 获取搜索历史列表 */
    fun getSearchHistory(): List<String> {
        val raw = prefs.getString("search_history", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(emptyList())
    }

    /** 清空搜索历史 */
    fun clearSearchHistory() {
        prefs.edit().remove("search_history").apply()
    }

    // =========================================================================
    // AI 聊天消息
    // =========================================================================

    /** 保存当前 AI 聊天会话的消息列表 */
    fun saveAiMessages(messages: List<AiChatUi>) {
        val arr = JSONArray()
        messages.forEach {
            val obj = JSONObject()
            obj.put("role", it.role)
            obj.put("text", it.text)
            arr.put(obj)
        }
        prefs.edit().putString("ai_messages", arr.toString()).apply()
    }

    /** 获取已保存的 AI 聊天消息 */
    fun getAiMessages(): List<AiChatUi> {
        val raw = prefs.getString("ai_messages", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(AiChatUi(obj.optString("role", "assistant"), obj.optString("text", "")))
                }
            }
        }.getOrDefault(emptyList())
    }

    // =========================================================================
    // AI 聊天会话列表
    // =========================================================================

    /** 保存 AI 聊天会话列表（侧边栏历史记录） */
    fun saveAiMessageSessions(sessions: List<AiSessionUi>) {
        val arr = JSONArray()
        sessions.forEach {
            val obj = JSONObject()
            obj.put("id", it.id)
            obj.put("title", it.title)
            obj.put("lastMessage", it.lastMessage)
            obj.put("messageCount", it.messageCount)
            obj.put("updatedAt", it.updatedAt)
            arr.put(obj)
        }
        prefs.edit().putString("ai_sessions", arr.toString()).apply()
    }

    /** 获取已保存的 AI 聊天会话列表 */
    fun getAiMessageSessions(): List<AiSessionUi> {
        val raw = prefs.getString("ai_sessions", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        AiSessionUi(
                            obj.optLong("id", 0),
                            obj.optString("title", ""),
                            obj.optString("lastMessage", ""),
                            obj.optInt("messageCount", 0),
                            obj.optString("updatedAt", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * 保存指定 AI 聊天会话内的完整消息列表
     *
     * 底层使用一个 JSON 对象存储，key 为 sessionId 字符串，value 为该会话的消息数组。
     * 此数据结构避免了为每个会话创建单独的 key。
     */
    fun saveAiSessionMessages(sessionId: Long, messages: List<AiChatUi>) {
        val root = JSONObject(prefs.getString("ai_session_messages", "{}") ?: "{}")
        val arr = JSONArray()
        messages.forEach {
            val obj = JSONObject()
            obj.put("role", it.role)
            obj.put("text", it.text)
            arr.put(obj)
        }
        root.put(sessionId.toString(), arr)
        prefs.edit().putString("ai_session_messages", root.toString()).apply()
    }

    /** 获取指定 AI 聊天会话的消息列表 */
    fun getAiSessionMessages(sessionId: Long): List<AiChatUi> {
        val root = JSONObject(prefs.getString("ai_session_messages", "{}") ?: "{}")
        if (!root.has(sessionId.toString())) return emptyList()
        val arr = root.optJSONArray(sessionId.toString()) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(AiChatUi(obj.optString("role", "assistant"), obj.optString("text", "")))
            }
        }
    }

    /**
     * 插入或更新单个 AI 会话
     *
     * 如果会话已存在则更新，否则插入到列表顶部。
     * 最终按 id 降序排列（较大的 id = 较新的会话）。
     */
    fun upsertAiSession(session: AiSessionUi) {
        val list = getAiMessageSessions().toMutableList()
        val idx = list.indexOfFirst { it.id == session.id }
        if (idx >= 0) list[idx] = session else list.add(0, session)
        saveAiMessageSessions(list.sortedByDescending { it.id })
    }

    /** 删除指定 AI 聊天会话及其所有消息 */
    fun deleteAiSession(sessionId: Long) {
        val list = getAiMessageSessions().filterNot { it.id == sessionId }
        saveAiMessageSessions(list)

        // 同时删除该会话内的消息数据
        val root = JSONObject(prefs.getString("ai_session_messages", "{}") ?: "{}")
        root.remove(sessionId.toString())
        prefs.edit().putString("ai_session_messages", root.toString()).apply()
    }

    // =========================================================================
    // 本地阅读进度（离线缓存）
    // =========================================================================

    /**
     * 保存本地阅读进度
     *
     * 在弱网或无网络环境下，将阅读进度暂存在本地。
     * 网络恢复后通过 [BookmateRepository.syncOfflineProgress] 批量同步到服务器。
     *
     * 使用 commit() 确保数据即时写入，防止意外退出时丢失进度。
     */
    fun saveLocalReadingProgress(bookId: Long, progress: Int, currentPage: Int, updatedAt: Long = System.currentTimeMillis()) {
        val root = JSONObject(prefs.getString("local_reading_progress", "{}") ?: "{}")
        val item = JSONObject().apply {
            put("bookId", bookId)
            put("progress", progress)
            put("currentPage", currentPage)
            put("updatedAt", updatedAt)
        }
        root.put(bookId.toString(), item)
        prefs.edit().putString("local_reading_progress", root.toString()).commit()
    }

    /** 获取所有本地缓存的阅读进度（key=bookId, value=Triple(progress, currentPage, updatedAt)） */
    fun getLocalReadingProgressMap(): Map<Long, Triple<Int, Int, Long>> {
        val root = JSONObject(prefs.getString("local_reading_progress", "{}") ?: "{}")
        val result = mutableMapOf<Long, Triple<Int, Int, Long>>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val obj = root.optJSONObject(key) ?: continue
            result[key.toLongOrNull() ?: continue] = Triple(
                obj.optInt("progress", 0),
                obj.optInt("currentPage", 1),
                obj.optLong("updatedAt", 0L)
            )
        }
        return result
    }

    /** 清除所有本地缓存的阅读进度（同步完成后调用） */
    fun clearLocalReadingProgress() {
        prefs.edit().remove("local_reading_progress").apply()
    }

    // =========================================================================
    // 新手引导
    // =========================================================================

    /** 检查用户是否已完成新手引导 */
    fun hasSeenOnboarding(): Boolean = prefs.getBoolean("onboarding_seen", false)

    /** 标记新手引导已完成 */
    fun setOnboardingSeen() {
        prefs.edit().putBoolean("onboarding_seen", true).apply()
    }

    // =========================================================================
    // 用户状态缓存（点赞、关注）
    // =========================================================================

    /** 保存用户已点赞的帖子 ID 列表（本地缓存，减少 API 查询） */
    fun saveLikedPostIds(ids: List<Long>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString("liked_post_ids", arr.toString()).apply()
    }

    /** 获取本地缓存的已点赞帖子 ID */
    fun getLikedPostIds(): List<Long> {
        val raw = prefs.getString("liked_post_ids", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.getLong(i))
            }
        }.getOrDefault(emptyList())
    }

    /** 保存已关注的作者 ID 列表 */
    fun saveFollowedAuthorIds(ids: List<Long>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString("followed_author_ids", arr.toString()).apply()
    }

    /** 获取本地缓存的已关注作者 ID */
    fun getFollowedAuthorIds(): List<Long> {
        val raw = prefs.getString("followed_author_ids", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.getLong(i))
            }
        }.getOrDefault(emptyList())
    }

    // =========================================================================
    // 阅读器个性化设置
    // =========================================================================

    /** 保存阅读器字体大小（独立于全局字体缩放，仅影响阅读界面） */
    fun saveReaderFontSize(size: Float) {
        prefs.edit().putFloat("reader_font_size", size).apply()
    }

    /** 获取阅读器字体大小，默认 18sp */
    fun getReaderFontSize(): Float = prefs.getFloat("reader_font_size", 18f)

    /** 保存阅读器行高倍数 */
    fun saveReaderLineHeight(height: Float) {
        prefs.edit().putFloat("reader_line_height", height).apply()
    }

    /** 获取阅读器行高倍数，默认 1.9 */
    fun getReaderLineHeight(): Float = prefs.getFloat("reader_line_height", 1.9f)

    /** 保存阅读器主题索引（0=浅色, 1=深色, 2=护眼等） */
    fun saveReaderTheme(themeIndex: Int) {
        prefs.edit().putInt("reader_theme_index", themeIndex).apply()
    }

    /** 获取阅读器主题索引，默认 0 */
    fun getReaderThemeIndex(): Int = prefs.getInt("reader_theme_index", 0)

    // =========================================================================
    // 每日阅读目标
    // =========================================================================

    /** 保存每日阅读目标时长（分钟） */
    fun saveDailyGoalMinutes(minutes: Int) {
        prefs.edit().putInt("daily_goal_minutes", minutes).apply()
    }

    /** 获取每日阅读目标时长，默认 30 分钟 */
    fun getDailyGoalMinutes(): Int = prefs.getInt("daily_goal_minutes", 30)

    /** 保存今日阅读时长（按日期 key 隔离，避免跨日混淆） */
    fun saveTodayReadingMinutes(minutes: Int) {
        val today = java.time.LocalDate.now().toString()
        prefs.edit().putInt("reading_minutes_$today", minutes).apply()
    }

    /** 获取今日阅读时长 */
    fun getTodayReadingMinutes(): Int {
        val today = java.time.LocalDate.now().toString()
        return prefs.getInt("reading_minutes_$today", 0)
    }

    // =========================================================================
    // 本地阅读历史
    // =========================================================================

    /**
     * 添加一条本地阅读历史记录
     *
     * 每条记录包含书名、进度百分比、页码信息和时间戳。
     * 最多保存 100 条，超过时移除最早记录。
     */
    fun addReadingHistory(title: String, progress: Int, currentPage: Int, totalPages: Int) {
        val now = java.time.LocalDateTime.now().toString()
        val entry = org.json.JSONObject().apply {
            put("title", title)
            put("progress", "$progress%")
            put("page", "第${currentPage}/${totalPages}页")
            put("time", now)
        }
        val existing = getReadingHistoryJson()
        val arr = try {
            org.json.JSONArray(existing)
        } catch (_: Exception) {
            org.json.JSONArray()
        }
        arr.put(entry)
        // 限制最多 100 条历史记录
        while (arr.length() > 100) arr.remove(0)
        prefs.edit().putString("reading_history_local", arr.toString()).apply()
    }

    /** 获取本地阅读历史的 JSON 字符串 */
    fun getReadingHistoryJson(): String = prefs.getString("reading_history_local", "[]") ?: "[]"

    /** 删除指定索引的阅读历史记录 */
    fun deleteReadingHistoryItem(index: Int): Boolean {
        val json = getReadingHistoryJson()
        val arr = try { org.json.JSONArray(json) } catch (_: Exception) { org.json.JSONArray() }
        if (index < 0 || index >= arr.length()) return false
        val newArr = org.json.JSONArray()
        for (i in 0 until arr.length()) {
            if (i != index) newArr.put(arr.get(i))
        }
        prefs.edit().putString("reading_history_local", newArr.toString()).apply()
        return true
    }

    /** 清空所有本地阅读历史 */
    fun clearReadingHistory() {
        prefs.edit().remove("reading_history_local").apply()
    }

    // =========================================================================
    // AI 推荐缓存（带 1 小时 TTL）
    // =========================================================================

    /**
     * 获取 AI 推荐的缓存内容
     *
     * 缓存有效期 1 小时，过期自动清除并返回 null。
     * TTL 机制避免了频繁调用 AI 接口，同时保证推荐内容不会过于陈旧。
     *
     * @param type 推荐类型（0/1/2 对应不同推荐维度）
     * @return 缓存内容，过期或未缓存返回 null
     */
    fun getAiRecommendCache(type: Int): String? {
        val content = prefs.getString("ai_recommend_$type", null) ?: return null
        val cachedAt = prefs.getLong("ai_recommend_${type}_ts", 0L)
        if (System.currentTimeMillis() - cachedAt > 3600_000) {
            // 缓存已过期（超过1小时），自动清除
            prefs.edit().remove("ai_recommend_$type").remove("ai_recommend_${type}_ts").apply()
            return null
        }
        return content
    }

    /** 保存 AI 推荐缓存（记录当前时间戳） */
    fun saveAiRecommendCache(type: Int, content: String) {
        prefs.edit()
            .putString("ai_recommend_$type", content)
            .putLong("ai_recommend_${type}_ts", System.currentTimeMillis())
            .apply()
    }

    /** 清除所有 AI 推荐缓存 */
    fun clearAiRecommendCache() {
        val editor = prefs.edit()
        for (i in 0..2) {
            editor.remove("ai_recommend_$i")
            editor.remove("ai_recommend_${i}_ts")
        }
        editor.apply()
    }

    /** 清空所有 SessionStore 数据（退出登录或重置应用时使用） */
    fun clear() {
        prefs.edit().clear().apply()
    }
}
