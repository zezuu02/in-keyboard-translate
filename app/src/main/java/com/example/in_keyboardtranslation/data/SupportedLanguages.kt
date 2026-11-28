package com.example.in_keyboardtranslation.data

import com.google.mlkit.nl.translate.TranslateLanguage
import java.util.Locale

data class LanguageItem(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val flagEmoji: String,
    val isFeatured: Boolean = false
)

object SupportedLanguages {
    const val AUTO_DETECT_CODE = "auto"
    const val NEPALI_CODE = "ne"

    val autoDetectItem = LanguageItem(
        code = AUTO_DETECT_CODE,
        displayName = "Auto-detect",
        nativeName = "Detect language",
        flagEmoji = "✨",
        isFeatured = true
    )

    private data class Meta(
        val displayName: String,
        val nativeName: String,
        val flag: String,
        val featuredOrder: Int = Int.MAX_VALUE
    )

    private val metadata: Map<String, Meta> = mapOf(
        TranslateLanguage.ENGLISH to Meta("English", "English", "🇺🇸", 1),
        TranslateLanguage.CHINESE to Meta("Chinese", "中文", "🇨🇳", 2),
        TranslateLanguage.SPANISH to Meta("Spanish", "Español", "🇪🇸", 3),
        TranslateLanguage.FRENCH to Meta("French", "Français", "🇫🇷", 4),
        TranslateLanguage.GERMAN to Meta("German", "Deutsch", "🇩🇪", 5),
        TranslateLanguage.JAPANESE to Meta("Japanese", "日本語", "🇯🇵", 6),
        TranslateLanguage.KOREAN to Meta("Korean", "한국어", "🇰🇷", 7),
        TranslateLanguage.ARABIC to Meta("Arabic", "العربية", "🇸🇦", 8),
        TranslateLanguage.HINDI to Meta("Hindi", "हिन्दी", "🇮🇳", 9),
        TranslateLanguage.PORTUGUESE to Meta("Portuguese", "Português", "🇧🇷", 10),
        TranslateLanguage.RUSSIAN to Meta("Russian", "Русский", "🇷🇺", 11),
        TranslateLanguage.ITALIAN to Meta("Italian", "Italiano", "🇮🇹", 12),
        TranslateLanguage.VIETNAMESE to Meta("Vietnamese", "Tiếng Việt", "🇻🇳", 13),
        TranslateLanguage.THAI to Meta("Thai", "ไทย", "🇹🇭", 14),
        TranslateLanguage.INDONESIAN to Meta("Indonesian", "Bahasa Indonesia", "🇮🇩", 15),
        TranslateLanguage.MALAY to Meta("Malay", "Bahasa Melayu", "🇲🇾", 16),
        TranslateLanguage.TURKISH to Meta("Turkish", "Türkçe", "🇹🇷", 17),
        TranslateLanguage.DUTCH to Meta("Dutch", "Nederlands", "🇳🇱", 18),
        TranslateLanguage.POLISH to Meta("Polish", "Polski", "🇵🇱", 19),
        TranslateLanguage.TAGALOG to Meta("Tagalog", "Filipino", "🇵🇭", 20),
        NEPALI_CODE to Meta("Nepali", "नेपाली", "🇳🇵", 21),
        TranslateLanguage.AFRIKAANS to Meta("Afrikaans", "Afrikaans", "🇿🇦"),
        TranslateLanguage.ALBANIAN to Meta("Albanian", "Shqip", "🇦🇱"),
        TranslateLanguage.BELARUSIAN to Meta("Belarusian", "Беларуская", "🇧🇾"),
        TranslateLanguage.BULGARIAN to Meta("Bulgarian", "Български", "🇧🇬"),
        TranslateLanguage.BENGALI to Meta("Bengali", "বাংলা", "🇧🇩"),
        TranslateLanguage.CATALAN to Meta("Catalan", "Català", "🇪🇸"),
        TranslateLanguage.CZECH to Meta("Czech", "Čeština", "🇨🇿"),
        TranslateLanguage.WELSH to Meta("Welsh", "Cymraeg", "🏴󠁧󠁢󠁷󠁬󠁳󠁿"),
        TranslateLanguage.DANISH to Meta("Danish", "Dansk", "🇩🇰"),
        TranslateLanguage.GREEK to Meta("Greek", "Ελληνικά", "🇬🇷"),
        TranslateLanguage.ESPERANTO to Meta("Esperanto", "Esperanto", "🌍"),
        TranslateLanguage.ESTONIAN to Meta("Estonian", "Eesti", "🇪🇪"),
        TranslateLanguage.PERSIAN to Meta("Persian", "فارسی", "🇮🇷"),
        TranslateLanguage.FINNISH to Meta("Finnish", "Suomi", "🇫🇮"),
        TranslateLanguage.IRISH to Meta("Irish", "Gaeilge", "🇮🇪"),
        TranslateLanguage.GALICIAN to Meta("Galician", "Galego", "🇪🇸"),
        TranslateLanguage.GUJARATI to Meta("Gujarati", "ગુજરાતી", "🇮🇳"),
        TranslateLanguage.HEBREW to Meta("Hebrew", "עברית", "🇮🇱"),
        TranslateLanguage.CROATIAN to Meta("Croatian", "Hrvatski", "🇭🇷"),
        TranslateLanguage.HAITIAN_CREOLE to Meta("Haitian Creole", "Kreyòl ayisyen", "🇭🇹"),
        TranslateLanguage.HUNGARIAN to Meta("Hungarian", "Magyar", "🇭🇺"),
        TranslateLanguage.ICELANDIC to Meta("Icelandic", "Íslenska", "🇮🇸"),
        TranslateLanguage.GEORGIAN to Meta("Georgian", "ქართული", "🇬🇪"),
        TranslateLanguage.KANNADA to Meta("Kannada", "ಕನ್ನಡ", "🇮🇳"),
        TranslateLanguage.LITHUANIAN to Meta("Lithuanian", "Lietuvių", "🇱🇹"),
        TranslateLanguage.LATVIAN to Meta("Latvian", "Latviešu", "🇱🇻"),
        TranslateLanguage.MACEDONIAN to Meta("Macedonian", "Македонски", "🇲🇰"),
        TranslateLanguage.MARATHI to Meta("Marathi", "मराठी", "🇮🇳"),
        TranslateLanguage.MALTESE to Meta("Maltese", "Malti", "🇲🇹"),
        TranslateLanguage.NORWEGIAN to Meta("Norwegian", "Norsk", "🇳🇴"),
        TranslateLanguage.ROMANIAN to Meta("Romanian", "Română", "🇷🇴"),
        TranslateLanguage.SLOVAK to Meta("Slovak", "Slovenčina", "🇸🇰"),
        TranslateLanguage.SLOVENIAN to Meta("Slovenian", "Slovenščina", "🇸🇮"),
        TranslateLanguage.SWEDISH to Meta("Swedish", "Svenska", "🇸🇪"),
        TranslateLanguage.SWAHILI to Meta("Swahili", "Kiswahili", "🇰🇪"),
        TranslateLanguage.TAMIL to Meta("Tamil", "தமிழ்", "🇮🇳"),
        TranslateLanguage.TELUGU to Meta("Telugu", "తెలుగు", "🇮🇳"),
        TranslateLanguage.UKRAINIAN to Meta("Ukrainian", "Українська", "🇺🇦"),
        TranslateLanguage.URDU to Meta("Urdu", "اردو", "🇵🇰")
    )

