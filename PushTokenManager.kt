package com.example.novyra

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

/** Stores this installation's FCM token on the signed-in user's Firestore profile. */
object PushTokenManager {
    private const val TAG = "NOVYRA_FCM"

    fun syncCurrentToken() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid.isNullOrBlank()) {
            Log.w(TAG, "FCM token sync skipped: no signed-in Firebase user")
            return
        }

        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                if (token.isNullOrBlank()) {
                    Log.e(TAG, "Firebase returned an empty FCM token")
                    return@addOnSuccessListener
                }
                // Не записываем токен в профиль другого аккаунта, если пользователь
                // успел выйти или переключить аккаунт во время получения токена.
                val currentUid = FirebaseAuth.getInstance().currentUser?.uid
                if (currentUid != uid) {
                    Log.w(TAG, "FCM token sync cancelled: account changed")
                    return@addOnSuccessListener
                }
                saveToken(uid, token)
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Could not get FCM registration token", error)
            }
    }

    fun saveTokenForCurrentUser(token: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid.isNullOrBlank()) {
            Log.w(TAG, "New FCM token received before sign-in; it will be synced after login")
            return
        }
        saveToken(uid, token)
    }

    private fun saveToken(uid: String, token: String) {
        if (token.isBlank()) {
            Log.e(TAG, "Refusing to save an empty FCM token")
            return
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .update("fcmTokens", FieldValue.arrayUnion(token))
            .addOnSuccessListener {
                Log.i(TAG, "FCM token saved successfully for current user")
            }
            .addOnFailureListener { error ->
                Log.e(TAG, "Could not save FCM token to users/$uid. Check Firestore rules and user document.", error)
            }
    }
}
