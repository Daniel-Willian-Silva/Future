package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.model.AppNotification
import com.example.domain.model.NotificationCategory
import com.example.domain.model.UserProfile
import com.example.ui.navigation.Routes

object NotificationHelper {
    const val CHANNEL_MESSAGES = "future_messages"
    const val CHANNEL_ACTIVITIES = "future_activities"
    const val CHANNEL_ANNOUNCEMENTS = "future_announcements"

    const val EXTRA_TARGET_ROUTE = "future_target_route"
    const val EXTRA_NOTIFICATION_ID = "future_notification_id"
    const val EXTRA_NOTIFICATION_TITLE = "future_notification_title"
    const val EXTRA_NOTIFICATION_BODY = "future_notification_body"
    const val EXTRA_NOTIFICATION_CATEGORY = "future_notification_category"
    const val EXTRA_SYSTEM_NOTIF_ID = "future_system_notif_id"
    const val EXTRA_TICKET_ID = "future_ticket_id"
    const val EXTRA_TICKET_OWNER_ID = "future_ticket_owner_id"
    const val EXTRA_SENDER_NAME = "future_sender_name"
    const val EXTRA_CONVERSATION_TITLE = "future_conversation_title"
    const val EXTRA_IS_LOCAL_ADMIN_ALERT = "future_is_local_admin_alert"

    const val ACTION_MARK_READ = "com.example.FUTURE_NOTIF_MARK_READ"
    const val ACTION_INLINE_REPLY = "com.example.FUTURE_NOTIF_INLINE_REPLY"
    const val KEY_TEXT_REPLY = "future_key_text_reply"

