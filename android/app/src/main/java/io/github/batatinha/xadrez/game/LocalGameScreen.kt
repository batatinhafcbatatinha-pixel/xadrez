package io.github.batatinha.xadrez.game

import io.github.batatinha.xadrez.plataforma.contextoAtual
import io.github.batatinha.xadrez.plataforma.localGameViewModel
import io.github.batatinha.xadrez.plataforma.AoVoltar
import io.github.batatinha.xadrez.i18n.tr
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
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.audio.BoardFeedback
import io.github.batatinha.xadrez.board.BoardEffect
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.variants.ChecksIndicator
import io.github.batatinha.xadrez.variants.Pocket
import io.github.batatinha.xadrez.board.BoardThemes
import io.github.batatinha.xadrez.coach.AnalysisBoard
import io.github.batatinha.xadrez.coach.AnalysisOptions
import io.github.batatinha.xadrez.board.EffectsLayerState
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberCoroutineScope
import io.github.batatinha.xadrez.coach.GameReviewScreen
import io.github.batatinha.xadrez.coach.ReviewSession
import io.github.batatinha.xadrez.engine.ChessEngine

@Composable
fun LocalGameScreen(
    engine: ChessEngine,
    vm: LocalGameViewModel = localGameViewModel(),
    theme: BoardTheme = BoardThemes.NOITE,
    onExit: (() -> Unit)? = null,
    variant: Variant = Variants.STANDARD,
) {
    remember(variant) { vm.ensureVariant(variant); 0 }
    if (onExit != null) AoVoltar { onExit() }
    val controller by vm.controllerFlow.collectAsState()
    val rotate by vm.turnToPlayer.collectAsState()
    val ctx = contextoAtual()
    val feedback = remember { BoardFeedback(ctx) }
    DisposableEffect(Unit) { onDispose { feedback.release() } }
    val effects = remember { EffectsLayerState() }

    key(controller) {
        val state by controller.state.collectAsState()
        val game = controller.game
        val outcome = game.outcome
        var dismissed by remember(outcome) { mutableStateOf(false) }
        var reviewing by remember(outcome) { mutableStateOf(false) }
        val session = key(outcome) {
            val scope = rememberCoroutineScope()
            remember { ReviewSession(scope, game, Side.WHITE, engine) }
        }
        val openReview: () -> Unit = {
            session.start()
            reviewing = true
        }
        if (reviewing) {
            val review by session.state.collectAsState()
            GameReviewScreen(review, game.start, null, tr("Duelo · %s", variant.name), theme,
                onClose = { reviewing = false; dismissed = false })
        } else {
            var confirmResign by remember { mutableStateOf(false) }
            LaunchedEffect(confirmResign) { if (confirmResign) { delay(3000); confirmResign = false } }
            val balance = remember(state) { game.materialBalance() }
            val turn = state.position.sideToMove
            // cada pessoa numa ponta do celular: na vez das pretas tudo fica de frente para elas
            val facing = if (rotate && turn == Side.BLACK && outcome == null) Side.BLACK else Side.WHITE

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
                        Text(if (variant == Variants.STANDARD) tr("2 Jogadores") else variant.name, style = MaterialTheme.typography.headlineMedium, color = Cores.Texto, modifier = Modifier.weight(1f).padding(4.dp))
                        AnalysisOptions(compact = true)
                    }
                    Spacer(Modifier.weight(1f))
                    PlayerStrip(
                        tr("Pretas"), turn == Side.BLACK && outcome == null, -balance,
                        Modifier.graphicsLayer { rotationZ = if (rotate) 180f else 0f },
                    )
                    val v = game.variant
                    if (v.checksToWin > 0) ChecksIndicator(state.position.checksBy(Side.BLACK), v.checksToWin, Modifier.graphicsLayer { rotationZ = if (rotate) 180f else 0f })
                    if (v.drops) Pocket(
                        state.position, Side.BLACK, controller, theme, state.selectedDrop, canUse = state.interactive && turn == Side.BLACK,
                        Modifier.graphicsLayer { rotationZ = if (rotate) 180f else 0f },
                    )
                    AnalysisBoard(
                        controller, theme, flipped = false, facing = facing, effectsState = effects,
                        onEffect = { e -> feedback.onEffect(e) },
                    )
                    if (v.drops) Pocket(state.position, Side.WHITE, controller, theme, state.selectedDrop, canUse = state.interactive && turn == Side.WHITE)
                    if (v.checksToWin > 0) ChecksIndicator(state.position.checksBy(Side.WHITE), v.checksToWin)
                    PlayerStrip(tr("Brancas"), turn == Side.WHITE && outcome == null, balance)
                    Spacer(Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ChunkyButton(tr("Voltar"), Cores.Azul, { vm.undo() }, Modifier.weight(1f), enabled = game.history.isNotEmpty())
                        ChunkyButton(if (rotate) tr("Desvirar") else tr("Virar"), Cores.Roxo, { vm.toggleRotate() }, Modifier.weight(1f))
                        if (outcome != null) {
                            ChunkyButton(tr("Análise"), Cores.Azul, openReview, Modifier.weight(1f), horizontalPadding = 4.dp)
                        } else ChunkyButton(
                            if (confirmResign) tr("Certeza?") else tr("Desistir"), Cores.Vermelho,
                            { if (confirmResign) { vm.resign(); confirmResign = false } else confirmResign = true },
                            Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }

                state.pendingPromotion?.let {
                    Box(Modifier.graphicsLayer { rotationZ = if (facing == Side.BLACK) 180f else 0f }) {
                        PromotionPicker(turn, theme, game.variant.promotions) { t -> controller.choosePromotion(t) }
                    }
                }
                if (outcome != null && !dismissed) {
                    GameOverSheet(outcome, onPlayAgain = { vm.newGame(); controller.refresh() }, onViewBoard = { dismissed = true }, onAnalyze = openReview)
                }
            }
        }
    }
}
