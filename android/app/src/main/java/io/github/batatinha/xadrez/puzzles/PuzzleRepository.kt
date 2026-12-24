package io.github.batatinha.xadrez.puzzles

import io.github.batatinha.xadrez.i18n.localSan
import io.github.batatinha.xadrez.i18n.tr
import io.github.batatinha.xadrez.coach.pieceLabel
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.castleInfo
import io.github.batatinha.xadrez.rules.san
import kotlin.random.Random

data class Puzzle(val id: String, val fen: String, val moves: List<String>, val rating: Int, val themes: List<String>) {
    fun encode() = listOf(id, fen, moves.joinToString(" "), rating, themes.joinToString(" ")).joinToString(",")

    companion object {
        /** Uma linha de puzzles.csv; null se for o cabeçalho ou estiver estragada. */
        fun decode(line: String): Puzzle? {
            val p = line.split(',')
            if (p.size < 5) return null
            return Puzzle(p[0], p[1], p[2].split(' '), p[3].toIntOrNull() ?: return null, p[4].split(' ').filter { it.isNotBlank() })
        }
    }
}

/** Junta os puzzles do banco do Lichess (CC0, assets/puzzles.csv) com os tirados das partidas da pessoa. */
class PuzzleRepository(private val own: OwnPuzzles, load: () -> List<Puzzle>) {
    private val all: List<Puzzle> by lazy(load)
    private val seen = HashSet<String>()

    /** Um puzzle das partidas da pessoa, de vez em quando, ou um perto do rating; sem repetir na sessão. */
    fun next(rating: Int, rng: Random = Random.Default): Puzzle {
        val mine = own.all().filter { it.id !in seen }
        if (mine.isNotEmpty() && rng.nextFloat() < OWN_CHANCE) return mine.random(rng).also { seen += it.id }
        for (window in listOf(75, 150, 300, 3000)) {
            val pool = all.filter { kotlin.math.abs(it.rating - rating) <= window && it.id !in seen }
            if (pool.isNotEmpty()) return pool.random(rng).also { seen += it.id }
        }
        seen.clear()
        return all.random(rng)
    }

    /** Resolvido de primeira: a lição foi aprendida e o puzzle próprio sai da fila. */
    fun learned(p: Puzzle) = own.remove(p.id)

    private companion object {
        const val OWN_CHANCE = 0.4f
    }
}

/** O lance por extenso, com a notação ao lado: "Cavalo de g1 para f3 (Cf3)". */
fun Position.describe(move: Move): String {
    val notation = san(move).localSan()
    castleInfo(move)?.let { return (if (it.rook.file > it.king.file) tr("Roque pequeno") else tr("Roque grande")) + " ($notation)" }
    val piece = pieceAt(move.from)?.type ?: PieceType.PAWN
    val name = pieceLabel(piece).substringAfter(' ').replaceFirstChar { it.uppercase() }
    val promotion = move.promotion?.let { tr(" e vira %s", pieceLabel(it).substringAfter(' ')) }.orEmpty()
    return tr("%s de %s para %s%s (%s)", name, move.from.name, move.to.name, promotion, notation)
}

/** Título curto em português a partir dos temas do Lichess. */
fun Puzzle.headline(): String = when {
    "mateIn1" in themes -> tr("Mate em 1")
    "mateIn2" in themes -> tr("Mate em 2")
    "mateIn3" in themes -> tr("Mate em 3")
    "mate" in themes -> tr("Encontre o mate")
    "fork" in themes -> tr("Encontre o garfo")
    "pin" in themes -> tr("Aproveite a cravada")
    "skewer" in themes -> tr("Encontre o espeto")
    "hangingPiece" in themes -> tr("Tem peça de graça")
    "discoveredAttack" in themes -> tr("Ataque descoberto")
    "sacrifice" in themes -> tr("Hora do sacrifício")
    "endgame" in themes -> tr("Final: ache o melhor")
    "promotion" in themes -> tr("Promova!")
    "defensiveMove" in themes -> tr("Defenda-se")
    else -> tr("Encontre o melhor lance")
}
