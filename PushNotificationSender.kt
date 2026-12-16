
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
                                connectTimeout = 30000
                                readTimeout = 60000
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
                        val responseText = try {
                            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                            stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                        } catch (_: Exception) {
                            ""
                        }

                        if (status in 200..299) {
                            Log.i(TAG, "Notification request accepted: HTTP $status; response=$responseText")
                        } else {
                            Log.e(TAG, "Worker request failed: HTTP $status; response=$responseText")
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
