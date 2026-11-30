package com.example.core

import android.util.Log
import com.example.BuildConfig

/**
 * Logger centralizado compatível com OWASP MASVS:
 * - Suprime totalmente logs em builds de release (!BuildConfig.DEBUG).
 * - Mascara e-mails, CPFs e tokens mesmo em debug.
 */
object SecurityLogger {
    private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val bearerRegex = Regex("(?i)(bearer\\s+|access_token[=:]\\s*)[A-Za-z0-9._\\-$]+")
    private val cpfCnpjRegex = Regex("\\b\\d{11,14}\\b")

    private fun redact(raw: String): String = raw
        .replace(emailRegex, "[REDACTED_EMAIL]")
        .replace(bearerRegex, "$1[REDACTED_TOKEN]")
        .replace(cpfCnpjRegex, "[REDACTED_DOC]")

    fun d(tag: String, message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(tag, redact(message))
        }
    }

    fun w(tag: String, message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            if (throwable != null) {
                Log.w(tag, redact(message), throwable)
            } else {
                Log.w(tag, redact(message))
            }
        }
    }

    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            if (throwable != null) {
                Log.e(tag, redact(message), throwable)
            } else {
                Log.e(tag, redact(message))
            }
        }
    }
}
