package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.model.UserModel
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class AuthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    val currentUser: FirebaseUser? get() = auth.currentUser

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        if (auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Google Sign-In configuration missing.")
            return
        }
        val activity = context as? Activity
        if (activity == null) {
            onAuthError("Unable to launch sign-in from this screen.")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Unexpected credential type.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
                onAuthCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                onAuthError(e.localizedMessage ?: "Sign in failed.")
            }
        }
    }

    suspend fun loadOrCreateProfile(user: FirebaseUser): Result<UserModel> {
        val uid = user.uid
        val userDocPath = "users/$uid"
        return try {
            val email = (user.email ?: "").trim()
            val displayName = user.displayName?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: email.substringBefore("@").ifBlank { "Patient" }

            val isSupervisor = UserModel.isSupervisorEmail(email) && user.isEmailVerified

            // Admin status comes exclusively from supervisor email or supervisor-managed /admins/{uid}
            val adminSnapshot = if (isSupervisor) {
                null
            } else {
                try {
                    db.collection("admins").document(uid).get().await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            val isAdminRole = isSupervisor || (adminSnapshot?.exists() == true)
            val resolvedRole = when {
                isSupervisor -> "supervisor"
                isAdminRole -> "admin"
                else -> "user"
            }

            val userRef = db.collection("users").document(uid)
            val snapshot = userRef.get().await()

            if (!snapshot.exists()) {
                // Always write role = "user" on client profile creation; privileges derive from supervisor or /admins/{uid}
                val payload = mapOf(
                    "userId" to uid,
                    "name" to displayName.take(100),
                    "email" to email.ifBlank { "$uid@users.local" }.take(200),
                    "role" to "user",
                    "online" to true,
                    "lastLogin" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
                val fresh = userRef.get().await()
                    .toObject(UserModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserModel(
                        id = uid,
                        userId = uid,
                        name = displayName,
                        email = email,
                        role = resolvedRole,
                        online = true
                    )
                Result.success(
                    fresh.copy(
                        id = uid,
                        userId = uid,
                        role = resolvedRole,
                        online = true
                    )
                )
            } else {
                val updates = mutableMapOf<String, Any>(
                    "online" to true,
                    "lastLogin" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val existingModel = snapshot.toObject(
                    UserModel::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existingModel != null && existingModel.name.isBlank()) {
                    updates["name"] = displayName.take(100)
                }
                userRef.update(updates).await()
                val resolved = (existingModel ?: UserModel(
                    id = uid,
                    userId = uid,
                    name = displayName,
                    email = email,
                    role = resolvedRole,
                    online = true
                )).copy(
                    id = uid,
                    userId = uid,
                    role = resolvedRole,
                    online = true
                )
                Result.success(resolved)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, userDocPath)
            Result.failure(e)
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            withContext(NonCancellable) {
                val uid = auth.currentUser?.uid
                if (!uid.isNullOrBlank()) {
                    try {
                        db.collection("users").document(uid).update(
                            mapOf(
                                "online" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to update offline status on sign-out: ${e.message}")
                    }
                }
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}
