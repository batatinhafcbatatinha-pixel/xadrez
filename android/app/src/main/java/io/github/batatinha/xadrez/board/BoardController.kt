package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Piece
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
    /** Pre-moves na fila (origem e destino), em vermelho até serem jogados. */
    val premoves: List<Pair<Square, Square>> = emptyList(),
    /** Peças nas casas para onde os pre-moves as levam, desenhadas como fantasmas. */
    val premoveGhosts: Map<Square, Piece> = emptyMap(),
    /** Peças do jogador onde elas estarão depois dos pre-moves (só durante a vez do adversário). */
    val premovePieces: Set<Square>? = null,
    /** Lado cujas peças o usuário pode mexer agora: o da vez, ou o dele para um pre-move. */
    val moverSide: Side? = null,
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
    private val premoves = mutableListOf<Move>()

    /** Permite pre-moves (lance antecipado durante a vez do adversário). */
    var premovesEnabled: Boolean = true
        set(value) { field = value; if (!value) { premoves.clear(); if (premoveSide == null) selected = null }; refresh() }

    private val _state = MutableStateFlow(build())
    val state: StateFlow<BoardUiState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<BoardEffect>(extraBufferCapacity = 64)
    val effects: SharedFlow<BoardEffect> = _effects.asSharedFlow()

    private val interactive: Boolean
        get() = game.outcome == null && game.position.sideToMove in localSides

    /** Durante a vez do adversário (bot), o lado local pode antecipar um lance. */
    private val premoveSide: Side?
        get() = localSides.singleOrNull()?.takeIf {
            premovesEnabled && game.outcome == null && game.position.sideToMove != it && game.position.variant.drops.not()
        }

    /** Tabuleiro "imaginado": a posição atual com os pre-moves da fila já aplicados. */
    private fun virtualBoard(): Array<Piece?> {
        val pos = game.position
        val b = pos.boardCopy()
        for (m in premoves) {
            val piece = b[m.from.index] ?: continue
            b[m.from.index] = null
            b[m.to.index] = if (m.promotion != null) Piece(piece.side, m.promotion) else piece
            // roque: a torre do canto acompanha o rei
            if (piece.type == PieceType.KING && kotlin.math.abs(m.to.file - m.from.file) == 2) {
                val kingside = m.to.file > m.from.file
                val rookFrom = Square.of(if (kingside) pos.variant.files - 1 else 0, m.from.rank)
                val rookTo = Square.of(if (kingside) m.to.file - 1 else m.to.file + 1, m.from.rank)
                val rook = b[rookFrom.index]
                if (rook?.type == PieceType.ROOK && rook.side == piece.side) { b[rookFrom.index] = null; b[rookTo.index] = rook }
            }
        }
        return b
    }

    private fun isPremovePiece(sq: Square): Boolean {
        val side = premoveSide ?: return false
        return virtualBoard()[sq.index]?.side == side
    }

    private fun premoveTargetsFrom(sq: Square): Set<Square> {
        val piece = virtualBoard()[sq.index] ?: return emptySet()
        return premoveTargets(piece, sq, game.position.variant)
    }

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
        if (premoveSide != null) { premoveTap(sq); return }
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
        if (premoveSide != null) {
            val sel = selected
            when {
                sel != null && sel != sq && sq in premoveTargetsFrom(sel) -> addPremove(sel, sq)
                isPremovePiece(sq) -> {
                    if (selected != sq) selectForPremove(sq)
                    hover = sq
                    refresh()
                }
                else -> premoveTap(sq)
            }
            return
        }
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
        if ((!interactive && premoveSide == null) || selected == null || hover == sq) return
        hover = sq
        refresh()
    }

    fun drop(sq: Square?) {
        if (premoveSide != null) {
            val sel = selected ?: return
            hover = null
            when {
                sq == sel -> refresh()
                sq != null && sq in premoveTargetsFrom(sel) -> addPremove(sel, sq)
                else -> deselect()
            }
            return
        }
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
        playPremove()
    }

    /**
     * Executa o primeiro pre-move da fila logo depois do lance do adversário, se ainda for legal.
     * Os seguintes esperam os próximos lances dele. Se um falhar, ele e todos os seguintes caem.
     */
    private fun playPremove() {
        val pm = premoves.removeFirstOrNull() ?: return
        if (!interactive) { premoves.clear(); refresh(); return }
        val pos = game.position
        val legal = movesFrom(pm.from)
        val candidates = legal.filter { it.to == pm.to }.ifEmpty {
            legal.filter { pos.castleInfo(it)?.kingTo == pm.to && pos.castleInfo(it)?.king != pm.to }
        }
        val move = candidates.firstOrNull { it.promotion == PieceType.QUEEN } ?: candidates.firstOrNull()
        if (move != null) commit(move, byLocal = true) else { premoves.clear(); refresh() }
    }

    private fun premoveTap(sq: Square) {
        val sel = selected
        when {
            sel == sq -> deselect()
            sel != null && sq in premoveTargetsFrom(sel) -> addPremove(sel, sq)
            isPremovePiece(sq) -> selectForPremove(sq)
            else -> { deselect(); cancelPremove() }
        }
    }

    /** Seleciona uma peça na posição imaginada; só "levanta" o desenho se a peça real estiver ali. */
    private fun selectForPremove(sq: Square) {
        selectedDrop = null
        selected = sq
        refresh()
        if (game.position.pieceAt(sq)?.side == premoveSide) emit(BoardEffect.PickUp(sq))
    }

    private fun addPremove(from: Square, to: Square) {
        if (premoves.size >= MAX_PREMOVES) { deselect(); return }
        val piece = virtualBoard()[from.index]
        val lastRank = if (piece?.side == Side.WHITE) game.position.variant.ranks - 1 else 0
        // promoção no pre-move vira dama, como no chess.com e no lichess
        val promo = if (piece?.type == PieceType.PAWN && to.rank == lastRank) PieceType.QUEEN else null
        premoves += Move(from, to, promotion = promo)
        selected = null
        hover = null
        refresh()
        // a peça real volta para a casa: o lance ainda não aconteceu
        if (game.position.pieceAt(from)?.side == premoveSide) emit(BoardEffect.Deselect(from))
    }

    /** Cancela todos os pre-moves da fila. */
    fun cancelPremove() {
        if (premoves.isEmpty()) return
        premoves.clear()
        refresh()
    }

    fun undo() {
        game.undo() ?: return
        selected = null; hover = null; pending = null; selectedDrop = null; premoves.clear()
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
        val premoving = premoveSide
        if (premoving == null && !interactive) premoves.clear()
        val us = premoving ?: pos.sideToMove
        val virtual = if (premoving != null || premoves.isNotEmpty()) virtualBoard() else null
        val targets = if (premoving != null) selected?.let { premoveTargetsFrom(it) } ?: emptySet()
            else selectedDrop?.let { t -> dropMoves(t).map { it.to }.toSet() }
            ?: selected?.let { movesFrom(it).map { m -> m.to }.toSet() } ?: emptySet()
        val captures = if (premoving != null) emptySet() else targets.filter {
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
            premoves = premoves.map { it.from to it.to },
            premoveGhosts = virtual?.let { b ->
                pos.squares.mapNotNull { sq -> b[sq.index]?.takeIf { it.side == us && pos.pieceAt(sq) != it }?.let { sq to it } }.toMap()
            } ?: emptyMap(),
            premovePieces = if (premoving != null) virtual?.let { b -> pos.squares.filter { b[it.index]?.side == premoving }.toSet() } else null,
            moverSide = if (interactive) pos.sideToMove else premoving,
        )
    }
}

/** Quantos lances podem ficar na fila de pre-moves. */
const val MAX_PREMOVES = 10
