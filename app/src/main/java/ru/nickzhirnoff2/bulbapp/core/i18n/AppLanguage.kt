package ru.nickzhirnoff2.bulbapp.core.i18n

/**
 * In-app display language. SYSTEM follows the device locale; the explicit
 * options pin Russian or English. Persisted by `LanguageStore`.
 */
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    RUSSIAN("ru");

    /** Effective language tag ("en"/"ru"): SYSTEM resolves against the device locale. */
    fun resolve(systemTag: String): String {
        if (tag != null) return tag
        return if (systemTag.lowercase().startsWith("ru")) "ru" else "en"
    }

    companion object {
        fun fromStored(value: String?): AppLanguage =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

/**
 * Process-wide view of the chosen language. Composables read `LocalStrings`,
 * but non-composable layers (mock content, the backend error mapper, date
 * formats) need the same choice — they read the holder instead of dragging a
 * language parameter through every signature.
 */
object AppLanguageHolder {
    @Volatile
    var effectiveTag: String = "en"
        private set

    fun update(language: AppLanguage, systemTag: String) {
        effectiveTag = language.resolve(systemTag)
    }

    val isRussian: Boolean get() = effectiveTag == "ru"

    /** The locale matching the effective language, for date/number formats. */
    val locale: java.util.Locale
        get() = java.util.Locale.forLanguageTag(effectiveTag)
}
