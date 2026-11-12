package ru.nickzhirnoff2.bulbapp.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import ru.nickzhirnoff2.bulbapp.data.api.ApiClient
import ru.nickzhirnoff2.bulbapp.data.service.AuthService
import ru.nickzhirnoff2.bulbapp.data.service.LiveAuthService
import ru.nickzhirnoff2.bulbapp.data.service.LiveProfileService
import ru.nickzhirnoff2.bulbapp.data.service.LiveTruthOrDareService
import ru.nickzhirnoff2.bulbapp.data.service.MockAuthService
import ru.nickzhirnoff2.bulbapp.data.service.MockProfileService
import ru.nickzhirnoff2.bulbapp.data.service.MockTruthOrDareService
import ru.nickzhirnoff2.bulbapp.data.service.ProfileService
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
    val isMock: Boolean,
) {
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
                isMock = false,
            )
        }

        fun mock(context: Context, scope: CoroutineScope): AppEnvironment {
            val session = SessionStore(context)
            return AppEnvironment(
                session = session,
                avatarStore = AvatarStore(context, scope),
                authService = MockAuthService(),
                profileService = MockProfileService(),
                truthOrDareService = MockTruthOrDareService(),
                isMock = true,
            )
        }
    }
}
