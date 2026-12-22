package io.github.batatinha.xadrez.bots

import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class HumanPaceTest {
    private fun line(uci: String, cp: Int, mate: Int? = null) = Move.parseUci(uci).let { EngineLine(it, cp, mate, listOf(it)) }
    private fun clock(minutes: Int) = HumanPace.Clock(minutes * 60_000L, 0)

    private val start = Position.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
    private val middle = Position.fromFen("r2q1rk1/pp2bppp/2n1bn2/3p4/3P4/2NBBN2/PP3PPP/R2Q1RK1 w - - 4 12")
    private val check = Position.fromFen("4k3/8/8/8/4r3/8/3P1P2/3QKB2 w - - 0 1")
    private val forced = Position.fromFen("k7/8/8/8/8/8/1q6/K7 w - - 0 1")
    private val common = listOf(line("a2a3", 60), line("h2h3", 0))
    private val onlyGood = listOf(line("a2a3", 400), line("h2h3", 0))

    private fun sample(
        minutes: Int, ply: Int, elo: Int = 1300, pos: Position = middle, lines: List<EngineLine> = common,
        recapture: Boolean = false, left: Long = minutes * 60_000L * 7 / 10,
    ) = (0 until 1500).map {
        HumanPace.thinkMs(pos, lines, lines[0].move, left, clock(minutes), ply, elo, recapture, Random(it))
    }.sorted()

    private fun List<Long>.median() = this[size / 2] / 1000.0

    @Test
    fun mediansMatchRealGames() {
        // medianas medidas no Lichess (segundos), com folga para o arredondamento do relógio de lá
        assertEquals(2.0, sample(1, 40).median(), .7)
        assertEquals(4.0, sample(3, 40).median(), 1.0)
        assertEquals(6.0, sample(5, 40).median(), 1.2)
        assertEquals(8.0, sample(10, 40).median(), 1.5)
        assertEquals(2.5, sample(10, 6).median(), 1.0)
        assertEquals(6.0, sample(10, 18).median(), 1.2)
        assertEquals(5.0, sample(10, 70).median(), 1.0)
        assertEquals(2.0, sample(10, 40, recapture = true).median(), .7)
        assertEquals(3.0, sample(10, 40, pos = check).median(), .8)
    }

    @Test
    fun oneHourGamesDoNotMakeTheBotStall() {
        for (elo in listOf(400, 1300, 2000, 3500)) {
            assertTrue(sample(60, 1, elo, start).median() < 5)
            assertTrue(sample(60, 40, elo).median() < 11)
            assertTrue(sample(60, 40, elo).last() <= 20_000)
            assertTrue("só um lance bom", sample(60, 40, elo, lines = onlyGood).last() <= 4_000)
            assertTrue("recaptura", sample(60, 40, elo, recapture = true).last() <= 4_000)
            assertTrue("lance único", sample(60, 60, elo, forced, listOf(line("a1b2", 0))).last() < 1_300)
        }
    }

    @Test
    fun strongPlayersKnowTheOpening() {
        assertTrue(sample(10, 4, 2200).median() * 1.5 < sample(10, 4, 400).median())
        assertTrue(sample(10, 40, 2200).median() >= sample(10, 40, 400).median())
    }

    @Test
    fun neverRisksTheClock() {
        for (left in listOf(1_000L, 3_000L, 15_000L, 60_000L, 600_000L)) {
            assertTrue(sample(10, 40, 3500, left = left).last() <= left / 10)
        }
        assertEquals(0L, sample(10, 40, left = 0).last())
    }

    @Test
    fun recaptureIsDetectedFromTheLastMove() {
        val g = Game(start)
        for (uci in listOf("e2e4", "d7d5", "e4d5")) g.play(Move.parseUci(uci))
        assertTrue(g.isRecapture(Move.parseUci("d8d5")))
        assertFalse(g.isRecapture(Move.parseUci("g8f6")))
    }
}
