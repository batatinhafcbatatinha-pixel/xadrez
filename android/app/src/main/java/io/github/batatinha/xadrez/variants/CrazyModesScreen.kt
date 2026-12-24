package io.github.batatinha.xadrez.variants

import io.github.batatinha.xadrez.plataforma.AoVoltar
import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.board.drawPiece
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.ui.theme.Cores

@Composable
fun CrazyModesScreen(theme: BoardTheme, onPick: (Variant) -> Unit, onBack: () -> Unit) {
    AoVoltar { onBack() }
    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onBack)
            Spacer(Modifier.width(8.dp))
            Text(tr("Modos malucos"), style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
        }
        Text(
            tr("Variantes de xadrez contra os bots ou em duelo no mesmo celular. Não contam para a escada de bots."),
            style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave, modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(4.dp))
        for (v in Variants.crazy) VariantRow(v, theme) { onPick(v) }
    }
}

@Composable
private fun VariantRow(v: Variant, theme: BoardTheme, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val preview = remember(v) { v.startPosition(kotlin.random.Random(960)) }
    Row(
        Modifier.fillMaxWidth().background(Cores.Superficie, RoundedCornerShape(14.dp))
            .clickable { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            MiniBoard(preview, theme, Modifier.fillMaxSize())
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(v.name, style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
            Text(v.tagline, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave)
        }
        Canvas(Modifier.size(14.dp)) {
            drawLine(Cores.TextoSuave, Offset(size.width * 0.3f, 0f), Offset(size.width * 0.8f, size.height / 2), 4f, StrokeCap.Round)
            drawLine(Cores.TextoSuave, Offset(size.width * 0.8f, size.height / 2), Offset(size.width * 0.3f, size.height), 4f, StrokeCap.Round)
        }
    }
}

/** Tabuleiro estático em miniatura (cabe no espaço mantendo a proporção da variante). */
@Composable
fun MiniBoard(position: Position, theme: BoardTheme, modifier: Modifier = Modifier) {
    val v = position.variant
    Box(modifier, contentAlignment = Alignment.Center) {
        val ratio = v.files.toFloat() / v.ranks
        Canvas(Modifier.aspectRatio(ratio).clip(RoundedCornerShape(6.dp)).let { if (ratio >= 1f) it.fillMaxWidth() else it.fillMaxSize() }) {
            val sq = size.width / v.files
            for (s in position.squares) {
                val tl = Offset(s.file * sq, (v.ranks - 1 - s.rank) * sq)
                drawRect(if ((s.file + s.rank) % 2 == 0) theme.dark else theme.light, tl, Size(sq, sq))
                position.pieceAt(s)?.let { p ->
                    drawPiece(p, tl + Offset(sq / 2, sq / 2), sq * 0.95f, if (p.side == Side.WHITE) theme.whitePiece else theme.blackPiece)
                }
            }
        }
    }
}

@Composable
internal fun BackArrow(onClick: () -> Unit) {
    Canvas(Modifier.size(40.dp).clickable(onClick = onClick).padding(10.dp)) {
        drawLine(Cores.TextoSuave, Offset(size.width * 0.7f, 0f), Offset(size.width * 0.2f, size.height / 2), 8f, StrokeCap.Round)
        drawLine(Cores.TextoSuave, Offset(size.width * 0.2f, size.height / 2), Offset(size.width * 0.7f, size.height), 8f, StrokeCap.Round)
    }
}
