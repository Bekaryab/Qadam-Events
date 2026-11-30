package com.bekaryab.qadamevents.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Keeps the signed-in user's FCM registration token in
 * `users/{uid}.fcmToken` so a backend can target that account's devices.
 */
class FcmTokenRepository(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val messaging: FirebaseMessaging
) {

    /** Fetches the current token and writes it for the signed-in user. */
    @Suppress("DEPRECATION")
    suspend fun syncCurrentToken(): Result<String> = safeCall {
        val uid = requireUid()
        val token = messaging.token.await()
        saveTokenForUid(uid, token)
        token
    }

    /** Saves a token received from [com.google.firebase.messaging.FirebaseMessagingService]. */
    suspend fun saveToken(token: String): Result<Unit> = safeCall {
        if (token.isBlank()) throw IllegalArgumentException("FCM token is blank")
        saveTokenForUid(requireUid(), token)
    }

    /**
     * Best-effort removal of the current account's token. Call before sign-out
     * if the backend should stop targeting this device for the old account.
     */
    suspend fun clearCurrentToken(): Result<Unit> = safeCall {
        val uid = requireUid()
        firestore.collection(USERS)
            .document(uid)
            .update(FIELD_TOKEN, FieldValue.delete())
            .await()
    }

    private suspend fun saveTokenForUid(uid: String, token: String) {
        firestore.collection(USERS)
            .document(uid)
            .set(
                mapOf(
                    FIELD_TOKEN to token,
                    FIELD_TOKEN_UPDATED_AT to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            .await()
    }

    private fun requireUid(): String =
        firebaseAuth.currentUser?.uid
            ?: throw IllegalStateException("Sign in to sync notifications")

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    private companion object {
        const val USERS = "users"
        const val FIELD_TOKEN = "fcmToken"
        const val FIELD_TOKEN_UPDATED_AT = "fcmTokenUpdatedAt"
    }
}
