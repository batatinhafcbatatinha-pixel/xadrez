package io.github.batatinha.xadrez.game

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.batatinha.xadrez.audio.BoardFeedback
import io.github.batatinha.xadrez.board.BoardEffect
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.variants.ChecksIndicator
import io.github.batatinha.xadrez.variants.Pocket
import io.github.batatinha.xadrez.board.BoardThemes
import io.github.batatinha.xadrez.board.ChessBoard
import io.github.batatinha.xadrez.board.EffectsLayerState
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlinx.coroutines.delay

@Composable
fun LocalGameScreen(
    vm: LocalGameViewModel = viewModel(),
    theme: BoardTheme = BoardThemes.NOITE,
    onExit: (() -> Unit)? = null,
    variant: Variant = Variants.STANDARD,
) {
    remember(variant) { vm.ensureVariant(variant); 0 }
    if (onExit != null) androidx.activity.compose.BackHandler { onExit() }
    val controller by vm.controllerFlow.collectAsState()
    val rotate by vm.rotateBlack.collectAsState()
    val ctx = LocalContext.current
    val feedback = remember { BoardFeedback(ctx) }
    DisposableEffect(Unit) { onDispose { feedback.release() } }
    val effects = remember { EffectsLayerState() }

    key(controller) {
        val state by controller.state.collectAsState()
        val game = controller.game
        val outcome = game.outcome
        var dismissed by remember(outcome) { mutableStateOf(false) }
        var confirmResign by remember { mutableStateOf(false) }
        LaunchedEffect(confirmResign) { if (confirmResign) { delay(3000); confirmResign = false } }
        val balance = remember(state) { game.materialBalance() }
        val turn = state.position.sideToMove

        Box(Modifier.fillMaxSize().background(theme.background)) {
            Column(
                Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    if (onExit != null) {
                        androidx.compose.foundation.Canvas(Modifier.size(40.dp).clickable(onClick = onExit).padding(10.dp)) {
                            drawLine(Cores.TextoSuave, androidx.compose.ui.geometry.Offset(0f, 0f), androidx.compose.ui.geometry.Offset(size.width, size.height), 8f, androidx.compose.ui.graphics.StrokeCap.Round)
                            drawLine(Cores.TextoSuave, androidx.compose.ui.geometry.Offset(size.width, 0f), androidx.compose.ui.geometry.Offset(0f, size.height), 8f, androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                    }
                    Text(if (variant == Variants.STANDARD) "2 Jogadores" else variant.name, style = MaterialTheme.typography.headlineMedium, color = Cores.Texto, modifier = Modifier.padding(4.dp))
                }
                Spacer(Modifier.weight(1f))
                PlayerStrip(
                    "Pretas", turn == Side.BLACK && outcome == null, -balance,
                    Modifier.graphicsLayer { rotationZ = if (rotate) 180f else 0f },
                )
                val v = game.variant
                if (v.checksToWin > 0) ChecksIndicator(state.position.checksBy(Side.BLACK), v.checksToWin, Modifier.graphicsLayer { rotationZ = if (rotate) 180f else 0f })
                if (v.drops) Pocket(
                    state.position, Side.BLACK, controller, theme, state.selectedDrop, canUse = state.interactive && turn == Side.BLACK,
                    Modifier.graphicsLayer { rotationZ = if (rotate) 180f else 0f },
                )
                ChessBoard(
                    controller, theme, flipped = false, rotateBlackPieces = rotate, effectsState = effects,
                    onEffect = { e -> feedback.onEffect(e) },
                )
                if (v.drops) Pocket(state.position, Side.WHITE, controller, theme, state.selectedDrop, canUse = state.interactive && turn == Side.WHITE)
                if (v.checksToWin > 0) ChecksIndicator(state.position.checksBy(Side.WHITE), v.checksToWin)
                PlayerStrip("Brancas", turn == Side.WHITE && outcome == null, balance)
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChunkyButton("Voltar", Cores.Azul, { vm.undo() }, Modifier.weight(1f), enabled = game.history.isNotEmpty())
                    ChunkyButton(if (rotate) "Desvirar" else "Virar", Cores.Roxo, { vm.toggleRotate() }, Modifier.weight(1f))
                    ChunkyButton(
                        if (confirmResign) "Certeza?" else "Desistir", Cores.Vermelho,
                        { if (confirmResign) { vm.resign(); confirmResign = false } else confirmResign = true },
                        Modifier.weight(1f), enabled = outcome == null,
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            state.pendingPromotion?.let {
                PromotionPicker(turn, theme, game.variant.promotions) { t -> controller.choosePromotion(t) }
            }
            if (outcome != null && !dismissed) {
                GameOverSheet(outcome, onPlayAgain = { vm.newGame(); controller.refresh() }, onViewBoard = { dismissed = true })
            }
        }
    }
}
