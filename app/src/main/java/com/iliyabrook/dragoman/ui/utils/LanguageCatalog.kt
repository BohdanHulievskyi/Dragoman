package com.iliyabrook.dragoman.ui.utils

import java.util.Locale

/**
 * One language the app can translate into.
 *
 * [speechReady] means a local streaming speech-recognition model exists for
 * this language. Every language in this catalog can be used for typed input
 * and for output; voice input is intentionally limited to the languages we
 * can recognize well offline.
 */
data class Language(
    val code: String,
    val englishName: String,
    val nativeName: String,
    val speechReady: Boolean = false,
    val rtl: Boolean = false,
)

object LanguageCatalog {

    val all: List<Language> = listOf(
        Language("af", "Afrikaans", "Afrikaans"),
        Language("sq", "Albanian", "Shqip"),
        Language("ar", "Arabic", "العربية", rtl = true),
        Language("be", "Belarusian", "Беларуская"),
        Language("bn", "Bengali", "বাংলা"),
        Language("bg", "Bulgarian", "Български"),
        Language("ca", "Catalan", "Català"),
        Language("zh", "Chinese", "中文", speechReady = true),
        Language("hr", "Croatian", "Hrvatski"),
        Language("cs", "Czech", "Čeština"),
        Language("da", "Danish", "Dansk"),
        Language("nl", "Dutch", "Nederlands"),
        Language("en", "English", "English", speechReady = true),
        Language("eo", "Esperanto", "Esperanto"),
        Language("et", "Estonian", "Eesti"),
        Language("fi", "Finnish", "Suomi"),
        Language("fr", "French", "Français", speechReady = true),
        Language("gl", "Galician", "Galego"),
        Language("ka", "Georgian", "ქართული"),
        Language("de", "German", "Deutsch", speechReady = true),
        Language("el", "Greek", "Ελληνικά"),
        Language("gu", "Gujarati", "ગુજરાતી"),
        Language("ht", "Haitian Creole", "Kreyòl ayisyen"),
        Language("he", "Hebrew", "עברית", rtl = true),
        Language("hi", "Hindi", "हिन्दी"),
        Language("hu", "Hungarian", "Magyar"),
        Language("is", "Icelandic", "Íslenska"),
        Language("id", "Indonesian", "Bahasa Indonesia"),
        Language("ga", "Irish", "Gaeilge"),
        Language("it", "Italian", "Italiano"),
        Language("ja", "Japanese", "日本語"),
        Language("kn", "Kannada", "ಕನ್ನಡ"),
        Language("ko", "Korean", "한국어", speechReady = true),
        Language("lv", "Latvian", "Latviešu"),
        Language("lt", "Lithuanian", "Lietuvių"),
        Language("mk", "Macedonian", "Македонски"),
        Language("ms", "Malay", "Bahasa Melayu"),
        Language("mt", "Maltese", "Malti"),
        Language("mr", "Marathi", "मराठी"),
        Language("no", "Norwegian", "Norsk"),
        Language("fa", "Persian", "فارسی", rtl = true),
        Language("pl", "Polish", "Polski"),
        Language("pt", "Portuguese", "Português"),
        Language("ro", "Romanian", "Română"),
        Language("ru", "Russian", "Русский", speechReady = true),
        Language("sk", "Slovak", "Slovenčina"),
        Language("sl", "Slovenian", "Slovenščina"),
        Language("es", "Spanish", "Español", speechReady = true),
        Language("sw", "Swahili", "Kiswahili"),
        Language("sv", "Swedish", "Svenska"),
        Language("tl", "Tagalog", "Tagalog"),
        Language("ta", "Tamil", "தமிழ்"),
        Language("te", "Telugu", "తెలుగు"),
        Language("th", "Thai", "ไทย"),
        Language("tr", "Turkish", "Türkçe"),
        Language("uk", "Ukrainian", "Українська"),
        Language("ur", "Urdu", "اردو", rtl = true),
        Language("vi", "Vietnamese", "Tiếng Việt"),
        Language("cy", "Welsh", "Cymraeg"),
    )

