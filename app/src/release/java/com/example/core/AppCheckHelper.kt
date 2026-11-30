package com.example.core

import android.content.Context
import android.content.Intent
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import kotlinx.coroutines.tasks.await

object AppCheckHelper {

    private const val TAG = "AppCheckRelease"

    fun configure(context: Context, @Suppress("UNUSED_PARAMETER") intent: Intent?) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
        } catch (_: Exception) {
            // Falha silenciosa em produção; o backend valida o cabeçalho X-Firebase-AppCheck quando exigido.
        }
    }

    suspend fun getOptionalToken(): String? = runCatching {
        FirebaseAppCheck.getInstance().getAppCheckToken(false).await().token
    }.getOrNull()
}
