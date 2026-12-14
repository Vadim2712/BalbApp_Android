package ru.nickzhirnoff2.bulbapp.data.service

import kotlinx.coroutines.delay
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import ru.nickzhirnoff2.bulbapp.data.api.ApiClient
import ru.nickzhirnoff2.bulbapp.data.api.UpdateProfileRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.UserResponseDto
import ru.nickzhirnoff2.bulbapp.data.api.apiCall
import ru.nickzhirnoff2.bulbapp.data.session.SessionStore
import ru.nickzhirnoff2.bulbapp.models.UserProfile

interface ProfileService {
    suspend fun fetchCurrentProfile(): UserProfile

    /**
     * PATCH /me: updates only the provided fields and returns the saved
     * profile. Nulls stay untouched on the backend.
     */
    suspend fun updateProfile(
        username: String? = null,
        displayName: String? = null,
        addressForm: String? = null,
        avatarIndex: Int? = null,
        backgroundIndex: Int? = null,
    ): UserProfile

    /** Revokes the refresh token on the backend and clears the local session anyway. */
    suspend fun logout()
}

private interface ProfileApi {
    @GET("auth/me")
    suspend fun me(): UserResponseDto

    @PATCH("auth/me")
    suspend fun updateMe(@Body body: UpdateProfileRequestDto): UserResponseDto
}

class LiveProfileService(
    api: ApiClient,
    private val session: SessionStore,
    private val auth: AuthService,
) : ProfileService {

    private val api = api.createService(ProfileApi::class.java)

    override suspend fun fetchCurrentProfile(): UserProfile {
        return apiCall { api.me().toModel() }
    }

    override suspend fun updateProfile(
        username: String?,
        displayName: String?,
        addressForm: String?,
        avatarIndex: Int?,
        backgroundIndex: Int?,
    ): UserProfile {
        val body = UpdateProfileRequestDto(
            username = username,
            displayName = displayName,
            addressForm = addressForm,
            avatarIndex = avatarIndex,
            backgroundIndex = backgroundIndex,
        )
        return apiCall { api.updateMe(body).toModel() }
    }

    override suspend fun logout() {
        val refreshToken = session.refreshToken
        try {
            if (refreshToken != null) auth.logout(refreshToken)
        } finally {
            session.clear()
        }
    }
}

class MockProfileService(
    private val session: SessionStore? = null,
    private val artificialDelayMs: Long = 300,
) : ProfileService {

    override suspend fun fetchCurrentProfile(): UserProfile {
        delay(artificialDelayMs)
        return UserProfile.mockCurrent
    }

    override suspend fun updateProfile(
        username: String?,
        displayName: String?,
        addressForm: String?,
        avatarIndex: Int?,
        backgroundIndex: Int?,
    ): UserProfile {
        delay(artificialDelayMs)
        // The mock has no storage: echo the request over the demo profile.
        return UserProfile.mockCurrent.copy(
            username = username ?: UserProfile.mockCurrent.username,
            displayName = displayName ?: UserProfile.mockCurrent.displayName,
            addressForm = addressForm ?: UserProfile.mockCurrent.addressForm,
            avatarIndex = avatarIndex ?: UserProfile.mockCurrent.avatarIndex,
            backgroundIndex = backgroundIndex ?: UserProfile.mockCurrent.backgroundIndex,
        )
    }

    override suspend fun logout() {
        delay(artificialDelayMs)
        // The mock has no backend to revoke on, but the local session must go.
        session?.clear()
    }
}
