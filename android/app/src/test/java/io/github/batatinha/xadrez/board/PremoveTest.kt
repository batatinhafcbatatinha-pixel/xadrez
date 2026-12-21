package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PremoveTest {
    private fun sq(s: String) = Square.parse(s)

    /** Brancas (jogador) já jogaram; é a vez das pretas (bot). */
    private fun waitingForBot(fen: String = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1") =
        BoardController(Game(Position.fromFen(fen)), setOf(Side.WHITE))

    @Test
    fun premovePlaysRightAfterTheBotMoves() {
        val c = waitingForBot()
        c.tap(sq("g1"))
        assertEquals(Side.WHITE, c.state.value.moverSide)
        assertTrue(sq("f3") in c.state.value.quietTargets)
        c.tap(sq("f3"))
        assertEquals(listOf(sq("g1") to sq("f3")), c.state.value.premoves)
        assertEquals(sq("g1"), c.game.position.pieceAt(sq("g1"))?.let { sq("g1") }) // ainda não jogou
        c.applyExternal(Move.parseUci("e7e5"))
        assertEquals("g1f3", c.game.history.last().move.uci)
        assertTrue(c.state.value.premoves.isEmpty())
        assertEquals(Side.BLACK, c.game.position.sideToMove)
    }

    @Test
    fun premoveIsDroppedWhenItBecomesIllegal() {
        // Brancas miram capturar o peão de d5 com e4xd5, mas o bot avança o peão para d4.
        val c = waitingForBot("rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 2")
        c.tap(sq("e4")); c.tap(sq("d5"))
        assertEquals(listOf(sq("e4") to sq("d5")), c.state.value.premoves)
        c.applyExternal(Move.parseUci("d5d4"))
        assertEquals("d5d4", c.game.history.last().move.uci)
        assertEquals(Side.WHITE, c.game.position.sideToMove) // continua a vez do jogador
        assertTrue(c.state.value.premoves.isEmpty())
    }

    @Test
    fun severalPremovesPlayOneAfterEachBotMove() {
        val c = waitingForBot()
        // dama para lá e para cá, como no chess.com
        c.tap(sq("d1")); c.tap(sq("h5"))
        c.tap(sq("h5")); c.tap(sq("f3"))
        c.tap(sq("f3")); c.tap(sq("g4"))
        assertEquals(3, c.state.value.premoves.size)
        assertEquals(sq("d1"), c.state.value.premoves[0].first)
        assertTrue(sq("g4") in c.state.value.premoveGhosts)
        c.applyExternal(Move.parseUci("a7a6"))
        assertEquals("d1h5", c.game.history.last().move.uci)
        assertEquals(2, c.state.value.premoves.size)
        c.applyExternal(Move.parseUci("b7b6"))
        assertEquals("h5f3", c.game.history.last().move.uci)
        c.applyExternal(Move.parseUci("c7c6"))
        assertEquals("f3g4", c.game.history.last().move.uci)
        assertTrue(c.state.value.premoves.isEmpty())
    }

    @Test
    fun aFailedPremoveDropsTheRestOfTheQueue() {
        val c = waitingForBot()
        c.tap(sq("d1")); c.tap(sq("h5"))
        c.tap(sq("h5")); c.tap(sq("f7"))
        c.applyExternal(Move.parseUci("g7g6"))
        assertEquals("d1h5", c.game.history.last().move.uci)
        c.applyExternal(Move.parseUci("g6h5")) // o bot captura a dama: o próximo pre-move não tem mais peça
        assertEquals("g6h5", c.game.history.last().move.uci)
        assertTrue(c.state.value.premoves.isEmpty())
        assertEquals(Side.WHITE, c.game.position.sideToMove)
    }

    @Test
    fun tappingAnEmptySquareCancels() {
        val c = waitingForBot()
        c.tap(sq("g1")); c.tap(sq("f3"))
        c.tap(sq("a5"))
        assertTrue(c.state.value.premoves.isEmpty())
    }

    @Test
    fun premoveTargetsIgnoreBlockersAndDisabledSettingTurnsItOff() {
        val start = Position.fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
        // a dama atrás dos peões ainda pode mirar longe: o caminho pode abrir
        assertTrue(sq("h5") in premoveTargets(start, sq("d1")))
        assertTrue(sq("g1") in premoveTargets(start, sq("e1"))) // roque
        val c = waitingForBot()
        c.premovesEnabled = false
        c.tap(sq("g1"))
        assertNull(c.state.value.moverSide)
        assertNull(c.state.value.selected)
    }

    @Test
    fun promotionPremoveBecomesAQueen() {
        val c = waitingForBot("7k/4P3/8/8/8/8/8/K7 b - - 0 1")
        c.tap(sq("e7")); c.tap(sq("e8"))
        c.applyExternal(Move.parseUci("h8g7"))
        assertEquals(PieceType.QUEEN, c.game.history.last().move.promotion)
    }

    @Test
    fun noPremovesInTwoPlayerGames() {
        val c = BoardController(Game(Position.fromFen("rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq - 0 1")), setOf(Side.WHITE, Side.BLACK))
        assertEquals(Side.BLACK, c.state.value.moverSide)
    }
}
