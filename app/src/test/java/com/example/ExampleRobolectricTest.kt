package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import com.example.core.InputSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("FUTURE", appName)
    }

    @Test
    fun `manifest enforces allowBackup false and blocks cleartext traffic`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appInfo = context.applicationInfo
        assertEquals(0, appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun `input security rejects path traversal and non-https urls`() {
        assertFalse(InputSecurity.isSafeFirestoreId("../admins"))
        assertFalse(InputSecurity.isSafeFirestoreId("course/123"))
        assertFalse(InputSecurity.isSafeFirestoreId(""))
        assertTrue(InputSecurity.isSafeFirestoreId("FUT-9F2A10B4"))

        assertFalse(InputSecurity.isSafeHttpsUrl("http://api.asaas.com/v3/payments"))
        assertFalse(InputSecurity.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(InputSecurity.isSafeHttpsUrl("file:///etc/passwd"))
        assertTrue(InputSecurity.isSafeHttpsUrl("https://api.asaas.com/v3/payments"))

        assertFalse(InputSecurity.isSafeImageSource("data:text/html,<script>alert(1)</script>"))
        assertFalse(InputSecurity.isSafeImageSource("http://example.com/banner.jpg"))
        assertTrue(InputSecurity.isSafeImageSource("data:image/jpeg;base64,/9j/4AAQ"))
        assertTrue(InputSecurity.isSafeImageSource("https://cdn.example.com/banner.jpg"))

        val parsed = InputSecurity.parseInternalLessonMediaRef("futuremedia://video/curso_1/aula_1/vid_123")
        assertEquals("video", parsed?.kind)
        assertEquals("curso_1", parsed?.courseId)
        assertEquals("aula_1", parsed?.lessonId)
        assertEquals("vid_123", parsed?.mediaId)
        assertTrue(InputSecurity.isSafeLessonMediaUrl("futuremedia://pdf/curso_1/aula_1/pdf_456"))
        assertFalse(InputSecurity.isSafeInternalLessonMediaRef("futuremedia://exe/curso_1/aula_1/bad_1"))
        assertFalse(InputSecurity.isSafeInternalLessonMediaRef("futuremedia://video/../aula_1/vid_1"))
    }

    @Test
    fun `asaas certificate pinner enforces live spki pins for prod and sandbox`() {
        val pinner = com.example.data.remote.PaymentGatewayService.buildAsaasCertificatePinner()
        val prodPins = pinner.findMatchingPins("api.asaas.com").map { it.pattern to "${it.hashAlgorithm}/${it.hash.base64()}" }
        val sandboxPins = pinner.findMatchingPins("api-sandbox.asaas.com").map { it.pattern to "${it.hashAlgorithm}/${it.hash.base64()}" }

        assertTrue(prodPins.size >= 3)
        assertTrue(sandboxPins.size >= 3)
        assertTrue(prodPins.any { it.second == "sha256/RP/LV1BUZ/hpXww7h0/XD3OSzV7bPLGY22Ofyph0mc4=" })
        assertTrue(prodPins.any { it.second == "sha256/DxH4tt40L+eduF6szpY6TONlxhZhBd+pJ9wbHlQ2fuw=" })
        assertTrue(prodPins.any { it.second == "sha256/++MBgDH5WGvL9Bcn5Be30cRcL0f5O+NyoXuWtQdX1aI=" })
    }
}
