package ru.nickzhirnoff2.bulbapp.models

import ru.nickzhirnoff2.bulbapp.ui.i18n.currentStrings

/**
 * A statement in the Tests game: the player answers by dragging the stick
 * around the dot field.
 */
data class TestQuestion(
    val id: Int,
    val text: String,
) {
    companion object {
        // TODO: fetch from the backend once the Tests API exists.
        /** Offline deck in the current app language. */
        fun mocks(): List<TestQuestion> = currentStrings().testQuestions
            .mapIndexed { index, text -> TestQuestion(index + 1, text) }
    }
}
