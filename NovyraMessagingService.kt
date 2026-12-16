package com.example.novyra

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Receives Firebase Cloud Messaging pushes and displays them as Android notifications.
 * Supports both notification payloads and data payloads.
 */
class NovyraMessagingService : FirebaseMessagingService() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "A new FCM token was received")
        PushTokenManager.saveTokenForCurrentUser(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        createNotificationChannel()

        val data = remoteMessage.data
        val title = remoteMessage.notification?.title
            ?: data["title"]
            ?: data["senderName"]
            ?: "NOVYRA"

        val body = remoteMessage.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: data["text"]
            ?: "У вас новое сообщение"

        showNotification(
            title = title,
            body = body,
            messageId = data["messageId"],
            chatId = data["chatId"]
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Сообщения NOVYRA",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Уведомления о новых личных и групповых сообщениях"
                setSound(soundUri, null)
                enableVibration(true)
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun showNotification(
        title: String,
        body: String,
        messageId: String?,
        chatId: String?
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Notification not shown: POST_NOTIFICATIONS permission is not granted")
            return
        }

        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            Log.w(TAG, "Notification not shown: app notifications are disabled")
            return
        }

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!chatId.isNullOrBlank()) {
                putExtra("chatId", chatId)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            (messageId ?: chatId ?: System.currentTimeMillis().toString()).hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_email)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        try {
            val notificationId =
                (messageId ?: chatId ?: System.currentTimeMillis().toString()).hashCode()
            NotificationManagerCompat.from(this).notify(notificationId, notification)
            Log.i(TAG, "Displayed incoming message notification")
        } catch (error: SecurityException) {
            Log.e(TAG, "Android blocked the notification", error)
        }
    }

    companion object {
        private const val TAG = "NOVYRA_FCM"
        private const val CHANNEL_ID = "novyra_messages"
    }
}
