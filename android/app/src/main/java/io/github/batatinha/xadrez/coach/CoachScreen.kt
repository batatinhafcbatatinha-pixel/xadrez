package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.plataforma.contextoAtual
import io.github.batatinha.xadrez.plataforma.AoVoltar
import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.audio.BoardFeedback
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.coach.AnalysisBoard
import io.github.batatinha.xadrez.coach.AnalysisOptions
import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.bots.PersonaFace
import io.github.batatinha.xadrez.bots.SpeechBubble
import io.github.batatinha.xadrez.game.PromotionPicker
import io.github.batatinha.xadrez.match.ClockPill
import io.github.batatinha.xadrez.match.Clocks
import io.github.batatinha.xadrez.rules.Outcome
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.winner
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun CoachScreen(
    vm: CoachViewModel,
    theme: BoardTheme,
    onExit: () -> Unit,
    onRematch: () -> Unit,
    onHome: () -> Unit,
) {
    val ctx = contextoAtual()
    val feedbackSounds = remember { BoardFeedback(ctx) }
    val voice = remember { CoachVoice(ctx) }
    DisposableEffect(Unit) {
        onDispose {
            feedbackSounds.release()
            voice.release()
        }
    }
    val state by vm.controller.state.collectAsState()
    val speech by vm.speech.collectAsState()
    val mood by vm.mood.collectAsState()
    val feedback by vm.feedback.collectAsState()
    val hint by vm.hint.collectAsState()
    val voiceOn by vm.voice.collectAsState()
    val clocks by vm.clocks.collectAsState()
    val result by vm.result.collectAsState()
    val stats by vm.stats.collectAsState()
    io.github.batatinha.xadrez.match.BindPremoves(vm.controller)
    io.github.batatinha.xadrez.match.LowTimeAlarm(clocks.of(vm.playerSide), vm.time,
        myTurn = result == null && state.position.sideToMove == vm.playerSide, sounds = feedbackSounds.sounds)
    var confirmResign by remember { mutableStateOf(false) }
    var showResult by remember { mutableStateOf(false) }
    var showAnalysis by remember { mutableStateOf(false) }
    LaunchedEffect(confirmResign) {
        if (confirmResign) {
            delay(3000)
            confirmResign = false
        }
    }
    LaunchedEffect(result) {
        if (result != null) {
            delay(900)
            showResult = true
        }
    }
    LaunchedEffect(speech.serial, voiceOn) {
        if (voiceOn && speech.narration.isNotBlank()) voice.speak(speech.narration, vm.coach) else voice.stop()
    }
    val exit = {
        voice.stop()
        onExit()
    }
    AoVoltar {
        if (showAnalysis) {
            showAnalysis = false
            showResult = true
        } else exit()
    }
    val turn = state.position.sideToMove

    if (showAnalysis) {
        CoachReviewScreen(
            vm, theme,
            onClose = {
                showAnalysis = false
                showResult = true
            },
        )
        return
    }

    Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CoachCloseButton(exit)
                Spacer(Modifier.width(8.dp))
                Text(vm.coach.name, style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
                Spacer(Modifier.width(8.dp))
                LevelPill(tr("Nível %s", vm.level.label))
                Spacer(Modifier.weight(1f))
                AnalysisOptions(compact = true)
                VoiceToggle(voiceOn, vm::toggleVoice)
            }
            Spacer(Modifier.weight(0.3f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PersonaFace(vm.coach.id, vm.coach.face, vm.coach.accent, vm.coach.accessory, mood, size = 78.dp)
                Spacer(Modifier.width(6.dp))
                if (speech.text.isNotBlank()) SpeechBubble(speech.text, Modifier.weight(1f))
            }
            InfoRow(vm, feedback, clocks, turn, active = result == null)
            AnalysisBoard(
                vm.controller, theme, flipped = vm.playerSide == Side.BLACK,
                effectsState = vm.effects, onEffect = { feedbackSounds.onEffect(it) },
            )
            Spacer(Modifier.weight(0.2f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChunkyButton(
                    when (hint?.stage) {
                        1 -> tr("Mais dica")
                        2 -> tr("Limpar")
                        else -> tr("Dica")
                    },
                    Cores.Azul,
                    { vm.hint() }, Modifier.weight(1f),
                    enabled = vm.canHint, horizontalPadding = 8.dp,
                )
                ChunkyButton(
                    tr("Desfazer"), Cores.Borda,
                    { voice.stop(); vm.undo() }, Modifier.weight(1f),
                    enabled = vm.canUndo, horizontalPadding = 8.dp,
                )
                if (result == null) {
                    ChunkyButton(
                        if (confirmResign) tr("Certeza?") else tr("Desistir"), Cores.Vermelho,
                        {
                            if (confirmResign) {
                                vm.resign()
                                confirmResign = false
                            } else confirmResign = true
                        },
                        Modifier.weight(1f), horizontalPadding = 8.dp,
                    )
                } else {
                    ChunkyButton(
                        tr("Análise"), Cores.Azul,
                        {
                            voice.stop()
                            showResult = false
                            showAnalysis = true
                        },
                        Modifier.weight(1f), horizontalPadding = 8.dp,
                    )
                    ChunkyButton(
                        tr("Resultado"), Cores.Verde, { showResult = true },
                        Modifier.weight(1f), horizontalPadding = 8.dp,
                    )
                }
            }
        }

        state.pendingPromotion?.let {
            PromotionPicker(turn, theme) { t -> vm.controller.choosePromotion(t) }
        }
        val r = result
        if (r != null && showResult) {
            CoachResultSheet(
                vm, r, mood, speech.text, stats,
                onRematch = {
                    voice.stop()
                    onRematch()
                },
                onHome = {
                    voice.stop()
                    onHome()
                },
                onAnalyze = {
                    voice.stop()
                    showResult = false
                    showAnalysis = true
                },
                onViewBoard = { showResult = false },
            )
        }
    }
}

