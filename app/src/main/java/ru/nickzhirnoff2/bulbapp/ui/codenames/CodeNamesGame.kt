package ru.nickzhirnoff2.bulbapp.ui.codenames

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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

/** What the players are doing right now. */
enum class CodeNamesPhase {
    /** The spymaster's number is being picked; the board is dimmed. */
    PICK_NUMBER,

    /** Guessing: words get marked, the confirm lights up when enough are picked. */
    SELECT_WORDS,
}

/**
 * One offline CodeNames round, as the team lead described it: 8 purple + 8
 * green + 7 neutral words + 1 assassin on a 24-word board; both teams hold 8
 * words and the starting team is random. One phone is passed around, the
 * spymasters peek at their words through the "show" dialog.
 *
 * Turn flow: pick the hint number (board dimmed) → confirm → mark that many
 * words → the confirm lights up → confirming reveals the outcome and passes
 * the turn to the other team.
 */
class CodeNamesGame(words: List<String>, random: Random = Random.Default) {

    val cells: List<CodeNamesCell>
    val startTeam: CodeNamesTeam = if (random.nextBoolean()) CodeNamesTeam.PURPLE else CodeNamesTeam.GREEN

    var turn: CodeNamesTeam by mutableStateOf(startTeam)
        private set

    /** The hint number while picking it; the required mark count while guessing. */
    var hintCount by mutableStateOf(1)
        private set

    var phase by mutableStateOf(CodeNamesPhase.PICK_NUMBER)
        private set

    /** Indices of the words the guessing player has marked. */
    val selected = mutableStateListOf<Int>()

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

    /** The stepper preview while picking the number. */
    fun previewHint(count: Int) {
        if (isOver || phase != CodeNamesPhase.PICK_NUMBER) return
        hintCount = count.coerceIn(1, TEAMS_WORDS)
    }

    /** Locks the hint number; word marking starts. */
    fun confirmHint() {
        if (isOver || phase != CodeNamesPhase.PICK_NUMBER) return
        peekTeam = null
        phase = CodeNamesPhase.SELECT_WORDS
    }

    /** Marks or unmarks a hidden word while guessing. */
    fun toggleSelect(index: Int) {
        if (isOver || phase != CodeNamesPhase.SELECT_WORDS) return
        val cell = cells.getOrNull(index) ?: return
        if (cell.isRevealed) return
        peekTeam = null
        if (index in selected) selected.remove(index) else selected.add(index)
    }

    val canConfirmSelection: Boolean
        get() = phase == CodeNamesPhase.SELECT_WORDS && !isOver && selected.size == hintCount

    /**
     * Reveals the marked words — the "what did I guess" moment — and passes
     * the turn to the other team. The assassin loses instantly; a full set of
     * team words wins.
     */
    fun confirmSelection() {
        if (!canConfirmSelection) return
        val chosen = selected.mapNotNull { cells.getOrNull(it) }.distinct()
        selected.clear()
        peekTeam = null
        chosen.forEach { it.isRevealed = true }

        if (chosen.any { it.team == WordTeam.ASSASSIN }) {
            assassinHitBy = turn
            return
        }
        if (purpleOpened == TEAMS_WORDS) {
            winner = CodeNamesTeam.PURPLE
            return
        }
        if (greenOpened == TEAMS_WORDS) {
            winner = CodeNamesTeam.GREEN
            return
        }
        passTurn()
    }

    private fun passTurn() {
        turn = if (turn == CodeNamesTeam.PURPLE) CodeNamesTeam.GREEN else CodeNamesTeam.PURPLE
        hintCount = 1
        phase = CodeNamesPhase.PICK_NUMBER
    }
}

/** Builds a board from the current app language's word list. */
fun newCodeNamesGame(): CodeNamesGame =
    CodeNamesGame(if (AppLanguageHolder.isRussian) russianCodeNamesWords else englishCodeNamesWords)

const val BOARD_SIZE = 24
const val TEAMS_WORDS = 8
const val BOARD_COLUMNS = 6
