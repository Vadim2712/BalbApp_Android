package ru.nickzhirnoff2.bulbapp.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import ru.nickzhirnoff2.bulbapp.data.api.ApiClient
import ru.nickzhirnoff2.bulbapp.data.service.AuthService
import ru.nickzhirnoff2.bulbapp.data.service.LiveAuthService
import ru.nickzhirnoff2.bulbapp.data.service.LiveProfileService
import ru.nickzhirnoff2.bulbapp.data.service.LiveTestsService
import ru.nickzhirnoff2.bulbapp.data.service.LiveTruthOrDareService
import ru.nickzhirnoff2.bulbapp.data.service.MockAuthService
import ru.nickzhirnoff2.bulbapp.data.service.MockProfileService
import ru.nickzhirnoff2.bulbapp.data.service.MockTestsService
import ru.nickzhirnoff2.bulbapp.data.service.MockTruthOrDareService
import ru.nickzhirnoff2.bulbapp.data.service.ProfileService
import ru.nickzhirnoff2.bulbapp.data.service.TestsService
import ru.nickzhirnoff2.bulbapp.data.service.TruthOrDareService
import ru.nickzhirnoff2.bulbapp.data.session.SessionStore

/**
 * Composition root: wires the session store, the avatar store and the three
 * services. `mock` swaps the networked services for offline stand-ins while
 * keeping the same contracts, so screens work against either.
 */
class AppEnvironment private constructor(
    val session: SessionStore,
    val avatarStore: AvatarStore,
    val authService: AuthService,
    val profileService: ProfileService,
    val truthOrDareService: TruthOrDareService,
    val testsService: TestsService,
    val isMock: Boolean,
) {
    /** The loaded profile plus local edits of the nickname and the e-mail. */
    var profile: ru.nickzhirnoff2.bulbapp.models.UserProfile? by androidx.compose.runtime.mutableStateOf<ru.nickzhirnoff2.bulbapp.models.UserProfile?>(null)

    /** Applies local profile edits (the backend PATCH ships later). */
    fun updateProfile(username: String? = null, email: String? = null) {
        val current = profile ?: return
        profile = current.copy(
            username = username ?: current.username,
            email = email ?: current.email,
        )
    }

    companion object {
        fun live(context: Context, scope: CoroutineScope): AppEnvironment {
            val session = SessionStore(context)
            val api = ApiClient(session)
            val auth = LiveAuthService(api)
            return AppEnvironment(
                session = session,
                avatarStore = AvatarStore(context, scope),
                authService = auth,
                profileService = LiveProfileService(api, session, auth),
                truthOrDareService = LiveTruthOrDareService(api),
                testsService = LiveTestsService(api),
                isMock = false,
            )
        }

        fun mock(context: Context, scope: CoroutineScope): AppEnvironment {
            val session = SessionStore(context)
            return AppEnvironment(
                session = session,
                avatarStore = AvatarStore(context, scope),
                authService = MockAuthService(),
                profileService = MockProfileService(session),
                truthOrDareService = MockTruthOrDareService(),
                testsService = MockTestsService(),
                isMock = true,
            )
        }
    }
}