@Composable
private fun CoachCloseButton(onClick: () -> Unit) {
    Canvas(Modifier.size(40.dp).clickable(onClick = onClick).padding(10.dp)) {
        drawLine(Cores.TextoSuave, Offset(0f, 0f), Offset(size.width, size.height), 8f, StrokeCap.Round)
        drawLine(Cores.TextoSuave, Offset(size.width, 0f), Offset(0f, size.height), 8f, StrokeCap.Round)
    }
}

@Composable
private fun LevelPill(text: String) {
    Text(
        text, style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave,
        modifier = Modifier.background(Cores.Superficie, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
internal fun VoiceToggle(on: Boolean, onToggle: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier.size(40.dp)
            .background(if (on) Cores.Azul.copy(alpha = 0.18f) else Cores.Superficie, RoundedCornerShape(10.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp)) {
            val c = if (on) Cores.Azul else Cores.TextoSuave
            val speaker = Path().apply {
                moveTo(size.width * 0.08f, size.height * 0.38f)
                lineTo(size.width * 0.28f, size.height * 0.38f)
                lineTo(size.width * 0.52f, size.height * 0.18f)
                lineTo(size.width * 0.52f, size.height * 0.82f)
                lineTo(size.width * 0.28f, size.height * 0.62f)
                lineTo(size.width * 0.08f, size.height * 0.62f)
                close()
            }
            drawPath(speaker, c)
            if (on) {
                drawArc(c, -45f, 90f, false, Offset(size.width * 0.42f, size.height * 0.28f), Size(size.width * 0.32f, size.height * 0.44f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
                drawArc(c, -45f, 90f, false, Offset(size.width * 0.44f, size.height * 0.14f), Size(size.width * 0.56f, size.height * 0.72f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
            } else {
                drawLine(c, Offset(size.width * 0.68f, size.height * 0.34f), Offset(size.width * 0.92f, size.height * 0.66f), 2.4.dp.toPx(), StrokeCap.Round)
                drawLine(c, Offset(size.width * 0.92f, size.height * 0.34f), Offset(size.width * 0.68f, size.height * 0.66f), 2.4.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun InfoRow(
    vm: CoachViewModel,
    feedback: CoachFeedback?,
    clocks: Clocks,
    turn: Side,
    active: Boolean,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 30.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!vm.time.unlimited) {
            ClockPill(clocks.of(vm.playerSide), active = active && turn == vm.playerSide)
        }
        AnimatedContent(
            targetState = feedback?.quality,
            transitionSpec = {
                (scaleIn(spring(dampingRatio = 0.55f, stiffness = 700f), initialScale = 0.7f) + fadeIn(tween(120))) togetherWith fadeOut(tween(80))
            },
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.weight(1f),
            label = "qualidade",
        ) { quality ->
            if (quality != null) {
                QualityBadge(quality)
            } else {
                Text(
                    when {
                        !active -> ""
                        turn == vm.playerSide -> tr("Sua vez")
                        else -> tr("Treinador pensando...")
                    },
                    style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave,
                )
            }
        }
        if (!vm.time.unlimited) {
            ClockPill(clocks.of(vm.botSide), active = active && turn == vm.botSide)
        }
    }
}

@Composable
private fun QualityBadge(quality: MoveQuality) {
    val color = when (quality) {
        MoveQuality.BEST -> Cores.Verde
        MoveQuality.GOOD -> Cores.Azul
        MoveQuality.INACCURACY -> Cores.Amarelo
        MoveQuality.MISTAKE -> Color(0xFFFF9600)
        MoveQuality.BLUNDER -> Cores.Vermelho
    }
    Row(
        Modifier.background(color.copy(alpha = 0.16f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(quality.label, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
    }
}

@Composable
private fun CoachResultSheet(
    vm: CoachViewModel,
    outcome: Outcome,
    mood: Mood,
    line: String,
    stats: CoachStats,
    onRematch: () -> Unit,
    onHome: () -> Unit,
    onAnalyze: () -> Unit,
    onViewBoard: () -> Unit,
) {
    val winner = outcome.winner
    val won = winner == vm.playerSide
    val title = when {
        won -> tr("Vitória!")
        winner != null -> tr("Derrota")
        else -> tr("Empate")
    }
    val reason = when (outcome) {
        is Outcome.Checkmate -> tr("por xeque-mate")
        is Outcome.Resign -> tr("por desistência")
        is Outcome.Timeout -> tr("o tempo acabou")
        Outcome.Stalemate -> tr("por afogamento")
        Outcome.Threefold -> tr("por repetição")
        Outcome.FiftyMoves -> tr("pela regra dos 50 lances")
        Outcome.Insufficient -> tr("material insuficiente")
        is Outcome.VariantWin -> tr(outcome.reason)
        is Outcome.VariantDraw -> tr(outcome.reason)
    }
    fun qtd(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"
    val resumo = buildList {
        if (stats.best > 0) add(qtd(stats.best, tr("ótimo"), tr("ótimos")))
        if (stats.good > 0) add(qtd(stats.good, tr("bom"), tr("bons")))
        if (stats.inaccuracy > 0) add(qtd(stats.inaccuracy, tr("imprecisão"), tr("imprecisões")))
        if (stats.mistake > 0) add(qtd(stats.mistake, tr("erro"), tr("erros")))
        if (stats.blunder > 0) add(qtd(stats.blunder, tr("vacilo"), tr("vacilos")))
    }.joinToString(" · ")

    val slide = remember { Animatable(1f) }
    val confetti = remember { Animatable(0f) }
    LaunchedEffect(Unit) { slide.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 400f)) }
    LaunchedEffect(Unit) { if (won) confetti.animateTo(1f, tween(2200, easing = LinearEasing)) }
    val pieces = remember {
        val cores = listOf(Cores.Verde, Cores.Azul, Cores.Amarelo, Cores.Roxo, Cores.Vermelho)
        List(80) { Triple(Offset(Random.nextFloat(), -Random.nextFloat() * 0.7f), cores.random(), Random.nextFloat()) }
    }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.BottomCenter) {
        if (won) {
            Canvas(Modifier.fillMaxSize()) {
                val t = confetti.value
                for ((start, color, spin) in pieces) {
                    val p = Offset(start.x * size.width, (start.y + t * 1.7f) * size.height)
                    rotate(spin * 900f * t, p) { drawRect(color, p, Size(16f, 28f), alpha = 1f - t * t) }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().offset(y = (slide.value * 500).dp)
                .background(Cores.Superficie, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.displayLarge, color = if (won) Cores.Verde else Cores.Texto)
            Text(reason, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSuave)
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PersonaFace(vm.coach.id, vm.coach.face, vm.coach.accent, vm.coach.accessory, mood, size = 64.dp)
                Spacer(Modifier.width(6.dp))
                SpeechBubble(line, Modifier.weight(1f))
            }
            if (resumo.isNotEmpty()) {
                Text(resumo, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave, textAlign = TextAlign.Center)
            }
            if (stats.hints > 0) {
                Text(tr("Dicas usadas: %s", stats.hints), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave)
            }
            ChunkyButton(tr("Analisar partida"), Cores.Azul, onAnalyze, Modifier.fillMaxWidth())
            ChunkyButton(tr("Revanche"), Cores.Verde, onRematch, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChunkyButton(tr("Ver tabuleiro"), Cores.Borda, onViewBoard, Modifier.weight(1f))
                ChunkyButton(tr("Início"), Cores.Azul, onHome, Modifier.weight(1f))
            }
            Spacer(Modifier.heightIn(min = 4.dp))
        }
    }
}
