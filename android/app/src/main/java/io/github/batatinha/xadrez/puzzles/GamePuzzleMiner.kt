package io.github.batatinha.xadrez.puzzles

import io.github.batatinha.xadrez.coach.CoachJudge
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.legalMoves
import io.github.batatinha.xadrez.rules.play

/** Busca pedida pelo minerador: FEN, quantas linhas, profundidade e tempo máximo em ms. */
typealias PuzzleSearch = suspend (fen: String, multiPv: Int, depth: Int, movetimeMs: Int) -> List<EngineLine>

/**
 * Transforma os erros de uma partida em puzzles.
 *
 * Primeiro uma passada rápida acha os lances em que o jogador perdeu pelo menos um peão. Cada um
 * é conferido numa busca mais funda e só vira puzzle se houver uma única resposta boa: um puzzle
 * com duas soluções marcaria como errado um lance certo.
 */
class GamePuzzleMiner(private val search: PuzzleSearch) {

    /** [onlyLast]: olha só o último lance de [side] (usado quando ele desfaz a jogada). */
    suspend fun mine(game: Game, side: Side, rating: Int, onlyLast: Boolean = false): List<Puzzle> {
        val history = game.history
        val positions = ArrayList<Position>(history.size + 1).apply { add(game.start) }
        for (pm in history) positions += positions.last().play(pm.move)
        // o puzzle começa com o lance do adversário: sem um antes, não há puzzle
        var plies = history.indices.filter { it > 0 && history[it].moved.side == side }
        if (onlyLast) plies = plies.takeLast(1)
        return plies.mapNotNull { i ->
            val pos = positions[i]
            val played = history[i].move
            if (!isMistake(pos, played, positions[i + 1])) null
            else build(positions[i - 1], history[i - 1].move, pos, played, positions[i + 1], rating)
        }
    }

    private suspend fun lines(pos: Position, multiPv: Int, deep: Boolean): List<EngineLine> {
        val legal = pos.legalMoves().toSet()
        if (legal.isEmpty()) return emptyList()
        return search(pos.toFen(), multiPv, if (deep) DEEP_DEPTH else QUICK_DEPTH, if (deep) DEEP_MS else QUICK_MS)
            .filter { it.move in legal }.distinctBy { it.move }
    }

    /** Quanto o lance jogado valeu para quem jogou; null se não deu para avaliar. */
    private suspend fun scoreAfter(after: Position, deep: Boolean): Int? = when {
        after.legalMoves().isNotEmpty() -> lines(after, 1, deep).firstOrNull()?.let { -it.cp }
        after.isInCheck() -> MATE
        else -> 0
    }

    private suspend fun isMistake(pos: Position, played: Move, after: Position): Boolean {
        if (pos.legalMoves().size < 2) return false
        val best = lines(pos, 1, deep = false).firstOrNull() ?: return false
        if (best.move == played) return false
        val got = scoreAfter(after, deep = false) ?: return false
        return CoachJudge.cpLoss(best.cp, got) >= CoachJudge.MISTAKE_LOSS
    }

    private suspend fun build(before: Position, lead: Move, pos: Position, played: Move, after: Position, rating: Int): Puzzle? {
        val first = lines(pos, 2, deep = true)
        val best = first.firstOrNull() ?: return null
        if (best.move == played || best.cp < MIN_EVAL || !singleAnswer(first)) return null
        val got = scoreAfter(after, deep = true) ?: return null
        if (CoachJudge.cpLoss(best.cp, got) < CoachJudge.MISTAKE_LOSS) return null

        val moves = mutableListOf(lead, best.move)
        var now = pos.play(best.move)
        var mine = 1
        while (mine < MAX_MOVES) {
            val reply = lines(now, 1, deep = true).firstOrNull()?.move ?: break
            val next = now.play(reply)
            val follow = lines(next, 2, deep = true)
            val answer = follow.firstOrNull() ?: break
            if (answer.cp < WINNING || !singleAnswer(follow)) break
            moves += reply
            moves += answer.move
            now = next.play(answer.move)
            mine++
        }
        val mate = now.legalMoves().isEmpty() && now.isInCheck()
        val themes = when {
            mate -> listOf("mate", "mateIn$mine")
            best.cp < WINNING -> listOf("defensiveMove")
            else -> emptyList()
        }
        val fen = before.toFen()
        return Puzzle(
            id = OWN_PREFIX + (fen + moves[0].uci + moves[1].uci).hashCode().toUInt().toString(16),
            fen = fen, moves = moves.map { it.uci },
            rating = difficulty(mine, mate, pos, best.move).coerceIn(rating - 200, rating + 200),
            themes = themes,
        )
    }

    /** Só uma resposta serve. Em mate em 1 qualquer mate vale, porque a tela aceita todos. */
    private fun singleAnswer(l: List<EngineLine>): Boolean = when {
        l.first().mate == 1 -> true
        l.size < 2 -> false
        else -> CoachJudge.cpLoss(l[0].cp, l[1].cp) >= SINGLE_GAP
    }

    /** Estimativa simples: linhas longas e lances quietos são mais difíceis de achar. */
    private fun difficulty(moves: Int, mate: Boolean, pos: Position, first: Move): Int {
        val quiet = pos.pieceAt(first.to) == null
        return 700 + (moves - 1) * 300 + (if (quiet) 250 else 0) - (if (mate && moves == 1) 150 else 0)
    }

    companion object {
        const val OWN_PREFIX = "meu-"
        private const val MATE = 100_000
        private const val QUICK_DEPTH = 10
        private const val QUICK_MS = 150
        private const val DEEP_DEPTH = 18
        private const val DEEP_MS = 700
        /** Diferença mínima entre a melhor resposta e a segunda. */
        private const val SINGLE_GAP = 150
        /** Abaixo disso a posição já estava perdida: não ensina nada. */
        private const val MIN_EVAL = -100
        private const val WINNING = 150
        private const val MAX_MOVES = 4
    }
}
