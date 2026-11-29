package com.onev.translator.data

import java.util.Locale

/**
 * Lightweight, offline language detection. ML Kit recognizes text but does not label its language,
 * so we combine Unicode script analysis with small stop-word vocabularies. The result is only a
 * hint: users can always override it in the UI.
 */
object LanguageDetector {

    private val traditionalHints = setOf(
        '繁', '體', '臺', '灣', '這', '個', '為', '與', '於', '後', '裡', '見', '說', '語', '長', '門', '問', '間'
    )

    fun detect(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return "auto"

        val scriptCounts = mutableMapOf<Script, Int>()
        var traditionalCount = 0
        trimmed.forEach { char ->
            if (char in traditionalHints) traditionalCount++
            scriptOf(char)?.let { scriptCounts[it] = (scriptCounts[it] ?: 0) + 1 }
        }

        val dominant = scriptCounts.maxByOrNull { it.value }?.key
        when (dominant) {
            Script.JPAN -> return "ja"
            Script.KORE -> return "ko"
            Script.HANS -> return if (traditionalCount > 0) "zh-TW" else "zh-CN"
            Script.HANT -> return "zh-TW"
            Script.ARAB -> return if (score(trimmed, "پ","چ","ژ","گ","ی","کی","برای","از","این","است")) "ur" else "ar"
            Script.CYRILLIC -> return if (score(trimmed, "і","ї","є","ґ","що","як","для","це")) "uk" else "ru"
            Script.GREEK -> return "el"
            Script.HEBREW -> return "he"
            Script.THAI -> return "th"
            Script.DEVANAGARI -> return "hi"
            Script.BENGALI -> return "bn"
            Script.TAMIL -> return "ta"
            Script.TELUGU -> return "te"
            Script.GUJARATI -> return "gu"
            Script.KANNADA -> return "kn"
            Script.MALAYALAM -> return "ml"
            Script.GURMUKHI -> return "pa"
            Script.SINHALA -> return "si"
            Script.KHMER -> return "km"
            Script.LAO -> return "lo"
            Script.MYANMAR -> return "my"
            Script.GEORGIAN -> return "ka"
            Script.ARMENIAN -> return "hy"
            Script.ETHIOPIC -> return "am"
            else -> Unit
        }

        val lower = trimmed.lowercase(Locale.ROOT)
        fun s(vararg words: String) = words.sumOf { word -> countWord(lower, word) }

        val scores = mapOf(
            "id" to s("yang", "dan", "di", "dari", "ke", "untuk", "dengan", "adalah", "ini", "itu", "tidak", "saya", "anda", "dalam", "pada", "juga"),
            "en" to s("the", "and", "is", "to", "of", "you", "are", "for", "with", "this", "that", "it", "in", "was", "have"),
            "ms" to s("saya", "awak", "tidak", "dalam", "pada", "untuk", "dengan", "adalah", "juga", "sangat", "lah", "nih"),
            "de" to s("der", "die", "das", "und", "ist", "nicht", "ich", "sie", "ein", "eine", "mit", "für"),
            "fr" to s("le", "la", "les", "des", "est", "et", "vous", "avec", "pour", "dans", "une", "un", "je"),
            "es" to s("el", "la", "los", "las", "de", "que", "es", "y", "en", "con", "para", "por", "un", "una"),
            "pt" to s("o", "a", "os", "as", "de", "que", "é", "e", "em", "com", "para", "por", "um", "uma", "não"),
            "it" to s("il", "lo", "la", "gli", "le", "di", "che", "è", "e", "in", "con", "per", "un", "una", "non"),
            "tr" to s("ve", "bir", "bu", "için", "ile", "olarak", "değil", "var", "yok", "ben", "sen"),
            "vi" to s("và", "của", "là", "có", "trong", "với", "được", "không", "tôi", "bạn", "một"),
        )

        val best = scores.maxByOrNull { it.value }
        return if (best != null && best.value > 0) best.key else "auto"
    }

    private fun score(text: String, vararg words: String): Boolean {
        val lower = text.lowercase(Locale.ROOT)
        return words.any { countWord(lower, it) > 0 }
    }

    private fun countWord(haystack: String, word: String): Int {
        if (word.length == 1) {
            var count = 0
            for (i in haystack.indices) if (haystack[i] == word[0]) count++
            return count
        }
        var count = 0
        var index = 0
        while (true) {
            val found = haystack.indexOf(word, index)
            if (found < 0) break
            count++
            index = found + word.length
        }
        return count
    }

    private fun scriptOf(char: Char): Script? {
        val c = char.code
        return when (c) {
            in 0x3040..0x309F, in 0x30A0..0x30FF, in 0x31F0..0x31FF -> Script.JPAN
            in 0x1100..0x11FF, in 0x3130..0x318F, in 0xAC00..0xD7AF -> Script.KORE
            in 0x3400..0x4DBF, in 0x4E00..0x9FFF, in 0xF900..0xFAFF -> Script.HANS
            in 0x0600..0x06FF, in 0x0750..0x077F, in 0x08A0..0x08FF -> Script.ARAB
            in 0x0400..0x052F -> Script.CYRILLIC
            in 0x0370..0x03FF -> Script.GREEK
            in 0x0590..0x05FF -> Script.HEBREW
            in 0x0E00..0x0E7F -> Script.THAI
            in 0x0900..0x097F -> Script.DEVANAGARI
            in 0x0980..0x09FF -> Script.BENGALI
            in 0x0A00..0x0A7F -> Script.GURMUKHI
            in 0x0A80..0x0AFF -> Script.GUJARATI
            in 0x0B80..0x0BFF -> Script.TAMIL
            in 0x0C00..0x0C7F -> Script.TELUGU
            in 0x0C80..0x0CCF -> Script.KANNADA
            in 0x0D00..0x0D7F -> Script.MALAYALAM
            in 0x0D80..0x0DFF -> Script.SINHALA
            in 0x1780..0x17FF -> Script.KHMER
            in 0x0E80..0x0EFF -> Script.LAO
            in 0x1000..0x109F -> Script.MYANMAR
            in 0x10A0..0x10FF -> Script.GEORGIAN
            in 0x0530..0x058F -> Script.ARMENIAN
            in 0x1200..0x137F -> Script.ETHIOPIC
            else -> null
        }
    }
}
