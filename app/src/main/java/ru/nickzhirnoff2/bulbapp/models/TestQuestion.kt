package ru.nickzhirnoff2.bulbapp.models

import ru.nickzhirnoff2.bulbapp.ui.i18n.currentStrings

/**
 * A statement in the Tests game: the player answers by dragging the stick
 * around the dot field. The id is the backend question id used when the
 * answers are submitted; bundled questions keep their 1..n numbering.
 */
data class TestQuestion(
    val id: Long,
    val text: String,
) {
    companion object {
        /** Offline deck in the current app language. */
        fun mocks(): List<TestQuestion> = currentStrings().testQuestions
            .mapIndexed { index, text -> TestQuestion(index + 1L, text) }
    }
}
