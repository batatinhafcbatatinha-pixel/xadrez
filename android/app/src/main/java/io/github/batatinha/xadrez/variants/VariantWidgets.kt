package io.github.batatinha.xadrez.variants

import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.board.BoardController
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.board.drawPiece
import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.theme.Cores

private val POCKET_ORDER = listOf(PieceType.PAWN, PieceType.KNIGHT, PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN)

/** Bolso do crazyhouse: peças capturadas prontas para entrar. Toque para escolher, depois toque na casa. */
@Composable
fun Pocket(
    position: Position,
    side: Side,
    controller: BoardController,
    theme: BoardTheme,
    selected: PieceType?,
    canUse: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().height(48.dp).background(Cores.Superficie, RoundedCornerShape(12.dp)).padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (t in POCKET_ORDER) {
            val n = position.pocket(side, t)
            val sel = canUse && selected == t
            val s by animateFloatAsState(if (sel) 1.18f else 1f, spring(dampingRatio = 0.45f, stiffness = 700f), label = "bolso")
            Box(
                Modifier.weight(1f).height(42.dp)
                    .background(if (sel) Cores.SuperficieAlta else Color.Transparent, RoundedCornerShape(10.dp))
                    .border(1.5.dp, if (sel) Cores.Verde else Color.Transparent, RoundedCornerShape(10.dp))
                    .alpha(if (n == 0) 0.25f else 1f)
                    .clickable(enabled = canUse && n > 0) { controller.pickDrop(t) },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(34.dp).scale(s)) {
                    drawPiece(Piece(side, t), Offset(size.width / 2, size.height / 2), size.width,
                        if (side == Side.WHITE) theme.whitePiece else theme.blackPiece)
                }
                if (n > 1) Text(
                    "$n", style = MaterialTheme.typography.labelMedium, color = Color.White,
                    modifier = Modifier.align(Alignment.TopEnd).background(Cores.Vermelho, CircleShape).padding(horizontal = 5.dp),
                )
            }
        }
    }
}

/** Bolinhas de xeques dados (três xeques). */
@Composable
fun ChecksIndicator(given: Int, total: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(total) { i ->
            val on = i < given
            val s by animateFloatAsState(if (on) 1f else 0.8f, spring(dampingRatio = 0.35f, stiffness = 600f), label = "xeque")
            Box(Modifier.size(12.dp).scale(s).background(if (on) Cores.Vermelho else Cores.Borda, CircleShape))
        }
        Text(tr("xeques"), style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave, modifier = Modifier.padding(start = 4.dp))
    }
}
