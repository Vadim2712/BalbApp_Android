package ru.nickzhirnoff2.bulbapp.ui.codenames

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ru.nickzhirnoff2.bulbapp.core.i18n.AppLanguageHolder
import kotlin.random.Random

/** Which card a word belongs to. */
enum class WordTeam { PURPLE, GREEN, NEUTRAL, ASSASSIN }

/** The two guessable teams. */
enum class CodeNamesTeam { PURPLE, GREEN }

/** One word tile of the board. Observed by Compose, so reveals redraw. */
class CodeNamesCell(word: String, team: WordTeam) {
    val word: String = word
    var team: WordTeam by mutableStateOf(team)
    var isRevealed: Boolean by mutableStateOf(false)
}

/**
 * One offline CodeNames round, as the team lead described it: 8 purple + 8
 * green + 7 neutral words + 1 assassin on a 24-word board; both teams hold 8
 * words and the starting team is random. One phone is passed around, the
 * spymasters peek at their words through the "show" dialog.
 */
class CodeNamesGame(words: List<String>, random: Random = Random.Default) {

    val cells: List<CodeNamesCell>
    val startTeam: CodeNamesTeam = if (random.nextBoolean()) CodeNamesTeam.PURPLE else CodeNamesTeam.GREEN

    var turn: CodeNamesTeam by mutableStateOf(startTeam)
        private set

    /** Words the current hint covers; counting down while guessing. */
    var hintCount by mutableStateOf(1)
        private set

    /** True once the spymaster has set the number and guessing may start. */
    var isGuessing by mutableStateOf(false)
        private set

    /** The team picked in the "show" dialog whose words are highlighted. */
    var peekTeam by mutableStateOf<CodeNamesTeam?>(null)

    /** Set when the game ends: the winner, or null with [assassinHitBy]. */
    var winner by mutableStateOf<CodeNamesTeam?>(null)
        private set

    /** The team that opened the assassin and lost. */
    var assassinHitBy by mutableStateOf<CodeNamesTeam?>(null)
        private set

    val isOver: Boolean get() = winner != null || assassinHitBy != null

    val purpleOpened: Int get() = openedBy(WordTeam.PURPLE)
    val greenOpened: Int get() = openedBy(WordTeam.GREEN)

    init {
        require(words.size >= BOARD_SIZE) { "the word list must hold at least $BOARD_SIZE words" }
        val deck = words.shuffled(random).take(BOARD_SIZE).map { word ->
            CodeNamesCell(word, WordTeam.NEUTRAL)
        }.toMutableList()
        val slots = (0 until BOARD_SIZE).shuffled(random)
        slots.take(TEAMS_WORDS).forEach { deck[it].team = WordTeam.PURPLE }
        slots.drop(TEAMS_WORDS).take(TEAMS_WORDS).forEach { deck[it].team = WordTeam.GREEN }
        slots.drop(TEAMS_WORDS * 2).take(1).forEach { deck[it].team = WordTeam.ASSASSIN }
        cells = deck
    }

    private fun openedBy(team: WordTeam): Int = cells.count { it.team == team && it.isRevealed }

    /** The stepper preview before the spymaster locks the hint. */
    fun previewHint(count: Int) {
        if (isOver || isGuessing) return
        hintCount = count.coerceIn(1, TEAMS_WORDS)
    }

    /** The spymaster locks the hint number; guessing starts. */
    fun setHint(count: Int) {
        if (isOver || isGuessing) return
        hintCount = count.coerceIn(1, TEAMS_WORDS)
        isGuessing = true
        peekTeam = null
    }

    /**
     * A player taps a word. Reveals it, moves the counters and passes the turn
     * when the guess went wrong or the hint count ran out.
     */
    fun tap(index: Int) {
        if (isOver || !isGuessing) return
        val cell = cells.getOrNull(index) ?: return
        if (cell.isRevealed) return
        cell.isRevealed = true
        peekTeam = null

        val opened = when (cell.team) {
            WordTeam.PURPLE -> CodeNamesTeam.PURPLE
            WordTeam.GREEN -> CodeNamesTeam.GREEN
            WordTeam.NEUTRAL -> null
            WordTeam.ASSASSIN -> {
                assassinHitBy = turn
                return
            }
        }

        if (opened == CodeNamesTeam.PURPLE && purpleOpened == TEAMS_WORDS) {
            winner = CodeNamesTeam.PURPLE
            return
        }
        if (opened == CodeNamesTeam.GREEN && greenOpened == TEAMS_WORDS) {
            winner = CodeNamesTeam.GREEN
            return
        }

        val correct = opened == turn
        if (!correct) {
            passTurn()
        } else {
            hintCount -= 1
            if (hintCount <= 0) passTurn()
        }
    }

    private fun passTurn() {
        turn = if (turn == CodeNamesTeam.PURPLE) CodeNamesTeam.GREEN else CodeNamesTeam.PURPLE
        hintCount = 1
        isGuessing = false
    }
}

/** Builds a board from the current app language's word list. */
fun newCodeNamesGame(): CodeNamesGame =
    CodeNamesGame(if (AppLanguageHolder.isRussian) russianCodeNamesWords else englishCodeNamesWords)

const val BOARD_SIZE = 24
const val TEAMS_WORDS = 8
const val BOARD_COLUMNS = 4
