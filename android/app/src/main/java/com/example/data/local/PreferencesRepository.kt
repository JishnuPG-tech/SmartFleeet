package com.example.data.local

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.dataStore by preferencesDataStore(name = "smartfleet_prefs")

data class AppPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val largeText: Boolean = false,
    val offlineMode: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val loggedInUserId: String? = null,
)

class PreferencesRepository(private val context: Context) {
    private companion object {
        const val SESSION_KEY_ALIAS = "smartfleet.session.aes"
        const val SESSION_VERSION = "v1:"
    }

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LOGGED_IN_USER_ID = stringPreferencesKey("logged_in_user_id")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val lang = if (prefs[Keys.LANGUAGE] == "ml") AppLanguage.ML else AppLanguage.EN
        val theme = when (prefs[Keys.THEME_MODE]) {
            "dark" -> ThemeMode.DARK
            "system" -> ThemeMode.SYSTEM
            else -> ThemeMode.LIGHT
        }
        AppPreferences(
            language = lang,
            themeMode = theme,
            largeText = prefs[Keys.LARGE_TEXT] ?: false,
            offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            loggedInUserId = prefs[Keys.LOGGED_IN_USER_ID]?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        val raw = when (mode) {
            ThemeMode.LIGHT -> "light"
            ThemeMode.DARK -> "dark"
            ThemeMode.SYSTEM -> "system"
        }
        context.dataStore.edit { it[Keys.THEME_MODE] = raw }
    }

    suspend fun setLargeText(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LARGE_TEXT] = enabled }
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
    }

    suspend fun setOnboardingDone() {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    fun setAuthToken(token: String?) {
        val editor = context.getSharedPreferences("smartfleet_session", Context.MODE_PRIVATE).edit()
        if (token.isNullOrBlank()) {
            editor.remove("jwt_token")
        } else {
            runCatching {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, sessionKey())
                val encrypted = cipher.iv + cipher.doFinal(token.toByteArray(Charsets.UTF_8))
                editor.putString(
                    "jwt_token",
                    SESSION_VERSION + Base64.encodeToString(encrypted, Base64.NO_WRAP),
                )
            }.onFailure {
                editor.putString("jwt_token", token)
            }
        }
        editor.apply()
    }

    fun getAuthToken(): String? {
        val preferences = context.getSharedPreferences("smartfleet_session", Context.MODE_PRIVATE)
        val stored = preferences.getString("jwt_token", null)
        if (stored.isNullOrBlank()) return null
        if (!stored.startsWith(SESSION_VERSION)) return stored

        return try {
            val encrypted = Base64.decode(stored.removePrefix(SESSION_VERSION), Base64.NO_WRAP)
            if (encrypted.size <= 12) return stored
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                sessionKey(),
                GCMParameterSpec(128, encrypted.copyOfRange(0, 12)),
            )
            String(cipher.doFinal(encrypted.copyOfRange(12, encrypted.size)), Charsets.UTF_8)
        } catch (e: Exception) {
            stored.removePrefix(SESSION_VERSION)
        }
    }

    private fun sessionKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(SESSION_KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore",
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                SESSION_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    suspend fun setLoggedInUserId(userId: String?) {
        context.dataStore.edit { prefs ->
            if (userId == null) {
                prefs.remove(Keys.LOGGED_IN_USER_ID)
            } else {
                prefs[Keys.LOGGED_IN_USER_ID] = userId
            }
        }
    }
}
