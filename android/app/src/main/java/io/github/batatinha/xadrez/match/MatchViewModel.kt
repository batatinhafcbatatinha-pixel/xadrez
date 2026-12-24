package io.github.batatinha.xadrez.match

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.batatinha.xadrez.Prefs
import io.github.batatinha.xadrez.coach.ReviewSession
import io.github.batatinha.xadrez.board.BoardController
import io.github.batatinha.xadrez.board.BoardFeel
import io.github.batatinha.xadrez.bots.Bot
import io.github.batatinha.xadrez.bots.BotBrain
import io.github.batatinha.xadrez.bots.BotEvent
import io.github.batatinha.xadrez.bots.Bots
import io.github.batatinha.xadrez.bots.HumanPace
import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.bots.PhraseDeck
import io.github.batatinha.xadrez.bots.isRecapture
import io.github.batatinha.xadrez.bots.reaction
import io.github.batatinha.xadrez.bots.Temperament
import io.github.batatinha.xadrez.engine.ChessEngine
import io.github.batatinha.xadrez.engine.EngineRouter
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Outcome
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.PlayedMove
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.rules.winner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

data class BotSpeech(val text: String, val serial: Int, val capture: Boolean = false)

data class Clocks(val whiteMs: Long, val blackMs: Long) {
    fun of(side: Side) = if (side == Side.WHITE) whiteMs else blackMs
}

