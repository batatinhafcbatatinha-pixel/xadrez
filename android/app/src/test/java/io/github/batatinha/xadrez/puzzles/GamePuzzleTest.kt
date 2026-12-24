package io.github.batatinha.xadrez.puzzles

import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.legalMoves
import io.github.batatinha.xadrez.rules.play
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class GamePuzzleTest {
    @get:Rule val tmp = TemporaryFolder()

    /** Motor de brinquedo: dois meios-lances contando material, com mate. */
    private fun material(p: Position) = p.squares.sumOf { s ->
        p.pieceAt(s)?.let { if (it.side == p.sideToMove) it.type.value * 100 else -it.type.value * 100 } ?: 0
    }

    private fun eval(p: Position, depth: Int): Int {
        val legal = p.legalMoves()
        if (legal.isEmpty()) return if (p.isInCheck()) -100_000 else 0
        return if (depth == 0) material(p) else legal.maxOf { -eval(p.play(it), depth - 1) }
    }

    private val toy: PuzzleSearch = { fen, n, _, _ ->
        val p = Position.fromFen(fen)
        p.legalMoves().map { m ->
            val cp = -eval(p.play(m), 1)
            if (cp == 100_000) EngineLine(m, 99_999, 1, listOf(m)) else EngineLine(m, cp, null, listOf(m))
        }.sortedByDescending { it.cp }.take(n)
    }

    private fun game(vararg uci: String) = Game().apply { uci.forEach { play(Move.parseUci(it)) } }
    private val missedMate get() = game("e2e4", "e7e5", "f1c4", "b8c6", "d1h5", "g8f6", "a2a3")

    private fun assertPlayable(p: Puzzle) {
        assertEquals("termina no lance da pessoa", 0, p.moves.size % 2)
        Game(Position.fromFen(p.fen)).apply { p.moves.forEach { play(Move.parseUci(it)) } }
        assertEquals(p, Puzzle.decode(p.encode()))
    }

    @Test
    fun `mate perdido vira puzzle de mate em 1`() = runTest {
        val p = GamePuzzleMiner(toy).mine(missedMate, Side.WHITE, 800).single()
        assertEquals(listOf("g8f6", "h5f7"), p.moves)
        assertEquals("Mate em 1", p.headline())
        assertPlayable(p)
    }

    @Test
    fun `dama de graça não vista vira puzzle`() = runTest {
        val p = GamePuzzleMiner(toy).mine(game("e2e4", "e7e5", "g1f3", "d8g5", "a2a3"), Side.WHITE, 800).single()
        assertEquals(listOf("d8g5", "f3g5"), p.moves.take(2))
        assertPlayable(p)
    }

    @Test
    fun `só conta os erros da pessoa, e só o último quando ela desfaz`() = runTest {
        val miner = GamePuzzleMiner(toy)
        val quiet = missedMate.apply { play(Move.parseUci("f6h5")); play(Move.parseUci("b2b3")) }
        assertTrue(miner.mine(missedMate, Side.WHITE, 800, onlyLast = true).isNotEmpty())
        assertTrue(miner.mine(quiet, Side.WHITE, 800, onlyLast = true).none { it.moves[1] == "h5f7" })
        assertTrue(miner.mine(missedMate, Side.BLACK, 800).none { it.moves[1] == "h5f7" })
    }

    @Test
    fun `posição com duas respostas boas é descartada`() = runTest {
        val two: PuzzleSearch = { fen, n, _, _ ->
            val legal = Position.fromFen(fen).legalMoves()
            if (fen.contains(" w ")) legal.filter { it.uci != "a2a3" }.take(n).map { EngineLine(it, 500, null, listOf(it)) }
            else listOf(EngineLine(legal[0], 0, null, listOf(legal[0])))
        }
        assertEquals(emptyList<Puzzle>(), GamePuzzleMiner(two).mine(missedMate, Side.WHITE, 800))
    }

    @Test
    fun `fila sobrevive ao app fechar e não repete puzzle`() = runTest {
        val file = File(tmp.root, "fila.txt")
        val store = File(tmp.root, "meus.csv")
        // app fechado no meio: a partida ficou no disco, junto de um registro estragado
        file.writeText("lixo\nWHITE;false;${missedMate.toSaved()}\n")
        val queue = GamePuzzleQueue(this, file, OwnPuzzles(store), { 800 }, toy)
        queue.resume()
        runCurrent()
        queue.submit(missedMate, Side.WHITE)
        runCurrent()
        assertEquals("", file.readText())
        assertEquals(1, OwnPuzzles(store).all().size)
    }

    @Test
    fun `puzzle próprio aparece uma vez por sessão e some quando é aprendido`() {
        val own = OwnPuzzles(File(tmp.root, "meus.csv"))
        val mine = Puzzle("meu-1", missedMate.start.toFen(), listOf("e2e4", "e7e5"), 800, emptyList())
        own.add(mine)
        val bank = List(500) { mine.copy(id = "b$it") }
        val repo = PuzzleRepository(own) { bank }
        assertEquals(1, List(100) { repo.next(800) }.count { it.id == "meu-1" })
        assertEquals(1, own.all().size)
        repo.learned(mine)
        assertTrue(OwnPuzzles(File(tmp.root, "meus.csv")).all().isEmpty())
    }
}
