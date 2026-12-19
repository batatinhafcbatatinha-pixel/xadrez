package io.github.batatinha.xadrez.puzzles

import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.legalMoves
import io.github.batatinha.xadrez.rules.play
import io.github.batatinha.xadrez.rules.toPortugueseSan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PuzzlesTest {
    @Test
    fun `notação em português`() {
        assertEquals("Cf7+", "Nf7+".toPortugueseSan())
        assertEquals("Dxh7#", "Qxh7#".toPortugueseSan())
        assertEquals("Txe8", "Rxe8".toPortugueseSan())
        assertEquals("Rg1", "Kg1".toPortugueseSan())
        assertEquals("e8=D", "e8=Q".toPortugueseSan())
        assertEquals("O-O", "O-O".toPortugueseSan())
        assertEquals("Bb5", "Bb5".toPortugueseSan())
    }

    @Test
    fun `títulos a partir dos temas`() {
        fun p(vararg t: String) = Puzzle("x", "", emptyList(), 1000, t.toList())
        assertEquals("Mate em 2", p("middlegame", "mateIn2", "mate").headline())
        assertEquals("Encontre o garfo", p("fork", "short").headline())
        assertEquals("Encontre o melhor lance", p("advantage").headline())
    }

    @Test
    fun `todos os puzzles do app são válidos`() {
        val f = File("src/main/assets/puzzles.csv")
        val rows = f.readLines().drop(1)
        assertTrue(rows.size > 3000)
        for (row in rows) {
            val c = row.split(',')
            var pos = Position.fromFen(c[1])
            val moves = c[2].split(' ')
            assertTrue("${c[0]}: número par de lances", moves.size % 2 == 0)
            for (uci in moves) {
                val m = Move.parseUci(uci)
                assertTrue("${c[0]}: $uci ilegal", m in pos.legalMoves())
                pos = pos.play(m)
            }
        }
    }
}