class MatchViewModel(
    val bot: Bot,
    val playerSide: Side,
    val time: TimeControl,
    private val engine: ChessEngine,
    private val prefs: Prefs,
    val variant: Variant = Variants.STANDARD,
    /** Recebe a partida (ou o lance desfeito, com true) para virar puzzle dos erros da pessoa. */
    private val onMistakes: (Game, Side, Boolean) -> Unit = { _, _, _ -> },
) : ViewModel() {
    val botSide = playerSide.other
    val controller = BoardController(Game.of(variant), setOf(playerSide))
    internal val review = ReviewSession(viewModelScope, controller.game, playerSide, engine)
    private val brain = BotBrain(engine)
    var voiceEnabled: Boolean
        get() = prefs.botVoiceEnabled
        set(value) { prefs.botVoiceEnabled = value }

    private var serial = 0
    private var lastSpoken = kotlin.time.TimeSource.Monotonic.markNow()
    private var idleJob: Job? = null
    private val phrases = PhraseDeck(bot.lines)
    /** Humor que acompanha a frase do balão; o rosto não deve contradizer o que está escrito. */
    private var spokenMood = bot.reaction(BotEvent.START)

    private val _speech = MutableStateFlow(BotSpeech(phrases.draw(BotEvent.START).orEmpty(), 0))
    val speech: StateFlow<BotSpeech> = _speech.asStateFlow()

    private val _mood = MutableStateFlow(Mood.HAPPY)
    val mood: StateFlow<Mood> = _mood.asStateFlow()

    private val _clocks = MutableStateFlow(Clocks(time.initialMs, time.initialMs))
    val clocks: StateFlow<Clocks> = _clocks.asStateFlow()

    private val _result = MutableStateFlow<Outcome?>(null)
    val result: StateFlow<Outcome?> = _result.asStateFlow()

    private var botJob: Job? = null
    /** Avaliação (do ponto de vista do bot) depois do último lance dele. */
    private var lastBotEval: Int? = null

    init {
        controller.onGameChanged = ::onChanged
        viewModelScope.launch {
            (engine as? EngineRouter)?.warmUp(controller.game.variant)
            if (controller.game.position.sideToMove == botSide) scheduleBot() else waitForPlayer()
        }
        if (!time.unlimited) startClock()
    }

    private fun say(event: BotEvent, force: Boolean = false) {
        val mood = bot.reaction(event)
        val capture = event == BotEvent.BOT_CAPTURES || event == BotEvent.BOT_LOSES_PIECE ||
            event == BotEvent.BOT_LOSES_QUEEN
        val quiet = lastSpoken.elapsedNow().inWholeMilliseconds
        // Se o rosto mudaria de sentimento, a frase antiga ficaria sem sentido: fala de novo
        // (com um respiro mínimo). Senão, respeita a pausa do temperamento e mantém rosto e frase.
        val moodFlip = capture && mood != spokenMood && quiet >= MIN_GAP_MS
        if (!force && !moodFlip && quiet < bot.temperament.pauseMs) return
        val text = phrases.draw(event) ?: return
        _mood.value = mood
        spokenMood = mood
        _speech.value = BotSpeech(text, ++serial, capture)
        lastSpoken = kotlin.time.TimeSource.Monotonic.markNow()
    }

    /** No máximo uma observação por turno, apenas enquanto o jogador está pensando. */
    private fun waitForPlayer() {
        idleJob?.cancel()
        idleJob = viewModelScope.launch {
            delay(bot.temperament.patienceMs)
            val game = controller.game
            if (game.outcome == null && game.position.sideToMove == playerSide &&
                (time.unlimited || _clocks.value.of(playerSide) > 15000)
            ) say(BotEvent.IDLE)
        }
    }

    private fun onChanged() {
        idleJob?.cancel()
        val g = controller.game
        if (g.outcome == null) g.history.lastOrNull()?.let(::react)
        val last = g.history.lastOrNull()
        if (last != null && !time.unlimited && time.incrementMs > 0 && g.outcome == null) {
            val c = _clocks.value
            _clocks.value = if (last.moved.side == Side.WHITE) c.copy(whiteMs = c.whiteMs + time.incrementMs) else c.copy(blackMs = c.blackMs + time.incrementMs)
        }
        if (g.outcome != null) {
            finish()
            return
        }
        if (g.position.sideToMove == botSide) scheduleBot() else waitForPlayer()
    }

    private fun react(pm: PlayedMove) {
        val byBot = pm.moved.side == botSide
        when {
            pm.captured != null -> {
                val event = when {
                    byBot -> BotEvent.BOT_CAPTURES
                    pm.captured.type == PieceType.QUEEN -> BotEvent.BOT_LOSES_QUEEN
                    else -> BotEvent.BOT_LOSES_PIECE
                }
                say(event, force = pm.captured.type != PieceType.PAWN || bot.temperament == Temperament.FIERY)
            }
            byBot && pm.givesCheck -> say(BotEvent.BOT_CHECKS)
            !byBot && pm.givesCheck -> say(BotEvent.BOT_IN_CHECK)
            else -> if (_mood.value == Mood.THINKING) _mood.value = Mood.NEUTRAL
        }
    }

    private fun scheduleBot() {
        botJob?.cancel()
        val plyAtStart = controller.game.history.size
        botJob = viewModelScope.launch {
            val previousMood = _mood.value
            val started = System.currentTimeMillis()
            delay(150)
            if (_mood.value == previousMood && controller.game.history.lastOrNull()?.captured == null) {
                _mood.value = Mood.THINKING
            }
            val (decision, lines) = brain.decide(bot, controller.game.position)
            val eval = decision.evalCp
            val before = lastBotEval
            if (eval != null && before != null && eval - before > 250 && eval > 150) say(BotEvent.PLAYER_BLUNDER)
            var think = (bot.thinkMs + Random.nextInt(BoardFeel.BOT_DELAY_MIN_MS, BoardFeel.BOT_DELAY_MAX_MS)).toLong()
            if (!time.unlimited && prefs.humanPace.value) {
                val pos = controller.game.position
                think = HumanPace.thinkMs(pos, lines, decision.move, _clocks.value.of(botSide),
                    HumanPace.Clock(time.initialMs, time.incrementMs), plyAtStart, bot.elo,
                    controller.game.isRecapture(decision.move))
            }
            val wait = think - (System.currentTimeMillis() - started)
            if (wait > 0) delay(wait)
            if (_mood.value == Mood.THINKING) _mood.value = Mood.NEUTRAL
            if (controller.game.history.size != plyAtStart || controller.game.outcome != null) return@launch
            lastBotEval = lines.firstOrNull { it.move == decision.move }?.cp ?: eval
            controller.applyExternal(decision.move)
        }
    }

    private fun startClock() {
        viewModelScope.launch {
            var last = System.currentTimeMillis()
            while (isActive) {
                delay(100)
                val now = System.currentTimeMillis()
                val dt = now - last
                last = now
                val g = controller.game
                if (g.outcome != null || g.history.isEmpty()) continue
                val side = g.position.sideToMove
                val c = _clocks.value
                val left = (c.of(side) - dt).coerceAtLeast(0)
                _clocks.value = if (side == Side.WHITE) c.copy(whiteMs = left) else c.copy(blackMs = left)
                if (left == 0L) {
                    botJob?.cancel()
                    g.timeout(side)
                    controller.refresh()
                    finish()
                }
            }
        }
    }

    private fun finish() {
        idleJob?.cancel()
        val o = controller.game.outcome ?: return
        if (_result.value != null) return
        botJob?.cancel()
        _result.value = o
        onMistakes(controller.game, playerSide, false)
        val winner = o.winner
        when (winner) {
            botSide -> say(BotEvent.BOT_WINS, force = true)
            playerSide -> {
                say(BotEvent.BOT_LOSES, force = true)
                // a escada de bots avança só no xadrez normal
                if (variant == Variants.STANDARD) {
                    prefs.markBeaten(bot.id)
                    prefs.unlockUpTo(Bots.all.indexOf(bot) + 2)
                }
            }
            else -> say(BotEvent.DRAW, force = true)
        }
    }

    /** Volta o último lance do jogador (e a resposta do bot, se já veio). */
    fun undo() {
        if (_result.value != null) return
        val g = controller.game
        if (g.history.none { it.moved.side == playerSide }) return
        botJob?.cancel()
        onMistakes(g, playerSide, true)
        controller.onGameChanged = null
        if (g.history.lastOrNull()?.moved?.side == botSide) controller.undo()
        controller.undo()
        controller.onGameChanged = ::onChanged
        lastBotEval = null
        _mood.value = Mood.SMUG
        waitForPlayer()
    }

    fun resign() {
        if (_result.value != null) return
        controller.game.resign(playerSide)
        controller.refresh()
        finish()
    }

    /** Saiu no meio da partida: os erros feitos até aqui também contam. */
    override fun onCleared() {
        if (_result.value == null) onMistakes(controller.game, playerSide, false)
    }

    val canUndo: Boolean get() = _result.value == null && controller.game.history.any { it.moved.side == playerSide }

    private companion object {
        const val MIN_GAP_MS = 1500L
    }
}
