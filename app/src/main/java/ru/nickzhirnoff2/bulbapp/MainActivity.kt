package ru.nickzhirnoff2.bulbapp

import android.os.Bundle
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.nickzhirnoff2.bulbapp.core.haptics.Haptics
import ru.nickzhirnoff2.bulbapp.core.haptics.LocalHaptics
import ru.nickzhirnoff2.bulbapp.core.i18n.AppLanguage
import ru.nickzhirnoff2.bulbapp.core.i18n.AppLanguageHolder
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.data.AppEnvironment
import ru.nickzhirnoff2.bulbapp.data.LanguageStore
import ru.nickzhirnoff2.bulbapp.data.ModeStore
import ru.nickzhirnoff2.bulbapp.ui.i18n.LocalStrings
import ru.nickzhirnoff2.bulbapp.ui.i18n.stringsFor
import ru.nickzhirnoff2.bulbapp.ui.auth.AuthFlowScreen
import ru.nickzhirnoff2.bulbapp.ui.login.LoginScreen
import ru.nickzhirnoff2.bulbapp.ui.game.ChallengeDeck
import ru.nickzhirnoff2.bulbapp.ui.game.SpinGameScreen
import ru.nickzhirnoff2.bulbapp.ui.tests.TestCatalogScreen
import ru.nickzhirnoff2.bulbapp.ui.game.TestGameScreen
import ru.nickzhirnoff2.bulbapp.ui.game.TouchGameScreen
import ru.nickzhirnoff2.bulbapp.ui.mycards.MyCardsScreen
import ru.nickzhirnoff2.bulbapp.ui.profile.ProfileScreen
import ru.nickzhirnoff2.bulbapp.ui.codenames.CodeNamesScreen
import ru.nickzhirnoff2.bulbapp.ui.main.MainScreen
import ru.nickzhirnoff2.bulbapp.ui.startgame.SelectedSpinTouch
import ru.nickzhirnoff2.bulbapp.ui.startgame.StartGameScreen
import ru.nickzhirnoff2.bulbapp.ui.theme.BackMain
import ru.nickzhirnoff2.bulbapp.ui.theme.BulbTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enterImmersiveMode()
        setContent {
            BulbTheme {
                val scope = rememberCoroutineScope()
                // The backend is the default mode and the choice persists:
                // relaunching never silently drops the player back into the
                // mock demo or logs them out.
                val modeStore = remember { ModeStore(applicationContext) }
                var backendMode by remember { mutableStateOf(true) }
                LaunchedEffect(modeStore) { backendMode = modeStore.load() }
                val useMockBackend = !backendMode
                val environment = remember(backendMode) {
                    if (backendMode) {
                        AppEnvironment.live(applicationContext, scope)
                    } else {
                        AppEnvironment.mock(applicationContext, scope)
                    }
                }

                val haptics = remember { Haptics(applicationContext) }

                // In-app language: the stored choice, SYSTEM follows the device locale.
                val languageStore = remember { LanguageStore(applicationContext) }
                var language by remember { mutableStateOf(AppLanguage.SYSTEM) }
                LaunchedEffect(languageStore) {
                    languageStore.language.collect {
                        language = it
                        AppLanguageHolder.update(it, Locale.getDefault().language)
                    }
                }
                val strings = remember(language) {
                    stringsFor(language.resolve(Locale.getDefault().language))
                }

                CompositionLocalProvider(
                    LocalHaptics provides haptics,
                    LocalStrings provides strings,
                ) {
                    AppRoot(
                        environment,
                        useMockBackend,
                        languageStore = languageStore,
                        onToggleMock = {
                            scope.launch {
                                val next = !useMockBackend
                                modeStore.setBackendMode(!next)
                                backendMode = !next
                            }
                        },
                    )
                }
            }
        }
    }

    /** Hides both system bars; a swipe from an edge shows them transiently. */
    private fun enterImmersiveMode() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    // Dialogs and focus changes can bring the bars back — put them away again.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }
}

