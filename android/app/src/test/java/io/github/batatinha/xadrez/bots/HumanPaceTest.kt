package io.github.batatinha.xadrez.bots

import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HumanPaceTest {
    private fun line(uci: String, cp: Int, mate: Int? = null) = Move.parseUci(uci).let { EngineLine(it, cp, mate, listOf(it)) }

    private val start = Position.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
    private val middle = Position.fromFen("r2q1rk1/pp2bppp/2n1bn2/3p4/3P4/2NBBN2/PP3PPP/R2Q1RK1 w - - 4 12")
    private val forced = Position.fromFen("k7/8/8/8/8/8/1q6/K7 w - - 0 1")

    private fun avg(times: Int = 200, f: (Random) -> Long) = (0 until times).map { f(Random(it)) }.average()

    private val tenMinutes = 480_000L

    @Test
    fun complexMiddlegameTakesLongerThanOpeningOrObviousMoves() {
        val close = listOf(line("a2a3", 30), line("h2h3", 20), line("d1e2", 15), line("f1e1", 10))
        val obvious = listOf(line("a2a3", 400), line("h2h3", 0))
        val hard = avg { HumanPace.thinkMs(middle, close, close[0].move, tenMinutes, 0, 22, 1300, it) }
        val easy = avg { HumanPace.thinkMs(middle, obvious, obvious[0].move, tenMinutes, 0, 22, 1300, it) }
        val opening = avg { HumanPace.thinkMs(start, close, Move.parseUci("e2e4"), 600_000, 0, 0, 1300, it) }
        assertTrue("difícil $hard x óbvio $easy", hard > easy * 2.5)
        assertTrue("difícil $hard x abertura $opening", hard > opening * 2.5)
        assertTrue("um lance difícil numa partida de 10 min leva segundos: $hard", hard in 8_000.0..45_000.0)
    }

    @Test
    fun onlyMoveIsQuickAndNeverRisksTheClock() {
        val t = HumanPace.thinkMs(forced, emptyList(), Move.parseUci("a1b2"), tenMinutes, 0, 60, 1300, Random(1))
        assertTrue(t < 1000)
        for (left in listOf(3_000L, 15_000L, 60_000L, 600_000L)) for (seed in 0 until 50) {
            val close = listOf(line("a2a3", 30), line("h2h3", 20), line("d1e2", 15))
            val ms = HumanPace.thinkMs(middle, close, close[0].move, left, 0, 22, 3500, Random(seed))
            assertTrue("$ms com $left no relógio", ms <= left / 10)
        }
        assertEquals(0L, HumanPace.thinkMs(middle, emptyList(), Move.parseUci("a2a3"), 0, 0, 22, 1300))
    }

    @Test
    fun strongPlayersBlitzTheOpeningAndSaveTimeForHardPositions() {
        val close = listOf(line("a2a3", 30), line("h2h3", 20), line("d1e2", 15))
        val e4 = Move.parseUci("e2e4")
        val gmOpening = avg { HumanPace.thinkMs(start, close, e4, 600_000, 0, 0, 2800, it) }
        val beginnerOpening = avg { HumanPace.thinkMs(start, close, e4, 600_000, 0, 0, 400, it) }
        val gmHard = avg { HumanPace.thinkMs(middle, close, close[0].move, tenMinutes, 0, 22, 2800, it) }
        assertTrue("GM $gmOpening x iniciante $beginnerOpening", gmOpening * 2 < beginnerOpening)
        assertTrue("GM pensa na posição difícil: $gmHard", gmHard > gmOpening * 5)
    }

    @Test
    fun bulletIsFasterThanClassical() {
        val close = listOf(line("a2a3", 30), line("h2h3", 20), line("d1e2", 15))
        val bullet = avg { HumanPace.thinkMs(middle, close, close[0].move, 50_000, 0, 22, 1300, it) }
        val classical = avg { HumanPace.thinkMs(middle, close, close[0].move, 1_500_000, 0, 22, 1300, it) }
        assertTrue(bullet * 5 < classical)
    }
}
