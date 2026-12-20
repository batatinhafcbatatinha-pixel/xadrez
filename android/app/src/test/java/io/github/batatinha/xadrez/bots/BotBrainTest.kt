package io.github.batatinha.xadrez.bots

import io.github.batatinha.xadrez.engine.ChessEngine
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.legalMoves
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private class FakeEngine(val lines: List<EngineLine>) : ChessEngine {
    override suspend fun analyze(fen: String, multiPv: Int, depth: Int, movetimeMs: Int?, variant: io.github.batatinha.xadrez.rules.Variant) = lines
    override fun close() {}
}

private fun line(uci: String, cp: Int, mate: Int? = null) = EngineLine(Move.parseUci(uci), cp, mate, listOf(Move.parseUci(uci)))

class BotBrainTest {
    @Test fun `tico fica bravo ao perder pecas e provoca ao capturar`() {
        assertEquals(Mood.ANGRY, Bots.TICO.reaction(BotEvent.BOT_LOSES_PIECE))
        assertEquals(Mood.ANGRY, Bots.TICO.reaction(BotEvent.BOT_LOSES_QUEEN))
        assertEquals(Mood.SMUG, Bots.TICO.reaction(BotEvent.BOT_CAPTURES))
        assertEquals(Mood.SAD, Bots.MADAME.reaction(BotEvent.BOT_LOSES_PIECE))
        assertEquals(Mood.HAPPY, Bots.LUCIA.reaction(BotEvent.BOT_CAPTURES))
    }


    @Test fun `temperamentos variam volume e paciencia sem mudar o motor`() {
        val styles = Bots.all.map { it.temperament }
        assertEquals(Bots.all.size, styles.distinct().size)
        assertTrue(styles.all { it.volume in 0.1f..1f && it.pauseMs < it.patienceMs })
        val fast = Bots.TICO.temperament
        val calm = Bots.LUCIA.temperament
        val shy = Bots.MADAME.temperament
        assertTrue(fast.volume > calm.volume && calm.volume > shy.volume)
        assertTrue(fast.patienceMs < calm.patienceMs && calm.patienceMs < shy.patienceMs)
    }

    private val start = Position.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
    private val precise = Bots.PIPOCA.copy(randomChance = 0f, worstChance = 0f, toleranceCp = 0, noiseCp = 0, style = BotStyle())

    @Test
    fun `bot sem ruído escolhe o melhor lance`() = runTest {
        val brain = BotBrain(FakeEngine(listOf(line("e2e4", 40), line("d2d4", 30), line("a2a3", -20))))
        val (d, _) = brain.decide(precise, start)
        assertEquals(Move.parseUci("e2e4"), d.move)
        assertEquals(40, d.evalCp)
    }

    @Test
    fun `worstChance 1 escolhe o pior lance analisado`() = runTest {
        val brain = BotBrain(FakeEngine(listOf(line("e2e4", 40), line("d2d4", 30), line("a2a3", -20))))
        val (d, _) = brain.decide(precise.copy(worstChance = 1f), start)
        assertEquals(Move.parseUci("a2a3"), d.move)
    }

    @Test
    fun `lances ilegais vindos do motor são ignorados`() = runTest {
        val brain = BotBrain(FakeEngine(listOf(line("e2e5", 900), line("d2d4", 30))))
        val (d, lines) = brain.decide(precise, start)
        assertEquals(Move.parseUci("d2d4"), d.move)
        assertEquals(1, lines.size)
    }

    @Test
    fun `sem linhas do motor joga um lance legal`() = runTest {
        val (d, _) = BotBrain(FakeEngine(emptyList()), Random(1)).decide(precise, start)
        assertTrue(d.move in start.legalMoves())
    }

    @Test
    fun `nunca larga um mate a favor`() = runTest {
        val brain = BotBrain(FakeEngine(listOf(line("e2e4", 99999, mate = 1), line("d2d4", 99000))))
        val (d, _) = brain.decide(precise.copy(toleranceCp = 200, noiseCp = 5000), start)
        assertEquals(Move.parseUci("e2e4"), d.move)
    }

    @Test
    fun `estilo agressivo prefere captura dentro da tolerância`() = runTest {
        val pos = Position.fromFen("rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2")
        val brain = BotBrain(FakeEngine(listOf(line("g1f3", 50), line("e4d5", 40))))
        val (d, _) = brain.decide(precise.copy(toleranceCp = 50, style = BotStyle(aggression = 100)), pos)
        assertEquals(Move.parseUci("e4d5"), d.move)
    }
}

class BotsTest {
    @Test
    fun `todo bot tem falas para todos os eventos`() {
        for (b in Bots.all) for (e in BotEvent.entries) {
            assertTrue("${b.id} sem fala para $e", b.lines[e].orEmpty().isNotEmpty())
        }
    }

    @Test
    fun `bots estão em ordem crescente de nível e ids únicos`() {
        assertEquals(Bots.all.sortedBy { it.elo }, Bots.all)
        assertEquals(Bots.all.size, Bots.all.map { it.id }.toSet().size)
    }
}
