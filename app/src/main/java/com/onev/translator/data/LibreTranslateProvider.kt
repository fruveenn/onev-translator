package com.onev.translator.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Optional self-hosted/public LibreTranslate backend. The base URL and API key come from user
 * settings at runtime; nothing is hardcoded here.
 */
@OptIn(ExperimentalSerializationApi::class)
class LibreTranslateProvider(
    private val baseUrl: suspend () -> String,
    private val apiKey: suspend () -> String = { "" },
    private val client: OkHttpClient = defaultClient(),
) : TranslationProvider {

    override val id: String = "libretranslate"
    override val displayName: String = "LibreTranslate"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun translate(request: TranslateRequest): TranslateResult = withContext(Dispatchers.IO) {
        val endpoint = endpoint("/translate")
        val source = LanguageCatalog.get(request.sourceLanguage).libreCode
        val target = LanguageCatalog.get(request.targetLanguage).libreCode
        val payload = json.encodeToString<LibreTranslateRequest>(
            LibreTranslateRequest(
                q = request.text,
                source = source,
                target = target,
                api_key = apiKey().trim().ifBlank { null },
            )
        )
        val httpRequest = Request.Builder()
            .url(endpoint)
            .header("User-Agent", USER_AGENT)
            .post(payload.toRequestBody(mediaType))
            .build()

        val body = client.newCall(httpRequest).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw TranslationException("LibreTranslate HTTP ${response.code}: ${raw.take(240)}")
            }
            raw
        }

        val parsed = try {
            json.decodeFromString<LibreTranslateResponse>(body)
        } catch (e: Exception) {
            throw TranslationException("Could not read LibreTranslate response", e)
        }

        TranslateResult(
            text = parsed.translatedText ?: throw TranslationException("LibreTranslate returned no translation"),
            detectedSourceLanguage = parsed.detectedLanguage,
            providerId = id,
            providerName = displayName,
        )
    }

    override suspend fun supportedLanguages(): List<String> = withContext(Dispatchers.IO) {
        val httpRequest = Request.Builder()
            .url(endpoint("/languages"))
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        val body = client.newCall(httpRequest).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw TranslationException("LibreTranslate HTTP ${response.code}: ${raw.take(240)}")
            }
            raw
        }
        json.decodeFromString<List<LibreLanguage>>(body).map { it.code }
    }

    private suspend fun endpoint(path: String): String {
        val base = baseUrl().trim().ifBlank { throw TranslationException("LibreTranslate URL is empty") }
        return base.trimEnd('/') + path
    }

    @Serializable
    private data class LibreTranslateRequest(
        val q: String,
        val source: String,
        val target: String,
        val api_key: String? = null,
        val format: String = "text",
    )

    @Serializable
    private data class LibreTranslateResponse(
        val translatedText: String? = null,
        val detectedLanguage: String? = null,
        val error: String? = null,
    )

    @Serializable
    private data class LibreLanguage(val code: String, val name: String? = null)

    private companion object {
        const val USER_AGENT = "OneVTranslator/1.0 (Android; swappable TranslationProvider)"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }
}
