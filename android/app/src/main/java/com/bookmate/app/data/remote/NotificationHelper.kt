/**
 * 本地通知辅助工具类
 *
 * 负责创建 Android 通知渠道（Notification Channels）以及显示系统级推送通知。
 *
 * Android 8.0（API 26）及以上要求所有通知必须属于某个通知渠道，
 * 渠道定义了通知的行为特征（重要性、振动、铃声等），用户可在系统设置中按渠道管理通知。
 *
 * 使用方式：
 *   1. 在 Application.onCreate() 中调用 createChannels() 创建通知渠道
 *   2. 收到推送时调用 showPushNotification() 显示通知
 */
package com.bookmate.app.data.remote

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.bookmate.app.MainActivity

object NotificationHelper {

    /** 消息通知渠道 ID —— 用于私信和聊天消息 */
    const val CHANNEL_MESSAGES = "bookmate_messages"
    /** 系统通知渠道 ID —— 用于关注、点赞、评论等社交互动通知 */
    const val CHANNEL_NOTIFICATIONS = "bookmate_notifications"

    /**
     * 创建通知渠道
     *
     * 应在 Application.onCreate() 中提前调用，确保通知渠道在发通知前已注册。
     * 重复调用不会重复创建（系统会自动忽略已存在的渠道）。
     *
     * 两个渠道的区别在于重要性级别：
     *   - 消息渠道：IMPORTANCE_HIGH —— 会产生提示音和抬头通知
     *   - 系统通知渠道：IMPORTANCE_DEFAULT —— 仅显示在通知栏，不会打断用户
     *
     * @param context 应用上下文
     */
    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val msgChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "消息", // 用户可见的渠道名称
            NotificationManager.IMPORTANCE_HIGH // 高重要性：弹窗、通知铃声
        ).apply {
            description = "私信与聊天消息"
            enableVibration(true) // 开启振动
        }

        val notifChannel = NotificationChannel(
            CHANNEL_NOTIFICATIONS,
            "系统通知",
            NotificationManager.IMPORTANCE_DEFAULT // 默认重要性：仅在通知栏显示
        ).apply {
            description = "关注、点赞、评论等系统通知"
        }

        manager.createNotificationChannels(listOf(msgChannel, notifChannel))
    }

    /**
     * 显示一条系统通知
     *
     * 点击通知后会跳转到 MainActivity，使用 FLAG_ACTIVITY_CLEAR_TOP
     * 确保不会重复创建 Activity 实例。
     *
     * @param context 上下文
     * @param title 通知标题，通常为功能模块名称或用户名
     * @param body 通知正文
     * @param channelId 目标通知渠道 ID，决定通知的行为和分组
     */
    fun showPushNotification(context: Context, title: String, body: String, channelId: String) {
        // 点击通知后打开 MainActivity
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        // PendingIntent.FLAG_IMMUTABLE 是 Android 12+ 的要求，提高安全性
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // 使用系统默认图标
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)              // 点击后自动消失
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)        // 设置点击跳转
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // 使用当前时间戳作为通知 ID，避免通知覆盖
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
