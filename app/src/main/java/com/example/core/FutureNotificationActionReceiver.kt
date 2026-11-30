package com.example.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.example.data.repository.AdminRepository
import com.example.data.repository.StudentRepository
import com.example.domain.model.NotificationCategory
import com.example.domain.model.TicketStatus
import com.example.ui.navigation.Routes
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FutureNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appContext = context.applicationContext
        val systemNotifId = intent.getIntExtra(NotificationHelper.EXTRA_SYSTEM_NOTIF_ID, 0)
        val firestoreNotifId = intent.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_ID).orEmpty().trim()
        val isLocalAdminAlert = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_LOCAL_ADMIN_ALERT, false)

        when (action) {
            NotificationHelper.ACTION_MARK_READ -> {
                if (systemNotifId != 0) {
                    NotificationManagerCompat.from(appContext).cancel(systemNotifId)
                }
                if (firestoreNotifId.isBlank() || isLocalAdminAlert) return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                    try {
                        if (Firebase.auth.currentUser != null) {
                            StudentRepository(appContext).markNotificationRead(firestoreNotifId)
                            PreferencesManager(appContext).markNotificationIdsSeen(listOf(firestoreNotifId))
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            NotificationHelper.ACTION_INLINE_REPLY -> {
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(NotificationHelper.KEY_TEXT_REPLY)
                    ?.toString()
                    ?.trim()
                    .orEmpty()
                if (replyText.isBlank()) return

                val targetRoute = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_ROUTE).orEmpty().ifBlank { Routes.SUPPORT }
                val notifTitle = intent.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_TITLE).orEmpty().ifBlank { "Atendimento FUTURE" }
                val notifBody = intent.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_BODY).orEmpty()
                val categoryName = intent.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_CATEGORY).orEmpty()
                val category = safeEnumValueOf(categoryName, NotificationCategory.SUPPORT)
                val senderName = intent.getStringExtra(NotificationHelper.EXTRA_SENDER_NAME).orEmpty().ifBlank { "Equipe FUTURE" }
                val conversationTitle = intent.getStringExtra(NotificationHelper.EXTRA_CONVERSATION_TITLE).orEmpty().ifBlank { notifTitle }
                val ticketId = intent.getStringExtra(NotificationHelper.EXTRA_TICKET_ID).orEmpty().trim()
                val rawTicketOwnerId = intent.getStringExtra(NotificationHelper.EXTRA_TICKET_OWNER_ID).orEmpty().trim()

                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                    try {
                        val user = Firebase.auth.currentUser
                        if (user == null) {
                            if (systemNotifId != 0) {
                                NotificationManagerCompat.from(appContext).cancel(systemNotifId)
                            }
                            return@launch
                        }
                        val studentRepo = StudentRepository(appContext)
                        val adminRepo = AdminRepository(appContext)
                        val senderDisplayName = user.displayName?.trim()?.takeIf { it.isNotBlank() } ?: "Aluno FUTURE"
                        val senderPhoto = user.photoUrl?.toString()

                        val ticketOwnerId = rawTicketOwnerId.ifBlank { user.uid }
                        val sendResult = if (ticketId.isNotBlank()) {
                            val isAdminResponder = ticketOwnerId != user.uid && adminRepo.checkIsAdmin()
                            val res = studentRepo.sendSupportMessage(
                                ticketId = ticketId,
                                ticketOwnerId = ticketOwnerId,
                                senderName = if (isAdminResponder) "Equipe FUTURE" else senderDisplayName,
                                senderPhotoUrl = senderPhoto,
                                fromAdmin = isAdminResponder,
                                text = replyText,
                                attachmentName = null,
                                imageUrl = null
                            )
                            if (res.isSuccess && isAdminResponder) {
                                adminRepo.updateTicketStatus(ticketId, TicketStatus.IN_PROGRESS)
                            }
                            res
                        } else {
                            val ticketCategory = when (category) {
                                NotificationCategory.ENROLLMENT,
                                NotificationCategory.LESSON -> "Cursos"
                                NotificationCategory.PURCHASE,
                                NotificationCategory.SUBSCRIPTION -> "Pagamentos"
                                NotificationCategory.CERTIFICATE,
                                NotificationCategory.ASSESSMENT -> "Certificados"
                                else -> "Geral"
                            }
                            studentRepo.createSupportTicket(
                                userName = senderDisplayName,
                                userPhotoUrl = senderPhoto,
                                subject = "Re: ${notifTitle.take(120)}",
                                category = ticketCategory,
                                initialMessage = replyText,
                                attachmentName = null,
                                imageUrl = null
                            ).map { Unit }
                        }

                        if (firestoreNotifId.isNotBlank() && !isLocalAdminAlert) {
                            runCatching {
                                studentRepo.markNotificationRead(firestoreNotifId)
                                PreferencesManager(appContext).markNotificationIdsSeen(listOf(firestoreNotifId))
                            }
                        }

                        val feedbackText = if (sendResult.isSuccess) {
                            replyText
                        } else {
                            sendResult.exceptionOrNull()?.localizedMessage ?: "Não foi possível enviar sua resposta."
                        }

                        NotificationHelper.postReplyConfirmation(
                            context = appContext,
                            systemNotifId = systemNotifId,
                            channelId = NotificationHelper.resolveChannelId(category),
                            conversationTitle = conversationTitle,
                            originalSenderName = senderName,
                            originalBody = notifBody,
                            replyAuthorName = if (sendResult.isSuccess) "Você" else "Aviso FUTURE",
                            replyText = feedbackText,
                            targetRoute = targetRoute
                        )
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
