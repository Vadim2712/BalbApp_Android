package ru.nickzhirnoff2.bulbapp.data.api

import java.io.IOException

/**
 * API failure. [Http.code] is the machine-readable backend error code
 * (`{"error":{"code","message"}}`).
 */
sealed class ApiError : Exception() {

    data class Http(
        val status: Int,
        val code: String?,
        val serverMessage: String?,
    ) : ApiError()

    data object Network : ApiError()

    data object Unauthorized : ApiError()

    data object Decoding : ApiError()

    /** The code this error carries, when it is an HTTP error. */
    val errorCode: String?
        get() = (this as? Http)?.code

    /** User-facing text, mirroring the client's error table. */
    val displayMessage: String
        get() = when (this) {
            is Http -> code?.let { friendlyMessage(it) }
                ?: serverMessage
                ?: defaultMessage(status)
            Network -> "Check your internet connection and try again"
            Unauthorized -> "Session expired, please log in again"
            Decoding -> "Failed to decode response"
        }

    companion object {
        /** Texts for the codes the client reacts to. */
        fun friendlyMessage(code: String): String? = when (code) {
            "email_taken" -> "An account with this e-mail already exists. Log in instead."
            "username_taken" -> "This nickname is already taken"
            "invalid_credentials" -> "Invalid e-mail or password"
            "email_not_verified" -> "Confirm your e-mail before logging in"
            "invalid_code" -> "Wrong code, try again"
            "too_many_attempts" -> "Too many attempts. Request a new code."
            "send_limit" -> "Too many codes sent. Try again in an hour."
            "invalid_setup_token" -> "The sign-up session has expired. Start again."
            "mail_delivery_failed" -> "Couldn't send the e-mail. Try again later."
            "image_too_large" -> "The image is too large (max 5 MB)"
            "unsupported_media_type" -> "Only JPEG, PNG and WebP images are supported"
            "card_not_found" -> "Card not found"
            "session_not_found" -> "The game has expired. Start a new one."
            else -> null
        }

        fun defaultMessage(status: Int): String = when (status) {
            400 -> "Invalid request"
            401 -> "Invalid e-mail or password"
            403 -> "You can't do that"
            404 -> "Not found"
            409 -> "Already exists"
            413 -> "The file is too large"
            429 -> "Too many attempts, try again later"
            in 500..599 -> "Server error, try again later"
            else -> "Request failed ($status)"
        }
    }
}

/** Maps transport/HTTP failures of service calls into [ApiError]. */
suspend fun <T> apiCall(block: suspend () -> T): T = try {
    block()
} catch (e: retrofit2.HttpException) {
    throw parseHttpException(e)
} catch (e: IOException) {
    throw ApiError.Network
}

fun parseHttpException(e: retrofit2.HttpException): ApiError.Http {
    val body = e.response()?.errorBody()?.string()
    val parsed = body?.let { raw ->
        try {
            AppJson.decodeFromString(ApiErrorResponse.serializer(), raw)
        } catch (_: Exception) {
            null
        }
    }
    return ApiError.Http(
        status = e.code(),
        code = parsed?.error?.code,
        serverMessage = parsed?.error?.message ?: parsed?.message,
    )
}
