package com.example

import com.example.core.AppErrorLogger
import com.example.domain.model.AttendanceStatus
import com.example.domain.model.Course
import com.example.domain.model.LessonAttendance
import com.example.domain.model.calculateCourseCertificateProgressPercent
import com.example.domain.model.formatWorkloadMinutesFull
import com.example.domain.model.formatWorkloadMinutesShort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceAndCertificateTest {

    @Test
    fun `attendance requires strictly more than 1 hour for PRESENT`() {
        val atExactlyOneHour = LessonAttendance(
            attendedSeconds = 3600L,
            attendanceStatus = AttendanceStatus.ABSENT.name
        )
        assertFalse(atExactlyOneHour.isPresent)
        assertEquals(1L, atExactlyOneHour.remainingSecondsForPresence)

        val spoofedStatusAtOneHour = LessonAttendance(
            attendedSeconds = 3600L,
            attendanceStatus = AttendanceStatus.PRESENT.name
        )
        assertFalse(spoofedStatusAtOneHour.isPresent)

        val pastOneHour = LessonAttendance(
            attendedSeconds = 3601L,
            attendanceStatus = AttendanceStatus.PRESENT.name
        )
        assertTrue(pastOneHour.isPresent)
        assertEquals(0L, pastOneHour.remainingSecondsForPresence)
    }

    @Test
    fun `custom course minutes control certificate study progress and formatting`() {
        val shortCourse = Course(workloadHours = 1L, workloadMinutes = 15L)
        assertEquals(15L, shortCourse.effectiveWorkloadMinutes)
        assertEquals(900L, shortCourse.requiredStudySeconds)
        assertEquals("15min", shortCourse.formatWorkloadShort())
        assertEquals("15 minutos", shortCourse.formatWorkloadFull())

        assertEquals(0L, calculateCourseCertificateProgressPercent(0L, 15L))
        assertEquals(50L, calculateCourseCertificateProgressPercent(450L, 15L))
        assertEquals(100L, calculateCourseCertificateProgressPercent(900L, 15L))
        assertEquals(100L, calculateCourseCertificateProgressPercent(1200L, 15L))

        val mixedCourse = Course(workloadHours = 2L, workloadMinutes = 90L)
        assertEquals("1h 30m", formatWorkloadMinutesShort(mixedCourse.effectiveWorkloadMinutes))
        assertEquals("1h 30min", formatWorkloadMinutesFull(mixedCourse.effectiveWorkloadMinutes))

        val legacyCourse = Course(workloadHours = 20L, workloadMinutes = null)
        assertEquals(1200L, legacyCourse.effectiveWorkloadMinutes)
        assertEquals("20h", legacyCourse.formatWorkloadShort())
    }

    @Test
    fun `error logger strips emails tokens numeric identifiers and query params`() {
        val raw = "Falha para aluno@future.edu.br com Bearer abc123xyz e CPF 12345678901 em https://api.future.edu/v1/auth?token=secret"
        val sanitized = AppErrorLogger.sanitizeErrorText(raw)

        assertFalse(sanitized.contains("aluno@future.edu.br"))
        assertFalse(sanitized.contains("abc123xyz"))
        assertFalse(sanitized.contains("12345678901"))
        assertFalse(sanitized.contains("token=secret"))
        assertTrue(sanitized.contains("[EMAIL_REMOVIDO]"))
        assertTrue(sanitized.contains("[SEGREDO_REMOVIDO]"))
        assertTrue(sanitized.contains("[NUM_REMOVIDO]"))
        assertTrue(sanitized.contains("[PARAMS_REMOVIDOS]"))
    }
}
