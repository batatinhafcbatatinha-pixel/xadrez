package io.github.batatinha.xadrez.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.batatinha.xadrez.board.BoardController
import io.github.batatinha.xadrez.board.BoardFeel
import io.github.batatinha.xadrez.board.EffectsLayerState
import io.github.batatinha.xadrez.board.MarkKind
import io.github.batatinha.xadrez.bots.BotBrain
import io.github.batatinha.xadrez.bots.BotDecision
import io.github.batatinha.xadrez.bots.HumanPace
import io.github.batatinha.xadrez.bots.isRecapture
import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.engine.ChessEngine
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.engine.EngineRouter
import io.github.batatinha.xadrez.match.Clocks
import io.github.batatinha.xadrez.match.TimeControl
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Outcome
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.PlayedMove
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Square
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.legalMoves
import io.github.batatinha.xadrez.rules.play
import io.github.batatinha.xadrez.rules.san
import io.github.batatinha.xadrez.rules.toPortugueseSan
import io.github.batatinha.xadrez.rules.winner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

data class CoachSpeech(val text: String, val serial: Int, val narration: String = text)

/** Dica em dois passos: primeiro a peça/casa, depois mais uma pista, sem entregar o lance. */
data class CoachHint(
    val stage: Int,
    val text: String,
    val from: Square,
    val fen: String,
    val serial: Int,
)

data class CoachStats(
    val best: Int = 0,
    val good: Int = 0,
    val inaccuracy: Int = 0,
    val mistake: Int = 0,
    val blunder: Int = 0,
    val hints: Int = 0,
) {
    fun add(quality: MoveQuality): CoachStats = when (quality) {
        MoveQuality.BEST -> copy(best = best + 1)
        MoveQuality.GOOD -> copy(good = good + 1)
        MoveQuality.INACCURACY -> copy(inaccuracy = inaccuracy + 1)
        MoveQuality.MISTAKE -> copy(mistake = mistake + 1)
        MoveQuality.BLUNDER -> copy(blunder = blunder + 1)
    }
}

/**
 * Partida de treino: você contra o treinador (que joga no nível escolhido) com comentários,
 * dica progressiva, desfazer e voz. O treinador avalia cada lance seu com o motor antes de responder.
 */
