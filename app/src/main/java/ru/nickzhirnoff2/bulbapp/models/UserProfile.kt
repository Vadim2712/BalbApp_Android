package ru.nickzhirnoff2.bulbapp.models

/**
 * Current user — `UserResponse` of the auth service (`GET /auth/me`).
 */
data class UserProfile(
    val id: String,
    /** May be empty for social accounts — e-mail sign-ups always have it. */
    val username: String? = null,
    val email: String? = null,
    /** Avatar number on the backend (default 1). The chosen avatar lives in [ru.nickzhirnoff2.bulbapp.data.AvatarStore], the API can't store it yet. */
    val avatarIndex: Int = 1,
    val isVerified: Boolean = false,
    val createdAt: String? = null,
) {
    companion object {
        val mockCurrent = UserProfile(
            id = "00000000-0000-0000-0000-0000000000a1",
            username = "Vovik",
            email = "vladimireally@gmail.com",
            avatarIndex = 1,
            isVerified = true,
        )
    }
}
