package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import com.example.core.SecurityLogger
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import java.security.MessageDigest
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    trySend(currentUser)
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

object AuthManager {
    private const val TAG = "Auth"
    private val REGISTERED_SHA1_SET = setOf(
        "A5:7C:75:53:98:6C:8A:52:5C:2A:49:8C:43:9C:E5:A0:D5:DD:1F:A4"
    )

    data class AppSigningFingerprints(
        val sha1: String?,
        val sha256: String?
    ) {
        val matchesRegistered: Boolean
            get() = sha1 == null || REGISTERED_SHA1_SET.any { it.equals(sha1, ignoreCase = true) }
    }

    @Suppress("DEPRECATION")
    fun getAppSigningFingerprints(context: Context): AppSigningFingerprints {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            val rawCertBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
                val signingInfo = info.signingInfo
                val sigs = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                sigs?.firstOrNull()?.toByteArray()
            } else {
                val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
                info.signatures?.firstOrNull()?.toByteArray()
            }
            if (rawCertBytes == null) {
                AppSigningFingerprints(null, null)
            } else {
                AppSigningFingerprints(
                    sha1 = hashBytes(rawCertBytes, "SHA-1"),
                    sha256 = hashBytes(rawCertBytes, "SHA-256")
                )
            }
        } catch (e: Exception) {
            SecurityLogger.w(TAG, "Unable to inspect APK signing certificate: ${e.message}")
            AppSigningFingerprints(null, null)
        }
    }

    private fun hashBytes(bytes: ByteArray, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(bytes)
        return digest.joinToString(":") { b -> "%02X".format(b) }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        scope.launch {
            try {
                val targetContext = context.findActivity() ?: context
                val cred = credentialManager.getCredential(targetContext, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: (String?) -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError("Configuração de Login Google ausente: default_web_client_id não encontrado.")
            return
        }
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        scope.launch {
            try {
                val activity = context.findActivity()
                if (activity == null) {
                    onAuthError("Contexto de Activity inválido para autenticação.")
                    return@launch
                }
                val cred = try {
                    credentialManager.getCredential(activity, primaryRequest).credential
                } catch (primaryNoCred: NoCredentialException) {
                    SecurityLogger.w(TAG, "Primary GetSignInWithGoogleOption returned NoCredentialException", primaryNoCred)
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(activity, fallbackRequest).credential
                }

                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onAuthError("Tipo de credencial inesperado retornado pelo Google.")
                }
            } catch (e: GetCredentialCancellationException) {
                SecurityLogger.w(TAG, "Google Sign-In cancelled", e)
                onAuthCancelled(e.localizedMessage)
            } catch (e: NoCredentialException) {
                SecurityLogger.w(TAG, "Google Sign-In no credential", e)
                onAuthError(
                    "Nenhuma conta Google retornou credencial (${e.localizedMessage ?: "NoCredential"})."
                )
            } catch (e: Exception) {
                SecurityLogger.e(TAG, "Google Sign-In failed", e)
                val msg = e.localizedMessage.orEmpty()
                val friendly = if (msg.contains("28444") || msg.contains("DEVELOPER_ERROR", ignoreCase = true) || msg.contains("10:")) {
                    "Assinatura SHA-1 deste APK não está autorizada no Firebase Console para Login Google ($msg)."
                } else {
                    msg.ifBlank { "Falha ao entrar com Google." }
                }
                onAuthError(friendly)
            }
        }
    }

    fun signInWithEmailPassword(
        email: String,
        password: String,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            onAuthError("Informe um e-mail válido (ex: seunome@gmail.com).")
            return
        }
        if (password.length < 6) {
            onAuthError("A senha deve ter pelo menos 6 caracteres.")
            return
        }
        scope.launch {
            try {
                Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
                onAuthSuccess()
            } catch (e: Exception) {
                SecurityLogger.w(TAG, "Email/password sign-in failed", e)
                onAuthError(mapFirebaseAuthException(e, "Não foi possível entrar com e-mail e senha."))
            }
        }
    }

    fun createAccountWithEmailPassword(
        email: String,
        password: String,
        scope: CoroutineScope,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            onAuthError("Informe um e-mail válido (ex: seunome@gmail.com).")
            return
        }
        if (password.length < 6) {
            onAuthError("Crie uma senha com pelo menos 6 caracteres.")
            return
        }
        scope.launch {
            try {
                Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                onAuthSuccess()
            } catch (e: Exception) {
                SecurityLogger.w(TAG, "Email/password sign-up failed", e)
                onAuthError(mapFirebaseAuthException(e, "Não foi possível criar a conta com e-mail e senha."))
            }
        }
    }

    fun sendPasswordReset(
        email: String,
        scope: CoroutineScope,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            onError("Digite seu e-mail acima para receber o link de redefinição de senha.")
            return
        }
        scope.launch {
            try {
                Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
                onSuccess("E-mail de redefinição de senha enviado para $cleanEmail.")
            } catch (e: Exception) {
                SecurityLogger.w(TAG, "Password reset failed", e)
                onError(mapFirebaseAuthException(e, "Não foi possível enviar o e-mail de redefinição."))
            }
        }
    }

    private fun mapFirebaseAuthException(e: Exception, fallback: String): String {
        val rawMsg = e.localizedMessage.orEmpty()
        val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
        if (errorCode.equals("ERROR_OPERATION_NOT_ALLOWED", ignoreCase = true) ||
            rawMsg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
            rawMsg.contains("not allowed", ignoreCase = true) ||
            rawMsg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true)
        ) {
            return "O provedor E-mail/Senha precisa estar ativado no Firebase Console (Authentication > Sign-in method > E-mail/senha). Enquanto isso, entre com \"Continuar com Google\"."
        }
        return when (e) {
            is FirebaseAuthWeakPasswordException -> "Senha muito fraca. Use pelo menos 6 caracteres."
            is FirebaseAuthInvalidUserException -> "Nenhuma conta com senha encontrada para este e-mail. Toque em \"Criar conta\" acima ou entre com Google."
            is FirebaseAuthUserCollisionException -> "Este e-mail já está cadastrado (possivelmente via Google). Toque em \"Continuar com Google\" ou use \"Esqueci minha senha\"."
            is FirebaseAuthInvalidCredentialsException -> {
                if (errorCode.equals("ERROR_INVALID_EMAIL", ignoreCase = true)) {
                    "Formato de e-mail inválido. Verifique o endereço digitado."
                } else {
                    "E-mail ou senha incorretos. Se esta conta usa login do Google, entre por \"Continuar com Google\" ou crie uma senha em \"Criar conta\"."
                }
            }
            else -> when {
                errorCode.equals("ERROR_TOO_MANY_REQUESTS", ignoreCase = true) ||
                    rawMsg.contains("TOO_MANY_ATTEMPTS", ignoreCase = true) ->
                    "Muitas tentativas seguidas. Aguarde alguns instantes e tente novamente."
                rawMsg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
                    rawMsg.contains("wrong-password", ignoreCase = true) ->
                    "E-mail ou senha incorretos. Se você entra pelo Google, toque em \"Continuar com Google\" ou cadastre uma senha em \"Criar conta\"."
                rawMsg.contains("NETWORK", ignoreCase = true) ->
                    "Falha de conexão. Verifique sua internet e tente novamente."
                else -> rawMsg.ifBlank { fallback }
            }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    suspend fun signOutSuspend(credentialManager: CredentialManager) {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                SecurityLogger.w(TAG, "Failed to clear credential state", e)
            } finally {
                Firebase.auth.signOut()
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    ) {
        scope.launch {
            signOutSuspend(credentialManager)
            onSignOutComplete()
        }
    }
}
