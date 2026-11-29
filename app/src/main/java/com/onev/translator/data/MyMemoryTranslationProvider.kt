package com.onev.translator.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Free anonymous translation endpoint. No API key is embedded in this project. */
class MyMemoryTranslationProvider(
    private val email: suspend () -> String = { "" },
    private val client: OkHttpClient = defaultClient(),
) : TranslationProvider {

    override val id: String = "mymemory"
    override val displayName: String = "MyMemory (free, no key)"

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun translate(request: TranslateRequest): TranslateResult = withContext(Dispatchers.IO) {
        require(request.text.isNotBlank()) { "Nothing to translate" }
        val source = LanguageCatalog.get(request.sourceLanguage).providerCode
        val target = LanguageCatalog.get(request.targetLanguage).providerCode

        val translated = StringBuilder()
        splitText(request.text, MAX_CHARS).forEachIndexed { index, chunk ->
            if (index > 0) translated.append('\n')
            translated.append(translateChunk(chunk, source, target))
        }

        TranslateResult(
            text = translated.toString(),
            detectedSourceLanguage = null,
            providerId = id,
            providerName = displayName,
        )
    }

    private suspend fun translateChunk(chunk: String, source: String, target: String): String {
        val builder = "https://api.mymemory.translated.net/get".toHttpUrl().newBuilder()
            .addQueryParameter("q", chunk)
            .addQueryParameter("langpair", "$source|$target")
        val userEmail = email().trim()
        if (userEmail.isNotBlank()) builder.addQueryParameter("de", userEmail)

        val request = Request.Builder()
            .url(builder.build())
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        val body = client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw TranslationException("MyMemory HTTP ${response.code}: ${raw.take(240)}")
            }
            raw
        }

        val parsed = try {
            json.decodeFromString<MyMemoryResponse>(body)
        } catch (e: Exception) {
            throw TranslationException("Could not read MyMemory response", e)
        }

        if (parsed.responseStatus != 200) {
            val detail = parsed.responseDetails?.toString()?.take(200) ?: "unknown error"
            throw TranslationException("MyMemory error: $detail")
        }

        val text = parsed.responseData?.translatedText
            ?: throw TranslationException("MyMemory returned no translation")
        if (text.equals("INVALID LANGUAGE PAIR", true)) {
            throw TranslationException("Unsupported language pair: $source → $target")
        }
        return text
    }

    private fun splitText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val result = mutableListOf<String>()
        val lines = text.lines()
        var current = StringBuilder()
        lines.forEach { line ->
            var remaining = line
            while (remaining.length > maxChars) {
                if (current.isNotEmpty()) {
                    result += current.toString()
                    current = StringBuilder()
                }
                var cut = maxChars
                while (cut > 0 && !remaining[cut].isWhitespace()) cut--
                if (cut <= 0) cut = maxChars
                result += remaining.substring(0, cut)
                remaining = remaining.substring(cut).trimStart()
            }
            if (remaining.isNotEmpty()) {
                if (current.isNotEmpty()) current.append('\n')
                current.append(remaining)
            } else if (current.isNotEmpty()) {
                current.append('\n')
            }
            if (current.length >= maxChars) {
                result += current.toString()
                current = StringBuilder()
            }
        }
        if (current.isNotEmpty()) result += current.toString().trimEnd()
        return result.filter { it.isNotBlank() }
    }

    @Serializable
    private data class MyMemoryResponse(
        val responseData: ResponseData? = null,
        val responseStatus: Int? = null,
        val responseDetails: JsonElement? = null,
    )

    @Serializable
    private data class ResponseData(
        val translatedText: String? = null,
        val detectedLanguage: String? = null,
        val match: Double? = null,
    )

    private companion object {
        const val MAX_CHARS = 450
        const val USER_AGENT = "OneVTranslator/1.0 (Android; swappable TranslationProvider)"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
