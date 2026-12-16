package com.gkerrowplazaadmin.plaza.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType { CREATE, UPDATE, DELETE, LIST, GET, WRITE }

fun handleAdminFirestoreError(
    error: Exception,
    operationType: OperationType,
    path: String?
) {
    val auth = Firebase.auth
    val user = auth.currentUser
    val providerInfoArray = JSONArray().apply {
        user?.providerData?.forEach { p ->
            put(
                JSONObject().apply {
                    put("providerId", p.providerId)
                    put("displayName", p.displayName)
                    put("email", p.email)
                }
            )
        }
    }

    val payload = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("code", (error as? FirebaseFirestoreException)?.code?.name ?: "UNKNOWN")
        put("operationType", operationType.name)
        put("path", path ?: "")
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid)
                put("email", user?.email)
                put("emailVerified", user?.isEmailVerified)
                put("providerInfo", providerInfoArray)
            }
        )
    }

    Log.e("AdminFirestoreError", payload.toString(), error)
}
