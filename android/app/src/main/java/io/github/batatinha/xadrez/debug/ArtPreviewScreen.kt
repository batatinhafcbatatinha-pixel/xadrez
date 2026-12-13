package io.github.batatinha.xadrez.debug

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.board.BoardThemes
import io.github.batatinha.xadrez.board.drawPiece
import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Square
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.theme.Cores

@Composable
fun ArtPreviewScreen() {
    val theme = BoardThemes.NOITE
    Column(
        Modifier.fillMaxSize().background(theme.background).systemBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Prévia da arte", style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            val types = PieceType.entries
            val s = size.width / 6
            types.forEachIndexed { i, t ->
                drawPiece(Piece(Side.WHITE, t), Offset(s * i + s / 2, s / 2 - 8), s * 0.95f, theme.whitePiece)
                drawPiece(Piece(Side.BLACK, t), Offset(s * i + s / 2, s / 2 + s * 0.55f), s * 0.95f, theme.blackPiece)
            }
        }
        Spacer(Modifier.height(24.dp))
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp))) {
            val sq = size.width / 8
            val pos = Position.START
            for (i in 0..63) {
                val s = Square(i)
                val x = s.file * sq
                val y = (7 - s.rank) * sq
                drawRect(if ((s.file + s.rank) % 2 == 0) theme.dark else theme.light, Offset(x, y), Size(sq, sq))
                pos.pieceAt(s)?.let {
                    drawPiece(it, Offset(x + sq / 2, y + sq / 2 - sq * 0.03f), sq * 0.92f,
                        if (it.side == Side.WHITE) theme.whitePiece else theme.blackPiece)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        ChunkyButton("Jogar", Cores.Verde, onClick = {}, modifier = Modifier.fillMaxWidth())
    }
}
