package com.example.core

import android.content.Context
import android.os.Bundle
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.auth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class SystemErrorCategory(val label: String) {
    AUTH("Autenticação"),
    NETWORK("Rede"),
    LOADING("Carregamento"),
    DATABASE("Banco de Dados"),
    LESSON("Player / Aula"),
    MODERATION("Moderação"),
    GENERAL("Geral")
}

/**
 * Registra falhas técnicas no Firestore (`system_error_logs`), envia eventos sanitizados ao Crashlytics
 * e registra telemetria anônima no Firebase Analytics sem expor dados pessoais (LGPD).
 */
object AppErrorLogger {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val tokenRegex = Regex("(?i)(bearer\\s+|access_token[=:]\\s*|id_token[=:]\\s*|password[=:]\\s*|senha[=:]\\s*)[A-Za-z0-9._\\-$]+")
    private val digitsDocOrPhoneRegex = Regex("\\b\\d{8,14}\\b")
    private val urlQueryRegex = Regex("(https?://[^\\s?]+)\\?[^\\s]+")

    fun sanitizeErrorText(raw: String, maxLen: Int = 360): String {
        return raw.trim()
            .replace(emailRegex, "[EMAIL_REMOVIDO]")
            .replace(tokenRegex, "$1[SEGREDO_REMOVIDO]")
            .replace(digitsDocOrPhoneRegex, "[NUM_REMOVIDO]")
            .replace(urlQueryRegex, "$1?[PARAMS_REMOVIDOS]")
            .take(maxLen)
    }

    fun configureTelemetryUser(uid: String?) {
        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.setCrashlyticsCollectionEnabled(true)
            crashlytics.setUserId(uid.orEmpty())
        }
    }

    fun logAnalyticsEvent(context: Context, eventName: String, params: Map<String, String> = emptyMap()) {
        runCatching {
            val bundle = Bundle().apply {
                params.forEach { (k, v) ->
                    putString(k.take(40), sanitizeErrorText(v, 100))
                }
            }
            FirebaseAnalytics.getInstance(context.applicationContext).logEvent(eventName.take(40), bundle)
        }
    }

    fun logError(
        context: Context,
        category: SystemErrorCategory,
        component: String,
        description: String,
        metadata: String? = null
    ) {
        val cleanComponent = sanitizeErrorText(component, 80).ifBlank { "App" }
        val cleanDesc = sanitizeErrorText(description, 400).ifBlank { "Erro operacional" }
        val cleanMeta = metadata?.let { sanitizeErrorText(it, 240) }?.takeIf { it.isNotBlank() }

        SecurityLogger.w("AppErrorLogger", "[${category.name}] $cleanComponent: $cleanDesc")

        runCatching {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.log("[${category.name}] $cleanComponent: $cleanDesc")
            crashlytics.recordException(IllegalStateException("$cleanComponent: $cleanDesc"))
        }

        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        if (uid.isBlank()) return

        scope.launch {
            runCatching {
                val dbId = context.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("category", category.name)
                    put("component", cleanComponent)
                    put("description", cleanDesc)
                    if (cleanMeta != null) put("metadata", cleanMeta)
                    put("createdAt", FieldValue.serverTimestamp())
                }
                db.collection("system_error_logs").add(payload).await()
            }
        }
    }
}
