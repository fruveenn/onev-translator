package com.onev.translator.data

enum class Script {
    LATIN, HANS, HANT, JPAN, KORE, ARAB, CYRILLIC, GREEK, HEBREW, THAI,
    DEVANAGARI, BENGALI, TAMIL, TELUGU, GUJARATI, KANNADA, MALAYALAM,
    GURMUKHI, SINHALA, KHMER, LAO, MYANMAR, GEORGIAN, ARMENIAN, ETHIOPIC, OTHER
}

data class Language(
    val code: String,
    val name: String,
    val nativeName: String,
    val region: String? = null,
    val script: Script = Script.LATIN,
    val providerCode: String = code,
    val libreCode: String = code.substringBefore("-"),
    val mlKitOcr: Boolean = true,
    val flagOverride: String? = null,
) {
    val flag: String get() = flagOverride ?: region?.regionFlag() ?: "🌐"

    val displayName: String get() = "$flag $name — $nativeName"
}

private fun String.regionFlag(): String {
    if (length != 2) return "🌐"
    return uppercase()
        .map { 0x1F1E6 + (it - 'A') }
        .joinToString("") { Character.toString(it) }
}

private fun lang(
    code: String,
    name: String,
    nativeName: String,
    region: String? = null,
    script: Script = Script.LATIN,
    ocr: Boolean = true,
): Language {
    val resolvedRegion = region ?: when (code) {
        "id" -> "ID"
        "en" -> "US"
        "ja" -> "JP"
        "ko" -> "KR"
        "vi" -> "VN"
        "th" -> "TH"
        "ru" -> "RU"
        "ar" -> "SA"
        "de" -> "DE"
        "fr" -> "FR"
        "es" -> "ES"
        "it" -> "IT"
        "pt" -> "BR"
        "nl" -> "NL"
        "tr" -> "TR"
        "hi" -> "IN"
        "bn" -> "IN"
        "ta" -> "IN"
        "ur" -> "PK"
        "fa" -> "IR"
        "ms" -> "MY"
        "tl" -> "PH"
        else -> null
    }
    return Language(
        code = code,
        name = name,
        nativeName = nativeName,
        region = resolvedRegion,
        script = script,
        providerCode = if (code.contains('-')) code else resolvedRegion?.let { "$code-$it" } ?: code,
        libreCode = when (code) {
            "zh-CN", "zh-TW" -> "zh"
            else -> code.substringBefore("-")
        },
        mlKitOcr = ocr,
    )
}

object LanguageCatalog {
    val AUTO = Language(
        code = "auto",
        name = "Deteksi otomatis",
        nativeName = "Auto detect",
        flagOverride = "✨",
        providerCode = "auto",
        libreCode = "auto",
        mlKitOcr = false,
    )

