/**
 * WebSocket 连接管理器单例
 *
 * 管理与服务端的实时双向通信，用于即时消息推送场景。
 * 支持两种 WebSocket 连接：
 *
 * 1. **通知 WebSocket**：接收系统通知（点赞、评论、关注等）
 *    - 单例连接，整个应用生命周期中维持
 *    - 断线自动重连，指数退避最多 10 次
 *
 * 2. **共读进度 WebSocket**：与共读伙伴实时同步阅读进度
 *    - 多连接，每个共读关系一个连接
 *    - 可主动发送进度更新给对方
 *
 * 使用 SharedFlow 将接收到的消息以响应式流的方式暴露给 ViewModel。
 */
package com.bookmate.app.data.remote

import kotlinx.coroutines.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object WebSocketManager {
    /**
     * WebSocket 专用 OkHttp 客户端
     *
     * 与普通 HTTP 客户端的区别：
     *   - readTimeout = 0：WebSocket 需要长连接不断开，无限读取时间
     *   - pingInterval = 30s：自动发送心跳 Ping 帧，保持连接活跃
     */
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(30, TimeUnit.SECONDS)
        .build()

    // 通知 WebSocket 连接
    private var notificationSocket: WebSocket? = null
    // 共读 WebSocket 连接池，key 格式为 "bookId:userId"
    private var buddyReadSockets = mutableMapOf<String, WebSocket>()
    // WebSocket 事件的协程作用域，使用 SupervisorJob 确保单个子协程失败不影响其他
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /**
     * 通知事件的共享流
     *
     * 使用 SharedFlow 对外暴露通知数据：
     *   - replay = 0：新订阅者不会收到历史消息
     *   - extraBufferCapacity = 64：在消费者来不及处理时有 64 个事件的缓冲区
     * ViewModel 通过 collect 订阅此流来更新 UI。
     */
    private val _notificationEvents = MutableSharedFlow<Map<String, Any?>>(replay = 0, extraBufferCapacity = 64)
    val notificationEvents: SharedFlow<Map<String, Any?>> = _notificationEvents

    /**
     * 共读进度事件的共享流
     *
     * 当共读伙伴更新阅读进度时，通过此流向 UI 层推送。
     */
    private val _buddyProgressEvents = MutableSharedFlow<Map<String, Any?>>(replay = 0, extraBufferCapacity = 64)
    val buddyProgressEvents: SharedFlow<Map<String, Any?>> = _buddyProgressEvents

    // 通知 WebSocket 重连计数器
    private var notificationReconnectAttempt = 0
    private var notificationReconnectJob: Job? = null
    /** 最大重连尝试次数，超过后放弃重连 */
    private val maxReconnectAttempts = 10

    /**
     * 建立通知 WebSocket 连接
     *
     * 连接前会先取消当前的重连任务并断开已有连接，确保没有重复连接。
     * 通过 URL 查询参数传递 userId 和 token 完成认证。
     *
     * @param userId 当前用户 ID，用于服务端识别连接对应的用户
     * @param baseUrl HTTP 服务器地址，内部自动替换为 ws:// 协议
     */
    fun connectNotifications(userId: Long, baseUrl: String) {
        notificationReconnectJob?.cancel()
        disconnectNotifications()
        val token = ApiClient.authToken ?: ""
        // HTTP URL 转 WebSocket URL：http:// -> ws://，https:// -> wss://
        val wsUrl = baseUrl
            .replace("http://", "ws://")
            .replace("https://", "wss://")
            .trimEnd('/') + "/ws/notifications?userId=$userId&token=$token"

        val request = Request.Builder().url(wsUrl).build()
        notificationSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                // 连接成功，重置重连计数
                notificationReconnectAttempt = 0
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    // 解析服务端推送的 JSON 消息并发送到 SharedFlow
                    val json = JSONObject(text)
                    val map = mutableMapOf<String, Any?>()
                    json.keys().forEach { key -> map[key] = json.get(key) }
                    scope.launch { _notificationEvents.emit(map) }
                } catch (_: Exception) {}
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                notificationReconnectAttempt++
                if (notificationReconnectAttempt > maxReconnectAttempts) return
                // 指数退避重连：1s, 2s, 3s, ... 最大 30s
                val delayMs = (1000L * notificationReconnectAttempt).coerceAtMost(30_000L)
                notificationReconnectJob = scope.launch {
                    delay(delayMs)
                    connectNotifications(userId, baseUrl)
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {}
        })
    }

    // 共读 WebSocket 的重连记录
    private val buddyReconnectAttempts = mutableMapOf<String, Int>()
    private val buddyReconnectJobs = mutableMapOf<String, Job>()

    /**
     * 建立共读进度 WebSocket 连接
     *
     * 每个共读关系 (bookId, userId) 维护一个独立的 WebSocket 连接。
     *
     * @param bookId 共读的图书 ID
     * @param userId 当前用户 ID
     * @param baseUrl 服务器基础地址
     */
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

    /**
     * 通过 WebSocket 发送自己的阅读进度给共读伙伴
     *
     * @param bookId 共读的图书 ID
     * @param userId 当前用户 ID
     * @param progress 阅读进度百分比
     * @param currentPage 当前页码
     */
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

    /**
     * 断开通知 WebSocket 并清理资源
     *
     * 正常关闭码 1000，告知服务端这是客户端主动断开。
     */
    fun disconnectNotifications() {
        notificationSocket?.close(1000, "client")
        notificationSocket = null
    }

    /**
     * 断开指定共读关系的 WebSocket
     */
    fun disconnectBuddyRead(bookId: Long, userId: Long) {
        val key = "$bookId:$userId"
        buddyReadSockets[key]?.close(1000, "client")
        buddyReadSockets.remove(key)
    }

    /**
     * 断开所有 WebSocket 连接
     *
     * 通常在用户退出登录或清理资源时调用，确保不保留无效连接。
     */
    fun disconnectAll() {
        disconnectNotifications()
        buddyReadSockets.keys.forEach { key ->
            buddyReadSockets[key]?.close(1000, "client")
        }
        buddyReadSockets.clear()
    }
}
