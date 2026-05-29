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

    const val CHANNEL_MESSAGES = "bookmate_messages"
    const val CHANNEL_NOTIFICATIONS = "bookmate_notifications"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val msgChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "消息",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "私信与聊天消息"
            enableVibration(true)
        }

        val notifChannel = NotificationChannel(
            CHANNEL_NOTIFICATIONS,
            "系统通知",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "关注、点赞、评论等系统通知"
        }

        manager.createNotificationChannels(listOf(msgChannel, notifChannel))
    }

    fun showPushNotification(context: Context, title: String, body: String, channelId: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
