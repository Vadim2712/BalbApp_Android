package ru.nickzhirnoff2.bulbapp.ui.startgame

import ru.nickzhirnoff2.bulbapp.models.CardIntensity

/** Which cards go into the game. Moderation sets card intensities. */
enum class SafetyMode {
    /** Only safe ones. */
    SAFE,
    /** Everything approved: safe and wild. */
    WILD;

    val intensities: List<CardIntensity>
        get() = when (this) {
            SAFE -> listOf(CardIntensity.SAFE)
            WILD -> listOf(CardIntensity.SAFE, CardIntensity.WILD)
        }
}

/** The game mode tile: Touch (fingers) or Spin (bottle). */
enum class SelectedSpinTouch(val title: String) {
    TOUCH("Touch"),
    SPIN("Spin"),
}
