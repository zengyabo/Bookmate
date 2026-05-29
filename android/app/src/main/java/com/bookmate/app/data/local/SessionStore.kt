package com.bookmate.app.data.local

import android.content.Context
import com.bookmate.app.data.model.AiChatUi
import com.bookmate.app.ui.screens.AiSessionUi
import org.json.JSONArray
import org.json.JSONObject

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("bookmate_session", Context.MODE_PRIVATE)

    fun saveFcmToken(token: String) {
        prefs.edit().putString("fcm_token", token).apply()
    }

    fun getFcmToken(): String? = prefs.getString("fcm_token", null)

    fun saveUseEnglishFont(useEnglish: Boolean) {
        prefs.edit().putBoolean("use_english_font", useEnglish).apply()
    }

    fun isUsingEnglishFont(): Boolean = prefs.getBoolean("use_english_font", false)

    fun saveFontScale(scale: Float) {
        prefs.edit().putFloat("font_scale", scale).apply()
    }

    fun getFontScale(): Float = prefs.getFloat("font_scale", 1.0f)

    fun saveAiFabOffset(x: Float, y: Float) {
        prefs.edit().putFloat("ai_fab_x", x).putFloat("ai_fab_y", y).apply()
    }

    fun getAiFabOffsetX(): Float = prefs.getFloat("ai_fab_x", 0f)

    fun getAiFabOffsetY(): Float = prefs.getFloat("ai_fab_y", 0f)

    fun saveToken(token: String) {
        prefs.edit().putString("token", token).commit()
    }

    fun clearToken() {
        prefs.edit().remove("token").remove("user_id").commit()
    }

    fun getToken(): String? = prefs.getString("token", null)

    fun saveUserId(userId: Long) {
        prefs.edit().putLong("user_id", userId).apply()
    }

    fun getUserId(): Long = prefs.getLong("user_id", 0L)

    fun saveServerAddress(address: String) {
        prefs.edit().putString("server_address", address).apply()
    }

    fun getServerAddress(): String? = prefs.getString("server_address", null)

    fun saveDarkMode(isDark: Boolean) {
        prefs.edit().putBoolean("dark_mode", isDark).apply()
    }

    fun isDarkMode(): Boolean = prefs.getBoolean("dark_mode", false)

    fun saveSearchHistory(history: List<String>) {
        val arr = JSONArray()
        history.forEach { arr.put(it) }
        prefs.edit().putString("search_history", arr.toString()).apply()
    }

    fun getSearchHistory(): List<String> {
        val raw = prefs.getString("search_history", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(emptyList())
    }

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

    fun upsertAiSession(session: AiSessionUi) {
        val list = getAiMessageSessions().toMutableList()
        val idx = list.indexOfFirst { it.id == session.id }
        if (idx >= 0) list[idx] = session else list.add(0, session)
        saveAiMessageSessions(list.sortedByDescending { it.id })
    }

    fun deleteAiSession(sessionId: Long) {
        val list = getAiMessageSessions().filterNot { it.id == sessionId }
        saveAiMessageSessions(list)

        val root = JSONObject(prefs.getString("ai_session_messages", "{}") ?: "{}")
        root.remove(sessionId.toString())
        prefs.edit().putString("ai_session_messages", root.toString()).apply()
    }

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

    fun clearLocalReadingProgress() {
        prefs.edit().remove("local_reading_progress").apply()
    }

    fun hasSeenOnboarding(): Boolean = prefs.getBoolean("onboarding_seen", false)

    fun setOnboardingSeen() {
        prefs.edit().putBoolean("onboarding_seen", true).apply()
    }

    fun saveLikedPostIds(ids: List<Long>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString("liked_post_ids", arr.toString()).apply()
    }

    fun getLikedPostIds(): List<Long> {
        val raw = prefs.getString("liked_post_ids", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.getLong(i))
            }
        }.getOrDefault(emptyList())
    }

    fun saveFollowedAuthorIds(ids: List<Long>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString("followed_author_ids", arr.toString()).apply()
    }

    fun getFollowedAuthorIds(): List<Long> {
        val raw = prefs.getString("followed_author_ids", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.getLong(i))
            }
        }.getOrDefault(emptyList())
    }

    fun clearSearchHistory() {
        prefs.edit().remove("search_history").apply()
    }

    // Daily reading goal
    fun saveReaderFontSize(size: Float) {
        prefs.edit().putFloat("reader_font_size", size).apply()
    }

    fun getReaderFontSize(): Float = prefs.getFloat("reader_font_size", 18f)

    fun saveReaderLineHeight(height: Float) {
        prefs.edit().putFloat("reader_line_height", height).apply()
    }

    fun getReaderLineHeight(): Float = prefs.getFloat("reader_line_height", 1.9f)

    fun saveReaderTheme(themeIndex: Int) {
        prefs.edit().putInt("reader_theme_index", themeIndex).apply()
    }

    fun getReaderThemeIndex(): Int = prefs.getInt("reader_theme_index", 0)

    fun saveDailyGoalMinutes(minutes: Int) {
        prefs.edit().putInt("daily_goal_minutes", minutes).apply()
    }

    fun getDailyGoalMinutes(): Int = prefs.getInt("daily_goal_minutes", 30)

    fun saveTodayReadingMinutes(minutes: Int) {
        val today = java.time.LocalDate.now().toString()
        prefs.edit().putInt("reading_minutes_$today", minutes).apply()
    }

    fun getTodayReadingMinutes(): Int {
        val today = java.time.LocalDate.now().toString()
        return prefs.getInt("reading_minutes_$today", 0)
    }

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
        while (arr.length() > 100) arr.remove(0)
        prefs.edit().putString("reading_history_local", arr.toString()).apply()
    }

    fun getReadingHistoryJson(): String = prefs.getString("reading_history_local", "[]") ?: "[]"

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

    fun clearReadingHistory() {
        prefs.edit().remove("reading_history_local").apply()
    }

    // AI recommendation cache (with 1-hour TTL)
    fun getAiRecommendCache(type: Int): String? {
        val content = prefs.getString("ai_recommend_$type", null) ?: return null
        val cachedAt = prefs.getLong("ai_recommend_${type}_ts", 0L)
        if (System.currentTimeMillis() - cachedAt > 3600_000) {
            // Cache expired
            prefs.edit().remove("ai_recommend_$type").remove("ai_recommend_${type}_ts").apply()
            return null
        }
        return content
    }

    fun saveAiRecommendCache(type: Int, content: String) {
        prefs.edit()
            .putString("ai_recommend_$type", content)
            .putLong("ai_recommend_${type}_ts", System.currentTimeMillis())
            .apply()
    }

    fun clearAiRecommendCache() {
        val editor = prefs.edit()
        for (i in 0..2) {
            editor.remove("ai_recommend_$i")
            editor.remove("ai_recommend_${i}_ts")
        }
        editor.apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
