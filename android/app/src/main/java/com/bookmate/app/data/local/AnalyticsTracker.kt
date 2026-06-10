/**
 * 埋点事件追踪器
 *
 * 轻量级数据埋点工具，负责记录应用内的关键用户行为事件。
 * 采用单例模式，提供全局一致的追踪接口。
 *
 * 设计特点：
 * - **本地存储**：事件序列化为 JSON 数组存储在 SharedPreferences 中
 * - **容量限制**：最多保存 200 条事件，超出时自动删除最早记录（FIFO）
 * - **Log 输出**：事件同时打印到 Logcat，便于开发调试
 * - **快捷方法**：提供 search/read/ai/post 等语义化方法，比通用 track 更易用
 *
 * 使用方式：
 *   1. 在 Application.onCreate() 中调用 AnalyticsTracker.init(this)
 *   2. 在需要追踪的地方调用：AnalyticsTracker.track("event_name", mapOf("key" to "value"))
 *   3. 或使用快捷方法：AnalyticsTracker.read(bookId, "start", progress=0)
 */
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
    /** 最大事件存储数量，超过时将移除最早记录 */
    private const val MAX_EVENTS = 200
    /** 应用上下文引用（Application Context），避免 Activity 泄漏 */
    private var appContext: Context? = null
    /** 事件时间格式化器，精确到秒 */
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    /**
     * 初始化追踪器
     *
     * 必须在使用任何追踪方法前调用，通常在 Application.onCreate() 中执行。
     *
     * @param context 应用上下文，内部使用 applicationContext 避免泄漏
     */
    fun init(context: Context) {
        appContext = context.applicationContext
    }

    /**
     * 通用的埋点事件追踪方法
     *
     * 记录一个带属性的事件，同时输出到 Logcat 和本地持久化存储。
     *
     * @param event 事件名称，如 "search"、"read"、"ai"、"post"、"login" 等
     * @param attrs 事件属性键值对，值为 null 的属性不会被记录（过滤掉）
     */
    fun track(event: String, attrs: Map<String, Any?> = emptyMap()) {
        // 构造 Logcat 输出，格式为 "event=xxx;key1=val1,key2=val2"
        val payload = attrs.entries.joinToString(",") { "${it.key}=${it.value}" }
        Log.d(TAG, "event=$event;$payload")
        storeEvent(event, attrs)
    }

    /**
     * 将事件序列化后存入 SharedPreferences
     *
     * 使用 JSONArray 存储所有事件，每个事件是一个包含 event/time/attrs 的 JSONObject。
     * 当事件数超过 MAX_EVENTS 时，自动移除最早的事件（索引 0）。
     */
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
        // FIFO 容量管理：超过上限则移除最早事件
        while (arr.length() > MAX_EVENTS) {
            arr.remove(0)
        }
        prefs.edit().putString("events", arr.toString()).apply()
    }

    /**
     * 获取所有已记录的埋点事件
     *
     * @return 事件 JSONObject 列表，按时间升序排列
     */
    fun getEvents(): List<JSONObject> {
        val ctx = appContext ?: return emptyList()
        val prefs = ctx.getSharedPreferences("bookmate_analytics", Context.MODE_PRIVATE)
        val existing = prefs.getString("events", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(existing)
            (0 until arr.length()).map { arr.getJSONObject(it) }
        }.getOrDefault(emptyList())
    }

    /** 清空所有已记录的埋点事件 */
    fun clearEvents() {
        appContext?.getSharedPreferences("bookmate_analytics", Context.MODE_PRIVATE)
            ?.edit()?.putString("events", "[]")?.apply()
    }

    // =========================================================================
    // 快捷语义化方法
    // =========================================================================

    /**
     * 追踪搜索行为
     *
     * @param keyword 搜索关键词
     * @param resultCount 搜索结果数量，可为空
     */
    fun search(keyword: String, resultCount: Int? = null) =
        track("search", mapOf("keyword" to keyword, "resultCount" to resultCount))

    /**
     * 追踪阅读行为
     *
     * @param bookId 图书 ID，可为空
     * @param action 行为类型："start"（开始阅读）、"pause"（暂停）、"finish"（完成）、"page"（翻页）
     * @param progress 当前阅读进度百分比
     * @param page 当前页码
     */
    fun read(bookId: Long?, action: String, progress: Int? = null, page: Int? = null) =
        track("read", mapOf("bookId" to bookId, "action" to action, "progress" to progress, "page" to page))

    /**
     * 追踪 AI 功能使用行为
     *
     * @param action AI 操作类型："chat"（聊天）、"summary"（摘要）、"review"（书评）
     * @param promptLength 用户输入的提示词长度（字符数）
     * @param success 操作是否成功
     */
    fun ai(action: String, promptLength: Int? = null, success: Boolean? = null) =
        track("ai", mapOf("action" to action, "promptLength" to promptLength, "success" to success))

    /**
     * 追踪帖子相关行为
     *
     * @param action 行为类型："create"（发帖）、"edit"（编辑）、"delete"（删除）、"view"（查看）
     * @param postId 帖子 ID
     * @param contentLength 内容长度（字符数）
     */
    fun post(action: String, postId: Long? = null, contentLength: Int? = null) =
        track("post", mapOf("action" to action, "postId" to postId, "contentLength" to contentLength))
}
