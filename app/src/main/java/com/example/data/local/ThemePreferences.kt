package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kinoDataStore by preferencesDataStore(name = "kino_preferences")

class ThemePreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val DATA_SAVER = booleanPreferencesKey("data_saver")
        val DEFAULT_MUTED = booleanPreferencesKey("default_muted")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val AUTO_SIGN_IN = booleanPreferencesKey("auto_sign_in")
        val POST_REG_ONBOARDING = booleanPreferencesKey("post_reg_onboarding_complete")
    }

    val themeMode: Flow<ThemeMode> = context.kinoDataStore.data.map { prefs ->
        when (prefs[Keys.THEME_MODE]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.SYSTEM.name -> ThemeMode.SYSTEM
            else -> ThemeMode.DARK
        }
    }

    val onboardingComplete: Flow<Boolean> = context.kinoDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_COMPLETE] ?: false
    }

    val dataSaver: Flow<Boolean> = context.kinoDataStore.data.map { prefs ->
        prefs[Keys.DATA_SAVER] ?: false
    }

    val defaultMuted: Flow<Boolean> = context.kinoDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_MUTED] ?: false
    }

    val videoQuality: Flow<String> = context.kinoDataStore.data.map { prefs ->
        prefs[Keys.VIDEO_QUALITY] ?: "Auto (Adaptive)"
    }

    val autoSignInEnabled: Flow<Boolean> = context.kinoDataStore.data.map { prefs ->
        prefs[Keys.AUTO_SIGN_IN] ?: true
    }

    val postRegOnboardingComplete: Flow<Boolean> = context.kinoDataStore.data.map { prefs ->
        prefs[Keys.POST_REG_ONBOARDING] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.kinoDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.kinoDataStore.edit { it[Keys.ONBOARDING_COMPLETE] = complete }
    }

    suspend fun setDataSaver(enabled: Boolean) {
        context.kinoDataStore.edit { it[Keys.DATA_SAVER] = enabled }
    }

    suspend fun setDefaultMuted(muted: Boolean) {
        context.kinoDataStore.edit { it[Keys.DEFAULT_MUTED] = muted }
    }

    suspend fun setVideoQuality(quality: String) {
        context.kinoDataStore.edit { it[Keys.VIDEO_QUALITY] = quality }
    }

    suspend fun setAutoSignInEnabled(enabled: Boolean) {
        context.kinoDataStore.edit { it[Keys.AUTO_SIGN_IN] = enabled }
    }

    suspend fun setPostRegOnboardingComplete(complete: Boolean) {
        context.kinoDataStore.edit { it[Keys.POST_REG_ONBOARDING] = complete }
    }
}
