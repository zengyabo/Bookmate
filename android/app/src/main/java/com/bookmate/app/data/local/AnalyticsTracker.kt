package com.bookmate.app.data.local

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AnalyticsTracker {
    private const val TAG = "Analytics"
    private const val MAX_EVENTS = 200
    private var appContext: Context? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun track(event: String, attrs: Map<String, Any?> = emptyMap()) {
        val payload = attrs.entries.joinToString(",") { "${it.key}=${it.value}" }
        Log.d(TAG, "event=$event;$payload")
        storeEvent(event, attrs)
    }

    private fun storeEvent(event: String, attrs: Map<String, Any?>) {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences("bookmate_analytics", Context.MODE_PRIVATE)
        val existing = prefs.getString("events", "[]") ?: "[]"
        val arr = runCatching { JSONArray(existing) }.getOrDefault(JSONArray())
        val obj = JSONObject().apply {
            put("event", event)
            put("time", dateFormat.format(Date()))
            put("attrs", JSONObject(attrs.mapValues { it.value?.toString() ?: "" }))
        }
        arr.put(obj)
        while (arr.length() > MAX_EVENTS) {
            arr.remove(0)
        }
        prefs.edit().putString("events", arr.toString()).apply()
    }

    fun getEvents(): List<JSONObject> {
        val ctx = appContext ?: return emptyList()
        val prefs = ctx.getSharedPreferences("bookmate_analytics", Context.MODE_PRIVATE)
        val existing = prefs.getString("events", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(existing)
            (0 until arr.length()).map { arr.getJSONObject(it) }
        }.getOrDefault(emptyList())
    }

    fun clearEvents() {
        appContext?.getSharedPreferences("bookmate_analytics", Context.MODE_PRIVATE)
            ?.edit()?.putString("events", "[]")?.apply()
    }

    fun search(keyword: String, resultCount: Int? = null) =
        track("search", mapOf("keyword" to keyword, "resultCount" to resultCount))

    fun read(bookId: Long?, action: String, progress: Int? = null, page: Int? = null) =
        track("read", mapOf("bookId" to bookId, "action" to action, "progress" to progress, "page" to page))

    fun ai(action: String, promptLength: Int? = null, success: Boolean? = null) =
        track("ai", mapOf("action" to action, "promptLength" to promptLength, "success" to success))

    fun post(action: String, postId: Long? = null, contentLength: Int? = null) =
        track("post", mapOf("action" to action, "postId" to postId, "contentLength" to contentLength))
}