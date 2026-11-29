package com.onev.translator.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.onevDataStore: DataStore<Preferences> by preferencesDataStore(name = "onev_settings")

data class SettingsSnapshot(
    val sourceLanguage: String = "auto",
    val targetLanguage: String = "id",
    val theme: String = "system",
    val provider: String = "mymemory",
    val libreBaseUrl: String = "https://libretranslate.com",
    val libreApiKey: String = "",
    val translationEmail: String = "",
    val fallbackEnabled: Boolean = true,
    val autoCopy: Boolean = false,
    val bubbleVisible: Boolean = true,
    val bubbleX: Float = -1f,
    val bubbleY: Float = -1f,
    val preferredMode: String = "area",
    val autoDetect: Boolean = true,
    val historyEnabled: Boolean = true,
    val showOriginal: Boolean = true,
    val onboardingComplete: Boolean = false,
    val favoritePairs: Set<String> = emptySet(),
)

class SettingsRepository(private val context: Context) {

    val settings: Flow<SettingsSnapshot> = context.onevDataStore.data
        .catch { emit(androidx.datastore.preferences.core.preferencesOf()) }
        .map { prefs ->
            SettingsSnapshot(
                sourceLanguage = prefs[SOURCE] ?: "auto",
                targetLanguage = prefs[TARGET] ?: "id",
                theme = prefs[THEME] ?: "system",
                provider = prefs[PROVIDER] ?: "mymemory",
                libreBaseUrl = prefs[LIBRE_URL] ?: "https://libretranslate.com",
                libreApiKey = prefs[LIBRE_KEY] ?: "",
                translationEmail = prefs[EMAIL] ?: "",
                fallbackEnabled = prefs[FALLBACK] ?: true,
                autoCopy = prefs[AUTO_COPY] ?: false,
                bubbleVisible = prefs[BUBBLE_VISIBLE] ?: true,
                bubbleX = prefs[BUBBLE_X] ?: -1f,
                bubbleY = prefs[BUBBLE_Y] ?: -1f,
                preferredMode = prefs[MODE] ?: "area",
                autoDetect = prefs[AUTO_DETECT] ?: true,
                historyEnabled = prefs[HISTORY] ?: true,
                showOriginal = prefs[SHOW_ORIGINAL] ?: true,
                onboardingComplete = prefs[ONBOARDING] ?: false,
                favoritePairs = prefs[FAVORITE_PAIRS] ?: emptySet(),
            )
        }

    suspend fun snapshot(): SettingsSnapshot = settings.first()

    suspend fun setSourceLanguage(code: String) = edit { it[SOURCE] = code }
    suspend fun setTargetLanguage(code: String) = edit { it[TARGET] = code }
    suspend fun setTheme(value: String) = edit { it[THEME] = value }
    suspend fun setProvider(value: String) = edit { it[PROVIDER] = value }
    suspend fun setLibreBaseUrl(value: String) = edit { it[LIBRE_URL] = value }
    suspend fun setLibreApiKey(value: String) = edit { it[LIBRE_KEY] = value }
    suspend fun setTranslationEmail(value: String) = edit { it[EMAIL] = value }
    suspend fun setFallbackEnabled(value: Boolean) = edit { it[FALLBACK] = value }
    suspend fun setAutoCopy(value: Boolean) = edit { it[AUTO_COPY] = value }
    suspend fun setBubbleVisible(value: Boolean) = edit { it[BUBBLE_VISIBLE] = value }
    suspend fun setBubblePosition(x: Float, y: Float) = edit { prefs ->
        prefs[BUBBLE_X] = x
        prefs[BUBBLE_Y] = y
    }
    suspend fun setPreferredMode(value: String) = edit { it[MODE] = value }
    suspend fun setAutoDetect(value: Boolean) = edit { it[AUTO_DETECT] = value }
    suspend fun setHistoryEnabled(value: Boolean) = edit { it[HISTORY] = value }
    suspend fun setShowOriginal(value: Boolean) = edit { it[SHOW_ORIGINAL] = value }
    suspend fun setOnboardingComplete(value: Boolean) = edit { it[ONBOARDING] = value }

    suspend fun toggleFavoritePair(pair: String) = edit { prefs ->
        val current = prefs[FAVORITE_PAIRS] ?: emptySet()
        prefs[FAVORITE_PAIRS] = if (pair in current) current - pair else current + pair
    }

    suspend fun swapLanguages() = edit { prefs ->
        val source = prefs[SOURCE] ?: "auto"
        val target = prefs[TARGET] ?: "id"
        if (source != "auto") {
            prefs[SOURCE] = target
            prefs[TARGET] = source
        } else {
            // "auto" cannot be a target; choose a different target to avoid a no-op pair.
            val newTarget = if (target == "en") "id" else "en"
            prefs[SOURCE] = target
            prefs[TARGET] = newTarget
        }
    }

    private suspend fun edit(transform: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.onevDataStore.edit { transform(it) }
    }

    private companion object {
        val SOURCE = stringPreferencesKey("source_language")
        val TARGET = stringPreferencesKey("target_language")
        val THEME = stringPreferencesKey("theme")
        val PROVIDER = stringPreferencesKey("provider")
        val LIBRE_URL = stringPreferencesKey("libre_base_url")
        val LIBRE_KEY = stringPreferencesKey("libre_api_key")
        val EMAIL = stringPreferencesKey("translation_email")
        val FALLBACK = booleanPreferencesKey("fallback_enabled")
        val AUTO_COPY = booleanPreferencesKey("auto_copy")
        val BUBBLE_VISIBLE = booleanPreferencesKey("bubble_visible")
        val BUBBLE_X = floatPreferencesKey("bubble_x")
        val BUBBLE_Y = floatPreferencesKey("bubble_y")
        val MODE = stringPreferencesKey("preferred_mode")
        val AUTO_DETECT = booleanPreferencesKey("auto_detect")
        val HISTORY = booleanPreferencesKey("history_enabled")
        val SHOW_ORIGINAL = booleanPreferencesKey("show_original")
        val ONBOARDING = booleanPreferencesKey("onboarding_complete")
        val FAVORITE_PAIRS = stringSetPreferencesKey("favorite_pairs")
    }
}
