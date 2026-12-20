package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.engine.ChessEngine
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.rules.legalMoves
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class VariantReviewTest {
    @Test fun `barra segue a perspectiva branca e satura no mate`() {
        assertEquals(.5f, whiteFraction(0), .001f)
        assertTrue(whiteFraction(300) > .5f)
        assertTrue(whiteFraction(-300) < .5f)
        assertEquals(1f, whiteFraction(99997), .001f)
        assertEquals(0f, whiteFraction(-99997), .001f)
    }

    @Test fun `classificacao ao vivo e revisao usam o mesmo lance e a barra funciona sozinha`() = runTest {
        val game = Game(Variants.STANDARD.startPosition(Random(5)))
        val start = game.position.toFen()
        val played = Move.parseUci("e2e4")
        game.play(played)
        var calls = 0
        val analyze: suspend (String, Int) -> List<EngineLine> = { fen, _ ->
            calls++
            val move = Move.parseUci(if (fen == start) "d2d4" else "e7e5")
            listOf(EngineLine(move, if (fen == start) 0 else 500, null, listOf(move)))
        }
        val bar = CoachReviewer.live(game, false, analyze)
        assertEquals(1, calls)
        assertEquals(-500, bar.first)
        assertNull(bar.second)
        val feedback = CoachReviewer.live(game, true, analyze)
        val item = CoachReviewer.analyze(start, listOf(played), Side.WHITE, analyze = analyze).moves.single()
        assertEquals(0, item.whiteBefore)
        assertEquals(-500, item.whiteAfter)
        assertEquals(ReviewQuality.BLUNDER, item.quality)
        assertEquals(item.whiteAfter to item.quality, feedback)
    }

    @Test fun `revisao respeita o inicio e o motor de cada variante sem alterar a partida`() = runTest {
        for (mode in listOf(Variants.STANDARD) + Variants.crazy) {
            val game = Game(mode.startPosition(Random(14)))
            repeat(4) {
                if (game.outcome == null) game.play(game.position.legalMoves().first())
            }
            val end = game.position.toFen()
            val history = game.history.map { it.move }
            val calls = mutableListOf<Variant>()
            val engine = object : ChessEngine {
                override suspend fun analyze(
                    fen: String, multiPv: Int, depth: Int, movetimeMs: Int?, variant: Variant,
                ): List<EngineLine> {
                    calls += variant
                    return Position.fromFen(fen, variant).legalMoves().take(multiPv).mapIndexed { i, move ->
                        EngineLine(move, -10 * i, null, listOf(move))
                    }
                }
                override fun close() = Unit
            }
            val session = ReviewSession(this, game, Side.BLACK, engine)
            session.start()
            testScheduler.advanceUntilIdle()
            val state = session.state.value!!
            assertFalse(mode.name, state.loading)
            assertNull(mode.name, state.failure)
            assertEquals(mode.name, history, state.moves.map { it.move })
            assertEquals(mode.name, game.start.toFen(), state.moves.first().fenBefore)
            assertEquals(mode.name, end, state.moves.last().fenAfter)
            assertTrue(mode.name, calls.isNotEmpty() && calls.all { it == mode })
            assertTrue(mode.name, state.moves.all { it.quality != null && it.isPlayer == (it.side == Side.BLACK) })
            val count = calls.size
            session.start()
            testScheduler.advanceUntilIdle()
            assertEquals(count, calls.size)
            assertEquals(end, game.position.toFen())
        }
    }

    private suspend fun review(mode: Variant, fen: String, move: String): ReviewedMove =
        CoachReviewer.analyze(fen, listOf(Move.parseUci(move)), Side.WHITE, analyze = { _, _ -> emptyList() },
            variant = mode).moves.single()

    @Test fun `rei na colina vence mesmo sem xeque mate nem motor`() = runTest {
        val item = review(Variants.KING_OF_THE_HILL, "7k/8/8/8/8/3K4/8/8 w - - 0 1", "d3d4")
        assertEquals(ReviewQuality.BEST, item.quality)
        assertTrue(item.comment.contains("rei na colina"))
    }

    @Test fun `capturar a ultima peca no antixadrez da vitoria ao adversario`() = runTest {
        val item = review(Variants.ANTICHESS, "8/8/8/8/8/8/p7/R7 w - - 0 1", "a1a2")
        assertEquals(ReviewQuality.FORCED, item.quality)
        assertTrue(item.comment.contains("Pretas vencem"))
    }

    @Test fun `roque do chess960 marca o destino do rei e nao a torre`() = runTest {
        val mode = Variants.CHESS960
        val item = review(mode, "4k3/8/8/8/8/8/8/4K2R w H - 0 1", "e1h1")
        val replay = Game(Position.fromFen(item.fenBefore, mode))
        assertEquals("g1", replay.play(item.move).landing.name)
        assertEquals(item.fenAfter, replay.position.toFen())
    }

    @Test fun `crazyhouse recupera a peca do bolso para rever o lance`() = runTest {
        val mode = Variants.CRAZYHOUSE
        val item = review(mode, "4k3/8/8/8/8/8/8/4K3[N] w - - 0 1", "N@d4")
        val replay = Game(Position.fromFen(item.fenBefore, mode))
        assertEquals("d4", replay.play(item.move).landing.name)
        assertEquals(item.fenAfter, replay.position.toFen())
    }
}
