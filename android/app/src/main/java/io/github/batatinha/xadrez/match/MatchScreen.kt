package io.github.batatinha.xadrez.match

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.audio.BoardFeedback
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.coach.AnalysisBoard
import io.github.batatinha.xadrez.coach.AnalysisOptions
import io.github.batatinha.xadrez.board.EffectsLayerState
import io.github.batatinha.xadrez.bots.BotFace
import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.bots.SpeechBubble
import io.github.batatinha.xadrez.game.MaterialPill
import io.github.batatinha.xadrez.game.PromotionPicker
import io.github.batatinha.xadrez.rules.Outcome
import io.github.batatinha.xadrez.coach.GameReviewScreen
import io.github.batatinha.xadrez.coach.RecordedVoice
import io.github.batatinha.xadrez.coach.VoiceToggle
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.variants.ChecksIndicator
import io.github.batatinha.xadrez.variants.Pocket
import io.github.batatinha.xadrez.rules.winner
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun MatchScreen(vm: MatchViewModel, theme: BoardTheme, onExit: () -> Unit, onRematch: () -> Unit) {
    val ctx = LocalContext.current
    val feedback = remember { BoardFeedback(ctx) }
    DisposableEffect(Unit) { onDispose { feedback.release() } }
    val effects = remember { EffectsLayerState().apply { perspective = vm.playerSide } }
    val state by vm.controller.state.collectAsState()
    val speech by vm.speech.collectAsState()
    val voice = remember { RecordedVoice(ctx) }
    var voiceOn by remember(vm) { mutableStateOf(vm.voiceEnabled) }
    DisposableEffect(voice) { onDispose { voice.stop() } }
    LaunchedEffect(speech.serial, voiceOn) {
        if (voiceOn) voice.play(vm.bot.id, speech.text, vm.bot.temperament, speech.capture) else voice.stop()
    }
    val mood by vm.mood.collectAsState()
    val clocks by vm.clocks.collectAsState()
    val result by vm.result.collectAsState()
    val thinking by vm.thinking.collectAsState()
    BindPremoves(vm.controller)
    LowTimeAlarm(clocks.of(vm.playerSide), vm.time,
        myTurn = result == null && state.position.sideToMove == vm.playerSide, sounds = feedback.sounds)
    var confirmResign by remember { mutableStateOf(false) }
    var showResult by remember(result) { mutableStateOf(result != null) }
    LaunchedEffect(confirmResign) { if (confirmResign) { delay(3000); confirmResign = false } }
    LaunchedEffect(result) { if (result != null) { delay(900); showResult = true } }
    BackHandler { onExit() }
    var reviewing by remember(vm) { mutableStateOf(false) }
    val openReview: () -> Unit = {
        voice.stop()
        vm.review.start()
        reviewing = true
    }
    if (reviewing) {
        val review by vm.review.state.collectAsState()
        GameReviewScreen(review, vm.controller.game.start, vm.playerSide, vm.bot.name, theme,
            onClose = { reviewing = false; showResult = true },
        ) { reaction -> BotFace(vm.bot, reaction, size = 52.dp) }
        return
    }

    val balance = remember(state) { vm.controller.game.materialBalance() }
    val mine = if (vm.playerSide == Side.WHITE) balance else -balance
    val turn = state.position.sideToMove

    Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // topo: fechar + pontos
            Row(verticalAlignment = Alignment.CenterVertically) {
                CloseButton(onExit)
                Spacer(Modifier.width(12.dp))
                PointsBar(mine)
                Spacer(Modifier.weight(1f))
                AnalysisOptions(compact = true)
                VoiceToggle(voiceOn) {
                    voiceOn = !voiceOn
                    vm.voiceEnabled = voiceOn
                }
                if (vm.variant != Variants.STANDARD) {
                    Spacer(Modifier.weight(1f))
                    Text(vm.variant.name, style = MaterialTheme.typography.titleMedium, color = Cores.Amarelo)
                }
            }
            Spacer(Modifier.weight(0.4f))
            // bot
            Row(verticalAlignment = Alignment.CenterVertically) {
                BotFace(vm.bot, mood, size = 76.dp)
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    SpeechBubble(speech.text)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(vm.bot.name, style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
                Spacer(Modifier.width(10.dp))
                MaterialPill((-mine).coerceAtLeast(0))
                Spacer(Modifier.width(8.dp))
                if (thinking) ThinkingDots()
                if (vm.variant.checksToWin > 0) ChecksIndicator(state.position.checksBy(vm.botSide), vm.variant.checksToWin)
                Spacer(Modifier.weight(1f))
                if (!vm.time.unlimited) ClockPill(clocks.of(vm.botSide), active = turn == vm.botSide && result == null)
            }
            if (vm.variant.drops) Pocket(state.position, vm.botSide, vm.controller, theme, null, canUse = false)
            AnalysisBoard(
                vm.controller, theme, flipped = vm.playerSide == Side.BLACK, effectsState = effects,
                onEffect = { feedback.onEffect(it) },
            )
            if (vm.variant.drops) Pocket(state.position, vm.playerSide, vm.controller, theme, state.selectedDrop, canUse = state.interactive)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Você", style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
                Spacer(Modifier.width(10.dp))
                MaterialPill(mine.coerceAtLeast(0))
                if (vm.variant.checksToWin > 0) { Spacer(Modifier.width(10.dp)); ChecksIndicator(state.position.checksBy(vm.playerSide), vm.variant.checksToWin) }
                Spacer(Modifier.weight(1f))
                if (!vm.time.unlimited) ClockPill(clocks.of(vm.playerSide), active = turn == vm.playerSide && result == null)
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (result == null) {
                    ChunkyButton("Voltar", Cores.Azul, { vm.undo() }, Modifier.weight(1f), enabled = vm.canUndo && state.interactive)
                    ChunkyButton(
                        if (confirmResign) "Certeza?" else "Desistir", Cores.Vermelho,
                        { if (confirmResign) { vm.resign(); confirmResign = false } else confirmResign = true },
                        Modifier.weight(1f),
                    )
                } else {
                    ChunkyButton("Análise", Cores.Azul, openReview, Modifier.weight(1f))
                    ChunkyButton("Resultado", Cores.Verde, { showResult = true }, Modifier.weight(1f))
                }
            }
        }

        state.pendingPromotion?.let { PromotionPicker(turn, theme, vm.variant.promotions) { t -> vm.controller.choosePromotion(t) } }
        val r = result
        if (r != null && showResult) {
            MatchResultSheet(vm, r, mood, speech.text, onRematch = onRematch, onHome = onExit, onViewBoard = { showResult = false }, onAnalyze = openReview)
        }
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit) {
    Canvas(Modifier.size(40.dp).clickable(onClick = onClick).padding(10.dp)) {
        drawLine(Cores.TextoSuave, Offset(0f, 0f), Offset(size.width, size.height), 8f, StrokeCap.Round)
        drawLine(Cores.TextoSuave, Offset(size.width, 0f), Offset(0f, size.height), 8f, StrokeCap.Round)
    }
}

