package ru.nickzhirnoff2.bulbapp.data.api

import android.os.Build
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Shared JSON setup: snake_case is mapped explicitly via @SerialName, unknown
 * keys are ignored, nulls are omitted (the reference clients do the same),
 * explicit defaults are encoded.
 */
val AppJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
    coerceInputValues = true
}

/** Serializer helper for error bodies. */
fun jsonConverterFactory() = AppJson.asConverterFactory("application/json".toMediaType())

// Wire error envelope.

@Serializable
data class ApiErrorResponse(val error: ErrorBody? = null, val message: String? = null) {
    @Serializable
    data class ErrorBody(val code: String? = null, val message: String? = null)
}

/**
 * All services sit behind the Traefik gateway: `auth` — `/api/v1/auth`,
 * truth or dare — `/api/v1/tod`. The development backend runs on the host
 * machine, so the emulator reaches it via 10.0.2.2 keeping the `api.localhost`
 * Host header, a physical device uses the same alias directly.
 */
object BackendConfig {
    const val HOST_ALIAS = "api.localhost"
    const val EMULATOR_HOST = "10.0.2.2"

    val isEmulator: Boolean by lazy {
        (Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for") ||
            Build.MANUFACTURER.contains("Genymotion") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.PRODUCT.contains("sdk"))
    }

    val baseUrl: String
        get() = if (isEmulator) "http://$EMULATOR_HOST/api/v1/" else "http://$HOST_ALIAS/api/v1/"

    /** Media URLs carry `*.localhost` aliases; rewrite them for the emulator. */
    fun rewriteLocalUrl(url: String): String =
        if (isEmulator) url.replace("$HOST_ALIAS", EMULATOR_HOST).replace("minio.$HOST_ALIAS", EMULATOR_HOST)
        else url
}
