package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Square
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BoardControllerTest {
    private fun sq(s: String) = Square.parse(s)

    private fun withController(
        fen: String? = null,
        sides: Set<Side> = setOf(Side.WHITE, Side.BLACK),
        block: TestScope.(BoardController, List<BoardEffect>) -> Unit,
    ) = runTest {
        val c = BoardController(Game(fen?.let(Position::fromFen) ?: Position.START), sides)
        val effects = mutableListOf<BoardEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { c.effects.toList(effects) }
        block(c, effects)
    }

    @Test fun tapSelectsAndShowsTargets() = withController { c, e ->
        c.tap(sq("e2"))
        assertEquals(sq("e2"), c.state.value.selected)
        assertEquals(setOf(sq("e3"), sq("e4")), c.state.value.quietTargets)
        assertEquals(BoardEffect.PickUp(sq("e2")), e.last())
    }

    @Test fun tapTargetMoves() = withController { c, e ->
        c.tap(sq("e2")); c.tap(sq("e4"))
        assertTrue(e.last() is BoardEffect.Moved)
        assertEquals(sq("e2") to sq("e4"), c.state.value.lastMove)
        assertNull(c.state.value.selected)
    }

    @Test fun illegalTargetIsInvalid() = withController { c, e ->
        c.tap(sq("e2")); c.tap(sq("e5"))
        assertEquals(BoardEffect.Invalid(sq("e5")), e.last())
        assertEquals(sq("e2"), c.state.value.selected)
    }

    @Test fun tappingOwnPieceSwitchesSelection() = withController { c, e ->
        c.tap(sq("e2")); c.tap(sq("d2"))
        assertEquals(BoardEffect.PickUp(sq("d2")), e.last())
        assertEquals(sq("d2"), c.state.value.selected)
    }

    @Test fun tapSameDeselects() = withController { c, e ->
        c.tap(sq("e2")); c.tap(sq("e2"))
        assertEquals(BoardEffect.Deselect(sq("e2")), e.last())
        assertNull(c.state.value.selected)
    }

    @Test fun tapEmptyWithoutSelectionDoesNothing() = withController { c, e ->
        c.tap(sq("e4"))
        assertTrue(e.isEmpty())
    }

    @Test fun dragAndDropMoves() = withController { c, e ->
        c.dragStart(sq("g1")); c.dragOver(sq("f3"))
        assertEquals(sq("f3"), c.state.value.hover)
        c.drop(sq("f3"))
        assertEquals("Nf3", (e.last() as BoardEffect.Moved).played.san)
        assertNull(c.state.value.hover)
    }

    @Test fun dropOffBoardReturnsPiece() = withController { c, e ->
        c.dragStart(sq("g1")); c.drop(null)
        assertEquals(BoardEffect.Deselect(sq("g1")), e.last())
        assertEquals(Position.START.toFen(), c.game.position.toFen())
    }

    @Test fun dropOnOriginKeepsSelectionForTapMove() = withController { c, _ ->
        c.dragStart(sq("g1")); c.drop(sq("g1"))
        assertEquals(sq("g1"), c.state.value.selected)
    }

    @Test fun capturesAreSeparateFromQuiet() = withController("4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1") { c, _ ->
        c.tap(sq("e4"))
        assertEquals(setOf(sq("d5")), c.state.value.captureTargets)
        assertEquals(setOf(sq("e5")), c.state.value.quietTargets)
    }

    @Test fun promotionWaitsForChoice() = withController("4k3/P7/8/8/8/8/8/4K3 w - - 0 1") { c, e ->
        c.tap(sq("a7")); c.tap(sq("a8"))
        assertEquals(BoardEffect.AskPromotion(sq("a7"), sq("a8")), e.last())
        c.tap(sq("e1"))
        assertEquals(BoardEffect.AskPromotion(sq("a7"), sq("a8")), e.last())
        c.choosePromotion(PieceType.QUEEN)
        assertEquals("a8=Q+", (e.last() as BoardEffect.Moved).played.san)
        assertNull(c.state.value.pendingPromotion)
    }

    @Test fun cancelPromotionKeepsPosition() = withController("4k3/P7/8/8/8/8/8/4K3 w - - 0 1") { c, _ ->
        c.tap(sq("a7")); c.tap(sq("a8")); c.choosePromotion(null)
        assertEquals("4k3/P7/8/8/8/8/8/4K3 w - - 0 1", c.game.position.toFen())
        assertNull(c.state.value.selected)
        assertNull(c.state.value.pendingPromotion)
    }

    @Test fun checkSquareMarksKing() = withController { c, _ ->
        listOf("f2" to "f3", "e7" to "e5", "g2" to "g4", "d8" to "h4").forEach { (a, b) -> c.tap(sq(a)); c.tap(sq(b)) }
        assertEquals(sq("e1"), c.state.value.checkSquare)
        assertFalse(c.state.value.interactive)
    }

    @Test fun notInteractiveOnRemoteTurn() = withController(sides = setOf(Side.BLACK)) { c, _ ->
        assertFalse(c.state.value.interactive)
        c.tap(sq("e2"))
        assertNull(c.state.value.selected)
    }

    @Test fun applyExternalMovesForRemote() = withController(sides = setOf(Side.BLACK)) { c, e ->
        c.applyExternal(Move.parseUci("e2e4"))
        val m = e.last() as BoardEffect.Moved
        assertFalse(m.byLocalSide)
        assertTrue(c.state.value.interactive)
    }

    @Test fun undoRestoresAndClearsLastMove() = withController { c, _ ->
        c.tap(sq("e2")); c.tap(sq("e4")); c.undo()
        assertEquals(Position.START.toFen(), c.state.value.position.toFen())
        assertNull(c.state.value.lastMove)
    }
}
