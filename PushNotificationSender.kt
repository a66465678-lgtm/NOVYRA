
package com.example.novyra

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object PushNotificationSender {

    private const val TAG = "NOVYRA_PUSH"

    private const val WORKER_URL =
        "https://novyra-notifications.a66465678.workers.dev/"

    private val executor = Executors.newSingleThreadExecutor()

    fun send(type: String, chatId: String, messageId: String) {
        val user = FirebaseAuth.getInstance().currentUser

        if (user == null) {
            Log.e(TAG, "Notification skipped: user is not signed in")
            return
        }

        user.getIdToken(false)
            .addOnSuccessListener { tokenResult ->
                val idToken = tokenResult.token

                if (idToken.isNullOrBlank()) {
                    Log.e(TAG, "Firebase ID token is empty")
                    return@addOnSuccessListener
                }

                executor.execute {
                    var connection: HttpURLConnection? = null

                    try {
                        val payload = JSONObject().apply {
                            put("type", type)
                            put("chatId", chatId)
                            put("messageId", messageId)
                        }

                        connection =
                            (URL(WORKER_URL).openConnection() as HttpURLConnection).apply {
                                requestMethod = "POST"
                                connectTimeout = 15000
                                readTimeout = 15000
                                doOutput = true
                                setRequestProperty(
                                    "Content-Type",
                                    "application/json"
                                )
                                setRequestProperty(
                                    "Authorization",
                                    "Bearer $idToken"
                                )
                            }

                        connection.outputStream.use { output ->
                            output.write(
                                payload.toString().toByteArray(Charsets.UTF_8)
                            )
                        }

                        val status = connection.responseCode

                        if (status in 200..299) {
                            Log.i(TAG, "Notification request accepted: HTTP $status")
                        } else {
                            Log.e(TAG, "Worker request failed: HTTP $status")
                        }

                    } catch (error: Exception) {
                        Log.e(TAG, "Could not contact notification Worker", error)
                    } finally {
                        connection?.disconnect()
                    }
                }
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Could not get Firebase ID token", error)
            }
    }
}
