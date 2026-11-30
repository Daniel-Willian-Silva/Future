package com.example.core

import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    if (!BuildConfig.DEBUG) {
        return "${operationType.value}:${rootError.message.orEmpty().take(120)}"
    }

    val currentUser = Firebase.auth.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("signedIn", currentUser != null)
        put("emailVerified", currentUser?.isEmailVerified)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    SecurityLogger.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class AdminFirestoreOperationException(
    val stage: String,
    val path: String?,
    cause: Throwable
) : Exception(cause.message, cause)

fun unwrapFirestoreMessage(error: Throwable, fallback: String): String {
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val root = firestoreError ?: error
    return when {
        root.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true ->
            "Permissão insuficiente para esta operação. Verifique sua matrícula ou conta."
        root.message?.contains("UNAVAILABLE", ignoreCase = true) == true ->
            "Sem conexão com o servidor no momento. Tente novamente em instantes."
        else -> root.localizedMessage ?: fallback
    }
}

fun unwrapAdminFirestoreMessage(
    error: Throwable,
    defaultStage: String,
    fallback: String
): String {
    val opError = generateSequence(error) { it.cause }
        .filterIsInstance<AdminFirestoreOperationException>()
        .firstOrNull()
    val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val root = firestoreError ?: error
    val stage = opError?.stage ?: defaultStage
    val pathNote = opError?.path?.takeIf { it.isNotBlank() }?.let { " em '$it'" }.orEmpty()
    val accountEmail = Firebase.auth.currentUser?.email?.trim()?.takeIf { it.isNotBlank() } ?: "sem e-mail"
    return when {
        root.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true ->
            "Permissão negada no Firestore ao $stage$pathNote (conta: $accountEmail). Confira as regras publicadas no Firebase Console."
        root.message?.contains("UNAVAILABLE", ignoreCase = true) == true ->
            "Sem conexão com o servidor ao $stage. Tente novamente em instantes."
        else -> root.localizedMessage ?: fallback
    }
}
