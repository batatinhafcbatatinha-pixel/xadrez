package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.PlayedMove
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Square
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.castleInfo
import io.github.batatinha.xadrez.rules.kingSquareOrNull
import io.github.batatinha.xadrez.rules.legalMoves
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class BoardUiState(
    val position: Position,
    val selected: Square?,
    val quietTargets: Set<Square>,
    val captureTargets: Set<Square>,
    val lastMove: Pair<Square, Square>?,
    val checkSquare: Square?,
    val hover: Square?,
    val pendingPromotion: Move?,
    val interactive: Boolean,
    /** Peça do bolso escolhida para colocar (crazyhouse). */
    val selectedDrop: PieceType? = null,
)

sealed interface BoardEffect {
    data class PickUp(val sq: Square) : BoardEffect
    data class Deselect(val sq: Square) : BoardEffect
    data class Moved(val played: PlayedMove, val byLocalSide: Boolean) : BoardEffect
    data class Invalid(val sq: Square) : BoardEffect
    data class AskPromotion(val from: Square, val to: Square) : BoardEffect
    /** Escolheu (ou largou, se null) uma peça do bolso. */
    data class DropPicked(val type: PieceType?) : BoardEffect
    /** A posição mudou sem animação (desfazer, nova partida). */
    data object Reset : BoardEffect
}

/** Transforma toques em lances e em efeitos de sensação. Não sabe nada de desenho. */
class BoardController(val game: Game, localSides: Set<Side>) {
    var localSides: Set<Side> = localSides
        set(value) { field = value; refresh() }

    /** Chamado sempre que a partida muda (lance, desfazer), para salvar. */
    var onGameChanged: (() -> Unit)? = null

    private var selected: Square? = null
    private var hover: Square? = null
    private var pending: Move? = null
    private var selectedDrop: PieceType? = null

    private val _state = MutableStateFlow(build())
    val state: StateFlow<BoardUiState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<BoardEffect>(extraBufferCapacity = 64)
    val effects: SharedFlow<BoardEffect> = _effects.asSharedFlow()

    private val interactive: Boolean
        get() = game.outcome == null && game.position.sideToMove in localSides

    private fun isOwnPiece(sq: Square): Boolean =
        game.position.pieceAt(sq)?.side == game.position.sideToMove

    private fun movesFrom(sq: Square) = game.position.legalMoves().filter { it.from == sq && it.drop == null }

    private fun dropMoves(t: PieceType) = game.position.legalMoves().filter { it.drop == t }

    /** Toca numa peça do bolso: seleciona (ou solta, se já estava escolhida). */
    fun pickDrop(type: PieceType) {
        if (!interactive || pending != null) return
        if (selectedDrop == type) { selectedDrop = null; refresh(); emit(BoardEffect.DropPicked(null)); return }
        if (game.position.pocket(game.position.sideToMove, type) == 0) return
        selected?.let { emit(BoardEffect.Deselect(it)) }
        selected = null
        selectedDrop = type
        refresh()
        emit(BoardEffect.DropPicked(type))
    }

    fun tap(sq: Square) {
        if (!interactive || pending != null) return
        selectedDrop?.let { t ->
            val m = dropMoves(t).firstOrNull { it.to == sq }
            selectedDrop = null
            if (m != null) commit(m, byLocal = true) else {
                refresh(); emit(BoardEffect.DropPicked(null))
                if (isOwnPiece(sq)) select(sq)
            }
            return
        }
        val sel = selected
        when {
            sel == sq -> deselect()
            // roque 960: rei "captura" a própria torre
            sel != null && movesFrom(sel).any { it.to == sq } -> tryMove(sel, sq, invalidOnFail = true)
            isOwnPiece(sq) -> select(sq)
            sel != null -> tryMove(sel, sq, invalidOnFail = true)
        }
    }

