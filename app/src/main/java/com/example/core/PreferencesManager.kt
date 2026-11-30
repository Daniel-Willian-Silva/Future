package com.example.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.futureDataStore: DataStore<Preferences> by preferencesDataStore(name = "future_secure_prefs")

/**
 * Armazenamento local protegido por chave AES-256-GCM gerenciada pelo Android Keystore.
 * Nunca armazena tokens ou PII em texto claro e apaga todo o estado local no logout.
 */
class PreferencesManager(private val context: Context) {
    private val rememberSessionKey = stringPreferencesKey("enc_remember_session")
    private val lastRouteKey = stringPreferencesKey("enc_last_route")
    private val themeModeKey = stringPreferencesKey("enc_theme_mode")
    private val seenNotificationsKey = stringPreferencesKey("enc_seen_notifications")

    val rememberSession: Flow<Boolean> = context.futureDataStore.data.map { prefs ->
        val encrypted = prefs[rememberSessionKey] ?: return@map true
        decryptString(encrypted)?.toBooleanStrictOrNull() ?: true
    }

    val lastRoute: Flow<String> = context.futureDataStore.data.map { prefs ->
        val encrypted = prefs[lastRouteKey] ?: return@map "home"
        decryptString(encrypted) ?: "home"
    }

    /** "DARK" ou "LIGHT" (padrão "DARK" preservando identidade visual atual). */
    val themeMode: Flow<String> = context.futureDataStore.data.map { prefs ->
        val encrypted = prefs[themeModeKey] ?: return@map "DARK"
        when (decryptString(encrypted)?.uppercase()) {
            "LIGHT" -> "LIGHT"
            else -> "DARK"
        }
    }

    val seenNotificationIds: Flow<Set<String>> = context.futureDataStore.data.map { prefs ->
        val encrypted = prefs[seenNotificationsKey] ?: return@map emptySet()
        decryptString(encrypted)
            ?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()
    }

    suspend fun setRememberSession(remember: Boolean) {
        val ciphered = encryptString(remember.toString())
        context.futureDataStore.edit { prefs ->
            if (ciphered != null) {
                prefs[rememberSessionKey] = ciphered
            }
        }
    }

    suspend fun setLastRoute(route: String) {
        val ciphered = encryptString(route)
        context.futureDataStore.edit { prefs ->
            if (ciphered != null) {
                prefs[lastRouteKey] = ciphered
            }
        }
    }

    suspend fun setThemeMode(mode: String) {
        val normalized = if (mode.equals("LIGHT", ignoreCase = true)) "LIGHT" else "DARK"
        val ciphered = encryptString(normalized)
        context.futureDataStore.edit { prefs ->
            if (ciphered != null) {
                prefs[themeModeKey] = ciphered
            }
        }
    }

    suspend fun markNotificationIdsSeen(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.futureDataStore.edit { prefs ->
            val current = prefs[seenNotificationsKey]
                ?.let { decryptString(it) }
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.toMutableList()
                ?: mutableListOf()
            ids.forEach { id ->
                val clean = id.trim()
                if (clean.isNotEmpty() && !current.contains(clean)) {
                    current.add(clean)
                }
            }
            val bounded = current.takeLast(200)
            val ciphered = encryptString(bounded.joinToString(","))
            if (ciphered != null) {
                prefs[seenNotificationsKey] = ciphered
            }
        }
    }

    suspend fun clearSensitivePreferences() {
        context.futureDataStore.edit { prefs ->
            prefs.remove(lastRouteKey)
            prefs.remove(seenNotificationsKey)
        }
    }

    private fun getOrCreateAesKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.onFailure {
            SecurityLogger.w("PreferencesManager", "Falha ao acessar AndroidKeyStore", it)
        }.getOrNull()
    }

    private fun encryptString(plainText: String): String? {
        val key = getOrCreateAesKey() ?: return null
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(1 + iv.size + cipherBytes.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun decryptString(encoded: String): String? {
        val key = getOrCreateAesKey() ?: return null
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 2) return null
            val ivLength = combined[0].toInt() and 0xFF
            if (ivLength <= 0 || combined.size <= 1 + ivLength) return null
            val iv = combined.copyOfRange(1, 1 + ivLength)
            val cipherBytes = combined.copyOfRange(1 + ivLength, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "future_aes_gcm_prefs_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
