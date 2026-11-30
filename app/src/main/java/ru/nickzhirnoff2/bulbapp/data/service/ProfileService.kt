package ru.nickzhirnoff2.bulbapp.data.service

import kotlinx.coroutines.delay
import retrofit2.http.GET
import ru.nickzhirnoff2.bulbapp.data.api.ApiClient
import ru.nickzhirnoff2.bulbapp.data.api.UserResponseDto
import ru.nickzhirnoff2.bulbapp.data.api.apiCall
import ru.nickzhirnoff2.bulbapp.data.session.SessionStore
import ru.nickzhirnoff2.bulbapp.models.UserProfile

interface ProfileService {
    suspend fun fetchCurrentProfile(): UserProfile

    /** Revokes the refresh token on the backend and clears the local session anyway. */
    suspend fun logout()
}

private interface ProfileApi {
    @GET("auth/me")
    suspend fun me(): UserResponseDto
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

    override suspend fun logout() {
        delay(artificialDelayMs)
        // The mock has no backend to revoke on, but the local session must go.
        session?.clear()
    }
}