    fun dragStart(sq: Square) {
        if (!interactive || pending != null) return
        val sel = selected
        if (sel != null && sel != sq && movesFrom(sel).any { it.to == sq }) {
            // roque 960: com o rei escolhido, tocar na torre roca
            tryMove(sel, sq, invalidOnFail = true)
            return
        }
        if (isOwnPiece(sq)) {
            if (selected != sq) select(sq)
            hover = sq
            refresh()
        } else tap(sq)
    }

    fun dragOver(sq: Square?) {
        if (!interactive || selected == null || hover == sq) return
        hover = sq
        refresh()
    }

    fun drop(sq: Square?) {
        if (!interactive || pending != null) {
            val sel = selected
            selected = null; hover = null; refresh()
            if (sel != null) emit(BoardEffect.Deselect(sel))
            return
        }
        val sel = selected ?: return
        hover = null
        when (sq) {
            sel -> refresh()
            null -> deselect()
            else -> if (!tryMove(sel, sq, invalidOnFail = false)) deselect()
        }
    }

    fun choosePromotion(type: PieceType?) {
        val p = pending ?: return
        pending = null
        if (type == null) {
            selected = null
            refresh()
            emit(BoardEffect.Deselect(p.from))
        } else commit(p.copy(promotion = type), byLocal = true)
    }

    fun applyExternal(move: Move) {
        selected = null; hover = null; pending = null; selectedDrop = null
        commit(move, byLocal = false)
    }

    fun undo() {
        game.undo() ?: return
        selected = null; hover = null; pending = null; selectedDrop = null
        refresh()
        onGameChanged?.invoke()
        emit(BoardEffect.Reset)
    }

    fun refresh() {
        _state.value = build()
    }

    private fun select(sq: Square) {
        selectedDrop = null
        selected = sq
        refresh()
        emit(BoardEffect.PickUp(sq))
    }

    private fun deselect() {
        val sel = selected ?: return
        selected = null
        hover = null
        refresh()
        emit(BoardEffect.Deselect(sel))
    }

    private fun tryMove(from: Square, to: Square, invalidOnFail: Boolean): Boolean {
        var candidates = movesFrom(from).filter { it.to == to }
        if (candidates.isEmpty()) {
            // 960: tocar na casa final do rei também roca
            val pos = game.position
            candidates = movesFrom(from).filter { pos.castleInfo(it)?.kingTo == to && pos.castleInfo(it)?.king != to }
        }
        if (candidates.isEmpty()) {
            if (invalidOnFail) emit(BoardEffect.Invalid(to))
            return false
        }
        if (candidates.any { it.promotion != null }) {
            pending = Move(from, to)
            refresh()
            emit(BoardEffect.AskPromotion(from, to))
            return true
        }
        commit(candidates.first(), byLocal = true)
        return true
    }

    private fun commit(move: Move, byLocal: Boolean) {
        val played = game.play(move)
        selected = null
        hover = null
        refresh()
        onGameChanged?.invoke()
        emit(BoardEffect.Moved(played, byLocal))
    }

    private fun emit(e: BoardEffect) {
        _effects.tryEmit(e)
    }

    private fun build(): BoardUiState {
        val pos = game.position
        val us = pos.sideToMove
        val targets = selectedDrop?.let { t -> dropMoves(t).map { it.to }.toSet() }
            ?: selected?.let { movesFrom(it).map { m -> m.to }.toSet() } ?: emptySet()
        val captures = targets.filter {
            (pos.pieceAt(it) != null && pos.pieceAt(it)?.side != us) || (it == pos.enPassant && pos.pieceAt(selected ?: it)?.type == PieceType.PAWN)
        }.toSet()
        val last = game.history.lastOrNull()?.move?.let { it.from to it.to }
        return BoardUiState(
            position = pos,
            selected = selected,
            quietTargets = targets - captures,
            captureTargets = captures,
            lastMove = last,
            checkSquare = if (pos.isInCheck()) pos.kingSquareOrNull(pos.sideToMove) else null,
            hover = hover,
            pendingPromotion = pending,
            interactive = interactive,
            selectedDrop = selectedDrop,
        )
    }
}
