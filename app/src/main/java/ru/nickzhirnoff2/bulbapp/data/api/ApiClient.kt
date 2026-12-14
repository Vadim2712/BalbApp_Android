package ru.nickzhirnoff2.bulbapp.data.api

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import ru.nickzhirnoff2.bulbapp.data.session.SessionStore
import java.util.concurrent.TimeUnit

/**
 * Keeps local gateway routing intact when the dev backend is reached by IP
 * (the emulator's 10.0.2.2 or localhost over adb reverse): the local Traefik
 * routes by the `api.localhost` Host header, so it is attached explicitly.
 * Production requests (https://api.balb.app) carry the right Host naturally
 * and pass through untouched.
 */
val gatewayInterceptor = Interceptor { chain ->
    var request = chain.request()
    val host = request.url.host
    val toLocalGateway = host == BackendConfig.EMULATOR_HOST || host == "localhost"
    if (toLocalGateway && request.header("Host") == null) {
        request = request.newBuilder()
            .header("Host", BackendConfig.DEV_HOST_ALIAS)
            .build()
    }
    chain.proceed(request)
}

/**
 * OkHttp/Retrofit assembly: keeps the `api.localhost` Host header for the
 * emulator, attaches the bearer token and rotates it once on a 401 before
 * retrying, same as the reference client.
 */
class ApiClient(private val session: SessionStore) {

    private val authInterceptor = Interceptor { chain ->
        val token = session.accessToken
        var request = chain.request()
        if (token != null) {
            request = request.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }
        chain.proceed(request)
    }

    private val tokenAuthenticator = okhttp3.Authenticator { _, response ->
        val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ")
        val newToken = runBlocking { session.refreshTokens() }
        if (newToken == null || newToken == failedToken) {
            null
        } else {
            response.request.newBuilder()
                .header("Authorization", "Bearer $newToken")
                .build()
        }
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(gatewayInterceptor)
        .addInterceptor(authInterceptor)
        .authenticator(tokenAuthenticator)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    fun <T> createService(service: Class<T>): T = Retrofit.Builder()
        .baseUrl(BackendConfig.baseUrl)
        .client(okHttpClient)
        .addConverterFactory(jsonConverterFactory())
        .build()
        .create(service)
}

/** Splits "http://host/api/v1/path" into base and path, used by upload helpers. */
fun String.appendApiPath(path: String): String {
    val base = toHttpUrlOrNull() ?: return path
    return base.resolve(path)?.toString() ?: path
}

/**
 * Client for the token refresh call: keeps the gateway Host header on the
 * emulator but carries no bearer/authenticator wiring, so a failed refresh
 * cannot recurse into itself.
 */
val refreshClient: OkHttpClient = OkHttpClient.Builder()
    .addInterceptor(gatewayInterceptor)
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .build()
