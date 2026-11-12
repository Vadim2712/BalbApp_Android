package ru.nickzhirnoff2.bulbapp.data.service

import kotlinx.coroutines.delay
import retrofit2.http.Body
import retrofit2.http.POST
import ru.nickzhirnoff2.bulbapp.data.api.CompleteRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.EmailRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.LoginRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.ConfirmRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.RefreshRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.SetupTokenResponseDto
import ru.nickzhirnoff2.bulbapp.data.api.TokensResponseDto
import ru.nickzhirnoff2.bulbapp.data.api.apiCall

/** Field limits enforced by the backend (`binding` in dto.go). */
object AuthLimits {
    const val USERNAME_MIN = 3
    const val USERNAME_MAX = 32
    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 72
}

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
)

/** Auth service (`/api/v1/auth`): three-step sign-up, login, token rotation. */
interface AuthService {
    /** Step 1: a 6-digit code goes to the e-mail. Repeated calls resend it. */
    suspend fun startRegistration(email: String)

    /** Step 2: the code is exchanged for a one-time `setup_token`. */
    suspend fun confirmRegistration(email: String, code: String): String

    /** Step 3: creates the account and returns tokens right away. */
    suspend fun completeRegistration(setupToken: String, username: String, password: String): AuthTokens

    suspend fun login(email: String, password: String): AuthTokens

    suspend fun logout(refreshToken: String)
}

private interface AuthApi {
    @POST("auth/register")
    suspend fun register(@Body body: EmailRequestDto)

    @POST("auth/register/confirm")
    suspend fun confirm(@Body body: ConfirmRequestDto): SetupTokenResponseDto

    @POST("auth/register/complete")
    suspend fun complete(@Body body: CompleteRequestDto): TokensResponseDto

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): TokensResponseDto

    @POST("auth/logout")
    suspend fun logout(@Body body: RefreshRequestDto)
}

class LiveAuthService(api: ru.nickzhirnoff2.bulbapp.data.api.ApiClient) : AuthService {

    private val api = api.createService(AuthApi::class.java)

    override suspend fun startRegistration(email: String) {
        apiCall { api.register(EmailRequestDto(email)) }
    }

    override suspend fun confirmRegistration(email: String, code: String): String {
        val response = apiCall { api.confirm(ConfirmRequestDto(email, code)) }
        return response.setupToken
    }

    override suspend fun completeRegistration(setupToken: String, username: String, password: String): AuthTokens {
        val response = apiCall { api.complete(CompleteRequestDto(setupToken, username, password)) }
        return AuthTokens(response.accessToken, response.refreshToken)
    }

    override suspend fun login(email: String, password: String): AuthTokens {
        val response = apiCall { api.login(LoginRequestDto(email, password)) }
        return AuthTokens(response.accessToken, response.refreshToken)
    }

    override suspend fun logout(refreshToken: String) {
        apiCall { api.logout(RefreshRequestDto(refreshToken)) }
    }
}

/** Mock for the offline environment: accepts anything, no network. */
class MockAuthService(private val artificialDelayMs: Long = 300) : AuthService {

    private suspend fun simulate() = delay(artificialDelayMs)

    override suspend fun startRegistration(email: String) = simulate()

    override suspend fun confirmRegistration(email: String, code: String): String {
        simulate()
        return "mock-setup-token"
    }

    override suspend fun completeRegistration(setupToken: String, username: String, password: String): AuthTokens {
        simulate()
        return AuthTokens("mock-access-token", "mock-refresh-token")
    }

    override suspend fun login(email: String, password: String): AuthTokens {
        simulate()
        return AuthTokens("mock-access-token", "mock-refresh-token")
    }

    override suspend fun logout(refreshToken: String) = simulate()
}
