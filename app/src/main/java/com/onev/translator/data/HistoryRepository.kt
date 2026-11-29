package com.onev.translator.data

import kotlinx.coroutines.flow.Flow

class HistoryRepository(
    private val dao: HistoryDao,
    private val settings: SettingsRepository,
) {
    val all: Flow<List<TranslationRecord>> = dao.observeAll()
    val favorites: Flow<List<TranslationRecord>> = dao.observeFavorites()

    fun recent(limit: Int = 8): Flow<List<TranslationRecord>> = dao.observeRecent(limit)

    suspend fun save(
        originalText: String,
        translatedText: String,
        sourceLanguage: String,
        targetLanguage: String,
        provider: String,
    ) {
        if (!settings.snapshot().historyEnabled) return
        dao.insert(
            TranslationRecord(
                originalText = originalText,
                translatedText = translatedText,
                sourceLanguage = sourceLanguage,
                targetLanguage = targetLanguage,
                provider = provider,
            )
        )
    }

    suspend fun setFavorite(record: TranslationRecord, favorite: Boolean) {
        dao.update(record.copy(isFavorite = favorite))
    }

    suspend fun delete(record: TranslationRecord) = dao.delete(record)

    suspend fun clear() = dao.deleteAll()
}
