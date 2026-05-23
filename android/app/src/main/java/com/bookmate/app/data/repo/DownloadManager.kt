package com.bookmate.app.data.repo

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class DownloadManager private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("bookmate_downloads", Context.MODE_PRIVATE)

    companion object {
        @Volatile
        private var INSTANCE: DownloadManager? = null

        fun getInstance(context: Context): DownloadManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: DownloadManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    fun isBookDownloaded(bookId: Long): Boolean {
        return prefs.getString("book_$bookId", null) != null
    }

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

    fun saveDownloadedBook(bookId: Long, title: String, content: List<String>) {
        val json = JSONObject().apply {
            put("title", title)
            put("content", JSONArray().apply { content.forEach { put(it) } })
        }
        prefs.edit().putString("book_$bookId", json.toString()).apply()
    }

    fun getDownloadedBooks(): List<Pair<Long, String>> {
        return prefs.all.mapNotNull { (key, value) ->
            if (key.startsWith("book_")) {
                val bookId = key.removePrefix("book_").toLongOrNull()
                val title = runCatching { JSONObject(value.toString()).optString("title", "") }.getOrDefault("")
                if (bookId != null) bookId to title else null
            } else null
        }
    }

    fun deleteDownloadedBook(bookId: Long) {
        prefs.edit().remove("book_$bookId").apply()
    }
}
