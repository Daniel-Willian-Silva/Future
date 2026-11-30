package com.example

import com.example.core.LessonMediaStore
import com.example.core.SupportedImageFormat
import com.example.core.detectImageFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaUtilsTest {

    @Test
    fun `detects jpeg png gif and webp from magic bytes`() {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 1, 2, 3, 4, 5, 6, 7)
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 1)
        val gif = "GIF89a123456".toByteArray(Charsets.US_ASCII)
        val webp = "RIFF1234WEBP".toByteArray(Charsets.US_ASCII)

        assertEquals(SupportedImageFormat.JPEG, detectImageFormat(jpeg))
        assertEquals(SupportedImageFormat.PNG, detectImageFormat(png))
        assertEquals(SupportedImageFormat.GIF, detectImageFormat(gif))
        assertEquals(SupportedImageFormat.WEBP, detectImageFormat(webp))
    }

    @Test
    fun `rejects svg html executable and truncated headers`() {
        val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>".toByteArray()
        val html = "<html><script>alert(1)</script></html>".toByteArray()
        val shortBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())

        assertNull(detectImageFormat(svg))
        assertNull(detectImageFormat(html))
        assertNull(detectImageFormat(shortBytes))
    }

    @Test
    fun `detects valid pdf magic bytes and rejects non-pdf headers`() {
        val pdfBytes = "%PDF-1.7\n...".toByteArray(Charsets.US_ASCII)
        val fakePdf = "<html>%PDF-1.7</html>".toByteArray(Charsets.US_ASCII)
        val shortPdf = "%PDF".toByteArray(Charsets.US_ASCII)

        assertTrue(LessonMediaStore.isPdfMagicBytes(pdfBytes))
        assertFalse(LessonMediaStore.isPdfMagicBytes(fakePdf))
        assertFalse(LessonMediaStore.isPdfMagicBytes(shortPdf))
    }
}
