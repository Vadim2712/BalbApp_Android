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
 * truth or dare — `/api/v1/tod`, tests — `/api/v1/tests`. The production
 * stack is public HTTPS at [PROD_HOST] and serves both the emulator and
 * physical devices, so that is the default base.
 *
 * For local development against the compose stack (`api.localhost`) point
 * [baseUrl] at the machine: the emulator via 10.0.2.2, a device via
 * `adb reverse tcp:80 tcp:80` + "localhost" — and keep the `Host` header
 * override in `gatewayInterceptor`, the gateway routes by it.
 */
object BackendConfig {
    /** Public production gateway (TLS terminated by Traefik). */
    const val HOST_ALIAS = "api.balb.app"

    /** Media (Silo S3) of the production stack; presigned URLs arrive ready. */
    const val CONTENT_HOST = "content.balb.app"

    // Local development values, unused while baseUrl points at production.
    const val DEV_HOST_ALIAS = "api.localhost"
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
        get() = "https://$HOST_ALIAS/api/v1/"

    /**
     * Production media URLs are absolute presigned links on [CONTENT_HOST] —
     * they load as-is, no alias rewriting needed. Kept for the local dev
     * fallback, where media carries `*.localhost` aliases the phone cannot
     * resolve.
     */
    fun rewriteLocalUrl(url: String): String = when {
        url.contains("localhost") && isEmulator ->
            url.replace("minio.$DEV_HOST_ALIAS", EMULATOR_HOST).replace(DEV_HOST_ALIAS, EMULATOR_HOST)
        else -> url
    }
}
