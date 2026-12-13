package io.github.batatinha.xadrez.themes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.Prefs
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.board.BoardThemes
import io.github.batatinha.xadrez.board.drawPiece
import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.theme.Cores

@Composable
fun ThemesScreen(prefs: Prefs, onBack: () -> Unit) {
    val current by prefs.theme.collectAsState()
    BackHandler { onBack() }
    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(40.dp).clickable(onClick = onBack).padding(10.dp)) {
                drawLine(Cores.TextoSuave, Offset(size.width * 0.7f, 0f), Offset(size.width * 0.2f, size.height / 2), 8f, StrokeCap.Round)
                drawLine(Cores.TextoSuave, Offset(size.width * 0.2f, size.height / 2), Offset(size.width * 0.7f, size.height), 8f, StrokeCap.Round)
            }
            Spacer(Modifier.width(8.dp))
            Text("Temas", style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
        }
        BoardThemes.all.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { t -> ThemeCard(t, t.id == current, { prefs.setTheme(t.id) }, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ThemeCard(theme: BoardTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val s by animateFloatAsState(if (selected) 1f else 0.97f, spring(dampingRatio = 0.5f), label = "tema")
    Column(
        modifier.scale(s)
            .border(2.dp, if (selected) Cores.Verde else Color.Transparent, RoundedCornerShape(16.dp))
            .background(Cores.Superficie, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp))) {
            val n = 4
            val sq = size.width / n
            for (f in 0 until n) for (r in 0 until n) {
                drawRect(if ((f + r) % 2 == 0) theme.dark else theme.light, Offset(f * sq, r * sq), Size(sq, sq))
            }
            drawRect(theme.lastMove, Offset(1 * sq, 2 * sq), Size(sq, sq))
            drawPiece(Piece(Side.BLACK, PieceType.KING), Offset(2.5f * sq, 0.5f * sq), sq * 0.95f, theme.blackPiece)
            drawPiece(Piece(Side.BLACK, PieceType.KNIGHT), Offset(0.5f * sq, 1.5f * sq), sq * 0.95f, theme.blackPiece)
            drawPiece(Piece(Side.WHITE, PieceType.QUEEN), Offset(1.5f * sq, 2.5f * sq), sq * 0.95f, theme.whitePiece)
            drawPiece(Piece(Side.WHITE, PieceType.PAWN), Offset(3.5f * sq, 3.5f * sq), sq * 0.95f, theme.whitePiece)
            drawCircle(theme.dot, sq * 0.15f, Offset(2.5f * sq, 2.5f * sq))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(theme.name, style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
            if (selected) {
                Spacer(Modifier.width(6.dp))
                Canvas(Modifier.size(20.dp).background(Cores.Verde, CircleShape).padding(5.dp)) {
                    drawLine(Color.White, Offset(0f, size.height * 0.55f), Offset(size.width * 0.4f, size.height), 5f, StrokeCap.Round)
                    drawLine(Color.White, Offset(size.width * 0.4f, size.height), Offset(size.width, 0f), 5f, StrokeCap.Round)
                }
            }
        }
    }
}