    val all: List<Language> = listOf(
        lang("id", "Indonesian", "Bahasa Indonesia"),
        lang("en", "English", "English"),
        lang("ja", "Japanese", "日本語", script = Script.JPAN),
        lang("ko", "Korean", "한국어", script = Script.KORE),
        lang("zh-CN", "Chinese (Simplified)", "中文简体", "CN", Script.HANS),
        lang("zh-TW", "Chinese (Traditional)", "中文繁體", "TW", Script.HANT),
        lang("ar", "Arabic", "العربية", script = Script.ARAB),
        lang("ru", "Russian", "Русский", script = Script.CYRILLIC),
        lang("de", "German", "Deutsch"),
        lang("fr", "French", "Français"),
        lang("es", "Spanish", "Español"),
        lang("pt", "Portuguese", "Português"),
        lang("it", "Italian", "Italiano"),
        lang("nl", "Dutch", "Nederlands"),
        lang("tr", "Turkish", "Türkçe"),
        lang("vi", "Vietnamese", "Tiếng Việt"),
        lang("th", "Thai", "ไทย", script = Script.THAI),
        lang("hi", "Hindi", "हिन्दी", script = Script.DEVANAGARI),
        lang("bn", "Bengali", "বাংলা", script = Script.BENGALI),
        lang("ta", "Tamil", "தமிழ்", script = Script.TAMIL),
        lang("te", "Telugu", "తెలుగు", region = "IN", script = Script.TELUGU),
        lang("mr", "Marathi", "मराठी", region = "IN", script = Script.DEVANAGARI),
        lang("gu", "Gujarati", "ગુજરાતી", region = "IN", script = Script.GUJARATI),
        lang("kn", "Kannada", "ಕನ್ನಡ", region = "IN", script = Script.KANNADA),
        lang("ml", "Malayalam", "മലയാളം", region = "IN", script = Script.MALAYALAM),
        lang("pa", "Punjabi", "ਪੰਜਾਬੀ", region = "IN", script = Script.GURMUKHI),
        lang("ur", "Urdu", "اردو", script = Script.ARAB),
        lang("fa", "Persian", "فارسی", script = Script.ARAB),
        lang("he", "Hebrew", "עברית", region = "IL", script = Script.HEBREW),
        lang("ms", "Malay", "Bahasa Melayu"),
        lang("tl", "Filipino", "Filipino"),
        lang("sw", "Swahili", "Kiswahili", region = "KE"),
        lang("af", "Afrikaans", "Afrikaans", region = "ZA"),
        lang("sq", "Albanian", "Shqip", region = "AL"),
        lang("am", "Amharic", "አማርኛ", region = "ET", script = Script.ETHIOPIC),
        lang("hy", "Armenian", "Հայերեն", region = "AM", script = Script.ARMENIAN),
        lang("az", "Azerbaijani", "Azərbaycanca", region = "AZ"),
        lang("eu", "Basque", "Euskara", region = "ES"),
        lang("be", "Belarusian", "Беларуская", region = "BY", script = Script.CYRILLIC),
        lang("bs", "Bosnian", "Bosanski", region = "BA"),
        lang("bg", "Bulgarian", "Български", region = "BG", script = Script.CYRILLIC),
        lang("ca", "Catalan", "Català", region = "ES"),
        lang("ceb", "Cebuano", "Cebuano", region = "PH"),
        lang("hr", "Croatian", "Hrvatski", region = "HR"),
        lang("cs", "Czech", "Čeština", region = "CZ"),
        lang("da", "Danish", "Dansk", region = "DK"),
        lang("eo", "Esperanto", "Esperanto", region = null),
        lang("et", "Estonian", "Eesti", region = "EE"),
        lang("fi", "Finnish", "Suomi", region = "FI"),
        lang("gl", "Galician", "Galego", region = "ES"),
        lang("ka", "Georgian", "ქართული", region = "GE", script = Script.GEORGIAN),
        lang("el", "Greek", "Ελληνικά", region = "GR", script = Script.GREEK),
        lang("ht", "Haitian Creole", "Kreyòl Ayisyen", region = "HT"),
        lang("ha", "Hausa", "Hausa", region = "NG"),
        lang("haw", "Hawaiian", "ʻŌlelo Hawaiʻi", region = "US"),
        lang("hu", "Hungarian", "Magyar", region = "HU"),
        lang("is", "Icelandic", "Íslenska", region = "IS"),
        lang("ig", "Igbo", "Igbo", region = "NG"),
        lang("ga", "Irish", "Gaeilge", region = "IE"),
        lang("jv", "Javanese", "Jawa", region = "ID"),
        lang("kk", "Kazakh", "Қазақша", region = "KZ", script = Script.CYRILLIC),
        lang("km", "Khmer", "ខ្មែរ", region = "KH", script = Script.KHMER),
        lang("rw", "Kinyarwanda", "Kinyarwanda", region = "RW"),
        lang("ky", "Kyrgyz", "Кыргызча", region = "KG", script = Script.CYRILLIC),
        lang("lo", "Lao", "ລາວ", region = "LA", script = Script.LAO),
        lang("la", "Latin", "Latina", region = "VA"),
        lang("lv", "Latvian", "Latviešu", region = "LV"),
        lang("lt", "Lithuanian", "Lietuvių", region = "LT"),
        lang("lb", "Luxembourgish", "Lëtzebuergesch", region = "LU"),
        lang("mk", "Macedonian", "Македонски", region = "MK", script = Script.CYRILLIC),
        lang("mg", "Malagasy", "Malagasy", region = "MG"),
        lang("mt", "Maltese", "Malti", region = "MT"),
        lang("mi", "Maori", "Te Reo Māori", region = "NZ"),
        lang("mn", "Mongolian", "Монгол", region = "MN", script = Script.CYRILLIC),
        lang("my", "Myanmar (Burmese)", "မြန်မာ", region = "MM", script = Script.MYANMAR),
        lang("ne", "Nepali", "नेपाली", region = "NP", script = Script.DEVANAGARI),
        lang("no", "Norwegian", "Norsk", region = "NO"),
        lang("ny", "Chichewa", "Chicheŵa", region = "MW"),
        lang("or", "Odia", "ଓଡ଼ିଆ", region = "IN", script = Script.OTHER),
        lang("ps", "Pashto", "پښتو", region = "AF", script = Script.ARAB),
        lang("pl", "Polish", "Polski", region = "PL"),
        lang("ro", "Romanian", "Română", region = "RO"),
        lang("sm", "Samoan", "Gagana Samoa", region = "WS"),
        lang("gd", "Scottish Gaelic", "Gàidhlig", region = "GB"),
        lang("sr", "Serbian", "Српски", region = "RS", script = Script.CYRILLIC),
        lang("st", "Sesotho", "Sesotho", region = "LS"),
        lang("sn", "Shona", "ChiShona", region = "ZW"),
        lang("sd", "Sindhi", "سنڌي", region = "PK", script = Script.ARAB),
        lang("si", "Sinhala", "සිංහල", region = "LK", script = Script.SINHALA),
        lang("sk", "Slovak", "Slovenčina", region = "SK"),
        lang("sl", "Slovenian", "Slovenščina", region = "SI"),
        lang("so", "Somali", "Soomaali", region = "SO"),
        lang("su", "Sundanese", "Sunda", region = "ID"),
        lang("sv", "Swedish", "Svenska", region = "SE"),
        lang("tg", "Tajik", "Тоҷикӣ", region = "TJ", script = Script.CYRILLIC),
        lang("uk", "Ukrainian", "Українська", region = "UA", script = Script.CYRILLIC),
        lang("uz", "Uzbek", "Oʻzbekcha", region = "UZ"),
        lang("cy", "Welsh", "Cymraeg", region = "GB"),
        lang("xh", "Xhosa", "isiXhosa", region = "ZA"),
        lang("yi", "Yiddish", "ייִדיש", region = "US", script = Script.HEBREW),
        lang("yo", "Yoruba", "Yorùbá", region = "NG"),
        lang("zu", "Zulu", "isiZulu", region = "ZA"),
    )

    val byCode: Map<String, Language> = (listOf(AUTO) + all).associateBy { it.code }

    fun get(code: String): Language = byCode[code] ?: all.first { it.code == "id" }

    fun targetLanguages(): List<Language> = all

    fun sourceLanguages(): List<Language> = listOf(AUTO) + all

    fun search(query: String, includeAuto: Boolean = false): List<Language> {
        val source = if (includeAuto) sourceLanguages() else all
        val q = query.trim()
        if (q.isBlank()) return source
        return source.filter { language ->
            language.code.contains(q, true) ||
                language.name.contains(q, true) ||
                language.nativeName.contains(q, true) ||
                language.region?.contains(q, true) == true
        }
    }
}
