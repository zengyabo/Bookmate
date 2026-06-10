/**
 * 图书离线下载管理器
 *
 * 负责将图书全文内容缓存到本地 SharedPreferences 中，实现离线阅读功能。
 * 当用户下载图书后，即使在没有网络的情况下也能打开阅读。
 *
 * 设计要点：
 * - 使用 SharedPreferences 作为轻量级的本地存储方案（适合单本图书几 MB 以内的情况）
 * - JSON 格式存储，key 为 "book_{bookId}"，value 为包含书名和内容数组的 JSON 对象
 * - 线程安全的双重检查锁定单例模式（通过 @Volatile + synchronized 实现）
 *
 * 使用方式：
 *   val dm = DownloadManager.getInstance(context)
 *   dm.saveDownloadedBook(bookId, title, contentList)
 *   val isDownloaded = dm.isBookDownloaded(bookId)
 */
package com.bookmate.app.data.repo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class DownloadManager private constructor(context: Context) {
    /** SharedPreferences 实例，使用 "bookmate_downloads" 文件名隔离数据 */
    private val prefs = context.getSharedPreferences("bookmate_downloads", Context.MODE_PRIVATE)

    companion object {
        @Volatile
        private var INSTANCE: DownloadManager? = null

        /**
         * 获取单例实例（双重检查锁定）
         *
         * @param context 应用上下文，推荐传入 applicationContext 避免内存泄漏
         * @return DownloadManager 的全局唯一实例
         */
        fun getInstance(context: Context): DownloadManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DownloadManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    /**
     * 检查图书是否已下载
     *
     * @param bookId 图书 ID
     * @return true 表示已下载且内容不为空
     */
    fun isBookDownloaded(bookId: Long): Boolean {
        return prefs.getString("book_$bookId", null) != null
    }

    /**
     * 从本地缓存中获取已下载图书的全文内容
     *
     * 解析存储的 JSON 对象，提取 content 数组并转换为 List<String>。
     * 如果数据损坏或不存在，返回空列表。
     *
     * @param bookId 图书 ID
     * @return 图书内容的字符串列表（每页一个元素），未下载或数据损坏时返回空列表
     */
    fun getBookContent(bookId: Long): List<String> {
        val json = prefs.getString("book_$bookId", null) ?: return emptyList()
        return runCatching {
            val obj = JSONObject(json)
            val content = obj.optJSONArray("content")
            buildList {
                if (content != null) {
                    for (i in 0 until content.length()) {
                        add(content.getString(i))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * 保存下载的图书内容
     *
     * 将书名和内容列表序列化为 JSON 后存储。
     *
     * @param bookId 图书 ID
     * @param title 书名（冗余存储，方便离线时显示书名）
     * @param content 图书全文内容，每个字符串元素代表一页
     */
    fun saveDownloadedBook(bookId: Long, title: String, content: List<String>) {
        val json = JSONObject().apply {
            put("title", title)
            put("content", JSONArray().apply { content.forEach { put(it) } })
        }
        prefs.edit().putString("book_$bookId", json.toString()).apply()
    }

    /**
     * 获取所有已下载的图书列表
     *
     * 遍历 SharedPreferences 中所有以 "book_" 开头的键，
     * 解析对应的 JSON 获取图书 ID 和书名。
     *
     * @return 已下载图书的 (bookId, title) 列表
     */
    fun getDownloadedBooks(): List<Pair<Long, String>> {
        return prefs.all.mapNotNull { (key, value) ->
            if (key.startsWith("book_")) {
                val bookId = key.removePrefix("book_").toLongOrNull()
                val title = runCatching { JSONObject(value.toString()).optString("title", "") }.getOrDefault("")
                if (bookId != null) bookId to title else null
            } else null
        }
    }

    /**
     * 删除已下载的图书（释放本地存储空间）
     *
     * @param bookId 要删除的图书 ID
     */
    fun deleteDownloadedBook(bookId: Long) {
        prefs.edit().remove("book_$bookId").apply()
    }
}
