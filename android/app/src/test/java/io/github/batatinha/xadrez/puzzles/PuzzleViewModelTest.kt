package io.github.batatinha.xadrez.puzzles

import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Outcome
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Square
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class PuzzleViewModelTest {
    @get:Rule val tmp = TemporaryFolder()
    private val main = StandardTestDispatcher()
    @Before fun before() = Dispatchers.setMain(main)
    @After fun after() = Dispatchers.resetMain()

    private class Progress : PuzzleProgress {
        override var puzzleRating = 800
        override var puzzleStreakBest = 0
        override var puzzlesSolved = 0
    }

    /** Mate em 2 na última fileira: Te8+ Txe8, Txe8#. */
    private val mate2 = Puzzle("m2", "3r2k1/p4ppp/8/8/8/7P/4RPP1/4R1K1 b - - 0 1", listOf("a7a6", "e2e8", "d8e8", "e1e8"), 800, listOf("mateIn2"))

    private fun vm() = PuzzleViewModel(PuzzleRepository(OwnPuzzles(File(tmp.root, "x.csv"))) { List(20) { mate2.copy(id = "p$it") } }, Progress())

    private fun PuzzleViewModel.play(uci: String) = Move.parseUci(uci).let { ui.value.controller.tap(it.from); ui.value.controller.tap(it.to) }

    @Test
    fun `errar não entrega a resposta e dá para tentar de novo`() = runTest(main) {
        val vm = vm(); advanceUntilIdle()
        vm.play("e2e3"); advanceUntilIdle()
        assertEquals(PuzzlePhase.FAILED, vm.ui.value.phase)
        assertNull(vm.ui.value.answer)
        assertNull(vm.ui.value.guide)
        vm.retry()
        vm.play("e2e8"); advanceUntilIdle()
        vm.play("e1e8"); advanceUntilIdle()
        assertEquals(PuzzlePhase.SOLVED, vm.ui.value.phase)
    }

    @Test
    fun `mostrar jogada pinta as casas e joga até o mate, quantas vezes pedir`() = runTest(main) {
        val vm = vm(); advanceUntilIdle()
        vm.play("e2e3"); advanceUntilIdle()
        repeat(2) {
            vm.showAnswer()
            advanceTimeBy(600)
            assertEquals(PuzzlePhase.SHOWING, vm.ui.value.phase)
            assertEquals(Square.parse("e2") to Square.parse("e8"), vm.ui.value.guide)
            assertEquals("Torre de e2 para e8 (Te8+)", vm.ui.value.answer)
            assertEquals("a casa é pintada antes de a peça andar", 1, vm.ui.value.controller.game.history.size)
            advanceUntilIdle()
            assertEquals(PuzzlePhase.SHOWN, vm.ui.value.phase)
            assertTrue(vm.ui.value.controller.game.outcome is Outcome.Checkmate)
            assertEquals("Sequência: Te8+ Txe8 Txe8#", vm.ui.value.answer)
        }
    }

    @Test
    fun `pular durante a demonstração não mexe no puzzle seguinte`() = runTest(main) {
        val vm = vm(); advanceUntilIdle()
        vm.play("e2e3"); advanceUntilIdle()
        val rating = vm.ui.value.rating
        vm.showAnswer(); advanceTimeBy(600)
        vm.next(); advanceUntilIdle()
        assertEquals(PuzzlePhase.PLAYING, vm.ui.value.phase)
        assertEquals(1, vm.ui.value.sessionIndex)
        assertNull(vm.ui.value.guide)
        assertEquals(1, vm.ui.value.controller.game.history.size)
        assertEquals("pular depois de errar não desconta de novo", rating, vm.ui.value.rating)
    }

    @Test
    fun `lances por extenso`() {
        assertEquals("Cavalo de g1 para f3 (Cf3)", Position.START.describe(Move.parseUci("g1f3")))
        val castle = Position.fromFen("4k3/8/8/8/8/8/8/4K2R w K - 0 1")
        assertEquals("Roque pequeno (O-O)", castle.describe(Move.parseUci("e1g1")))
        val promo = Position.fromFen("8/P6k/8/8/8/8/8/K7 w - - 0 1")
        assertEquals("Peão de a7 para a8 e vira dama (a8=D)", promo.describe(Move.parseUci("a7a8q")))
    }
}
