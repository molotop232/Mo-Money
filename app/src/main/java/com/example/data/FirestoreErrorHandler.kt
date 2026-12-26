package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONObject

enum class FirestoreOperationType {
    CREATE,
    UPDATE,
    DELETE,
    LIST,
    GET,
    WRITE
}

fun handleFirestoreError(
    error: Throwable,
    operationType: FirestoreOperationType,
    path: String
) {
    val user = runCatching { Firebase.auth.currentUser }.getOrNull()
    val payload = JSONObject().apply {
        put("error", error.message ?: error::class.java.simpleName)
        put("operationType", operationType.name)
        put("path", path)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: "")
                put("email", user?.email ?: "")
                put("providerCount", user?.providerData?.size ?: 0)
            }
        )
    }
    Log.e("FirestoreError", payload.toString(), error)
}
