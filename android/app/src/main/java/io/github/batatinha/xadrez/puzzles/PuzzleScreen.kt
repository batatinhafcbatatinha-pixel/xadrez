package io.github.batatinha.xadrez.puzzles

import io.github.batatinha.xadrez.plataforma.contextoAtual
import io.github.batatinha.xadrez.plataforma.AoVoltar
import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.audio.BoardFeedback
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.board.ChessBoard
import io.github.batatinha.xadrez.board.drawPiece
import io.github.batatinha.xadrez.game.PromotionPicker
import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlin.random.Random

private val ELOGIOS = listOf("Muito bem!", "Incrível!", "Mandou bem!", "Perfeito!", "Que visão!", "Brilhante!", "Arrasou!")
private val CONSOLOS = listOf("Quase!", "Não foi dessa vez", "Ops!", "Por pouco!")

@Composable
fun PuzzleScreen(vm: PuzzleViewModel, theme: BoardTheme, onExit: () -> Unit) {
    val ctx = contextoAtual()
    val feedback = remember { BoardFeedback(ctx) }
    DisposableEffect(Unit) { onDispose { feedback.release() } }
    val ui by vm.ui.collectAsState()
    val combo by vm.comboSound.collectAsState()
    LaunchedEffect(combo) { if (combo.first > 0) feedback.sounds.combo(combo.first) }
    AoVoltar { onExit() }

    if (ui.phase == PuzzlePhase.SESSION_END) {
        SessionEnd(vm, ui, onExit)
        return
    }

    Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(40.dp).clickable(onClick = onExit).padding(10.dp)) {
                    drawLine(Cores.TextoSuave, Offset(0f, 0f), Offset(size.width, size.height), 8f, StrokeCap.Round)
                    drawLine(Cores.TextoSuave, Offset(size.width, 0f), Offset(0f, size.height), 8f, StrokeCap.Round)
                }
                Spacer(Modifier.width(8.dp))
                ProgressBar(ui.sessionIndex + if (ui.phase == PuzzlePhase.SOLVED) 1 else 0, PuzzleViewModel.SESSION_SIZE, Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                ComboFlame(ui.combo)
            }
            Spacer(Modifier.weight(0.3f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(44.dp)) {
                    val c = if (ui.playerSide == Side.WHITE) theme.whitePiece else theme.blackPiece
                    drawPiece(Piece(ui.playerSide, PieceType.KING), Offset(size.width / 2, size.height / 2), size.width, c)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(ui.puzzle.headline(), style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
                    Text(
                        if (ui.playerSide == Side.WHITE) tr("Você joga de brancas · nível %s", ui.puzzle.rating) else tr("Você joga de pretas · nível %s", ui.puzzle.rating),
                        style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSuave,
                    )
                }
            }
            key(ui.serial) {
                ChessBoard(
                    ui.controller, theme, flipped = ui.playerSide == Side.BLACK, effectsState = vm.effects,
                    guide = ui.guide,
                    onEffect = { feedback.onEffect(it) },
                )
            }
            Row {
                Text(tr("Seu rating: %s", ui.rating), style = MaterialTheme.typography.titleMedium, color = Cores.TextoSuave)
            }
            Spacer(Modifier.weight(1f))
            if (ui.phase == PuzzlePhase.PLAYING || ui.phase == PuzzlePhase.INTRO) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChunkyButton(tr("Dica"), Cores.Azul, { vm.hint() }, Modifier.weight(1f), enabled = ui.phase == PuzzlePhase.PLAYING)
                    ChunkyButton(tr("Pular"), Cores.Borda, { vm.next() }, Modifier.weight(1f))
                }
            } else Spacer(Modifier.height(56.dp))
        }

        ui.controller.state.collectAsState().value.pendingPromotion?.let {
            PromotionPicker(ui.playerSide, theme) { t -> ui.controller.choosePromotion(t) }
        }

        AnimatedVisibility(
            visible = ui.phase != PuzzlePhase.INTRO && ui.phase != PuzzlePhase.PLAYING,
            enter = slideInVertically(spring(dampingRatio = 0.75f, stiffness = 500f)) { it },
            exit = slideOutVertically(tween(150)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FeedbackBanner(ui, onContinue = { vm.next() }, onRetry = { vm.retry() }, onShow = { vm.showAnswer() })
        }
    }
}

