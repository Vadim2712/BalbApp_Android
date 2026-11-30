package ru.nickzhirnoff2.bulbapp.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.data.AppEnvironment
import ru.nickzhirnoff2.bulbapp.data.api.ApiError
import ru.nickzhirnoff2.bulbapp.ui.i18n.currentStrings

/** Internal navigation steps of the sign-up/sign-in flow. */
sealed interface AuthStep {
    data class LoginPassword(val email: String) : AuthStep
    data class Otp(val email: String) : AuthStep
    data class CreatePassword(val email: String, val setupToken: String) : AuthStep
    data class Nickname(val email: String, val setupToken: String, val password: String) : AuthStep
}

/**
 * Drives the auth flow: the step stack and the state of the request in
 * flight (button spinner + error text under the fields). The error belongs
 * to the screen it happened on, so navigation resets it.
 */
class AuthFlowViewModel(private val env: AppEnvironment) : ViewModel() {

    var path by mutableStateOf<List<AuthStep>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    val currentStep: AuthStep?
        get() = path.lastOrNull()

    fun clearError() {
        if (errorMessage != null) errorMessage = null
    }

    private fun push(step: AuthStep) {
        errorMessage = null
        path = path + step
    }

    fun pop() {
        errorMessage = null
        if (path.isNotEmpty()) path = path.dropLast(1)
    }

    fun pushLogin(email: String) = push(AuthStep.LoginPassword(email))

    fun pushNickname(email: String, setupToken: String, password: String) =
        push(AuthStep.Nickname(email, setupToken, password))

    /** Sends the code to the e-mail; an existing account jumps straight to login. */
    fun sendCode(email: String) = perform {
        try {
            env.authService.startRegistration(email)
            push(AuthStep.Otp(email))
        } catch (e: ApiError) {
            if (e.errorCode == "email_taken") {
                push(AuthStep.LoginPassword(email))
            } else {
                throw e
            }
        }
    }

    fun resendCode(email: String) = perform {
        env.authService.startRegistration(email)
    }

    fun verifyCode(email: String, code: String) = perform {
        val token = env.authService.confirmRegistration(email, code)
        push(AuthStep.CreatePassword(email, token))
    }

    fun loginWithPassword(email: String, password: String) = perform {
        val tokens = env.authService.login(email, password)
        env.session.setTokens(tokens.accessToken, tokens.refreshToken)
    }

    fun completeSignup(setupToken: String, username: String, password: String) = perform {
        try {
            val tokens = env.authService.completeRegistration(setupToken, username, password)
            env.session.setTokens(tokens.accessToken, tokens.refreshToken)
        } catch (e: ApiError) {
            if (e.errorCode == "invalid_setup_token") {
                // The one-time sign-up token expired — restart from the e-mail.
                path = emptyList()
            }
            throw e
        }
    }

    private fun perform(block: suspend () -> Unit) {
        if (isLoading) return
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            try {
                block()
                isLoading = false
            } catch (e: ApiError) {
                isLoading = false
                errorMessage = e.displayMessage()
            } catch (e: Exception) {
                isLoading = false
                errorMessage = currentStrings().somethingWentWrong
            }
        }
    }

    companion object {
        fun factory(env: AppEnvironment): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    AuthFlowViewModel(env) as T
            }
    }
}