    /** Languages with a local voice-recognition model. */
    val speechLanguages: List<Language> = all.filter { it.speechReady }

    private val byCode: Map<String, Language> = all.associateBy { it.code }

    fun find(code: String): Language? = byCode[normalize(code)]

    fun require(code: String): Language = find(code) ?: all.first()

    fun isSpeechReady(code: String): Boolean = find(code)?.speechReady == true

    fun nativeName(code: String): String = find(code)?.nativeName ?: code.uppercase(Locale.ROOT)

    fun englishName(code: String): String = find(code)?.englishName ?: code.uppercase(Locale.ROOT)

    fun isRtl(code: String): Boolean = find(code)?.rtl == true

    /** Normalizes aliases used by ML Kit / language identification. */
    fun normalize(code: String): String {
        val base = code.substringBefore('-').substringBefore('_').lowercase(Locale.ROOT)
        return when (base) {
            "iw" -> "he"
            "in" -> "id"
            "ji" -> "yi"
            "fil" -> "tl"
            else -> base
        }
    }

    /** ML Kit uses the legacy "iw" tag for Hebrew. */
    fun mlKitCode(code: String): String {
        val normalized = normalize(code)
        return when (normalized) {
            "he" -> "iw"
            else -> normalized
        }
    }

    /**
     * A locale that gives Android TTS the best chance of finding an installed
     * voice. Bare language tags are ambiguous for Chinese and Portuguese.
     */
    fun ttsLocale(code: String): Locale = when (normalize(code)) {
        "zh" -> Locale.SIMPLIFIED_CHINESE
        "pt" -> Locale("pt", "PT")
        "en" -> Locale.US
        "es" -> Locale("es", "ES")
        "de" -> Locale.GERMANY
        "fr" -> Locale.FRANCE
        "it" -> Locale.ITALY
        "ja" -> Locale.JAPAN
        "ko" -> Locale.KOREA
        "ru" -> Locale("ru", "RU")
        "uk" -> Locale("uk", "UA")
        "ar" -> Locale("ar", "SA")
        "he" -> Locale("he", "IL")
        "hi" -> Locale("hi", "IN")
        "tr" -> Locale("tr", "TR")
        "pl" -> Locale("pl", "PL")
        "nl" -> Locale("nl", "NL")
        "sv" -> Locale("sv", "SE")
        "da" -> Locale("da", "DK")
        "fi" -> Locale("fi", "FI")
        "no" -> Locale("nb", "NO")
        "cs" -> Locale("cs", "CZ")
        "ro" -> Locale("ro", "RO")
        "hu" -> Locale("hu", "HU")
        "el" -> Locale("el", "GR")
        "th" -> Locale("th", "TH")
        "vi" -> Locale("vi", "VN")
        "id" -> Locale("id", "ID")
        "ms" -> Locale("ms", "MY")
        "bg" -> Locale("bg", "BG")
        "ka" -> Locale("ka", "GE")
        else -> Locale.forLanguageTag(normalize(code))
    }

    /** A sensible first pair for a new listener. */
    fun defaultPair(deviceLocale: Locale = Locale.getDefault()): Pair<String, String> {
        val device = normalize(deviceLocale.language)
        val source = if (isSpeechReady(device)) device else "en"
        val target = when {
            device != source && find(device) != null -> device
            source != "es" -> "es"
            else -> "en"
        }
        return source to target
    }

    /**
     * Picks a different target when the user chooses the same language for
     * both sides. Keeps the pair valid without hiding the choice.
     */
    fun alternateTarget(source: String, currentTarget: String): String {
        if (source != currentTarget) return currentTarget
        return when (source) {
            "en" -> "es"
            "es" -> "en"
            else -> "en"
        }
    }
}