@Composable
private fun ProgressBar(done: Int, total: Int, modifier: Modifier) {
    val f by animateFloatAsState(done.toFloat() / total, spring(dampingRatio = 0.6f, stiffness = 200f), label = "progresso")
    Box(modifier.height(18.dp).clip(RoundedCornerShape(9.dp)).background(Cores.Borda)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width * f
            if (w > 0) {
                drawRoundRect(Cores.Verde, size = Size(w, size.height), cornerRadius = CornerRadius(size.height / 2))
                drawRoundRect(Color(0x55FFFFFF), topLeft = Offset(size.height * 0.4f, size.height * 0.22f),
                    size = Size((w - size.height * 0.8f).coerceAtLeast(0f), size.height * 0.22f), cornerRadius = CornerRadius(size.height))
            }
        }
    }
}

@Composable
private fun ComboFlame(combo: Int) {
    val pop = remember { Animatable(1f) }
    LaunchedEffect(combo) { if (combo > 0) { pop.snapTo(1.4f); pop.animateTo(1f, spring(dampingRatio = 0.35f)) } }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.scale(pop.value)) {
        Canvas(Modifier.size(22.dp, 26.dp)) {
            val col = if (combo > 0) Color(0xFFFF9600) else Cores.Borda
            val inner = if (combo > 0) Cores.Amarelo else lerp(Cores.Borda, Color.White, 0.1f)
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.5f, 0f)
                cubicTo(size.width * 1.1f, size.height * 0.45f, size.width, size.height, size.width * 0.5f, size.height)
                cubicTo(0f, size.height, -size.width * 0.1f, size.height * 0.45f, size.width * 0.5f, 0f)
            }
            drawPath(p, col)
            drawCircle(inner, size.width * 0.22f, Offset(size.width * 0.5f, size.height * 0.68f))
        }
        Spacer(Modifier.width(4.dp))
        Text("$combo", style = MaterialTheme.typography.titleMedium, color = if (combo > 0) Color(0xFFFF9600) else Cores.TextoSuave)
    }
}