@Composable
private fun AppRoot(
    environment: AppEnvironment,
    useMockBackend: Boolean,
    languageStore: LanguageStore,
    onToggleMock: () -> Unit,
) {
    var isRestored by remember { mutableStateOf(false) }
    LaunchedEffect(environment) {
        environment.session.restore()
        isRestored = true
    }

    if (!isRestored) {
        Box(Modifier.fillMaxSize().background(BackMain))
        return
    }

    val isAuthenticated by environment.session.isAuthenticated.collectAsState()
    var authFlowVisible by remember { mutableStateOf(false) }
    var startGameVisible by remember { mutableStateOf(false) }
    var runningGame by remember { mutableStateOf<Pair<SelectedSpinTouch, ChallengeDeck>?>(null) }
    // The exit animation keeps composing the overlay after the state clears.
    var lastGame by remember { mutableStateOf<Pair<SelectedSpinTouch, ChallengeDeck>?>(null) }
    if (runningGame != null) lastGame = runningGame
    var testCatalogVisible by remember { mutableStateOf(false) }
    var currentTestId by remember { mutableStateOf(0L) }
    var testGameVisible by remember { mutableStateOf(false) }
    var lastTestGameVisible by remember { mutableStateOf(false) }
    if (testGameVisible) lastTestGameVisible = true
    var profileVisible by remember { mutableStateOf(false) }
    var myCardsVisible by remember { mutableStateOf(false) }
    var codeNamesVisible by remember { mutableStateOf(false) }

    // Signing in from the flow swaps the root; make sure the overlay is gone.
    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated) authFlowVisible = false
    }

    // The system back closes the topmost overlay instead of leaving the app.
    BackHandler(
        enabled = runningGame != null ||
            myCardsVisible || profileVisible || startGameVisible ||
            codeNamesVisible || testCatalogVisible || testGameVisible || authFlowVisible,
    ) {
        when {
            runningGame != null -> runningGame = null
            myCardsVisible -> myCardsVisible = false
            profileVisible -> profileVisible = false
            startGameVisible -> startGameVisible = false
            codeNamesVisible -> codeNamesVisible = false
            testGameVisible -> {
                testGameVisible = false
                testCatalogVisible = true
            }
            testCatalogVisible -> testCatalogVisible = false
            authFlowVisible -> authFlowVisible = false
        }
    }

    Crossfade(
        targetState = isAuthenticated,
        animationSpec = androidx.compose.animation.core.tween(300),
        label = "root",
    ) { authenticated ->
        if (authenticated) {
            Box(Modifier.fillMaxSize()) {
                MainScreen(
                    env = environment,
                    onOpenTruthOrDare = { startGameVisible = true },
                    onOpenTests = { testCatalogVisible = true },
                    onOpenCodeNames = { codeNamesVisible = true },
                    onOpenProfile = { profileVisible = true },
                    onPlayPack = { mode, deck -> runningGame = mode to deck },
                    // Overlays cover the home screen: pause its animations.
                    isObscured = profileVisible || myCardsVisible || codeNamesVisible ||
                        startGameVisible || runningGame != null || testCatalogVisible || testGameVisible,
                )

                AnimatedVisibility(
                    visible = testCatalogVisible && !testGameVisible,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    label = "testCatalog",
                ) {
                    TestCatalogScreen(
                        tests = environment.testsService,
                        onOpen = { id ->
                            currentTestId = id
                            testGameVisible = true
                        },
                        onDismiss = { testCatalogVisible = false },
                    )
                }
                AnimatedVisibility(
                    visible = profileVisible,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    label = "profile",
                ) {
                    ProfileScreen(
                        env = environment,
                        languageStore = languageStore,
                        onClose = { profileVisible = false },
                        onOpenMyCards = { myCardsVisible = true },
                    )
                }
                AnimatedVisibility(
                    visible = myCardsVisible,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    label = "myCards",
                ) {
                    MyCardsScreen(
                        service = environment.truthOrDareService,
                        onClose = { myCardsVisible = false },
                    )
                }
                // Fades only: the screen switches orientation itself, and a
                // slide would look jumpy across the rotation.
                AnimatedVisibility(
                    visible = codeNamesVisible,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(220)),
                    label = "codeNames",
                ) {
                    CodeNamesScreen(onClose = { codeNamesVisible = false })
                }
                AnimatedVisibility(
                    visible = startGameVisible,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    label = "startGame",
                ) {
                    StartGameScreen(
                        env = environment,
                        onClose = { startGameVisible = false },
                        onGameStarted = { mode, deck -> runningGame = mode to deck },
                    )
                }
                AnimatedVisibility(
                    visible = runningGame != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    label = "runningGame",
                ) {
                    val game = lastGame
                    if (game != null) {
                        when (game.first) {
                            SelectedSpinTouch.SPIN -> SpinGameScreen(
                                deck = game.second,
                                onDismiss = { runningGame = null },
                            )
                            else -> TouchGameScreen(
                                deck = game.second,
                                onDismiss = { runningGame = null },
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = testGameVisible,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    label = "testGame",
                ) {
                    if (lastTestGameVisible) {
                        TestGameScreen(
                            tests = environment.testsService,
                            testId = currentTestId,
                            onDismiss = {
                                testGameVisible = false
                                testCatalogVisible = true
                            },
                        )
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                LoginScreen(
                    onOpenAuthFlow = { authFlowVisible = true },
                    isDebug = BuildConfig.DEBUG,
                    useMockBackend = useMockBackend,
                    onToggleMock = onToggleMock,
                    // The auth flow covers the login screen: stop its animations.
                    isObscured = authFlowVisible,
                )
                AnimatedVisibility(
                    visible = authFlowVisible,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    label = "authFlow",
                ) {
                    AuthFlowScreen(
                        env = environment,
                        onClose = { authFlowVisible = false },
                    )
                }
            }
        }
    }
}
