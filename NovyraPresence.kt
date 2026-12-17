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
        val uid = user.uid

        val connection = database().getReference(".info/connected")
        val status = database().getReference("status").child(uid)

        connectionListener?.let { oldListener ->
            connectionRef?.removeEventListener(oldListener)
        }

        connectionRef = connection

        connectionListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val connected = snapshot.getValue(Boolean::class.java) == true

                if (connected) {
                    status.onDisconnect().setValue(
                        mapOf(
                            "state" to "offline",
                            "lastSeen" to ServerValue.TIMESTAMP
                        )
                    )

                    status.setValue(
                        mapOf(
                            "state" to "online",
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

    fun listenUserStatus(
        uid: String,
        onChanged: (PresenceStatus) -> Unit
    ): ValueEventListener {
        val reference = database().getReference("status").child(uid)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val state = snapshot.child("state").getValue(String::class.java)
                val lastSeen = snapshot.child("lastSeen").getValue(Long::class.java) ?: 0L

                onChanged(
                    PresenceStatus(
                        isOnline = state == "online",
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
