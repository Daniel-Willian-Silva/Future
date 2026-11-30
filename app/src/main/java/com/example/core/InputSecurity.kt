package com.example.core

import android.net.Uri

/**
 * Validadores de entrada compatíveis com OWASP MASVS para prevenir
 * path traversal no Firestore e esquemas inseguros (http://, javascript:, file://).
 */
object InputSecurity {
    private val firestoreIdPattern = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

    fun isSafeFirestoreId(raw: String): Boolean = firestoreIdPattern.matches(raw.trim())

    fun requireSafeFirestoreId(raw: String, fieldName: String = "ID"): String {
        val clean = raw.trim()
        require(firestoreIdPattern.matches(clean)) {
            "$fieldName inválido ou contém caracteres não permitidos."
        }
        return clean
    }

    fun isSafeHttpsUrl(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.trim()
        return scheme == "https" && !host.isNullOrBlank()
    }

    data class InternalLessonMediaRef(
        val kind: String,
        val courseId: String,
        val lessonId: String,
        val mediaId: String
    ) {
        val normalizedKind: String
            get() = kind.uppercase()
    }

    private val internalMediaRefPattern =
        Regex("^futuremedia://(video|pdf)/([a-zA-Z0-9_\\-]{1,128})/([a-zA-Z0-9_\\-]{1,128})/([a-zA-Z0-9_\\-]{1,128})$")

    fun parseInternalLessonMediaRef(raw: String?): InternalLessonMediaRef? {
        val trimmed = raw?.trim().orEmpty()
        val match = internalMediaRefPattern.matchEntire(trimmed) ?: return null
        return InternalLessonMediaRef(
            kind = match.groupValues[1].lowercase(),
            courseId = match.groupValues[2],
            lessonId = match.groupValues[3],
            mediaId = match.groupValues[4]
        )
    }

    fun isSafeInternalLessonMediaRef(raw: String?): Boolean = parseInternalLessonMediaRef(raw) != null

    fun isSafeLessonMediaUrl(raw: String?): Boolean =
        isSafeInternalLessonMediaRef(raw) || isSafeHttpsUrl(raw)

    fun isSafeImageSource(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return false
        if (trimmed.startsWith("data:image/jpeg;base64,", ignoreCase = true) ||
            trimmed.startsWith("data:image/png;base64,", ignoreCase = true) ||
            trimmed.startsWith("data:image/webp;base64,", ignoreCase = true) ||
            trimmed.startsWith("data:image/gif;base64,", ignoreCase = true)
        ) {
            return trimmed.length <= 450_000
        }
        return isSafeHttpsUrl(trimmed)
    }
}
