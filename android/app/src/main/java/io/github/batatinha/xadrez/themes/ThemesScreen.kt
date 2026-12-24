package io.github.batatinha.xadrez.themes

import io.github.batatinha.xadrez.plataforma.AoVoltar
import io.github.batatinha.xadrez.i18n.tr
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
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
    val items by prefs.custom.collectAsState()
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val active = items.firstOrNull { it.id == current }
    val draft = editing?.let { CustomTheme.decode(it) }
    if (draft != null) {
        ThemeEditor(draft, BoardThemes.all.flatMap { listOf(it.name, tr(it.name)) } + items.filter { it.id != draft.id }.map { it.name },
            close = { editing = null }, save = {
                prefs.saveTheme(it)
                editing = null
            })
        return
    }
    items.firstOrNull { it.id == removing }?.let { item ->
        AlertDialog(onDismissRequest = { removing = null },
            title = { Text(tr("Apagar “%s”?", item.name)) },
            text = { Text(tr("Se estiver em uso, o tabuleiro voltará ao tema Noite.")) },
            confirmButton = { TextButton(onClick = {
                prefs.deleteTheme(item.id)
                removing = null
            }) { Text(tr("Apagar")) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(tr("Cancelar")) } })
    }
    AoVoltar { onBack() }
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
            Text(tr("Temas"), style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
        }
        Button(onClick = {
            val fresh = CustomTheme.create(BoardThemes.byId(active?.base ?: current))
            val number = generateSequence(1) { it + 1 }.first { n ->
                items.none { it.name.equals(tr("Meu tema %s", n), ignoreCase = true) }
            }
            editing = (active ?: fresh).copy(id = fresh.id, name = tr("Meu tema %s", number)).encode()
        }, modifier = Modifier.fillMaxWidth()) { Text(tr("+ Criar a partir do tema atual")) }
        if (items.isNotEmpty()) {
            Text(tr("Meus temas"), style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
            items.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { item ->
                        Column(Modifier.weight(1f)) {
                            ThemeCard(item.board(), item.id == current, { prefs.setTheme(item.id) }, Modifier.fillMaxWidth())
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                TextButton(onClick = { editing = item.encode() }) { Text(tr("Editar"), color = Cores.Azul) }
                                TextButton(onClick = { removing = item.id }) { Text(tr("Apagar"), color = Cores.TextoSuave) }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Text(tr("Temas do app"), style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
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
        BoardSample(theme, Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr(theme.name), style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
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

@Composable
internal fun BoardSample(theme: BoardTheme, modifier: Modifier) {
    Canvas(modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp))) {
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
}
