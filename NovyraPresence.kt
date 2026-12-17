package com.example.novyra

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener

data class PresenceStatus(
    val isOnline: Boolean = false,
    val lastSeen: Long = 0L
)

object NovyraPresence {

    private const val DATABASE_URL =
        "https://novyra-48510-default-rtdb.europe-west1.firebasedatabase.app"

    private var connectionListener: ValueEventListener? = null
    private var connectionRef: DatabaseReference? = null

    private fun database(): FirebaseDatabase {
        return FirebaseDatabase.getInstance(DATABASE_URL)
    }

    fun start() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val status = database().getReference("status").child(user.uid)
        val connection = database().getReference(".info/connected")

        connectionListener?.let { oldListener ->
            connectionRef?.removeEventListener(oldListener)
        }
        connectionRef = connection

        connectionListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.getValue(Boolean::class.java) != true) return

                status.onDisconnect().updateChildren(
                    mapOf(
                        "state" to "offline",
                        "lastSeen" to ServerValue.TIMESTAMP
                    )
                )

                status.child("showOnlineStatus").get().addOnSuccessListener { setting ->
                    val showOnline = setting.getValue(Boolean::class.java) ?: true
                    if (!setting.exists()) {
                        status.child("showOnlineStatus").setValue(true)
                    }
                    status.updateChildren(
                        mapOf(
                            "state" to if (showOnline) "online" else "offline",
                            "lastSeen" to ServerValue.TIMESTAMP
                        )
                    )
                }
            }

            override fun onCancelled(error: DatabaseError) {
                // Connection errors are reflected as offline by the UI.
            }
        }

        connection.addValueEventListener(connectionListener!!)
    }

    fun setShowOnlineStatus(enabled: Boolean) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val db = database()
        val status = db.getReference("status").child(uid)

        status.child("showOnlineStatus").setValue(enabled)

        if (!enabled) {
            status.updateChildren(
                mapOf(
                    "state" to "offline",
                    "lastSeen" to ServerValue.TIMESTAMP
                )
            )
            return
        }

        db.getReference(".info/connected").get().addOnSuccessListener { snapshot ->
            val connected = snapshot.getValue(Boolean::class.java) == true
            status.updateChildren(
                mapOf(
                    "state" to if (connected) "online" else "offline",
                    "lastSeen" to ServerValue.TIMESTAMP
                )
            )
        }
    }

    fun listenShowOnlineStatus(onChanged: (Boolean) -> Unit): ValueEventListener? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        val reference = database().getReference("status").child(uid).child("showOnlineStatus")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                onChanged(snapshot.getValue(Boolean::class.java) ?: true)
            }

            override fun onCancelled(error: DatabaseError) {
                onChanged(true)
            }
        }
        reference.addValueEventListener(listener)
        return listener
    }

    fun removeShowOnlineStatusListener(listener: ValueEventListener?) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        if (listener != null) {
            database().getReference("status").child(uid)
                .child("showOnlineStatus").removeEventListener(listener)
        }
    }

    fun listenUserStatus(
        uid: String,
        onChanged: (PresenceStatus) -> Unit
    ): ValueEventListener {
        val reference = database().getReference("status").child(uid)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val state = snapshot.child("state").getValue(String::class.java)
                val showOnline = snapshot.child("showOnlineStatus")
                    .getValue(Boolean::class.java) ?: true
                val lastSeen = snapshot.child("lastSeen").getValue(Long::class.java) ?: 0L

                onChanged(
                    PresenceStatus(
                        isOnline = state == "online" && showOnline,
                        lastSeen = lastSeen
                    )
                )
            }

            override fun onCancelled(error: DatabaseError) {
                onChanged(PresenceStatus())
            }
        }

        reference.addValueEventListener(listener)
        return listener
    }

    fun removeUserStatusListener(
        uid: String,
        listener: ValueEventListener
    ) {
        database().getReference("status").child(uid).removeEventListener(listener)
    }

    fun stopListening() {
        connectionListener?.let { listener ->
            connectionRef?.removeEventListener(listener)
        }
        connectionListener = null
        connectionRef = null
    }
}
