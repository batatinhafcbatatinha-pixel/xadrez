package io.github.batatinha.xadrez.game

import androidx.lifecycle.SavedStateHandle
import io.github.batatinha.xadrez.rules.Outcome
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalGameViewModelTest {
    private fun sq(s: String) = Square.parse(s)

    @Test fun restoresFromSavedState() {
        val h = SavedStateHandle()
        val vm = LocalGameViewModel(h)
        vm.controller.tap(sq("e2")); vm.controller.tap(sq("e4"))
        assertEquals(vm.controller.game.position.toFen(), LocalGameViewModel(h).controller.game.position.toFen())
    }

    @Test fun bothSidesLocal() =
        assertEquals(setOf(Side.WHITE, Side.BLACK), LocalGameViewModel(SavedStateHandle()).controller.localSides)

    @Test fun undoIsSaved() {
        val h = SavedStateHandle()
        val vm = LocalGameViewModel(h)
        vm.controller.tap(sq("e2")); vm.controller.tap(sq("e4")); vm.undo()
        assertEquals(Position.START.toFen(), LocalGameViewModel(h).controller.game.position.toFen())
    }

    @Test fun newGameStartsFresh() {
        val vm = LocalGameViewModel(SavedStateHandle())
        val old = vm.controller
        vm.controller.tap(sq("e2")); vm.controller.tap(sq("e4")); vm.newGame()
        assertNotSame(old, vm.controller)
        assertEquals(Position.START.toFen(), vm.controller.game.position.toFen())
    }

    @Test fun resignEndsForSideToMove() {
        val vm = LocalGameViewModel(SavedStateHandle())
        vm.resign()
        assertEquals(Outcome.Resign(Side.BLACK), vm.controller.game.outcome)
        assertTrue(!vm.controller.state.value.interactive)
    }

    @Test fun toggleRotate() {
        val vm = LocalGameViewModel(SavedStateHandle())
        vm.toggleRotate()
        assertTrue(vm.turnToPlayer.value)
    }
}
