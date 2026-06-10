/**
 * Firebase Cloud Messaging (FCM) 推送服务
 *
 * 继承 FirebaseMessagingService，处理从 Firebase 云端推送服务接收到的消息。
 * 负责两项核心任务：
 *
 * 1. **令牌管理**（onNewToken）：
 *    - 当设备首次生成 FCM 令牌或令牌被刷新时回调
 *    - 若用户已登录，立即将令牌注册到后端服务器
 *    - 若未登录，将令牌暂存本地，待登录后再注册
 *
 * 2. **消息接收**（onMessageReceived）：
 *    - 前台运行时收到推送消息，通过 [NotificationHelper] 显示本地通知
 *    - 同时支持通知消息（message.notification）和数据消息（message.data）
 *
 * 注意：此服务需要在 AndroidManifest.xml 中注册并在代码中正确初始化
 * Firebase SDK 才能生效。
 */
package com.bookmate.app.data.remote

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.bookmate.app.data.local.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BookmateFirebaseService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "BookmateFCM"
    }

    /**
     * FCM 令牌生成/刷新回调
     *
     * 场景：
     *   - 应用首次安装启动
     *   - FCM 服务端主动刷新令牌（如安全性原因）
     *   - 用户清除应用数据后重新安装
     *
     * 逻辑：
     *   - 如果用户已登录（userId > 0），立即将令牌发送到后端
     *   - 否则暂存到 SessionStore，等用户登录后在 AuthViewModel 中补注册
     *
     * @param token FCM 设备令牌，用于服务端向此设备发送推送消息
     */
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: $token")

        val sessionStore = SessionStore(this)
        val userId = sessionStore.getUserId()
        if (userId > 0) {
            // 用户已登录：直接注册
            registerTokenWithBackend(token, userId)
        } else {
            // 用户未登录：暂存本地，登录后再注册
            sessionStore.saveFcmToken(token)
        }
    }

    /**
     * 收到推送消息回调
     *
     * 兼容两种消息类型：
     *   - 通知消息：message.notification 包含 title/body
     *   - 数据消息：message.data 中的键值对，需自行提取 title/body
     *
     * 处理方式：获取标题和正文后，通过 NotificationHelper 显示本地通知。
     *
     * @param message Firebase 远程消息对象
     */
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "FCM message from: ${message.from}")

        // 优先使用通知消息的 title/body，其次使用数据消息中的对应字段
        val title = message.notification?.title ?: message.data["title"] ?: "Bookmate"
        val body = message.notification?.body ?: message.data["body"] ?: ""

        if (body.isNotBlank()) {
            NotificationHelper.showPushNotification(
                this, title, body,
                NotificationHelper.CHANNEL_NOTIFICATIONS
            )
        }
    }

    /**
     * 将 FCM 令牌注册到后端服务器
     *
     * 后端需要知道用户的 FCM 令牌才能通过 Firebase Admin SDK
     * 向指定设备发送推送通知。此操作在 IO 线程中执行，避免阻塞主线程。
     *
     * @param token FCM 设备令牌
     * @param userId 当前登录用户的 ID
     */
    private fun registerTokenWithBackend(token: String, userId: Long) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = com.bookmate.app.data.repo.BookmateRepository()
                repository.registerFcmToken(userId, token)
                Log.d(TAG, "FCM token registered for userId=$userId")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to register FCM token: ${e.message}")
            }
        }
    }
}
