package io.github.batatinha.xadrez.engine

import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Outcome
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.rules.legalMoves
import kotlinx.coroutines.runBlocking
import org.junit.AfterClass
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

/**
 * Partidas completas Fairy-Stockfish x Fairy-Stockfish passando por nossas regras.
 * Precisa do executável de PC em engine/win/fairy.exe (tools: ver README); sem ele o teste é pulado.
 */
class VariantEngineTest {
    companion object {
        private val dir = File("../../engine/win").absoluteFile
        private val exe = File(dir, "fairy.exe")
        private val engine by lazy {
            val ini = File.createTempFile("variantes", ".ini").apply {
                writeText("[tinychess:chess]\nmaxRank = 5\nmaxFile = 4\nstartFen = knbr/p3/4/3P/RBNK w - - 0 1\npromotionRank = 5\ndoubleStep = false\ncastling = false\n")
            }
            StockfishEngine(dir.path, "fairy.exe", ini.absolutePath, mapOf("Use NNUE" to "false"))
        }

        @JvmStatic @AfterClass fun close() { if (exe.exists()) engine.close() }
    }

    private fun playOut(v: Variant, seed: Int) = runBlocking {
        assumeTrue("sem fairy.exe", exe.exists())
        val rng = Random(seed)
        val g = Game(v.startPosition(rng))
        repeat(160) {
            if (g.outcome != null) return@runBlocking
            val pos = g.position
            val lines = engine.analyze(pos.toFen(), 3, 3, variant = v)
            assertTrue("${v.id}: motor sem lance em posição viva ${pos.toFen()}", lines.isNotEmpty())
            // escolhe entre as 3 melhores para variar as partidas
            val m = lines[rng.nextInt(lines.size)].move
            assertTrue("${v.id}: lance ilegal $m em ${pos.toFen()}", m in pos.legalMoves())
            g.play(m)
        }
        // partida terminou por regra de variante/mate: o motor também não deve ter lance
        val o = g.outcome
        if (o is Outcome.Checkmate || o is Outcome.VariantWin || o == Outcome.Stalemate) {
            val after = engine.analyze(g.position.toFen(), 1, 2, variant = v)
            assertTrue("${v.id}: motor ainda joga após $o em ${g.position.toFen()}", after.isEmpty())
        }
    }

    private fun many(v: Variant) = repeat(4) { playOut(v, it) }

    @Test fun chess960() = many(Variants.CHESS960)
    @Test fun threeCheck() = many(Variants.THREE_CHECK)
    @Test fun kingOfTheHill() = many(Variants.KING_OF_THE_HILL)
    @Test fun crazyhouse() = many(Variants.CRAZYHOUSE)
    @Test fun atomic() = many(Variants.ATOMIC)
    @Test fun antichess() = many(Variants.ANTICHESS)
    @Test fun horde() = many(Variants.HORDE)
    @Test fun racingKings() = many(Variants.RACING_KINGS)
    @Test fun minichess() = many(Variants.MINICHESS)
    @Test fun losAlamos() = many(Variants.LOS_ALAMOS)
    @Test fun tiny() = many(Variants.TINY)
}
