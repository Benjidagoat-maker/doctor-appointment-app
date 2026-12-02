package com.example.util

import android.util.Log
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

class AppException(message: String) : Exception(message)

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun describeError(error: Throwable): String {
    if (error is AppException) return error.message ?: "Request failed."

    val causes = generateSequence(error) { it.cause }
    val firestoreException = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreException != null) {
        return when (firestoreException.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Cannot reach the database. Check your internet connection and try again."
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied by security rules. Please sign in again or contact support."
            FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                firestoreException.message ?: "Action cannot be completed right now."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                "Requested record was not found."
            else -> firestoreException.message ?: "Database request failed."
        }
    }

    if (error is FirebaseException) {
        return error.message ?: "Service request failed. Please try again."
    }

    return error.message?.takeIf { it.isNotBlank() } ?: "Something went wrong. Please try again."
}
