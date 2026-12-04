package com.example.core

import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.app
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

    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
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
    val code = firestoreError?.code
    val projectId = runCatching { Firebase.app.options.projectId }.getOrNull().orEmpty()
    val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
    val accountEmail = currentUser?.email?.trim()?.takeIf { it.isNotBlank() } ?: "não autenticado"
    val verifiedNote = if (currentUser != null && !currentUser.isEmailVerified) " - e-mail não verificado" else ""
    val diag = buildList {
        if (code != null) add("código: ${code.name}")
        if (projectId.isNotBlank()) add("projeto: $projectId")
        add("conta: $accountEmail$verifiedNote")
    }.joinToString(" | ")

    return when {
        code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
            root.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true ->
            "Permissão negada no Firestore ($diag). Confirme se todo o arquivo firestore.rules foi publicado no banco (default) e se o App Check não está impondo bloqueio."
        code == FirebaseFirestoreException.Code.NOT_FOUND ->
            "Banco ou registro não encontrado no Firestore ($diag). Verifique se o banco (default) está ativo no projeto."
        code == FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Sessão ou token App Check recusado pelo Firestore ($diag). Entre novamente pelo botão Continuar com Google."
        code == FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
            "Erro de pré-condição/índice no Firestore ($diag): ${root.localizedMessage ?: fallback}"
        code == FirebaseFirestoreException.Code.UNAVAILABLE ||
            root.message?.contains("UNAVAILABLE", ignoreCase = true) == true ->
            "Sem conexão com o servidor Firestore no momento ($diag). Tente novamente em instantes."
        else -> {
            val base = root.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
            if (firestoreError != null) "$base ($diag)" else base
        }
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