/** Barra de pontos estilo Duolingo: verde quando você está na frente, vermelha quando atrás. */
@Composable
private fun PointsBar(points: Int) {
    val color = when {
        points > 0 -> Cores.Verde
        points < 0 -> Cores.Vermelho
        else -> Cores.Borda
    }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(points) { pop.snapTo(1.25f); pop.animateTo(1f, spring(dampingRatio = 0.4f)) }
    Row(
        Modifier.background(Cores.Superficie, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(14.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        val label = when {
            points > 0 -> "+$points PONTOS"
            points < 0 -> "$points PONTOS"
            else -> "0 PONTOS"
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (points == 0) Cores.TextoSuave else color,
            modifier = Modifier.offset(y = ((1 - pop.value) * 6).dp))
    }
}

@Composable
private fun ThinkingDots() {
    val t by rememberInfiniteTransition(label = "pensando").animateFloat(0f, 3f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "pontos")
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(3) { i ->
            val a = if (t.toInt() == i) 1f else 0.3f
            Box(Modifier.size(7.dp).alpha(a).background(Cores.TextoSuave, CircleShape))
        }
    }
}

@Composable
fun ClockPill(ms: Long, active: Boolean) {
    val low = ms < 20_000
    val pulse by rememberInfiniteTransition(label = "relogio").animateFloat(1f, 0.55f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "pulso")
    val bg = when {
        active && low -> Cores.Vermelho
        active -> Color.White
        else -> Cores.Superficie
    }
    val fg = when {
        active && low -> Color.White
        active -> Cores.Fundo
        else -> Cores.TextoSuave
    }
    val s = (ms + 999) / 1000
    val text = when {
        ms < 10_000 -> "0:%02d.%d".format(ms / 1000, (ms % 1000) / 100)
        s >= 3600 -> "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
        else -> "%d:%02d".format(s / 60, s % 60)
    }
    Box(
        Modifier.alpha(if (active && low) pulse else 1f).background(bg, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = fg)
    }
}

@Composable
private fun MatchResultSheet(
    vm: MatchViewModel, outcome: Outcome, mood: Mood, line: String,
    onRematch: () -> Unit, onHome: () -> Unit, onViewBoard: () -> Unit, onAnalyze: () -> Unit,
) {
    val winner = outcome.winner
    val won = winner == vm.playerSide
    val title = when {
        won -> "Vitória!"
        winner != null -> "Derrota"
        else -> "Empate"
    }
    val reason = when (outcome) {
        is Outcome.Checkmate -> "por xeque-mate"
        is Outcome.Resign -> "por desistência"
        is Outcome.Timeout -> "o tempo acabou"
        Outcome.Stalemate -> "por afogamento"
        Outcome.Threefold -> "por repetição"
        Outcome.FiftyMoves -> "pela regra dos 50 lances"
        Outcome.Insufficient -> "material insuficiente"
        is Outcome.VariantWin -> outcome.reason
        is Outcome.VariantDraw -> outcome.reason
    }
    val slide = remember { Animatable(1f) }
    val confetti = remember { Animatable(0f) }
    LaunchedEffect(Unit) { slide.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 400f)) }
    LaunchedEffect(Unit) { if (won) confetti.animateTo(1f, tween(2200, easing = LinearEasing)) }
    val pieces = remember {
        val cores = listOf(Cores.Verde, Cores.Azul, Cores.Amarelo, Cores.Roxo, Cores.Vermelho)
        List(80) { Triple(Offset(Random.nextFloat(), -Random.nextFloat() * 0.7f), cores.random(), Random.nextFloat()) }
    }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.BottomCenter) {
        if (won) Canvas(Modifier.fillMaxSize()) {
            val t = confetti.value
            for ((start, color, spin) in pieces) {
                val p = Offset(start.x * size.width, (start.y + t * 1.7f) * size.height)
                rotate(spin * 900f * t, p) { drawRect(color, p, Size(16f, 28f), alpha = 1f - t * t) }
            }
        }
        Column(
            Modifier.fillMaxWidth().offset(y = (slide.value * 500).dp)
                .background(Cores.Superficie, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, style = MaterialTheme.typography.displayLarge, color = if (won) Cores.Verde else Cores.Texto)
            Text(reason, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSuave)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                BotFace(vm.bot, mood, size = 64.dp)
                Spacer(Modifier.width(6.dp))
                SpeechBubble(line)
            }
            if (won) Text("Próximo desafio liberado!", style = MaterialTheme.typography.titleMedium, color = Cores.Amarelo, textAlign = TextAlign.Center)
            ChunkyButton("Analisar partida", Cores.Azul, onAnalyze, Modifier.fillMaxWidth())
            ChunkyButton("Revanche", Cores.Verde, onRematch, Modifier.fillMaxWidth().padding(top = 4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChunkyButton("Ver tabuleiro", Cores.Borda, onViewBoard, Modifier.weight(1f))
                ChunkyButton("Início", Cores.Azul, onHome, Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
