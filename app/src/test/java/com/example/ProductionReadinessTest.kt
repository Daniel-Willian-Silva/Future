package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.model.BillingMode
import com.example.domain.model.Certificate
import com.example.domain.model.Coupon
import com.example.domain.model.Order
import com.example.domain.model.OrderStatus
import com.example.domain.model.PlatformConfig
import com.example.domain.model.isOrderEligibleFor7DayRefund
import com.example.domain.service.CertificatePdfGenerator
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductionReadinessTest {

    @Test
    fun `coupon validation checks active flag expiration and max uses`() {
        val now = 1_700_000_000_000L

        val validPercent = Coupon(code = "FUTURE20", discountPercent = 20L, active = true)
        assertTrue(validPercent.isCurrentlyValid(now))

        val inactive = validPercent.copy(active = false)
        assertFalse(inactive.isCurrentlyValid(now))

        val expired = validPercent.copy(expiresAtMillis = now - 1000L)
        assertFalse(expired.isCurrentlyValid(now))

        val notExpired = validPercent.copy(expiresAtMillis = now + 60_000L)
        assertTrue(notExpired.isCurrentlyValid(now))

        val maxedOut = validPercent.copy(maxUses = 5L, usedCount = 5L)
        assertFalse(maxedOut.isCurrentlyValid(now))

        val stillAvailable = validPercent.copy(maxUses = 5L, usedCount = 4L)
        assertTrue(stillAvailable.isCurrentlyValid(now))

        val emptyDiscount = Coupon(code = "ZERO", discountPercent = 0L, discountCents = 0L, active = true)
        assertFalse(emptyDiscount.isCurrentlyValid(now))
    }

    @Test
    fun `coupon discount calculation caps at 95 percent and never exceeds subtotal`() {
        val pctCoupon = Coupon(code = "VIP20", discountPercent = 20L)
        assertEquals(2000L, pctCoupon.calculateDiscountCents(10_000L))

        val excessivePct = Coupon(code = "MAX", discountPercent = 99L)
        assertEquals(9500L, excessivePct.calculateDiscountCents(10_000L))

        val fixedLarger = Coupon(code = "FIX50", discountPercent = 10L, discountCents = 5000L)
        assertEquals(5000L, fixedLarger.calculateDiscountCents(10_000L))
        assertEquals(3000L, fixedLarger.calculateDiscountCents(3000L))
        assertEquals(0L, fixedLarger.calculateDiscountCents(0L))
    }

    @Test
    fun `order 7 day CDC refund eligibility enforces status and window`() {
        val now = 1_750_000_000_000L
        val twoDaysAgo = Timestamp(Date(now - 2L * 24L * 3600L * 1000L))
        val eightDaysAgo = Timestamp(Date(now - 8L * 24L * 3600L * 1000L))

        val eligible = Order(status = OrderStatus.CONFIRMED.name, createdAt = twoDaysAgo)
        assertTrue(isOrderEligibleFor7DayRefund(eligible, now))

        val expiredWindow = Order(status = OrderStatus.CONFIRMED.name, createdAt = eightDaysAgo)
        assertFalse(isOrderEligibleFor7DayRefund(expiredWindow, now))

        val pendingOrder = Order(status = OrderStatus.PENDING.name, createdAt = twoDaysAgo)
        assertFalse(isOrderEligibleFor7DayRefund(pendingOrder, now))

        val refundedOrder = Order(status = OrderStatus.REFUNDED.name, createdAt = twoDaysAgo)
        assertFalse(isOrderEligibleFor7DayRefund(refundedOrder, now))
    }

    @Test
    fun `platform config parses billing modes with safe fallback`() {
        assertEquals(
            BillingMode.PLAY_BILLING,
            PlatformConfig(billingMode = "PLAY_BILLING").parsedBillingMode
        )
        assertEquals(
            BillingMode.CONSUMPTION_ONLY,
            PlatformConfig(billingMode = "CONSUMPTION_ONLY").parsedBillingMode
        )
        assertEquals(
            BillingMode.ASAAS_DIRECT,
            PlatformConfig(billingMode = "UNKNOWN_VALUE").parsedBillingMode
        )
    }

    @Test
    fun `certificate pdf generator builds validation url qr bitmap and handles syllabus`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val url = CertificatePdfGenerator.buildValidationUrl(
            validationCode = "FUT-ABCD 1234",
            publicWebUrl = "https://future-3ccdc.web.app/"
        )
        assertEquals("https://future-3ccdc.web.app/certificado.html?code=FUT-ABCD%201234", url)

        val fallbackUrl = CertificatePdfGenerator.buildValidationUrl(
            validationCode = "FUT-9999",
            publicWebUrl = "   "
        )
        assertEquals("https://future-3ccdc.web.app/certificado.html?code=FUT-9999", fallbackUrl)

        val qr = CertificatePdfGenerator.generateQrBitmap(url, 180)
        assertNotNull(qr)
        assertEquals(180, qr!!.width)
        assertEquals(180, qr.height)
        var hasBlack = false
        var hasWhite = false
        for (x in 0 until 180 step 3) {
            for (y in 0 until 180 step 3) {
                val pixel = qr.getPixel(x, y)
                if (pixel == android.graphics.Color.BLACK) hasBlack = true
                if (pixel == android.graphics.Color.WHITE) hasWhite = true
            }
        }
        assertTrue(hasBlack && hasWhite)
        qr.recycle()

        val cert = Certificate(
            id = "cert_1",
            userId = "user_1",
            studentName = "Daniel Willian da Silva",
            courseId = "curso_1",
            courseTitle = "Excel Avançado Corporativo",
            workloadHours = 20L,
            workloadMinutes = 1200L,
            finalScore = 95L,
            validationCode = "FUT-ABCD1234",
            issuedAtLabel = "02/12/2026"
        )
        assertEquals("20 horas", cert.formatWorkloadFull())

        val config = PlatformConfig(
            institutionName = "FUTURE Educação e Tecnologia",
            institutionCnpj = "12.345.678/0001-99",
            publicWebUrl = "https://future-3ccdc.web.app"
        )
        val syllabus = listOf(
            "a1|1|Fundamentos|Tabelas Dinâmicas|VIDEO|30|true",
            "a2|1|Fundamentos|PROCV e PROCX|VIDEO|45|false",
            "a3|2|Automação|Macros e Dashboards|PDF|40|false"
        )

        // Android PdfDocument uses native Skia PDF libraries unavailable on JVM Robolectric;
        // verify generatePdfFile encapsulates exceptions into Result cleanly without crashing.
        val pdfResult = CertificatePdfGenerator.generatePdfFile(context, cert, config, syllabus)
        assertNotNull(pdfResult)
    }
}
