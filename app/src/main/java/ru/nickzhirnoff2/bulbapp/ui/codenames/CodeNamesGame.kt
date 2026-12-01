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

/**
 * One offline CodeNames round, as the team lead described it: 8 purple + 8
 * green + 7 neutral words + 1 assassin on a 24-word board; both teams hold 8
 * words and the starting team is random.
 *
 * Turn flow: the guessing player marks any number of hidden words (the
 * confirm lights up from the first one) and confirms — the words reveal
 * their colors, the outcome shows, and the turn passes to the other team.
 * The spymasters on other phones scan the board QR and see their words.
 */
class CodeNamesGame(words: List<String>, random: Random = Random.Default) {

    val cells: List<CodeNamesCell>
    val startTeam: CodeNamesTeam = if (random.nextBoolean()) CodeNamesTeam.PURPLE else CodeNamesTeam.GREEN

    var turn: CodeNamesTeam by mutableStateOf(startTeam)
        private set

    /** Indices of the words the guessing player has marked. */
    val selected = mutableStateListOf<Int>()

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

    /** Marks or unmarks a hidden word. */
    fun toggleSelect(index: Int) {
        if (isOver) return
        val cell = cells.getOrNull(index) ?: return
        if (cell.isRevealed) return
        if (index in selected) selected.remove(index) else selected.add(index)
    }

    /** The confirm lights up once at least one word is marked. */
    val canConfirm: Boolean get() = !isOver && selected.isNotEmpty()

    /**
     * Reveals the marked words — the "what did I guess" moment — and passes
     * the turn to the other team. The assassin loses instantly; a full set of
     * team words wins.
     */
    fun confirmSelection() {
        if (!canConfirm) return
        val chosen = selected.mapNotNull { cells.getOrNull(it) }.distinct()
        selected.clear()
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
        turn = if (turn == CodeNamesTeam.PURPLE) CodeNamesTeam.GREEN else CodeNamesTeam.PURPLE
    }
}

/** Builds a board from the current app language's word list. */
fun newCodeNamesGame(): CodeNamesGame =
    CodeNamesGame(if (AppLanguageHolder.isRussian) russianCodeNamesWords else englishCodeNamesWords)

const val BOARD_SIZE = 24
const val TEAMS_WORDS = 8
const val BOARD_COLUMNS = 6

// ---- Board QR codec ----
//
// The spymasters' phones join offline by scanning a QR that carries the whole
// board: "BALB1|word1,word2,...|team-characters". Team characters: P purple,
// G green, N neutral, X assassin. The assassin travels in the payload but the
// spymasters' viewer simply never highlights it.

private const val CODE_PREFIX = "BALB1"

/** Serializes the board for the QR payload. */
fun encodeBoard(cells: List<CodeNamesCell>): String {
    val words = cells.joinToString(",") { it.word.replace(',', ' ') }
    val teams = cells.joinToString("") { cell ->
        when (cell.team) {
            WordTeam.PURPLE -> "P"
            WordTeam.GREEN -> "G"
            WordTeam.NEUTRAL -> "N"
            WordTeam.ASSASSIN -> "X"
        }
    }
    return "$CODE_PREFIX|$words|$teams"
}

/** A read-only word tile for the spymasters' viewer. */
data class ViewerCell(val word: String, val team: WordTeam)

/**
 * Parses a scanned payload. Returns null for anything that is not a valid
 * Bulb board (wrong prefix, wrong size, broken team row).
 */
fun decodeBoard(payload: String): List<ViewerCell>? {
    val parts = payload.trim().split("|")
    if (parts.size != 3 || parts[0] != CODE_PREFIX) return null
    val words = parts[1].split(",").map { it.trim() }
    val teams = parts[2].trim()
    if (words.size != BOARD_SIZE || teams.length != BOARD_SIZE) return null
    if (words.any { it.isEmpty() }) return null
    return words.mapIndexed { index, word ->
        val team = when (teams[index]) {
            'P' -> WordTeam.PURPLE
            'G' -> WordTeam.GREEN
            'X' -> WordTeam.ASSASSIN
            'N' -> WordTeam.NEUTRAL
            else -> return null
        }
        ViewerCell(word, team)
    }
}
