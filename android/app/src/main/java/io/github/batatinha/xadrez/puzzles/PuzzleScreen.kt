package io.github.batatinha.xadrez.puzzles

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.platform.LocalContext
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
    val ctx = LocalContext.current
    val feedback = remember { BoardFeedback(ctx) }
    DisposableEffect(Unit) { onDispose { feedback.release() } }
    val ui by vm.ui.collectAsState()
    val combo by vm.comboSound.collectAsState()
    LaunchedEffect(combo) { if (combo.first > 0) feedback.sounds.combo(combo.first) }
    BackHandler { onExit() }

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
                        (if (ui.playerSide == Side.WHITE) "Você joga de brancas" else "Você joga de pretas") + " · nível ${ui.puzzle.rating}",
                        style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSuave,
                    )
                }
            }
            key(ui.serial) {
                ChessBoard(
                    ui.controller, theme, flipped = ui.playerSide == Side.BLACK, effectsState = vm.effects,
                    onEffect = { feedback.onEffect(it) },
                )
            }
            Row {
                Text("Seu rating: ${ui.rating}", style = MaterialTheme.typography.titleMedium, color = Cores.TextoSuave)
            }
            Spacer(Modifier.weight(1f))
            if (ui.phase == PuzzlePhase.PLAYING || ui.phase == PuzzlePhase.INTRO) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChunkyButton("Dica", Cores.Azul, { vm.hint() }, Modifier.weight(1f), enabled = ui.phase == PuzzlePhase.PLAYING)
                    ChunkyButton("Pular", Cores.Borda, { vm.next() }, Modifier.weight(1f))
                }
            } else Spacer(Modifier.height(56.dp))
        }

        ui.controller.state.collectAsState().value.pendingPromotion?.let {
            PromotionPicker(ui.playerSide, theme) { t -> ui.controller.choosePromotion(t) }
        }

        AnimatedVisibility(
            visible = ui.phase == PuzzlePhase.SOLVED || ui.phase == PuzzlePhase.FAILED,
            enter = slideInVertically(spring(dampingRatio = 0.75f, stiffness = 500f)) { it },
            exit = slideOutVertically(tween(150)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FeedbackBanner(ui, onContinue = { vm.next() }, onRetry = { vm.retry() })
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

@Composable
private fun FeedbackBanner(ui: PuzzleUi, onContinue: () -> Unit, onRetry: () -> Unit) {
    val good = ui.phase == PuzzlePhase.SOLVED
    val color = if (good) Cores.Verde else Cores.Vermelho
    val bg = if (good) Color(0xFF203D10) else Color(0xFF451B1B)
    val title = remember(ui.serial, ui.phase) { if (good) ELOGIOS.random() else CONSOLOS.random() }
    Column(
        Modifier.fillMaxWidth().background(bg).navigationBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp)) {
                drawCircle(color)
                if (good) {
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width * 0.28f, size.height * 0.52f); lineTo(size.width * 0.44f, size.height * 0.68f); lineTo(size.width * 0.74f, size.height * 0.36f)
                    }
                    drawPath(p, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(size.width * 0.12f, cap = StrokeCap.Round))
                } else {
                    val k = size.width * 0.2f
                    val c = Offset(size.width / 2, size.height / 2)
                    drawLine(Color.White, c + Offset(-k, -k), c + Offset(k, k), size.width * 0.12f, StrokeCap.Round)
                    drawLine(Color.White, c + Offset(k, -k), c + Offset(-k, k), size.width * 0.12f, StrokeCap.Round)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.headlineMedium, color = color)
                val sub = when {
                    good && ui.ratingDelta > 0 -> "Rating +${ui.ratingDelta}"
                    good -> "Resolvido!"
                    ui.answerSan != null -> "O lance era ${ui.answerSan}" + if (ui.ratingDelta < 0) " · rating ${ui.ratingDelta}" else ""
                    else -> ""
                }
                if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.bodyLarge, color = color)
            }
        }
        if (good) ChunkyButton("Continuar", color, onContinue, Modifier.fillMaxWidth())
        else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ChunkyButton("De novo", Cores.Borda, onRetry, Modifier.weight(1f))
            ChunkyButton("Continuar", color, onContinue, Modifier.weight(1f))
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
            Text("Sessão completa!", style = MaterialTheme.typography.displayLarge, color = Cores.Amarelo)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("ACERTOS", "${ui.sessionCorrect}/${PuzzleViewModel.SESSION_SIZE}", Cores.Verde, Modifier.weight(1f))
                StatCard("RATING", "${ui.rating}", Cores.Azul, Modifier.weight(1f))
                StatCard("VARIAÇÃO", (if (change >= 0) "+" else "") + change, if (change >= 0) Cores.Verde else Cores.Vermelho, Modifier.weight(1f))
            }
            Spacer(Modifier.height(24.dp))
            ChunkyButton("Mais puzzles", Cores.Verde, { vm.newSession() }, Modifier.fillMaxWidth())
            ChunkyButton("Início", Cores.Borda, onExit, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, color: Color, modifier: Modifier) {
    Column(
        modifier.background(color, RoundedCornerShape(16.dp)).padding(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.padding(4.dp))
        Box(Modifier.fillMaxWidth().background(Cores.Fundo, RoundedCornerShape(13.dp)).padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        }
    }
}
