package com.example.core

import android.content.Context
import com.example.R
import com.example.domain.model.AppNotification
import com.example.domain.model.NotificationCategory
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class FutureFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val appContext = applicationContext
        serviceScope.launch {
            saveFcmToken(appContext, token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title?.takeIf { it.isNotBlank() }
            ?: data["title"]
            ?: "FUTURE"
        val body = message.notification?.body?.takeIf { it.isNotBlank() }
            ?: data["body"]
            ?: "Você recebeu uma atualização na plataforma FUTURE."
        val category = data["category"] ?: NotificationCategory.ADMIN.name
        val targetRoute = data["targetRoute"]?.takeIf { it.isNotBlank() }
        val notifId = data["notificationId"]?.takeIf { it.isNotBlank() }
            ?: message.messageId
            ?: "fcm_${System.currentTimeMillis()}"

        val appNotif = AppNotification(
            id = notifId,
            userId = Firebase.auth.currentUser?.uid.orEmpty(),
            title = title,
            body = body,
            category = category,
            targetRoute = targetRoute,
            read = false,
            createdAt = Timestamp.now()
        )
        NotificationHelper.showSystemNotification(applicationContext, appNotif, null)
    }

    companion object {
        private fun hashTokenId(token: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }

        suspend fun saveFcmToken(context: Context, token: String) {
            val clean = token.trim()
            if (clean.length < 20) return
            val uid = Firebase.auth.currentUser?.uid ?: return
            runCatching {
                val db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
                val tokenId = hashTokenId(clean)
                db.collection("users").document(uid)
                    .collection("fcm_tokens").document(tokenId)
                    .set(
                        mapOf(
                            "userId" to uid,
                            "token" to clean,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
        }

        suspend fun syncCurrentFcmToken(context: Context) {
            runCatching {
                val token = FirebaseMessaging.getInstance().token.await()
                if (!token.isNullOrBlank()) {
                    saveFcmToken(context, token)
                }
            }
        }

        suspend fun removeCurrentFcmToken(context: Context) {
            val uid = Firebase.auth.currentUser?.uid ?: return
            runCatching {
                val token = FirebaseMessaging.getInstance().token.await()
                if (!token.isNullOrBlank()) {
                    val db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
                    db.collection("users").document(uid)
                        .collection("fcm_tokens").document(hashTokenId(token))
                        .delete()
                        .await()
                }
            }
        }
    }
}