    private const val FUTURE_BADGE_ACCENT = 0xFF2563EB.toInt()

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channels = listOf(
            NotificationChannel(
                CHANNEL_MESSAGES,
                "Mensagens e Suporte",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Respostas de chamados e mensagens recebidas no atendimento FUTURE."
            },
            NotificationChannel(
                CHANNEL_ACTIVITIES,
                "Atividades e Lançamentos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Novos cursos, planos, correções, matrículas e certificados emitidos."
            },
            NotificationChannel(
                CHANNEL_ANNOUNCEMENTS,
                "Novidades e Comunicados",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Comunicados gerais e novidades da plataforma FUTURE."
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun resolveTargetRoute(notification: AppNotification): String {
        val explicit = notification.targetRoute?.trim().orEmpty()
        if (explicit.isNotBlank()) return explicit
        return when (safeEnumValueOf(notification.category, NotificationCategory.ADMIN)) {
            NotificationCategory.SUPPORT -> Routes.SUPPORT
            NotificationCategory.ASSESSMENT -> Routes.ASSESSMENTS
            NotificationCategory.CERTIFICATE -> Routes.CERTIFICATES
            NotificationCategory.ENROLLMENT,
            NotificationCategory.LESSON -> Routes.MY_LEARNING
            NotificationCategory.PURCHASE -> Routes.CART_CHECKOUT
            NotificationCategory.SUBSCRIPTION -> Routes.SUBSCRIPTIONS
            NotificationCategory.ADMIN -> Routes.NOTIFICATIONS
        }
    }

    fun extractTicketRef(targetRoute: String): Pair<String, String>? {
        if (!targetRoute.startsWith("support/")) return null
        val parts = targetRoute.removePrefix("support/").split("/")
        val ticketId = parts.getOrNull(0)?.trim().orEmpty()
        if (ticketId.isBlank() || !InputSecurity.isSafeFirestoreId(ticketId)) return null
        val ownerId = parts.getOrNull(1)?.trim().orEmpty()
        return ticketId to ownerId
    }

    fun showSystemNotification(
        context: Context,
        notification: AppNotification,
        profile: UserProfile?
    ): Boolean {
        if (profile != null && !profile.notificationsEnabled) return false
        val category = safeEnumValueOf(notification.category, NotificationCategory.ADMIN)
        if (profile != null &&
            !profile.promoNotificationsEnabled &&
            category == NotificationCategory.ADMIN &&
            notification.title.contains("Novidade", ignoreCase = true)
        ) {
            return false
        }
        if (!hasNotificationPermission(context)) return false

        val targetRoute = resolveTargetRoute(notification)
        val ticketRef = extractTicketRef(targetRoute)
        val conversationTitle = resolveConversationTitle(notification.title, category)
        val senderName = resolveSenderName(notification.title, category)
        val body = notification.body.ifBlank { "Nova atualização na plataforma FUTURE." }
        val timestampMillis = notification.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        val channelId = resolveChannelId(category)
        val systemNotifId = notification.id.ifBlank { "$conversationTitle|$body" }.hashCode()

        return postStyledNotification(
            context = context,
            systemNotifId = systemNotifId,
            firestoreNotificationId = notification.id,
            channelId = channelId,
            category = category,
            conversationTitle = conversationTitle,
            senderName = senderName,
            body = body,
            timestampMillis = timestampMillis,
            targetRoute = targetRoute,
            ticketId = ticketRef?.first,
            ticketOwnerId = ticketRef?.second,
            viewerName = profile?.fullName?.takeIf { it.isNotBlank() } ?: "Você",
            viewerKey = profile?.userId?.takeIf { it.isNotBlank() } ?: "future_user",
            isLocalAdminAlert = false
        )
    }

    fun showAdminSystemNotification(
        context: Context,
        uniqueKey: String,
        title: String,
        body: String,
        senderName: String,
        targetRoute: String,
        ticketId: String? = null,
        ticketOwnerId: String? = null,
        adminProfile: UserProfile? = null
    ): Boolean {
        if (adminProfile != null && !adminProfile.notificationsEnabled) return false
        if (!hasNotificationPermission(context)) return false

        val systemNotifId = ("admin_$uniqueKey").hashCode()
        return postStyledNotification(
            context = context,
            systemNotifId = systemNotifId,
            firestoreNotificationId = "",
            channelId = CHANNEL_MESSAGES,
            category = NotificationCategory.SUPPORT,
            conversationTitle = title.ifBlank { "ATENDIMENTO FUTURE" },
            senderName = senderName.ifBlank { "Aluno FUTURE" },
            body = body.ifBlank { "Nova atividade aguardando verificação." },
            timestampMillis = System.currentTimeMillis(),
            targetRoute = targetRoute,
            ticketId = ticketId,
            ticketOwnerId = ticketOwnerId,
            viewerName = adminProfile?.fullName?.takeIf { it.isNotBlank() } ?: "Equipe FUTURE",
            viewerKey = adminProfile?.userId?.takeIf { it.isNotBlank() } ?: "future_admin",
            isLocalAdminAlert = true
        )
    }

    fun postReplyConfirmation(
        context: Context,
        systemNotifId: Int,
        channelId: String,
        conversationTitle: String,
        originalSenderName: String,
        originalBody: String,
        replyAuthorName: String,
        replyText: String,
        targetRoute: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            systemNotifId + 31,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val groupAvatar = createFutureConversationAvatar(context)
        val senderAvatar = createSenderAvatar(context, NotificationCategory.SUPPORT)
        val replyAvatar = createSenderAvatar(context, NotificationCategory.ADMIN)

        val mePerson = Person.Builder()
            .setName(replyAuthorName.ifBlank { "Você" })
            .setKey("future_me")
            .apply {
                if (replyAvatar != null) {
                    setIcon(IconCompat.createWithBitmap(replyAvatar))
                }
            }
            .build()

        val otherPerson = Person.Builder()
            .setName(originalSenderName.ifBlank { "Equipe FUTURE" })
            .setKey("future_sender")
            .apply {
                if (senderAvatar != null) {
                    setIcon(IconCompat.createWithBitmap(senderAvatar))
                }
            }
            .build()

        val style = NotificationCompat.MessagingStyle(mePerson)
            .setGroupConversation(true)
            .setConversationTitle(conversationTitle)
            .addMessage(originalBody, System.currentTimeMillis() - 1000L, otherPerson)
            .addMessage(replyText, System.currentTimeMillis(), mePerson)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif_future_f)
            .setColor(FUTURE_BADGE_ACCENT)
            .apply {
                if (groupAvatar != null) {
                    setLargeIcon(groupAvatar)
                }
            }
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(contentPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        runCatching {
            NotificationManagerCompat.from(context).notify(systemNotifId, builder.build())
        }
    }

    private fun postStyledNotification(
        context: Context,
        systemNotifId: Int,
        firestoreNotificationId: String,
        channelId: String,
        category: NotificationCategory,
        conversationTitle: String,
        senderName: String,
        body: String,
        timestampMillis: Long,
        targetRoute: String,
        ticketId: String?,
        ticketOwnerId: String?,
        viewerName: String,
        viewerKey: String,
        isLocalAdminAlert: Boolean
    ): Boolean {
        ensureChannels(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            if (firestoreNotificationId.isNotBlank()) {
                putExtra(EXTRA_NOTIFICATION_ID, firestoreNotificationId)
            }
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            systemNotifId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markReadIntent = Intent(context, FutureNotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_READ
            putExtra(EXTRA_SYSTEM_NOTIF_ID, systemNotifId)
            putExtra(EXTRA_NOTIFICATION_ID, firestoreNotificationId)
            putExtra(EXTRA_IS_LOCAL_ADMIN_ALERT, isLocalAdminAlert)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            systemNotifId + 101,
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val replyIntent = Intent(context, FutureNotificationActionReceiver::class.java).apply {
            action = ACTION_INLINE_REPLY
            putExtra(EXTRA_SYSTEM_NOTIF_ID, systemNotifId)
            putExtra(EXTRA_NOTIFICATION_ID, firestoreNotificationId)
            putExtra(EXTRA_NOTIFICATION_TITLE, conversationTitle)
            putExtra(EXTRA_NOTIFICATION_BODY, body)
            putExtra(EXTRA_NOTIFICATION_CATEGORY, category.name)
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            putExtra(EXTRA_SENDER_NAME, senderName)
            putExtra(EXTRA_CONVERSATION_TITLE, conversationTitle)
            putExtra(EXTRA_IS_LOCAL_ADMIN_ALERT, isLocalAdminAlert)
            if (!ticketId.isNullOrBlank()) {
                putExtra(EXTRA_TICKET_ID, ticketId)
            }
            if (!ticketOwnerId.isNullOrBlank()) {
                putExtra(EXTRA_TICKET_OWNER_ID, ticketOwnerId)
            }
        }
        val replyMutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            systemNotifId + 202,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or replyMutableFlag
        )

        val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("Responder...")
            .build()

        val markReadAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notif_future_f,
            "Marcar como lida",
            markReadPendingIntent
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setShowsUserInterface(false)
            .build()

        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notif_future_f,
            "Responder",
            replyPendingIntent
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .build()

        val groupAvatar = createFutureConversationAvatar(context)
        val senderAvatar = createSenderAvatar(context, category)

        val mePerson = Person.Builder()
            .setName(viewerName)
            .setKey(viewerKey)
            .build()

        val senderPerson = Person.Builder()
            .setName(senderName)
            .setKey("sender_${category.name}_${senderName.hashCode()}")
            .apply {
                if (senderAvatar != null) {
                    setIcon(IconCompat.createWithBitmap(senderAvatar))
                }
            }
            .build()

        val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
            .setGroupConversation(true)
            .setConversationTitle(conversationTitle)
            .addMessage(body, timestampMillis, senderPerson)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif_future_f)
            .setColor(FUTURE_BADGE_ACCENT)
            .apply {
                if (groupAvatar != null) {
                    setLargeIcon(groupAvatar)
                }
            }
            .setContentTitle(conversationTitle)
            .setContentText(body)
            .setStyle(messagingStyle)
            .addAction(markReadAction)
            .addAction(replyAction)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(contentPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        return runCatching {
            NotificationManagerCompat.from(context).notify(systemNotifId, builder.build())
            true
        }.getOrDefault(false)
    }

    fun resolveChannelId(category: NotificationCategory): String = when (category) {
        NotificationCategory.SUPPORT -> CHANNEL_MESSAGES
        NotificationCategory.ADMIN -> CHANNEL_ANNOUNCEMENTS
        else -> CHANNEL_ACTIVITIES
    }

    private fun resolveConversationTitle(rawTitle: String, category: NotificationCategory): String {
        val clean = rawTitle.trim()
        if (clean.isNotBlank()) return clean
        return when (category) {
            NotificationCategory.SUPPORT -> "CHAMADOS FUTURE"
            NotificationCategory.ADMIN -> "COMUNICADOS FUTURE"
            NotificationCategory.ENROLLMENT -> "NOVOS CURSOS"
            NotificationCategory.SUBSCRIPTION -> "PLANOS VIP"
            NotificationCategory.ASSESSMENT -> "AVALIAÇÕES FUTURE"
            NotificationCategory.CERTIFICATE -> "CERTIFICADOS FUTURE"
            NotificationCategory.PURCHASE -> "FINANCEIRO FUTURE"
            NotificationCategory.LESSON -> "AULAS FUTURE"
        }
    }

    private fun resolveSenderName(rawTitle: String, category: NotificationCategory): String {
        return when (category) {
            NotificationCategory.SUPPORT -> {
                if (rawTitle.contains("Denúncia", ignoreCase = true)) "Moderação FUTURE"
                else "Equipe FUTURE"
            }
            NotificationCategory.ADMIN -> {
                if (rawTitle.contains("Feed", ignoreCase = true)) "Feed FUTURE"
                else "Comunicado FUTURE"
            }
            NotificationCategory.ENROLLMENT -> {
                if (rawTitle.contains("Novo curso", ignoreCase = true)) "Catálogo FUTURE"
                else "Matrículas FUTURE"
            }
            NotificationCategory.SUBSCRIPTION -> "Planos VIP"
            NotificationCategory.ASSESSMENT -> "Avaliações FUTURE"
            NotificationCategory.CERTIFICATE -> "Secretaria FUTURE"
            NotificationCategory.PURCHASE -> "Financeiro FUTURE"
            NotificationCategory.LESSON -> "Aulas FUTURE"
        }
    }

    private fun createFutureConversationAvatar(context: Context): Bitmap? {
        return runCatching {
            val sizePx = (context.resources.displayMetrics.density * 52f).toInt().coerceIn(96, 192)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val radius = sizePx / 2f

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    sizePx.toFloat(),
                    sizePx.toFloat(),
                    intArrayOf(0xFF060B16.toInt(), 0xFF102444.toInt(), 0xFF0A162C.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(radius, radius, radius - 2f, bgPaint)

            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sizePx * 0.3f,
                    sizePx * 0.25f,
                    sizePx * 0.7f,
                    intArrayOf(0x5538BDF8.toInt(), 0x0038BDF8),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(radius, radius, radius - 2f, glowPaint)

            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (sizePx * 0.045f).coerceAtLeast(2f)
                shader = LinearGradient(
                    0f,
                    0f,
                    sizePx.toFloat(),
                    sizePx.toFloat(),
                    intArrayOf(0xCCFFFFFF.toInt(), 0x9938BDF8.toInt(), 0x55FFFFFF.toInt()),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            val inset = rimPaint.strokeWidth / 2f + 1f
            canvas.drawOval(RectF(inset, inset, sizePx - inset, sizePx - inset), rimPaint)

            val logoDrawable = ContextCompat.getDrawable(context, R.drawable.ic_future_logo_f)?.mutate()
            if (logoDrawable != null) {
                logoDrawable.setTint(0xFFFFFFFF.toInt())
                val pad = (sizePx * 0.24f).toInt()
                logoDrawable.setBounds(pad, pad, sizePx - pad, sizePx - pad)
                logoDrawable.draw(canvas)
            }
            bitmap
        }.getOrNull()
    }

    private fun createSenderAvatar(context: Context, category: NotificationCategory): Bitmap? {
        return runCatching {
            val sizePx = (context.resources.displayMetrics.density * 46f).toInt().coerceIn(88, 176)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val radius = sizePx / 2f

            val (topColor, midColor, ringColor) = when (category) {
                NotificationCategory.SUPPORT -> Triple(0xFF0B1F3A.toInt(), 0xFF1D4ED8.toInt(), 0xCC60A5FA.toInt())
                NotificationCategory.ENROLLMENT,
                NotificationCategory.LESSON -> Triple(0xFF0A2239.toInt(), 0xFF0284C7.toInt(), 0xCC38BDF8.toInt())
                NotificationCategory.SUBSCRIPTION,
                NotificationCategory.PURCHASE -> Triple(0xFF0A2922.toInt(), 0xFF059669.toInt(), 0xCC34D399.toInt())
                NotificationCategory.CERTIFICATE -> Triple(0xFF1E1B4B.toInt(), 0xFF4F46E5.toInt(), 0xCCA5B4FC.toInt())
                NotificationCategory.ASSESSMENT -> Triple(0xFF2B1D0B.toInt(), 0xFFD97706.toInt(), 0xCCFBBF24.toInt())
                NotificationCategory.ADMIN -> Triple(0xFF0E172A.toInt(), 0xFF2563EB.toInt(), 0xCC93C5FD.toInt())
            }

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    sizePx.toFloat(),
                    sizePx.toFloat(),
                    intArrayOf(topColor, midColor, 0xFF070C17.toInt()),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(radius, radius, radius - 2f, bgPaint)

            val glassSheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sizePx * 0.35f,
                    sizePx * 0.2f,
                    sizePx * 0.6f,
                    intArrayOf(0x66FFFFFF.toInt(), 0x00FFFFFF),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(radius, radius, radius - 2f, glassSheen)

            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (sizePx * 0.05f).coerceAtLeast(2f)
                color = ringColor
            }
            val inset = rimPaint.strokeWidth / 2f + 1f
            canvas.drawOval(RectF(inset, inset, sizePx - inset, sizePx - inset), rimPaint)

            val logoDrawable = ContextCompat.getDrawable(context, R.drawable.ic_future_logo_f)?.mutate()
            if (logoDrawable != null) {
                logoDrawable.setTint(0xFFFFFFFF.toInt())
                val pad = (sizePx * 0.27f).toInt()
                logoDrawable.setBounds(pad, pad, sizePx - pad, sizePx - pad)
                logoDrawable.draw(canvas)
            }
            bitmap
        }.getOrNull()
    }
}
