package com.bookmate.app.data.remote

import kotlinx.coroutines.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object WebSocketManager {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(30, TimeUnit.SECONDS)
        .build()

    private var notificationSocket: WebSocket? = null
    private var buddyReadSockets = mutableMapOf<String, WebSocket>()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _notificationEvents = MutableSharedFlow<Map<String, Any?>>(replay = 0, extraBufferCapacity = 64)
    val notificationEvents: SharedFlow<Map<String, Any?>> = _notificationEvents

    private val _buddyProgressEvents = MutableSharedFlow<Map<String, Any?>>(replay = 0, extraBufferCapacity = 64)
    val buddyProgressEvents: SharedFlow<Map<String, Any?>> = _buddyProgressEvents

    private var notificationReconnectAttempt = 0
    private var notificationReconnectJob: Job? = null
    private val maxReconnectAttempts = 10

    fun connectNotifications(userId: Long, baseUrl: String) {
        notificationReconnectJob?.cancel()
        disconnectNotifications()
        val token = ApiClient.authToken ?: ""
        val wsUrl = baseUrl
            .replace("http://", "ws://")
            .replace("https://", "wss://")
            .trimEnd('/') + "/ws/notifications?userId=$userId&token=$token"

        val request = Request.Builder().url(wsUrl).build()
        notificationSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                notificationReconnectAttempt = 0
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    val map = mutableMapOf<String, Any?>()
                    json.keys().forEach { key -> map[key] = json.get(key) }
                    scope.launch { _notificationEvents.emit(map) }
                } catch (_: Exception) {}
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                notificationReconnectAttempt++
                if (notificationReconnectAttempt > maxReconnectAttempts) return
                val delayMs = (1000L * notificationReconnectAttempt).coerceAtMost(30_000L)
                notificationReconnectJob = scope.launch {
                    delay(delayMs)
                    connectNotifications(userId, baseUrl)
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {}
        })
    }

    private val buddyReconnectAttempts = mutableMapOf<String, Int>()
    private val buddyReconnectJobs = mutableMapOf<String, Job>()

    fun connectBuddyRead(bookId: Long, userId: Long, baseUrl: String) {
        val key = "$bookId:$userId"
        buddyReconnectJobs[key]?.cancel()
        disconnectBuddyRead(bookId, userId)
        val token = ApiClient.authToken ?: ""

        val wsUrl = baseUrl
            .replace("http://", "ws://")
            .replace("https://", "wss://")
            .trimEnd('/') + "/ws/buddy-read?bookId=$bookId&userId=$userId&token=$token"

        val request = Request.Builder().url(wsUrl).build()
        val socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                buddyReconnectAttempts[key] = 0
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    val map = mutableMapOf<String, Any?>()
                    json.keys().forEach { key -> map[key] = json.get(key) }
                    scope.launch { _buddyProgressEvents.emit(map) }
                } catch (_: Exception) {}
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val attempt = (buddyReconnectAttempts[key] ?: 0) + 1
                if (attempt > maxReconnectAttempts) return
                buddyReconnectAttempts[key] = attempt
                val delayMs = (1000L * attempt).coerceAtMost(30_000L)
                buddyReconnectJobs[key] = scope.launch {
                    delay(delayMs)
                    connectBuddyRead(bookId, userId, baseUrl)
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {}
        })
        buddyReadSockets[key] = socket
    }

    fun sendBuddyProgress(bookId: Long, userId: Long, progress: Int, currentPage: Int) {
        val key = "$bookId:$userId"
        val socket = buddyReadSockets[key] ?: return
        val payload = JSONObject().apply {
            put("bookId", bookId)
            put("userId", userId)
            put("progress", progress)
            put("currentPage", currentPage)
        }.toString()
        socket.send(payload)
    }

    fun disconnectNotifications() {
        notificationSocket?.close(1000, "client")
        notificationSocket = null
    }

    fun disconnectBuddyRead(bookId: Long, userId: Long) {
        val key = "$bookId:$userId"
        buddyReadSockets[key]?.close(1000, "client")
        buddyReadSockets.remove(key)
    }

    fun disconnectAll() {
        disconnectNotifications()
        buddyReadSockets.keys.forEach { key ->
            buddyReadSockets[key]?.close(1000, "client")
        }
        buddyReadSockets.clear()
    }
}
