package io.github.batatinha.xadrez.puzzles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.batatinha.xadrez.Prefs
import io.github.batatinha.xadrez.board.BoardController
import io.github.batatinha.xadrez.board.EffectsLayerState
import io.github.batatinha.xadrez.board.MarkKind
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.san
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.pow
import kotlin.math.roundToInt

enum class PuzzlePhase { INTRO, PLAYING, SOLVED, FAILED, SESSION_END }

data class PuzzleUi(
    val puzzle: Puzzle,
    val controller: BoardController,
    val playerSide: Side,
    val phase: PuzzlePhase,
    val combo: Int,
    val sessionIndex: Int,
    val sessionCorrect: Int,
    val rating: Int,
    val ratingDelta: Int,
    val answerSan: String?,
    val serial: Int,
)

/** Notação em português: C cavalo, B bispo, T torre, D dama, R rei. */
fun String.toPortugueseSan(): String = map {
    when (it) { 'N' -> 'C'; 'R' -> 'T'; 'Q' -> 'D'; 'K' -> 'R'; else -> it }
}.joinToString("")

class PuzzleViewModel(private val repo: PuzzleRepository, private val prefs: Prefs) : ViewModel() {
    val effects = EffectsLayerState()
    /** Passo do combo para tocar a nota certa (0 = sem som). */
    private val _comboSound = MutableStateFlow(0 to 0)
    val comboSound: StateFlow<Pair<Int, Int>> = _comboSound.asStateFlow()

    private var serial = 0
    private var step = 0
    private var firstTry = true
    private var job: Job? = null
    private val startRating = prefs.puzzleRating

    private val _ui = MutableStateFlow(build(repo.next(prefs.puzzleRating), combo = 0, index = 0, correct = 0))
    val ui: StateFlow<PuzzleUi> = _ui.asStateFlow()

    init { begin() }

    private fun build(p: Puzzle, combo: Int, index: Int, correct: Int): PuzzleUi {
        val pos = Position.fromFen(p.fen)
        val c = BoardController(Game(pos), emptySet())
        return PuzzleUi(p, c, pos.sideToMove.other, PuzzlePhase.INTRO, combo, index, correct, prefs.puzzleRating, 0, null, ++serial)
    }

    private fun begin() {
        val u = _ui.value
        step = 0
        firstTry = true
        u.controller.onGameChanged = ::onChanged
        job?.cancel()
        job = viewModelScope.launch {
            delay(700)
            // primeiro lance é do adversário
            u.controller.applyExternal(Move.parseUci(u.puzzle.moves[0]))
            step = 1
            u.controller.localSides = setOf(u.playerSide)
            _ui.value = _ui.value.copy(phase = PuzzlePhase.PLAYING)
        }
    }

    private fun onChanged() {
        val u = _ui.value
        if (u.phase != PuzzlePhase.PLAYING) return
        val g = u.controller.game
        val last = g.history.lastOrNull() ?: return
        if (last.moved.side != u.playerSide) return
        val expected = Move.parseUci(u.puzzle.moves[step])
        val isMate = g.outcome is io.github.batatinha.xadrez.rules.Outcome.Checkmate
        if (last.move == expected || isMate) {
            effects.mark(last.move.to, MarkKind.CORRECT)
            step++
            val combo = u.combo + 1
            _comboSound.value = combo.coerceAtMost(8) to ++serial
            if (step >= u.puzzle.moves.size || isMate) solved(combo)
            else {
                _ui.value = u.copy(combo = combo)
                u.controller.localSides = emptySet()
                job = viewModelScope.launch {
                    delay(450)
                    u.controller.applyExternal(Move.parseUci(u.puzzle.moves[step]))
                    step++
                    u.controller.localSides = setOf(u.playerSide)
                }
            }
        } else {
            effects.mark(last.move.to, MarkKind.WRONG)
            u.controller.localSides = emptySet()
            val before = g.history.dropLast(1).fold(Game(Position.fromFen(u.puzzle.fen))) { acc, pm -> acc.play(pm.move); acc }
            val answer = before.position.san(expected).toPortugueseSan()
            job = viewModelScope.launch {
                delay(500)
                u.controller.undo()
                failed(answer)
            }
        }
    }

    private fun eloDelta(won: Boolean): Int {
        val r = prefs.puzzleRating
        val expected = 1.0 / (1 + 10.0.pow((_ui.value.puzzle.rating - r) / 400.0))
        return (24 * ((if (won) 1.0 else 0.0) - expected)).roundToInt()
    }

    private fun solved(combo: Int) {
        val delta = if (firstTry) eloDelta(true) else 0
        if (firstTry) prefs.puzzleRating = prefs.puzzleRating + delta
        prefs.puzzlesSolved = prefs.puzzlesSolved + 1
        if (combo > prefs.puzzleStreakBest) prefs.puzzleStreakBest = combo
        val u = _ui.value
        u.controller.localSides = emptySet()
        _ui.value = u.copy(phase = PuzzlePhase.SOLVED, combo = combo, sessionCorrect = u.sessionCorrect + (if (firstTry) 1 else 0), rating = prefs.puzzleRating, ratingDelta = delta)
    }

    private fun failed(answer: String) {
        val delta = if (firstTry) eloDelta(false) else 0
        if (firstTry) prefs.puzzleRating = prefs.puzzleRating + delta
        firstTry = false
        _ui.value = _ui.value.copy(phase = PuzzlePhase.FAILED, combo = 0, rating = prefs.puzzleRating, ratingDelta = delta, answerSan = answer)
    }

    fun retry() {
        val u = _ui.value
        if (u.phase != PuzzlePhase.FAILED) return
        u.controller.localSides = setOf(u.playerSide)
        _ui.value = u.copy(phase = PuzzlePhase.PLAYING, answerSan = null)
    }

    fun hint() {
        val u = _ui.value
        if (u.phase != PuzzlePhase.PLAYING || step >= u.puzzle.moves.size) return
        firstTry = false
        effects.mark(Move.parseUci(u.puzzle.moves[step]).from, MarkKind.HINT)
    }

    fun next() {
        val u = _ui.value
        val index = u.sessionIndex + 1
        if (index >= SESSION_SIZE) {
            _ui.value = u.copy(phase = PuzzlePhase.SESSION_END, sessionIndex = index)
            return
        }
        if (u.phase == PuzzlePhase.PLAYING || u.phase == PuzzlePhase.INTRO) {
            // pular conta como erro
            if (firstTry) prefs.puzzleRating = prefs.puzzleRating + eloDelta(false)
        }
        _ui.value = build(repo.next(prefs.puzzleRating), combo = if (u.phase == PuzzlePhase.SOLVED) u.combo else 0, index = index, correct = u.sessionCorrect)
        begin()
    }

    fun newSession() {
        _ui.value = build(repo.next(prefs.puzzleRating), combo = 0, index = 0, correct = 0)
        begin()
    }

    val sessionRatingChange: Int get() = prefs.puzzleRating - startRating

    companion object {
        const val SESSION_SIZE = 10
    }
}
