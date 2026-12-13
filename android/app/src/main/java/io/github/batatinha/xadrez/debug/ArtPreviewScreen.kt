package io.github.batatinha.xadrez.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.board.BoardController
import io.github.batatinha.xadrez.board.BoardThemes
import io.github.batatinha.xadrez.board.ChessBoard
import io.github.batatinha.xadrez.board.EffectsLayerState
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.theme.Cores

/** Bancada de testes do tabuleiro (temporária, substituída pela tela de 2 jogadores). */
@Composable
fun ArtPreviewScreen() {
    val theme = BoardThemes.NOITE
    var fen by remember { mutableStateOf(Position.START.toFen()) }
    var round by remember { mutableStateOf(0) }
    val controller = remember(fen, round) { BoardController(Game(Position.fromFen(fen)), setOf(Side.WHITE, Side.BLACK)) }
    val effects = remember { EffectsLayerState() }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val feedback = remember { io.github.batatinha.xadrez.audio.BoardFeedback(ctx) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { feedback.release() } }
    Column(
        Modifier.fillMaxSize().background(theme.background).systemBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Bancada", style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
        Spacer(Modifier.weight(1f))
        key(controller) {
            ChessBoard(controller, theme, flipped = false, effectsState = effects, onEffect = { e ->
                feedback.onEffect(e)
                if (e is io.github.batatinha.xadrez.board.BoardEffect.AskPromotion) controller.choosePromotion(PieceType.QUEEN)
            })
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ChunkyButton("Início", Cores.Azul, onClick = { fen = Position.START.toFen(); round++ }, modifier = Modifier.weight(1f))
            ChunkyButton("Dama", Cores.Roxo, onClick = {
                fen = "r1b1kbnr/pppp1ppp/2n5/4p2q/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 0 1"; round++
            }, modifier = Modifier.weight(1f))
            ChunkyButton("Desfazer", Cores.Amarelo, onClick = { controller.undo() }, modifier = Modifier.weight(1f))
        }
    }
}
