package ru.nickzhirnoff2.bulbapp.data.session

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.HttpException
import retrofit2.Retrofit
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import ru.nickzhirnoff2.bulbapp.data.api.AppJson
import ru.nickzhirnoff2.bulbapp.data.api.BackendConfig
import ru.nickzhirnoff2.bulbapp.data.api.RefreshRequestDto
import ru.nickzhirnoff2.bulbapp.data.api.TokensResponseDto
import ru.nickzhirnoff2.bulbapp.data.api.refreshClient
import java.io.IOException

private val Context.sessionDataStore by preferencesDataStore(name = "session")

private interface RefreshApi {
    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequestDto): TokensResponseDto
}

/**
 * Holds the token pair, persists it in DataStore and rotates it when the
 * backend rejects an access token. The refresh token is one-time (rotated on
 * the backend), so parallel 401s wait for a single shared refresh instead of
 * firing their own.
 */
class SessionStore(context: Context) {

    private val dataStore = context.applicationContext.sessionDataStore
    private val mutex = Mutex()

    @Volatile
    var accessToken: String? = null
        private set

    @Volatile
    var refreshToken: String? = null
        private set

    private val _isAuthenticated = MutableStateFlow(false)
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    /** Minimal client without the authenticator — the refresh call must not recurse.
     *  The gateway interceptor is still needed: on the emulator the Host header
     *  keeps Traefik routing to the right backend. */
    private val refreshService = Retrofit.Builder()
        .baseUrl(BackendConfig.baseUrl)
        .client(refreshClient)
        .addConverterFactory(AppJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(RefreshApi::class.java)

    /** Restores the persisted session once at startup. */
    suspend fun restore() = mutex.withLock {
        val prefs = dataStore.data.first()
        accessToken = prefs[ACCESS_KEY]
        refreshToken = prefs[REFRESH_KEY]
        _isAuthenticated.value = accessToken != null
    }

    suspend fun setTokens(access: String, refresh: String) = mutex.withLock {
        accessToken = access
        refreshToken = refresh
        dataStore.edit {
            it[ACCESS_KEY] = access
            it[REFRESH_KEY] = refresh
        }
        _isAuthenticated.value = true
    }

    suspend fun clear() = mutex.withLock {
        accessToken = null
        refreshToken = null
        dataStore.edit {
            it.remove(ACCESS_KEY)
            it.remove(REFRESH_KEY)
        }
        _isAuthenticated.value = false
    }

    /**
     * Swaps the refresh token for a new pair. When the backend rejects it the
     * session is dropped and `null` comes back (the user lands on the login
     * screen); network failures also yield `null` without clearing anything —
     * a dropped connection must not log the player out.
     *
     * Returns the new access token, or null when there is nothing to retry with.
     */
    suspend fun refreshTokens(): String? = mutex.withLock {
        // Another request may have refreshed the pair while we waited for the lock.
        val current = refreshToken ?: return null
        try {
            val tokens = refreshService.refresh(RefreshRequestDto(current))
            accessToken = tokens.accessToken
            refreshToken = tokens.refreshToken
            dataStore.edit {
                it[ACCESS_KEY] = tokens.accessToken
                it[REFRESH_KEY] = tokens.refreshToken
            }
            accessToken
        } catch (e: HttpException) {
            accessToken = null
            refreshToken = null
            dataStore.edit {
                it.remove(ACCESS_KEY)
                it.remove(REFRESH_KEY)
            }
            _isAuthenticated.value = false
            null
        } catch (e: IOException) {
            null
        }
    }

    private companion object {
        val ACCESS_KEY = stringPreferencesKey("balb.access_token")
        val REFRESH_KEY = stringPreferencesKey("balb.refresh_token")
    }
}
