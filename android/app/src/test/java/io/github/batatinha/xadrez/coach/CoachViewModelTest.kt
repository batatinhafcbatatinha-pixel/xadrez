package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.engine.ChessEngine
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.legalMoves
import io.github.batatinha.xadrez.rules.play
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

private fun line(uci: String, cp: Int, mate: Int? = null): EngineLine {
    val move = Move.parseUci(uci)
    return EngineLine(move, cp, mate, listOf(move))
}

/** Motor de mentira: responde por FEN e conta quantas vezes cada posição foi analisada. */
private class FakeCoachEngine(
    private val answers: Map<String, List<EngineLine>> = emptyMap(),
) : ChessEngine {
    val calls = mutableListOf<Pair<String, Int>>()

    override suspend fun analyze(fen: String, multiPv: Int, depth: Int, movetimeMs: Int?, variant: Variant): List<EngineLine> {
        calls += fen to multiPv
        answers[fen]?.let { return it }
        val first = Position.fromFen(fen).legalMoves().firstOrNull() ?: return emptyList()
        return listOf(EngineLine(first, 0, null, listOf(first)))
    }

    override fun close() {}

    fun callsFor(fen: String, multiPv: Int? = null) = calls.count { it.first == fen && (multiPv == null || it.second == multiPv) }
}

/** Motor sempre quebrado (por exemplo, binário nativo ausente): nada pode derrubar a partida. */
private class BrokenCoachEngine : ChessEngine {
    override suspend fun analyze(fen: String, multiPv: Int, depth: Int, movetimeMs: Int?, variant: Variant): List<EngineLine> =
        error("motor indisponível")

    override fun close() {}
}

@OptIn(ExperimentalCoroutinesApi::class)
class CoachViewModelTest {
    private val main = StandardTestDispatcher()
    private val start = Position.START
    private val e4 = Move.parseUci("e2e4")
    private val d4 = Move.parseUci("d2d4")
    private val f3 = Move.parseUci("f2f3")
    private val e5 = Move.parseUci("e7e5")
    private val c5 = Move.parseUci("c7c5")
    private val nf3 = Move.parseUci("g1f3")
    private val fenStart = start.toFen()
    private val fenAfterE4 = start.play(e4).toFen()
    private val fenAfterF3 = start.play(f3).toFen()
    private val fenAfterE4E5 = start.play(e4).play(e5).toFen()

    private val level = CoachLevel(
        elo = 600, namePt = "Teste", depth = 2, multiPv = 2,
        randomChance = 0f, worstChance = 0f, toleranceCp = 0, noiseCp = 0, thinkMs = 10,
    )

    private fun answers() = mapOf(
        fenStart to listOf(line("e2e4", 40), line("d2d4", 25)),
        fenAfterE4 to listOf(line("e7e5", -40), line("c7c5", -45)),
        fenAfterF3 to listOf(line("e7e5", 400), line("d7d5", 380)),
        fenAfterE4E5 to listOf(line("g1f3", 20), line("d2d4", 15)),
    )

    private fun newVm(
        engine: ChessEngine,
        side: io.github.batatinha.xadrez.rules.Side = io.github.batatinha.xadrez.rules.Side.WHITE,
        voice: Boolean = true,
        onVoice: (Boolean) -> Unit = {},
    ): CoachViewModel = CoachViewModel(
        coach = Coaches.GAMBITO,
        level = level,
        playerSide = side,
        engine = engine,
        voiceEnabled = voice,
        onVoiceChanged = onVoice,
        rng = Random(7),
    )

    @Before fun setUp() = Dispatchers.setMain(main)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun `inicio traz fala de boas-vindas e prefere analisar a posicao inicial`() = runTest(main) {
        val engine = FakeCoachEngine(answers())
        val vm = newVm(engine)
        advanceUntilIdle()
        assertTrue(vm.speech.value.text in Coaches.GAMBITO.lines.getValue(CoachEvent.START))
        assertEquals(0, vm.speech.value.serial)
        assertTrue(engine.callsFor(fenStart, 3) >= 1)
        assertNull(vm.result.value)
    }

