package ru.nickzhirnoff2.bulbapp.models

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
        val mocks: List<TestQuestion> = listOf(
            TestQuestion(1, "Женщины должны вступать в лесбийские отношения, чтобы противостоять патриархату"),
            TestQuestion(2, "Деньги важнее любви"),
            TestQuestion(3, "Ревность — признак настоящих чувств"),
            TestQuestion(4, "Дружба между мужчиной и женщиной невозможна"),
            TestQuestion(5, "Лучше горькая правда, чем сладкая ложь"),
        )
    }
}
