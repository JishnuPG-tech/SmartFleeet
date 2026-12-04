package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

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
        if (token.isNullOrBlank()) editor.remove("jwt_token") else editor.putString("jwt_token", token)
        editor.apply()
    }

    fun getAuthToken(): String? =
        context.getSharedPreferences("smartfleet_session", Context.MODE_PRIVATE).getString("jwt_token", null)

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
