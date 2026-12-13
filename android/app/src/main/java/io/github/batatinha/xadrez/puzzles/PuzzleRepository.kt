package io.github.batatinha.xadrez.puzzles

import android.content.Context
import kotlin.random.Random

data class Puzzle(val id: String, val fen: String, val moves: List<String>, val rating: Int, val themes: List<String>)

/** Puzzles do banco do Lichess (CC0), embutidos em assets/puzzles.csv. */
class PuzzleRepository(private val context: Context) {
    private val all: List<Puzzle> by lazy {
        context.assets.open("puzzles.csv").bufferedReader().useLines { lines ->
            lines.drop(1).mapNotNull { l ->
                val p = l.split(',')
                if (p.size < 5) null else Puzzle(p[0], p[1], p[2].split(' '), p[3].toInt(), p[4].split(' ').filter { it.isNotBlank() })
            }.toList()
        }
    }
    private val seen = HashSet<String>()

    /** Um puzzle perto do rating do jogador, sem repetir na sessão. */
    fun next(rating: Int, rng: Random = Random.Default): Puzzle {
        for (window in listOf(75, 150, 300, 3000)) {
            val pool = all.filter { kotlin.math.abs(it.rating - rating) <= window && it.id !in seen }
            if (pool.isNotEmpty()) return pool.random(rng).also { seen += it.id }
        }
        seen.clear()
        return all.random(rng)
    }
}

/** Título curto em português a partir dos temas do Lichess. */
fun Puzzle.headline(): String = when {
    "mateIn1" in themes -> "Mate em 1"
    "mateIn2" in themes -> "Mate em 2"
    "mateIn3" in themes -> "Mate em 3"
    "mate" in themes -> "Encontre o mate"
    "fork" in themes -> "Encontre o garfo"
    "pin" in themes -> "Aproveite a cravada"
    "skewer" in themes -> "Encontre o espeto"
    "hangingPiece" in themes -> "Tem peça de graça"
    "discoveredAttack" in themes -> "Ataque descoberto"
    "sacrifice" in themes -> "Hora do sacrifício"
    "endgame" in themes -> "Final: ache o melhor"
    "promotion" in themes -> "Promova!"
    "defensiveMove" in themes -> "Defenda-se"
    else -> "Encontre o melhor lance"
}
