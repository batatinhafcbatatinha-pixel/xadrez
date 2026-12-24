package io.github.batatinha.xadrez.game

import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.board.drawPiece
import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.theme.Cores

/** Escolha da peça da promoção: cartões grandes que surgem com "pop". */
@Composable
fun PromotionPicker(
    side: Side,
    theme: BoardTheme,
    options: List<PieceType> = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
    onChoose: (PieceType?) -> Unit,
) {
    val pop = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 900f)) }
    Box(
        Modifier.fillMaxSize().background(Color(0xAA000000))
            .clickable(remember { MutableInteractionSource() }, null) { onChoose(null) },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.scale(pop.value)) {
            Text(tr("Promover peão"), style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                options.forEach { t ->
                    Box(
                        Modifier.weight(1f).aspectRatio(0.9f)
                            .background(lerp(Cores.Superficie, Color.Black, 0.3f), RoundedCornerShape(18.dp)),
                    ) {
                        Box(
                            Modifier.fillMaxSize().padding(bottom = 5.dp)
                                .background(Cores.Superficie, RoundedCornerShape(18.dp))
                                .clickable { onChoose(t) },
                        ) {
                            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                                drawPiece(
                                    Piece(side, t), Offset(size.width / 2, size.height / 2), size.minDimension,
                                    if (side == Side.WHITE) theme.whitePiece else theme.blackPiece,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
