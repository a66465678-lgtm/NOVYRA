
package com.example.novyra

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.net.HttpURLConnection
import java.net.URL

class NovyraMessagingService : FirebaseMessagingService() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "New FCM token received")
        PushTokenManager.saveTokenForCurrentUser(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        createNotificationChannel()

        val data = remoteMessage.data

        val type = data["type"].orEmpty()
        val chatId = data["chatId"].orEmpty()
        val messageId = data["messageId"].orEmpty()
        val senderUid = data["senderUid"].orEmpty()

        val senderName = data["senderName"]
            ?.takeIf { it.isNotBlank() }
            ?: "Новое сообщение"

        val groupName = data["groupName"]
            ?.takeIf { it.isNotBlank() }
            ?: "Группа NOVYRA"

        val title = if (type == "group") {
            groupName
        } else {
            senderName
        }

        val body = data["body"]
            ?.takeIf { it.isNotBlank() }
            ?: "У вас новое сообщение"

        val avatarUrl = data["senderAvatarUrl"].orEmpty()

        val avatar = downloadAvatar(avatarUrl)

        showNotification(
            title = title,
            body = body,
            senderName = senderName,
            avatar = avatar,
            type = type,
            chatId = chatId,
            messageId = messageId,
            senderUid = senderUid
        )
    }

    private fun downloadAvatar(url: String): Bitmap? {
        if (url.isBlank()) return null

        var connection: HttpURLConnection? = null

        return try {
            connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.instanceFollowRedirects = true
            connection.connect()

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return null
            }

            connection.inputStream.use { input ->
                BitmapFactory.decodeStream(input)
            }
        } catch (error: Exception) {
            Log.w(TAG, "Could not load sender avatar", error)
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri =
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Сообщения NOVYRA",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description =
                    "Уведомления о новых личных и групповых сообщениях"
                setSound(soundUri, null)
                enableVibration(true)
            }

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }
    }

    private fun showNotification(
        title: String,
        body: String,
        senderName: String,
        avatar: Bitmap?,
        type: String,
        chatId: String,
        messageId: String,
        senderUid: String
    ) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Notification permission not granted")
            return
        }

        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            Log.w(TAG, "Notifications are disabled")
            return
        }

        val openAppIntent = Intent(
            this,
            MainActivity::class.java
        ).apply {
            flags =
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP

            putExtra("notification_type", type)
            putExtra("notification_chat_id", chatId)
            putExtra("notification_message_id", messageId)
            putExtra("notification_sender_uid", senderUid)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            messageId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .bigText(body)
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)

        if (avatar != null) {
            builder.setLargeIcon(avatar)
        }

        // Для группового уведомления показываем автора отдельно.
        if (type == "group") {
            builder.setSubText(senderName)
        }

        try {
            NotificationManagerCompat.from(this).notify(
                messageId.hashCode(),
                builder.build()
            )

            Log.i(TAG, "NOVYRA notification displayed")
        } catch (error: SecurityException) {
            Log.e(TAG, "Notification permission error", error)
        }
    }

    companion object {
        private const val TAG = "NOVYRA_FCM"
        private const val CHANNEL_ID = "novyra_messages"
    }
}