/** Aviso do rodapé: acerto, erro (com as três saídas) ou a solução sendo mostrada. */
@Composable
private fun FeedbackBanner(ui: PuzzleUi, onContinue: () -> Unit, onRetry: () -> Unit, onShow: () -> Unit) {
    val good = ui.phase == PuzzlePhase.SOLVED
    val showing = ui.phase == PuzzlePhase.SHOWING || ui.phase == PuzzlePhase.SHOWN
    val color = if (good) Cores.Verde else if (showing) Cores.Azul else Cores.Vermelho
    val bg = if (good) Color(0xFF203D10) else if (showing) Color(0xFF12303F) else Color(0xFF451B1B)
    val title = remember(ui.serial, good, showing) {
        if (good) tr(ELOGIOS.random()) else if (showing) tr("A jogada certa") else tr(CONSOLOS.random())
    }
    Column(
        Modifier.fillMaxWidth().background(bg).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp)) {
                drawCircle(color)
                val stroke = size.width * 0.12f
                val path = androidx.compose.ui.graphics.Path()
                fun at(x: Float, y: Float) = Offset(size.width * x, size.height * y)
                when {
                    good -> {
                        path.moveTo(size.width * 0.28f, size.height * 0.52f); path.lineTo(size.width * 0.44f, size.height * 0.68f); path.lineTo(size.width * 0.74f, size.height * 0.36f)
                        drawPath(path, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = StrokeCap.Round))
                    }
                    showing -> {
                        drawLine(Color.White, at(0.28f, 0.5f), at(0.7f, 0.5f), stroke, StrokeCap.Round)
                        drawLine(Color.White, at(0.54f, 0.32f), at(0.72f, 0.5f), stroke, StrokeCap.Round)
                        drawLine(Color.White, at(0.54f, 0.68f), at(0.72f, 0.5f), stroke, StrokeCap.Round)
                    }
                    else -> {
                        drawLine(Color.White, at(0.3f, 0.3f), at(0.7f, 0.7f), stroke, StrokeCap.Round)
                        drawLine(Color.White, at(0.7f, 0.3f), at(0.3f, 0.7f), stroke, StrokeCap.Round)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.headlineMedium, color = color)
                val sub = when {
                    good && ui.ratingDelta > 0 -> tr("Rating +%s", ui.ratingDelta)
                    good -> tr("Resolvido!")
                    // um espaço segura a altura enquanto o primeiro lance não aparece
                    showing -> ui.answer ?: " "
                    else -> tr("Não era essa a jogada") + if (ui.ratingDelta < 0) tr(" · rating %s", ui.ratingDelta) else ""
                }
                Text(sub, style = MaterialTheme.typography.bodyLarge, color = color)
            }
        }
        when {
            good -> ChunkyButton(tr("Continuar"), color, onContinue, Modifier.fillMaxWidth())
            showing -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChunkyButton(tr("Ver de novo"), Cores.Borda, onShow, Modifier.weight(1f), enabled = ui.phase == PuzzlePhase.SHOWN, horizontalPadding = 8.dp)
                ChunkyButton(tr("Próximo"), color, onContinue, Modifier.weight(1f), horizontalPadding = 8.dp)
            }
            else -> {
                ChunkyButton(tr("Tentar de novo"), color, onRetry, Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChunkyButton(tr("Mostrar jogada"), Cores.Azul, onShow, Modifier.weight(1.6f), horizontalPadding = 8.dp)
                    ChunkyButton(tr("Pular"), Cores.Borda, onContinue, Modifier.weight(1f), horizontalPadding = 8.dp)
                }
            }
        }
    }
}

@Composable
private fun SessionEnd(vm: PuzzleViewModel, ui: PuzzleUi, onExit: () -> Unit) {
    val confetti = remember { Animatable(0f) }
    LaunchedEffect(Unit) { confetti.animateTo(1f, tween(2400, easing = LinearEasing)) }
    val pieces = remember {
        val cores = listOf(Cores.Verde, Cores.Azul, Cores.Amarelo, Cores.Roxo, Cores.Vermelho)
        List(90) { Triple(Offset(Random.nextFloat(), -Random.nextFloat() * 0.7f), cores.random(), Random.nextFloat()) }
    }
    val change = vm.sessionRatingChange
    Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
        Canvas(Modifier.fillMaxSize()) {
            val t = confetti.value
            for ((start, color, spin) in pieces) {
                val p = Offset(start.x * size.width, (start.y + t * 1.7f) * size.height)
                rotate(spin * 900f * t, p) { drawRect(color, p, Size(16f, 28f), alpha = 1f - t * t) }
            }
        }
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Text(tr("Sessão completa"), style = MaterialTheme.typography.displayLarge, color = Cores.Texto)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(tr("ACERTOS"), "${ui.sessionCorrect}/${PuzzleViewModel.SESSION_SIZE}", Cores.Verde, Modifier.weight(1f))
                StatCard(tr("RATING"), "${ui.rating}", Cores.Azul, Modifier.weight(1f))
                StatCard(tr("VARIAÇÃO"), (if (change >= 0) "+" else "") + change, if (change >= 0) Cores.Verde else Cores.Vermelho, Modifier.weight(1f))
            }
            Spacer(Modifier.height(24.dp))
            ChunkyButton(tr("Mais puzzles"), Cores.Verde, { vm.newSession() }, Modifier.fillMaxWidth())
            ChunkyButton(tr("Início"), Cores.Borda, onExit, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier.background(Cores.Superficie, RoundedCornerShape(14.dp)).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave)
    }
}
