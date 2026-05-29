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

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: $token")

        val sessionStore = SessionStore(this)
        val userId = sessionStore.getUserId()
        if (userId > 0) {
            registerTokenWithBackend(token, userId)
        } else {
            // Store token for later registration when user logs in
            sessionStore.saveFcmToken(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "FCM message from: ${message.from}")

        val title = message.notification?.title ?: message.data["title"] ?: "Bookmate"
        val body = message.notification?.body ?: message.data["body"] ?: ""

        if (body.isNotBlank()) {
            NotificationHelper.showPushNotification(
                this, title, body,
                NotificationHelper.CHANNEL_NOTIFICATIONS
            )
        }
    }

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
