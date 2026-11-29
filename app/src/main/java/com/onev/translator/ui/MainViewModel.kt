package com.onev.translator.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.onev.translator.AppContainer
import com.onev.translator.data.SettingsSnapshot
import com.onev.translator.data.TranslationRecord
import com.onev.translator.data.TranslateResult
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val container: AppContainer) : ViewModel() {

    val settings: StateFlow<SettingsSnapshot> = container.settings.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        SettingsSnapshot(),
    )

    val history: StateFlow<List<TranslationRecord>> = container.history.all.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val favorites: StateFlow<List<TranslationRecord>> = container.history.favorites.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val recent: StateFlow<List<TranslationRecord>> = container.history.recent(6).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    fun setSource(code: String) = viewModelScope.launch { container.settings.setSourceLanguage(code) }
    fun setTarget(code: String) = viewModelScope.launch { container.settings.setTargetLanguage(code) }
    fun setTheme(value: String) = viewModelScope.launch { container.settings.setTheme(value) }
    fun setProvider(value: String) = viewModelScope.launch { container.settings.setProvider(value) }
    fun setLibreUrl(value: String) = viewModelScope.launch { container.settings.setLibreBaseUrl(value) }
    fun setLibreKey(value: String) = viewModelScope.launch { container.settings.setLibreApiKey(value) }
    fun setEmail(value: String) = viewModelScope.launch { container.settings.setTranslationEmail(value) }
    fun setFallback(value: Boolean) = viewModelScope.launch { container.settings.setFallbackEnabled(value) }
    fun setAutoCopy(value: Boolean) = viewModelScope.launch { container.settings.setAutoCopy(value) }
    fun setBubbleVisible(value: Boolean) = viewModelScope.launch { container.settings.setBubbleVisible(value) }
    fun setAutoDetect(value: Boolean) = viewModelScope.launch { container.settings.setAutoDetect(value) }
    fun setHistoryEnabled(value: Boolean) = viewModelScope.launch { container.settings.setHistoryEnabled(value) }
    fun setShowOriginal(value: Boolean) = viewModelScope.launch { container.settings.setShowOriginal(value) }
    fun setPreferredMode(value: String) = viewModelScope.launch { container.settings.setPreferredMode(value) }
    fun setOnboardingComplete(value: Boolean) = viewModelScope.launch { container.settings.setOnboardingComplete(value) }
    fun swapLanguages() = viewModelScope.launch { container.settings.swapLanguages() }
    fun toggleFavoritePair(pair: String) = viewModelScope.launch { container.settings.toggleFavoritePair(pair) }

    suspend fun translate(text: String, source: String, target: String): TranslateResult =
        container.translator.translate(text, source, target)

    fun saveHistory(
        original: String,
        translated: String,
        source: String,
        target: String,
        provider: String,
    ) = viewModelScope.launch {
        container.history.save(original, translated, source, target, provider)
    }

    fun toggleFavorite(record: TranslationRecord) = viewModelScope.launch {
        container.history.setFavorite(record, !record.isFavorite)
    }

    fun delete(record: TranslationRecord) = viewModelScope.launch { container.history.delete(record) }

    fun clearHistory() = viewModelScope.launch { container.history.clear() }
}

class MainViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(container) as T
        }
        throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
    }
}
