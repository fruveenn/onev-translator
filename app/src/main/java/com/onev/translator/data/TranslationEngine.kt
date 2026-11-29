package com.onev.translator.data

class TranslationEngine(
    private val settings: SettingsRepository,
    private val myMemory: MyMemoryTranslationProvider,
    private val libreTranslate: LibreTranslateProvider,
) {

    suspend fun translate(text: String, requestedSource: String, target: String): TranslateResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) throw TranslationException("Teks kosong")

        val config = settings.snapshot()
        val detected = if (requestedSource == "auto" && config.autoDetect) {
            LanguageDetector.detect(trimmed)
        } else {
            requestedSource
        }
        val resolvedSource = when {
            detected == "auto" -> if (target == "id") "en" else "id"
            detected == target -> if (target == "en") "id" else "en"
            else -> detected
        }

        val request = TranslateRequest(trimmed, resolvedSource, target)
        val ordered = if (config.provider == "libretranslate") {
            listOf(libreTranslate, myMemory)
        } else {
            listOf(myMemory, libreTranslate)
        }
        val providers = if (config.fallbackEnabled) ordered else listOf(ordered.first())

        var lastError: Throwable? = null
        providers.forEach { provider ->
            try {
                val result = provider.translate(request)
                return result.copy(
                    detectedSourceLanguage = appLanguageCode(result.detectedSourceLanguage) ?: resolvedSource
                )
            } catch (e: Exception) {
                lastError = e
            }
        }

        throw TranslationException(
            "Semua penyedia terjemahan gagal. Periksa koneksi atau pengaturan provider.",
            lastError,
        )
    }

    suspend fun supportedLanguages(): List<String> {
        val config = settings.snapshot()
        return try {
            if (config.provider == "libretranslate") {
                libreTranslate.supportedLanguages().map(::appLanguageCode).filterNotNull()
            } else {
                LanguageCatalog.targetLanguages().map { it.code }
            }
        } catch (e: Exception) {
            LanguageCatalog.targetLanguages().map { it.code }
        }
    }

    private fun appLanguageCode(providerCode: String?): String? {
        if (providerCode.isNullOrBlank()) return null
        val needle = providerCode.trim()
        return LanguageCatalog.all.firstOrNull { language ->
            language.code.equals(needle, true) ||
                language.providerCode.equals(needle, true) ||
                language.libreCode.equals(needle, true)
        }?.code
    }
}
