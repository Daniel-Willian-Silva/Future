package com.example.core

import java.text.Normalizer

enum class ModerationViolationType(val userMessage: String) {
    PROFANITY("Mensagem bloqueada: evite palavras ofensivas, xingamentos ou linguagem imprópria."),
    PHONE_NUMBER("Mensagem bloqueada: não é permitido compartilhar números de telefone ou WhatsApp."),
    PERSONAL_CONTACT("Mensagem bloqueada: não é permitido compartilhar e-mails, links externos ou perfis sociais.")
}

data class ModerationResult(
    val allowed: Boolean,
    val violationType: ModerationViolationType? = null,
    val reason: String? = null
)

/**
 * Motor automático de moderação para comentários, chamados e mensagens de chat.
 * Detecta xingamentos diretos/disfarçados (acentos, leetspeak, separadores entre letras),
 * números de telefone e compartilhamento de contatos pessoais antes do envio.
 */
object ContentModeration {

    private val blockedWords = setOf(
        "porra", "caralho", "cacete", "puta", "puto", "putaria", "merda", "bosta",
        "foda", "foder", "fodase", "fudido", "arrombado", "arrombada", "corno",
        "corna", "otario", "otaria", "babaca", "idiota", "imbecil", "desgraca",
        "desgracado", "desgracada", "vagabundo", "vagabunda", "piranha", "vadia",
        "cuzinho", "cuzao", "cuzona", "viado", "bicha", "boiola", "macaco",
        "retardado", "retardada", "burro", "burra", "lixo", "escrot", "escroto",
        "escrota", "filhodaputa", "fdp", "pqp", "vsf", "tnc", "vtnc", "krl",
        "crlh", "bct", "buceta", "piroca", "pau", "pinto", "rola", "punheta",
        "siririca", "xota", "xoxota", "chupa", "boquete", "fuck", "shit",
        "bitch", "asshole", "bastard", "dick", "pussy", "whore", "slut"
    )

    // Evita falsos positivos comuns em termos técnicos/educacionais ("pausa", "pauta", "computador", etc.)
    private val falsePositiveExceptions = setOf(
        "pauta", "pautas", "pausa", "pausar", "pausado", "computador", "computacao",
        "disputa", "disputar", "reputacao", "amputacao", "imputar", "executar",
        "escutar", "escuta", "curriculo", "ocupacao", "ocupa", "cultura", "calculo"
    )

    private val contactHintRegex = Regex(
        "(?i)\\b(whats\\s*app|wpp|zap\\s*zap|zap|telegram|t\\.me|wa\\.me|instagram|insta|facebook|tiktok|discord|linkedin|skype|me\\s+chama\\s+no|meu\\s+n[uú]mero|meu\\s+cel(?:ular)?|fone|ddd)\\b"
    )
    private val emailRegex = Regex("[A-Za-z0-9._%+-]+\\s*(?:@|\\[at\\]|\\(at\\))\\s*[A-Za-z0-9.-]+\\s*(?:\\.|\\[dot\\])\\s*[A-Za-z]{2,}")
    private val socialHandleRegex = Regex("(^|\\s)@[A-Za-z0-9_.]{3,}")
    private val externalLinkRegex = Regex("(?i)(https?://|www\\.|wa\\.me/|t\\.me/|bit\\.ly/|tinyurl\\.com/)")
    private val phoneCandidateRegex = Regex("(?:\\+?\\d[\\s().\\-_*]*){8,15}")

    fun moderateText(rawText: String): ModerationResult {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return ModerationResult(allowed = true)
        }

        // 1. E-mails, links externos e @perfis sociais
        if (emailRegex.containsMatchIn(text) ||
            socialHandleRegex.containsMatchIn(text) ||
            externalLinkRegex.containsMatchIn(text)
        ) {
            return ModerationResult(
                allowed = false,
                violationType = ModerationViolationType.PERSONAL_CONTACT,
                reason = ModerationViolationType.PERSONAL_CONTACT.userMessage
            )
        }

        // 2. Telefones (inclusive formatados com espaços, pontos, traços, parênteses ou símbolos)
        if (containsPhoneNumber(text)) {
            return ModerationResult(
                allowed = false,
                violationType = ModerationViolationType.PHONE_NUMBER,
                reason = ModerationViolationType.PHONE_NUMBER.userMessage
            )
        }