class CoachViewModel(
    val coach: Coach,
    val level: CoachLevel,
    val playerSide: Side,
    val time: TimeControl = TimeControl(0),
    private val engine: ChessEngine,
    voiceEnabled: Boolean = true,
    private val onVoiceChanged: (Boolean) -> Unit = {},
    private val rng: Random = Random.Default,
    /** Pensar no ritmo de uma pessoa nas partidas com relógio (configuração do usuário). */
    private val humanPace: () -> Boolean = { false },
    /** Recebe a partida (ou o lance desfeito, com true) para virar puzzle dos erros da pessoa. */
    private val onMistakes: (Game, Side, Boolean) -> Unit = { _, _, _ -> },
) : ViewModel() {
    val botSide: Side = playerSide.other
    val controller = BoardController(Game.of(Variants.STANDARD), setOf(playerSide))
    val effects = EffectsLayerState().apply { perspective = playerSide }

    private val brain = BotBrain(engine, rng)
    private val commentary = CoachCommentary(coach, rng)

    private var generation = 0
    private var processedPly = 0
    private var speechSerial = 0
    private var lastPraisePly = -6
    private var lastWarningPly = -4
    private var lastCheckPly = -6
    private var hintSerial = 0
    private var hintBusy = false
    private var playerTurnPos: Position? = null
    private var playerTurnFen: String? = null

    private val _speech = MutableStateFlow(CoachSpeech(commentary.line(CoachEvent.START), 0))
    val speech: StateFlow<CoachSpeech> = _speech.asStateFlow()

    private val _mood = MutableStateFlow(moodFor(CoachEvent.START))
    val mood: StateFlow<Mood> = _mood.asStateFlow()

    private val _feedback = MutableStateFlow<CoachFeedback?>(null)
    val feedback: StateFlow<CoachFeedback?> = _feedback.asStateFlow()

    private val _hint = MutableStateFlow<CoachHint?>(null)
    val hint: StateFlow<CoachHint?> = _hint.asStateFlow()

    private val _stats = MutableStateFlow(CoachStats())
    val stats: StateFlow<CoachStats> = _stats.asStateFlow()

    private val _voice = MutableStateFlow(voiceEnabled)
    val voice: StateFlow<Boolean> = _voice.asStateFlow()

    private val _result = MutableStateFlow<Outcome?>(null)
    val result: StateFlow<Outcome?> = _result.asStateFlow()

    private val reviewSession = ReviewSession(viewModelScope, controller.game, playerSide, ::linesFor)
    val review = reviewSession.state

    private val _clocks = MutableStateFlow(Clocks(time.initialMs, time.initialMs))
    val clocks: StateFlow<Clocks> = _clocks.asStateFlow()

    private val analysisCache = LinkedHashMap<String, List<EngineLine>>()
    private val analysisInFlight = mutableMapOf<String, Deferred<List<EngineLine>>>()

    init {
        controller.onGameChanged = ::onChanged
        // guarda a posição inicial na hora: o primeiro lance vale mesmo se o warm-up ainda não terminou
        val first = controller.game
        if (first.outcome == null && first.position.sideToMove == playerSide) {
            playerTurnPos = first.position
            playerTurnFen = first.position.toFen()
        }
        viewModelScope.launch {
            try {
                (engine as? EngineRouter)?.warmUp(Variants.STANDARD)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // motor indisponível: a partida continua com lances legais aleatórios do treinador
            }
            val g = controller.game
            if (g.outcome == null && g.history.isEmpty()) {
                if (g.position.sideToMove == botSide) {
                    // jogador de pretas: o treinador abre a partida
                    playBot(generation)
                } else {
                    rememberPlayerTurn()
                }
            }
        }
        if (!time.unlimited) startClock()
    }

    val canUndo: Boolean
        get() = _result.value == null && controller.game.history.any { it.moved.side == playerSide }

    val canHint: Boolean
        get() = _result.value == null && controller.game.outcome == null &&
            controller.game.position.sideToMove == playerSide

    /**
     * Pede uma dica: o primeiro toque aponta a peça/casa com uma pista de conceito; o segundo
     * acrescenta outra pista, mas nunca fala o lance certo — o jogador precisa descobrir.
     */
    fun hint() {
        val g = controller.game
        if (g.outcome != null || _result.value != null || g.position.sideToMove != playerSide) return
        if (hintBusy) return
        val pos = g.position
        val fen = pos.toFen()
        val gen = generation
        hintBusy = true
        viewModelScope.launch {
            try {
                val lines = linesFor(fen, ANALYSIS_MULTI_PV)
                if (gen != generation || controller.game.position.toFen() != fen || controller.game.outcome != null) {
                    return@launch
                }
                val best = lines.firstOrNull() ?: return@launch
                val bestMove = best.move
                val piece = pos.pieceAt(bestMove.from)
                val label = pieceLabel(piece?.type ?: PieceType.PAWN)
                val vars = mapOf(
                    "peca" to label,
                    "Peca" to label.replaceFirstChar { it.uppercase() },
                    "casa" to bestMove.from.name,
                )
                val current = _hint.value?.takeIf { it.fen == fen }
                when {
                    current?.stage == 2 -> {
                        effects.clearMarks()
                        _hint.value = null
                        speakText("", Mood.NEUTRAL)
                    }
                    current?.stage == 1 -> {
                        effects.clearMarks()
                        effects.mark(bestMove.from, MarkKind.HINT)
                        val base = commentary.line(CoachEvent.HINT_MOVE, vars)
                        val detail = CoachCommentary.hintExtra(pos, bestMove)
                        val text = if (detail != null) "$base $detail" else base
                        _hint.value = CoachHint(2, text, bestMove.from, fen, ++hintSerial)
                        speakText(text, moodFor(CoachEvent.HINT_MOVE), narration = "")
                    }
                    else -> {
                        effects.clearMarks()
                        effects.mark(bestMove.from, MarkKind.HINT)
                        val base = commentary.line(CoachEvent.HINT_PIECE, vars)
                        val detail = CoachCommentary.hintDetail(pos, bestMove)
                        val text = if (detail != null) "$base $detail" else base
                        _hint.value = CoachHint(1, text, bestMove.from, fen, ++hintSerial)
                        speakText(text, moodFor(CoachEvent.HINT_PIECE), narration = "")
                        _stats.value = _stats.value.copy(hints = _stats.value.hints + 1)
                    }
                }
            } finally {
                hintBusy = false
            }
        }
    }

    /** Volta o último lance do jogador (e a resposta do treinador, se já veio). */
    fun undo() {
        if (_result.value != null) return
        val g = controller.game
        if (g.history.none { it.moved.side == playerSide }) return
        generation++
        onMistakes(g, playerSide, true)
        _hint.value = null
        _feedback.value = null
        effects.clearMarks()
        controller.onGameChanged = null
        try {
            val last = controller.game.history.lastOrNull()
            if (last?.moved?.side == playerSide) {
                controller.undo()
            } else if (last?.moved?.side == botSide) {
                controller.undo()
                if (controller.game.history.lastOrNull()?.moved?.side == playerSide) controller.undo()
            }
        } finally {
            controller.onGameChanged = ::onChanged
        }
        processedPly = controller.game.history.size
        playerTurnPos = null
        playerTurnFen = null
        val pos = controller.game.position
        if (controller.game.outcome == null && pos.sideToMove == playerSide) {
            playerTurnPos = pos
            playerTurnFen = pos.toFen()
            val fen = pos.toFen()
            viewModelScope.launch { linesFor(fen, ANALYSIS_MULTI_PV) }
        }
        speakText("", Mood.NEUTRAL)
    }

    /** Saiu no meio da partida: os erros feitos até aqui também contam. */
    override fun onCleared() {
        if (_result.value == null) onMistakes(controller.game, playerSide, false)
    }

    fun resign() {
        if (_result.value != null) return
        generation++
        _hint.value = null
        effects.clearMarks()
        controller.game.resign(playerSide)
        controller.refresh()
        finish()
    }

    fun toggleVoice() {
        val on = !_voice.value
        _voice.value = on
        onVoiceChanged(on)
    }

    private fun onChanged() {
        val g = controller.game
        val history = g.history
        if (history.size <= processedPly) return
        val last = history.last()
        processedPly = history.size
        if (_hint.value != null) {
            _hint.value = null
            effects.clearMarks()
        }
        if (g.outcome != null) {
            if (last.moved.side == playerSide && (g.outcome as? Outcome.Checkmate)?.winner == playerSide) {
                effects.mark(last.move.to, MarkKind.CORRECT)
            }
            finish()
            return
        }
        if (!time.unlimited && time.incrementMs > 0) {
            val c = _clocks.value
            _clocks.value = if (last.moved.side == Side.WHITE) c.copy(whiteMs = c.whiteMs + time.incrementMs) else c.copy(blackMs = c.blackMs + time.incrementMs)
        }
        if (last.moved.side == playerSide) onPlayerMoved(last) else onBotMoved()
    }

    private fun onPlayerMoved(last: PlayedMove) {
        val gen = generation
        val beforeFen = playerTurnFen
        val beforePos = playerTurnPos
        playerTurnFen = null
        playerTurnPos = null
        _feedback.value = null
        effects.clearMarks()
        _mood.value = Mood.THINKING
        val afterFen = controller.game.position.toFen()
        viewModelScope.launch {
            val beforeLines = if (beforeFen != null && beforePos != null) linesFor(beforeFen, ANALYSIS_MULTI_PV) else emptyList()
            val afterLines = linesFor(afterFen, 1)
            if (gen != generation) return@launch
            if (beforePos != null) {
                val fb = CoachJudge.evaluate(beforePos, beforeLines, afterLines, last.move)
                _feedback.value = fb
                fb.quality?.let { quality ->
                    _stats.value = _stats.value.add(quality)
                    val good = quality == MoveQuality.BEST || quality == MoveQuality.GOOD
                    effects.mark(last.move.to, if (good) MarkKind.CORRECT else MarkKind.WRONG)
                    val event = when (quality) {
                        MoveQuality.BEST -> CoachEvent.PRAISE_BEST
                        MoveQuality.GOOD -> CoachEvent.PRAISE_GOOD
                        MoveQuality.INACCURACY -> CoachEvent.INACCURACY
                        MoveQuality.MISTAKE -> CoachEvent.MISTAKE
                        MoveQuality.BLUNDER -> CoachEvent.BLUNDER
                    }
                    // A notação fica no balão. O áudio nunca lê a jogada ou a resposta do motor.
                    val narrate = when {
                        good -> processedPly - lastPraisePly >= 6
                        else -> processedPly - lastWarningPly >= 4
                    }
                    if (narrate) {
                        if (good) lastPraisePly = processedPly else lastWarningPly = processedPly
                    }
                    val narration = if (narrate) commentary.line(event) else ""
                    val label = narration.ifEmpty { quality.label }
                    speakText("${fb.playedSan} · $label", moodFor(event), narration)
                }
            }
            val g = controller.game
            if (gen != generation) return@launch
            if (g.outcome != null) {
                finish()
                return@launch
            }
            if (g.position.sideToMove == botSide) playBot(gen)
        }
    }

    private fun onBotMoved() {
        val g = controller.game
        if (g.outcome != null) {
            finish()
            return
        }
        if (g.position.isInCheck() && processedPly - lastCheckPly >= 6) {
            lastCheckPly = processedPly
            say(CoachEvent.CHECK_WARNING)
        } else {
            _mood.value = Mood.NEUTRAL
        }
        rememberPlayerTurn()
    }

    private suspend fun playBot(gen: Int) {
        if (gen != generation) return
        val g = controller.game
        if (g.outcome != null || g.position.sideToMove != botSide) return
        _mood.value = Mood.THINKING
        val started = System.currentTimeMillis()
        val ply = g.history.size
        val pos = g.position
        val analysis = try {
            val profile = level.profile.let { p ->
                // No nível máximo com relógio, a busca nunca come mais que 1/30 do tempo restante.
                if (level.unlimited && !time.unlimited) {
                    p.copy(movetimeMs = (_clocks.value.of(botSide) / 30).toInt().coerceIn(200, MAX_MOVETIME_MS))
                } else p
            }
            brain.decide(profile, pos)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
        val decision = analysis?.first
            ?: BotDecision(controller.game.position.legalMoves().randomOrNull(rng) ?: return, null)
        if (gen != generation || controller.game.history.size != ply || controller.game.outcome != null) return
        var think = (level.thinkMs + rng.nextInt(BoardFeel.BOT_DELAY_MIN_MS, BoardFeel.BOT_DELAY_MAX_MS)).toLong()
        if (!time.unlimited && humanPace()) {
            think = HumanPace.thinkMs(pos, analysis?.second.orEmpty(), decision.move,
                _clocks.value.of(botSide), HumanPace.Clock(time.initialMs, time.incrementMs),
                ply, level.elo, g.isRecapture(decision.move), rng)
        }
        val wait = think - (System.currentTimeMillis() - started)
        if (wait > 0) delay(wait)
        if (gen != generation || controller.game.history.size != ply || controller.game.outcome != null) return
        controller.applyExternal(decision.move)
    }

    private fun rememberPlayerTurn() {
        val g = controller.game
        val pos = g.position
        if (g.outcome != null || pos.sideToMove != playerSide) return
        playerTurnPos = pos
        playerTurnFen = pos.toFen()
        val fen = pos.toFen()
        viewModelScope.launch { linesFor(fen, ANALYSIS_MULTI_PV) }
    }

    /** Inicia a análise pós-partida de todos os lances, atualizando o progresso na medida do possível. */
    fun startReview() = reviewSession.start()

    private fun finish() {
        val outcome = controller.game.outcome ?: return
        if (_result.value != null) return
        generation++
        _result.value = outcome
        onMistakes(controller.game, playerSide, false)
        _hint.value = null
        val winner = outcome.winner
        when {
            winner == null -> say(CoachEvent.DRAW)
            winner == playerSide -> say(CoachEvent.WIN)
            else -> say(CoachEvent.LOSE)
        }
    }

    private fun say(event: CoachEvent) {
        speakText(commentary.line(event), moodFor(event))
    }

    private fun speakText(text: String, mood: Mood, narration: String = text) {
        _speech.value = CoachSpeech(text, ++speechSerial, narration)
        _mood.value = mood
    }

    private fun startClock() {
        viewModelScope.launch {
            var last = System.currentTimeMillis()
            while (isActive) {
                delay(100)
                val now = System.currentTimeMillis()
                val dt = (now - last).coerceAtLeast(0)
                last = now
                val g = controller.game
                if (g.outcome != null || g.history.isEmpty()) continue
                val side = g.position.sideToMove
                val c = _clocks.value
                val left = (c.of(side) - dt).coerceAtLeast(0)
                _clocks.value = if (side == Side.WHITE) c.copy(whiteMs = left) else c.copy(blackMs = left)
                if (left == 0L) {
                    g.timeout(side)
                    controller.refresh()
                    finish()
                    return@launch
                }
            }
        }
    }

    /**
     * Análise do motor com cache e deduplicação: o prefetch da vez do jogador serve depois
     * para a dica e para o feedback sem repetir a busca.
     */
    private suspend fun linesFor(fen: String, multiPv: Int): List<EngineLine> {
        val key = "$fen|$multiPv|$ANALYSIS_DEPTH|$ANALYSIS_MOVETIME_MS"
        analysisCache[key]?.let { return it }
        analysisInFlight[key]?.let { return it.await() }
        val request = viewModelScope.async(start = CoroutineStart.LAZY) {
            try {
                val raw = runCatching {
                    engine.analyze(fen, multiPv, ANALYSIS_DEPTH, ANALYSIS_MOVETIME_MS, Variants.STANDARD)
                }.getOrDefault(emptyList())
                val legal = runCatching { Position.fromFen(fen).legalMoves().toSet() }.getOrNull()
                val lines = if (legal.isNullOrEmpty()) emptyList() else raw.filter { it.move in legal }
                analysisCache[key] = lines
                if (analysisCache.size > 24) analysisCache.remove(analysisCache.keys.first())
                lines
            } finally {
                analysisInFlight.remove(key)
            }
        }
        analysisInFlight[key] = request
        request.start()
        return try {
            request.await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            emptyList()
        }
    }

    companion object {
        private const val ANALYSIS_DEPTH = 10
        private const val ANALYSIS_MOVETIME_MS = 450
        private const val ANALYSIS_MULTI_PV = 3
    }
}
