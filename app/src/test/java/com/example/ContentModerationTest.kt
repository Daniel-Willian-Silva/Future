package com.example

import com.example.core.ContentModeration
import com.example.core.ModerationViolationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentModerationTest {

    @Test
    fun `allows normal educational messages and technical terms`() {
        val validMessages = listOf(
            "Olá! Como faço para calcular a curva ABC no Excel?",
            "Estou com dúvida na aula de computador e pausa do módulo 2.",
            "Excelente pauta sobre reputação corporativa e cálculo de estoque.",
            "Obrigado pelo retorno rápido no suporte!"
        )
        validMessages.forEach { msg ->
            val result = ContentModeration.moderateText(msg)
            assertTrue("Should allow '$msg'", result.allowed)
        }
    }

    @Test
    fun `blocks profanity including accented and leetspeak obfuscations`() {
        val blocked = listOf(
            "isso é uma merda",
            "seu 1d10t@ sem noção",
            "p.o.r.r.a de sistema",
            "que p0rr4 é essa"
        )
        blocked.forEach { msg ->
            val result = ContentModeration.moderateText(msg)
            assertFalse("Should block '$msg'", result.allowed)
            assertEquals(ModerationViolationType.PROFANITY, result.violationType)
        }
    }

    @Test
    fun `blocks external links emails social handles and phone numbers`() {
        val linkResult = ContentModeration.moderateText("Acesse https://site-externo.com/gratis")
        assertFalse(linkResult.allowed)
        assertEquals(ModerationViolationType.PERSONAL_CONTACT, linkResult.violationType)

        val emailResult = ContentModeration.moderateText("Me escreve em aluno.teste@gmail.com")
        assertFalse(emailResult.allowed)
        assertEquals(ModerationViolationType.PERSONAL_CONTACT, emailResult.violationType)

        val socialResult = ContentModeration.moderateText("Segue lá @meuperfil_oficial")
        assertFalse(socialResult.allowed)
        assertEquals(ModerationViolationType.PERSONAL_CONTACT, socialResult.violationType)

        val phoneResult = ContentModeration.moderateText("Meu número é (11) 98765-4321")
        assertFalse(phoneResult.allowed)
        assertEquals(ModerationViolationType.PHONE_NUMBER, phoneResult.violationType)
    }
}
