package ru.nickzhirnoff2.bulbapp.ui.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ru.nickzhirnoff2.bulbapp.models.CardEvent
import ru.nickzhirnoff2.bulbapp.models.CardEventAction
import ru.nickzhirnoff2.bulbapp.models.TouchChallenge
import ru.nickzhirnoff2.bulbapp.models.TruthOrDareBatch
import ru.nickzhirnoff2.bulbapp.data.service.TruthOrDareService

/**
 * The card deck of a single game. Cards arrive from the backend in portions;
 * the next one is prefetched while the players are busy with the current
 * cards. The deck also collects play/skip events for the card rating and
 * closes the session when the game ends.
 */
class ChallengeDeck(
    initialBatch: TruthOrDareBatch,
    private val service: TruthOrDareService?,
    private val scope: CoroutineScope,
) {
    var challenges by mutableStateOf(initialBatch.cards.map(TouchChallenge::fromCard))
        private set

    var currentIndex by mutableStateOf(0)
        private set

    private var hasMore = initialBatch.hasMore
    private val sessionId = initialBatch.sessionId
    private var loadJob: Job? = null

    /** Cards with an event already sent or queued. */
    private val reportedIds = mutableSetOf<String>()
    private val pendingEvents = mutableListOf<CardEvent>()
    private var shownAt = System.currentTimeMillis()
    private var finished = false

    val currentChallenge: TouchChallenge?
        get() = challenges.getOrNull(currentIndex)

    fun goNext() {
        if (currentIndex >= challenges.size - 1) {
            loadMoreIfNeeded()
            return
        }
        recordCurrent()
        currentIndex += 1
        shownAt = System.currentTimeMillis()
        loadMoreIfNeeded()
    }

    fun goPrevious() {
        if (currentIndex > 0) {
            currentIndex -= 1
            shownAt = System.currentTimeMillis()
        }
    }

    /** Fire-and-forget teardown for the game screen's `onDispose`. */
    fun finishOnLeave() {
        scope.launch { runCatching { finish() } }
    }

    /** Flushes the collected events and closes the session on the backend. */
    suspend fun finish() {
        if (finished) return
        finished = true
        loadJob?.cancel()
        recordCurrent()
        flushEvents()
        val service = service ?: return
        sessionId?.let { runCatching { service.endSession(it) } }
    }

    // ---- Prefetch ----

    private fun loadMoreIfNeeded() {
        val service = service ?: return
        val id = sessionId ?: return
        if (!hasMore || loadJob?.isActive == true) return
        if (challenges.size - currentIndex - 1 > PREFETCH_THRESHOLD) return

        loadJob = scope.launch {
            try {
                val batch = service.nextBatch(id)
                val known = challenges.mapTo(mutableSetOf()) { it.id }
                challenges = challenges + batch.cards
                    .map(TouchChallenge::fromCard)
                    .filter { it.id !in known }
                hasMore = batch.hasMore
            } catch (_: Exception) {
                // The network failed — retry on the next swipe.
            }
            loadJob = null
        }
    }

    // ---- Events ----

    /** Leaving a card forward: stayed long enough — played, swiped fast — skipped. */
    private fun recordCurrent() {
        val challenge = currentChallenge ?: return
        if (sessionId == null) return
        if (!reportedIds.add(challenge.id)) return

        val playedSeconds = (System.currentTimeMillis() - shownAt) / 1000.0
        val action = if (playedSeconds >= MINIMUM_PLAY_SECONDS) CardEventAction.PLAY else CardEventAction.SKIP
        pendingEvents += CardEvent(challenge.id, action, sessionId)

        if (pendingEvents.size >= EVENTS_FLUSH_SIZE) {
            scope.launch { flushEvents() }
        }
    }

    private suspend fun flushEvents() {
        val service = service ?: return
        if (pendingEvents.isEmpty()) return
        val events = pendingEvents.toList()
        pendingEvents.clear()
        try {
            service.reportEvents(events)
        } catch (_: Exception) {
            // Stats are not critical for the game — never bother players with errors.
        }
    }

    /** Ready-made deck without network — previews and demos. */
    constructor(challenges: List<TouchChallenge>) : this(
        TruthOrDareBatch(sessionId = null, cards = emptyList(), hasMore = false),
        service = null,
        scope = kotlinx.coroutines.MainScope(),
    ) {
        this.challenges = challenges
    }

    private companion object {
        /** Cards to keep ahead before loading the next portion. */
        const val PREFETCH_THRESHOLD = 5

        /** Cards below this dwell time count as skipped. */
        const val MINIMUM_PLAY_SECONDS = 5.0

        /** Events accumulated before a flush. */
        const val EVENTS_FLUSH_SIZE = 20
    }
}
