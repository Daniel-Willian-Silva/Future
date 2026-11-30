package com.example

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.test.core.app.ApplicationProvider
import com.example.core.NotificationHelper
import com.example.domain.model.AppNotification
import com.example.domain.model.NotificationCategory
import com.example.domain.model.UserProfile
import com.example.ui.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationHelperTest {

    @Test
    fun `showSystemNotification posts MessagingStyle with Marcar como lida and Responder actions`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val notif = AppNotification(
            id = "notif_support_1",
            userId = "user_1",
            title = "Chamado: Dúvida de Acesso",
            body = "Seu acesso foi liberado!",
            category = NotificationCategory.SUPPORT.name,
            targetRoute = Routes.supportTicket("ticket_abc", "user_1"),
            read = false
        )
        val profile = UserProfile(
            userId = "user_1",
            fullName = "Daniel Silva",
            notificationsEnabled = true,
            promoNotificationsEnabled = true
        )

        val posted = NotificationHelper.showSystemNotification(app, notif, profile)
        assertTrue(posted)

        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val postedNotifications = Shadows.shadowOf(nm).allNotifications
        assertEquals(1, postedNotifications.size)

        val systemNotif: Notification = postedNotifications.first()
        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(systemNotif)
        assertNotNull(style)
        assertTrue(style!!.isGroupConversation)
        assertEquals("Chamado: Dúvida de Acesso", style.conversationTitle?.toString())
        assertEquals(1, style.messages.size)
        assertEquals("Seu acesso foi liberado!", style.messages.first().text?.toString())
        assertEquals("Equipe FUTURE", style.messages.first().person?.name?.toString())

        val actions = systemNotif.actions ?: emptyArray()
        assertEquals(2, actions.size)
        assertEquals("Marcar como lida", actions[0].title?.toString())
        assertEquals("Responder", actions[1].title?.toString())
        assertTrue((actions[1].remoteInputs?.size ?: 0) == 1)
        assertNotNull(systemNotif.getLargeIcon())
    }

    @Test
    fun `extractTicketRef parses valid routes and rejects traversal`() {
        val parsed = NotificationHelper.extractTicketRef(Routes.supportTicket("tkt_99", "usr_12"))
        assertEquals("tkt_99" to "usr_12", parsed)

        assertNull(NotificationHelper.extractTicketRef("support/../admins"))
        assertNull(NotificationHelper.extractTicketRef(Routes.CATALOG))
    }

    @Test
    fun `resolveTargetRoute falls back accurately across categories`() {
        assertEquals(
            Routes.SUBSCRIPTIONS,
            NotificationHelper.resolveTargetRoute(AppNotification(category = NotificationCategory.SUBSCRIPTION.name))
        )
        assertEquals(
            Routes.MY_LEARNING,
            NotificationHelper.resolveTargetRoute(AppNotification(category = NotificationCategory.ENROLLMENT.name))
        )
        assertEquals(
            Routes.SUPPORT,
            NotificationHelper.resolveTargetRoute(AppNotification(category = NotificationCategory.SUPPORT.name))
        )
        assertEquals(
            Routes.courseDetail("kotlin_pro"),
            NotificationHelper.resolveTargetRoute(
                AppNotification(
                    category = NotificationCategory.ENROLLMENT.name,
                    targetRoute = Routes.courseDetail("kotlin_pro")
                )
            )
        )
    }
}