        // 3. Convites ou menções para contato fora da plataforma (WhatsApp, redes sociais, DDD etc.)
        if (contactHintRegex.containsMatchIn(text)) {
            return ModerationResult(
                allowed = false,
                violationType = ModerationViolationType.PERSONAL_CONTACT,
                reason = ModerationViolationType.PERSONAL_CONTACT.userMessage
            )
        }

        // 3. Palavrões, ofensas e tentativas de burla (acentos, leetspeak, separação por pontos/espaços)
        if (containsProfanity(text)) {
            return ModerationResult(
                allowed = false,
                violationType = ModerationViolationType.PROFANITY,
                reason = ModerationViolationType.PROFANITY.userMessage
            )
        }

        return ModerationResult(allowed = true)
    }

    private fun containsPhoneNumber(text: String): Boolean {
        val cleaned = removeZeroWidthAndControl(text)
        val candidateMatches = phoneCandidateRegex.findAll(cleaned)
        for (match in candidateMatches) {
            val digitsOnly = match.value.filter { it.isDigit() }
            if (digitsOnly.length in 8..15) {
                return true
            }
        }
        // Também detecta dígitos soletrados com separadores (ex: 1 1 9 8 7 6 5 4 3 2 1)
        val totalDigits = cleaned.count { it.isDigit() }
        if (totalDigits >= 9 && cleaned.length <= 40) {
            val nonDigitSymbols = cleaned.count { !it.isDigit() && !it.isWhitespace() && it !in listOf('+', '-', '(', ')', '.', '_') }
            if (nonDigitSymbols <= 3) return true
        }
        return false
    }

    private fun containsProfanity(text: String): Boolean {
        val clean = removeZeroWidthAndControl(text)
        val normalizedWords = normalizeTokenWords(clean)

        for (word in normalizedWords) {
            if (word in falsePositiveExceptions) continue
            val collapsed = collapseRepeatedChars(word)
            if (word in blockedWords || collapsed in blockedWords) {
                return true
            }
            if (blockedWords.any { bad ->
                    bad.length >= 4 && (word.startsWith(bad) || collapsed.startsWith(bad))
                }
            ) {
                return true
            }
        }

        // Detecção de palavras separadas por espaços/pontos/traços: "p o r r a", "p.u.t.a", "f-d-p"
        val compactAll = normalizeForCompactCheck(clean)
        val compactCollapsed = collapseRepeatedChars(compactAll)
        val isSingleLongWordSafe = normalizedWords.size == 1 && normalizedWords.first() in falsePositiveExceptions
        if (!isSingleLongWordSafe) {
            val hasSepPattern = Regex("(?i)(?:\\b[\\p{L}\\d*@$!][\\s.\\-_*]+){2,}[\\p{L}\\d*@$!]\\b")
                .containsMatchIn(clean)
            if (hasSepPattern) {
                if (blockedWords.any { bad -> compactAll.contains(bad) || compactCollapsed.contains(bad) }) {
                    return true
                }
            }
        }

        return false
    }

    private fun removeZeroWidthAndControl(input: String): String =
        input.replace(Regex("[\\u200B-\\u200D\\uFEFF]"), "")

    private fun stripDiacritics(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    private fun replaceLeet(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase()) {
            val mapped = when (ch) {
                '0' -> 'o'
                '1', '!' -> 'i'
                '3' -> 'e'
                '4', '@' -> 'a'
                '5', '$' -> 's'
                '7' -> 't'
                '8' -> 'b'
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    private fun normalizeTokenWords(input: String): List<String> {
        val ascii = stripDiacritics(input)
        return ascii.split(Regex("\\s+"))
            .map { token ->
                val rawLetters = replaceLeet(token).filter { it.isLetter() }
                rawLetters
            }
            .filter { it.isNotEmpty() }
    }

    private fun normalizeForCompactCheck(input: String): String {
        val ascii = replaceLeet(stripDiacritics(input))
        return ascii.filter { it.isLetter() }
    }

    private fun collapseRepeatedChars(input: String): String {
        if (input.isEmpty()) return input
        val sb = StringBuilder(input.length)
        var prev: Char? = null
        for (ch in input) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }
}