    val offlineLanguageCodes: Set<String> by lazy { TranslateLanguage.getAllLanguages().toSet() }

    val allTargetLanguages: List<LanguageItem> by lazy {
        (offlineLanguageCodes + NEPALI_CODE)
            .map { code ->
                val meta = metadata[code]
                if (meta != null) {
                    LanguageItem(
                        code = code,
                        displayName = meta.displayName,
                        nativeName = meta.nativeName,
                        flagEmoji = meta.flag,
                        isFeatured = meta.featuredOrder != Int.MAX_VALUE
                    )
                } else {
                    val locale = Locale.forLanguageTag(code)
                    val display = locale.getDisplayLanguage(Locale.ENGLISH)
                        .replaceFirstChar { it.uppercase() }
                        .ifBlank { code.uppercase() }
                    val native = locale.getDisplayLanguage(locale)
                        .replaceFirstChar { it.uppercase() }
                        .ifBlank { display }
                    LanguageItem(
                        code = code,
                        displayName = display,
                        nativeName = native,
                        flagEmoji = "🌐",
                        isFeatured = false
                    )
                }
            }
            .sortedWith(
                compareBy<LanguageItem> { metadata[it.code]?.featuredOrder ?: Int.MAX_VALUE }
                    .thenBy { it.displayName }
            )
    }

    val featuredLanguages: List<LanguageItem> by lazy {
        allTargetLanguages.filter { it.isFeatured }
    }

    fun findByCode(code: String): LanguageItem {
        if (code == AUTO_DETECT_CODE) return autoDetectItem
        return allTargetLanguages.find { it.code == code }
            ?: LanguageItem(
                code = code,
                displayName = code.uppercase(),
                nativeName = code.uppercase(),
                flagEmoji = "🌐"
            )
    }
}
