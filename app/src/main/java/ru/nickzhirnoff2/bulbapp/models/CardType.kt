package ru.nickzhirnoff2.bulbapp.models

import java.util.Locale

/**
 * Card type as in the truth-or-dare API: `1` truth, `2` dare.
 */
enum class CardType(val value: Int) {
    TRUTH(1),
    DARE(2);

    val title: String
        get() = when (this) {
            TRUTH -> "Truth"
            DARE -> "Dare"
        }

    companion object {
        fun from(value: Int): CardType? = entries.firstOrNull { it.value == value }
    }
}

/**
 * Card intensity: `1` safe, `2` wild. Both are set by moderation — until a
 * card is reviewed the backend reports `3` (pending).
 */
enum class CardIntensity(val value: Int) {
    SAFE(1),
    WILD(2),
    PENDING(3);

    companion object {
        /** Unknown values count as "under moderation" so lists never crash. */
        fun from(value: Int): CardIntensity = entries.firstOrNull { it.value == value } ?: PENDING
    }
}

/** Card language; the backend supports only these and defaults to English. */
enum class CardLocale(val raw: String) {
    RU("ru"),
    EN("en"),
    DE("de"),
    FR("fr");

    companion object {
        /** Device language when the backend supports it, English otherwise. */
        fun current(): CardLocale = from(Locale.getDefault().language.lowercase())

        /** The app language tag ("en"/"ru") when supported, English otherwise. */
        fun from(tag: String): CardLocale =
            entries.firstOrNull { it.raw == tag.lowercase() } ?: EN
    }
}