    @Test fun `lance preciso e elogiado com o melhor lance e o bot responde`() = runTest(main) {
        val engine = FakeCoachEngine(answers())
        val vm = newVm(engine)
        advanceUntilIdle()
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e2"))
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e4"))
        runCurrent()

        val fb = vm.feedback.value
        assertNotNull(fb)
        assertEquals(MoveQuality.BEST, fb!!.quality)
        assertEquals("e4", fb.playedSan)
        assertEquals("e4", fb.bestSan)
        assertEquals(0, fb.lossCp)
        assertEquals(1, vm.stats.value.best)
        assertTrue(vm.speech.value.text.contains("e4"))
        assertTrue(vm.speech.value.narration in Coaches.GAMBITO.lines.getValue(CoachEvent.PRAISE_BEST))
        assertFalse(vm.speech.value.narration.contains("e4"))
        assertTrue(vm.speech.value.serial > 0)
        // a análise da posição inicial veio do prefetch, sem repetir a busca
        assertEquals(1, engine.callsFor(fenStart, 3))

        advanceUntilIdle()
        assertEquals(2, vm.controller.game.history.size)
        assertEquals(e5, vm.controller.game.history.last().move)
        assertEquals(MoveQuality.BEST, vm.feedback.value?.quality)
    }

    @Test fun `vacilo e classificado como erro grave e o placar registra`() = runTest(main) {
        val engine = FakeCoachEngine(answers())
        val vm = newVm(engine)
        advanceUntilIdle()
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("f2"))
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("f3"))
        runCurrent()

        val fb = vm.feedback.value!!
        assertEquals(MoveQuality.BLUNDER, fb.quality)
        assertTrue(fb.lossCp >= CoachJudge.BLUNDER_LOSS)
        assertEquals("f3", fb.playedSan)
        assertEquals("e4", fb.bestSan)
        assertEquals(1, vm.stats.value.blunder)
        assertTrue(vm.speech.value.text.contains("f3"))
        assertFalse("a fala não pode entregar o melhor lance", vm.speech.value.text.contains("e4"))
        assertEquals(io.github.batatinha.xadrez.bots.Mood.THINKING, vm.mood.value)

        advanceUntilIdle()
        assertEquals(2, vm.controller.game.history.size)
    }

    @Test fun `dica progressiva aponta a peca, reforca sem revelar o lance e limpa no terceiro toque`() = runTest(main) {
        val engine = FakeCoachEngine(answers())
        val vm = newVm(engine)
        advanceUntilIdle()
        assertTrue(vm.canHint)

        vm.hint(); advanceUntilIdle()
        val first = vm.hint.value!!
        assertTrue(vm.speech.value.narration.isEmpty())
        assertEquals(1, first.stage)
        assertEquals(e4.from, first.from)
        assertTrue(first.text.contains("peão"))
        assertTrue(first.text.contains("e2"))
        assertFalse("a dica não pode falar o lance certo", first.text.contains("e4"))
        assertEquals(1, vm.stats.value.hints)
        assertTrue(engine.callsFor(fenStart, 3) >= 1)

        vm.hint(); advanceUntilIdle()
        val second = vm.hint.value!!
        assertTrue(vm.speech.value.narration.isEmpty())
        assertEquals(2, second.stage)
        assertEquals(e4.from, second.from)
        assertTrue(second.text.contains("e2"))
        assertFalse("a segunda dica também não entrega o lance", second.text.contains("e4"))
        assertTrue(second.serial > first.serial)

        vm.hint(); advanceUntilIdle()
        assertNull(vm.hint.value)
    }

    @Test fun `analise pos partida classifica os lances e mostra precisao`() = runTest(main) {
        val engine = FakeCoachEngine(answers())
        val vm = newVm(engine)
        advanceUntilIdle()
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e2"))
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e4"))
        advanceUntilIdle()
        assertEquals(2, vm.controller.game.history.size)

        vm.startReview()
        advanceUntilIdle()

        val review = vm.review.value!!
        assertFalse(review.loading)
        assertEquals(2, review.moves.size)
        assertTrue(review.moves[0].isPlayer)
        assertFalse(review.moves[1].isPlayer)
        assertEquals(ReviewQuality.BEST, review.moves[0].quality)
        assertEquals(ReviewQuality.BEST, review.moves[1].quality)
        assertEquals(100, review.accuracy)
        assertTrue(review.moves[0].comment.contains("Melhor lance"))
    }

    @Test fun `desfazer antes da resposta do bot cancela o lance dele`() = runTest(main) {
        val engine = FakeCoachEngine(answers())
        val vm = newVm(engine)
        advanceUntilIdle()
        vm.hint(); advanceUntilIdle()
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e2"))
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e4"))
        runCurrent()
        assertTrue(vm.canUndo)
        vm.undo()
        advanceUntilIdle()

        assertEquals(0, vm.controller.game.history.size)
        assertEquals(fenStart, vm.controller.game.position.toFen())
        assertNull(vm.feedback.value)
        assertNull(vm.hint.value)
        assertFalse(vm.canUndo)
        assertTrue(vm.speech.value.text.isEmpty())
        assertTrue(vm.speech.value.narration.isEmpty())
    }

    @Test fun `desfazer depois da resposta volta dois lances e permite jogar de novo`() = runTest(main) {
        val engine = FakeCoachEngine(answers())
        val vm = newVm(engine)
        advanceUntilIdle()
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e2"))
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e4"))
        advanceUntilIdle()
        assertEquals(2, vm.controller.game.history.size)

        vm.undo()
        advanceUntilIdle()
        assertEquals(0, vm.controller.game.history.size)
        assertEquals(fenStart, vm.controller.game.position.toFen())
        assertTrue(vm.canHint)
        assertTrue(vm.speech.value.narration.isBlank())
        assertTrue(vm.speech.value.text.isBlank())

        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("d2"))
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("d4"))
        advanceUntilIdle()
        assertEquals(2, vm.controller.game.history.size)
        assertEquals(d4, vm.controller.game.history.first().move)
        assertTrue(vm.speech.value.narration.isBlank())
        assertTrue(vm.speech.value.text.contains("d4"))
    }

    @Test fun `jogando de pretas o bot abre a partida e o feedback usa a avaliacao certa`() = runTest(main) {
        val engine = FakeCoachEngine(answers())
        val vm = newVm(engine, side = io.github.batatinha.xadrez.rules.Side.BLACK)
        advanceUntilIdle()
        assertEquals(1, vm.controller.game.history.size)
        assertEquals(e4, vm.controller.game.history.first().move)
        assertEquals(io.github.batatinha.xadrez.rules.Side.BLACK, vm.controller.game.position.sideToMove)

        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e7"))
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e5"))
        runCurrent()
        val fb = vm.feedback.value!!
        assertEquals(MoveQuality.BEST, fb.quality)
        assertEquals("e5", fb.playedSan)
        assertEquals("e5", fb.bestSan)
        assertEquals(1, vm.stats.value.best)

        advanceUntilIdle()
        assertEquals(3, vm.controller.game.history.size)
        assertEquals(nf3, vm.controller.game.history.last().move)
    }

    @Test fun `desistir encerra a partida com derrota e fala de consolo`() = runTest(main) {
        val engine = FakeCoachEngine(answers())
        val vm = newVm(engine)
        advanceUntilIdle()
        vm.resign()
        val outcome = vm.result.value
        assertTrue(outcome is io.github.batatinha.xadrez.rules.Outcome.Resign)
        assertEquals(vm.botSide, (outcome as io.github.batatinha.xadrez.rules.Outcome.Resign).winner)
        assertTrue(vm.speech.value.text in Coaches.GAMBITO.lines.getValue(CoachEvent.LOSE))
        assertFalse(vm.canHint)
        assertFalse(vm.canUndo)
        // depois de encerrar, dica e desfazer não fazem nada
        vm.hint(); advanceUntilIdle()
        assertNull(vm.hint.value)
    }

    @Test fun `motor indisponivel nao derruba a partida e o treinador joga um lance legal`() = runTest(main) {
        val vm = newVm(BrokenCoachEngine())
        advanceUntilIdle()
        assertTrue(vm.speech.value.text in Coaches.GAMBITO.lines.getValue(CoachEvent.START))

        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e2"))
        vm.controller.tap(io.github.batatinha.xadrez.rules.Square.parse("e4"))
        advanceUntilIdle()

        assertNull(vm.feedback.value?.quality)
        assertEquals(2, vm.controller.game.history.size)
        assertEquals(e4, vm.controller.game.history.first().move)
        assertNotNull(vm.controller.game.history.last().move)
    }

    @Test fun `alternar voz persiste a escolha pelo callback`() = runTest(main) {
        var saved: Boolean? = null
        val vm = newVm(FakeCoachEngine(answers()), voice = true, onVoice = { saved = it })
        advanceUntilIdle()
        assertTrue(vm.voice.value)
        vm.toggleVoice()
        assertFalse(vm.voice.value)
        assertEquals(false, saved)
        vm.toggleVoice()
        assertTrue(vm.voice.value)
        assertEquals(true, saved)
    }
}
