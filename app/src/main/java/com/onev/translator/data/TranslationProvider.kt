package com.onev.translator.data

data class TranslateRequest(
    val text: String,
    val sourceLanguage: String,
    val targetLanguage: String,
)

data class TranslateResult(
    val text: String,
    val detectedSourceLanguage: String?,
    val providerId: String,
    val providerName: String,
)

open class TranslationException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

interface TranslationProvider {
    val id: String
    val displayName: String

    suspend fun translate(request: TranslateRequest): TranslateResult

    suspend fun supportedLanguages(): List<String> = emptyList()
}
