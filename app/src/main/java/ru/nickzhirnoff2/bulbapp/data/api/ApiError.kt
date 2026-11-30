package ru.nickzhirnoff2.bulbapp.data.api

import java.io.IOException
import ru.nickzhirnoff2.bulbapp.ui.i18n.Strings
import ru.nickzhirnoff2.bulbapp.ui.i18n.currentStrings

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

    /** User-facing text, mirroring the client's error table, in the app language. */
    fun displayMessage(): String {
        val s = currentStrings()
        return when (this) {
            is Http -> code?.let { friendlyMessage(it, s) }
                ?: serverMessage
                ?: defaultMessage(status, s)
            Network -> s.errNetwork
            Unauthorized -> s.errUnauthorized
            Decoding -> s.errDecoding
        }
    }

    companion object {
        /** Texts for the codes the client reacts to. */
        fun friendlyMessage(code: String, s: Strings = currentStrings()): String? = when (code) {
            "email_taken" -> s.errEmailTaken
            "username_taken" -> s.errUsernameTaken
            "invalid_credentials" -> s.errInvalidCredentials
            "email_not_verified" -> s.errEmailNotVerified
            "invalid_code" -> s.errInvalidCode
            "too_many_attempts" -> s.errTooManyAttempts
            "send_limit" -> s.errSendLimit
            "invalid_setup_token" -> s.errInvalidSetupToken
            "mail_delivery_failed" -> s.errMailDelivery
            "image_too_large" -> s.errImageTooLarge
            "unsupported_media_type" -> s.errUnsupportedMedia
            "card_not_found" -> s.errCardNotFound
            "session_not_found" -> s.errSessionNotFound
            else -> null
        }

        fun defaultMessage(status: Int, s: Strings = currentStrings()): String = when (status) {
            400 -> s.errBadRequest
            401 -> s.errInvalidCredentials
            403 -> s.errForbidden
            404 -> s.errNotFound
            409 -> s.errAlreadyExists
            413 -> s.errFileTooLarge
            429 -> s.errRateLimited
            in 500..599 -> s.errServer
            else -> s.errRequestFailed(status)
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
