package ru.nickzhirnoff2.bulbapp.models

/**
 * Current user — `UserResponse` of the auth service (`GET /auth/me`).
 */
data class UserProfile(
    val id: String,
    /** May be empty for social accounts — e-mail sign-ups always have it. */
    val username: String? = null,
    /** The player-facing name (PATCH /me); the profile shows it over the username. */
    val displayName: String? = null,
    /** How the app addresses the player: masculine / feminine / neutral. */
    val addressForm: String? = null,
    val email: String? = null,
    /** Avatar number on the backend (default 1); synced via PATCH /me. */
    val avatarIndex: Int = 1,
    /** Profile background number on the backend (default 1). */
    val backgroundIndex: Int = 1,
    val isVerified: Boolean = false,
    val createdAt: String? = null,
) {
    companion object {
        val mockCurrent = UserProfile(
            id = "00000000-0000-0000-0000-0000000000a1",
            username = "Vovik",
            displayName = "Vovik",
            addressForm = "neutral",
            email = "vladimireally@gmail.com",
            avatarIndex = 1,
            isVerified = true,
        )
    }
}
