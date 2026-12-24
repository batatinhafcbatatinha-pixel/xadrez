package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.atualizacao.LinhaDaAtualizacao
import io.github.batatinha.xadrez.i18n.umaCasa
import io.github.batatinha.xadrez.plataforma.appAtual
import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.batatinha.xadrez.board.*
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlinx.coroutines.ensureActive
import kotlin.math.abs
import kotlin.math.tanh

@Composable
private fun Option(text: String, on: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = change)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f), color = Cores.Texto, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = on, onCheckedChange = null)
    }
}

/** Desenhada: o símbolo ⚙ vira um emoji colorido no iPhone. */
@Composable
private fun Gear(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(22.dp)) {
        val r = size.minDimension / 2
        repeat(8) { i ->
            rotate(i * 45f) {
                drawLine(color, Offset(center.x, center.y - r * 0.62f), Offset(center.x, center.y - r * 0.94f), r * 0.34f)
            }
        }
        drawCircle(color, r * 0.56f, style = Stroke(r * 0.3f))
    }
}

@Composable
internal fun AnalysisOptions(modifier: Modifier = Modifier, compact: Boolean = false, showUpdate: Boolean = false) {
    val prefs = appAtual().prefs
    val bar by prefs.liveBar.collectAsState()
    val grades by prefs.liveGrades.collectAsState()
    val review by prefs.reviewBar.collectAsState()
    val pace by prefs.humanPace.collectAsState()
    val lowTime by prefs.lowTimeSound.collectAsState()
    val premoves by prefs.premoves.collectAsState()
    var open by remember { mutableStateOf(false) }
    if (compact) {
        IconButton(onClick = { open = true }, modifier = modifier.size(40.dp)) {
            Gear(if (bar || grades) Cores.Azul else Cores.TextoSuave,
                Modifier.semantics { contentDescription = tr("Configurações") })
        }
    } else {
        TextButton(onClick = { open = true }, modifier = modifier) {
            Text(tr("Configurações"), color = Cores.Azul)
        }
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(tr("Configurações")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tr("Durante a partida"), color = Cores.TextoSuave)
                    Option(tr("Barra de avaliação"), bar, prefs::setLiveBar)
                    Option(tr("Classificar lances ao vivo"), grades, prefs::setLiveGrades)
                    Option(tr("Pre-moves (jogar durante a vez do adversário)"), premoves, prefs::setPremoves)
                    Option(tr("Som de pouco tempo"), lowTime, prefs::setLowTimeSound)
                    HorizontalDivider()
                    Text(tr("Adversário (partidas com tempo)"), color = Cores.TextoSuave)
                    Option(tr("Pensar no ritmo de uma pessoa"), pace, prefs::setHumanPace)
                    HorizontalDivider()
                    Text(tr("Depois da partida"), color = Cores.TextoSuave)
                    Option(tr("Barra na revisão"), review, prefs::setReviewBar)
                    if (showUpdate) {
                        HorizontalDivider()
                        LinhaDaAtualizacao()
                    }
                }
            },
            confirmButton = { TextButton(onClick = { open = false }) { Text(tr("Pronto")) } },
            containerColor = Cores.Superficie,
        )
    }
}

/** Liga/desliga a barra de avaliação na revisão, em forma de pílula compacta para o cabeçalho. */
@Composable
internal fun ReviewBarToggle(modifier: Modifier = Modifier) {
    val prefs = appAtual().prefs
    val on by prefs.reviewBar.collectAsState()
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier.clip(shape)
            .background(if (on) Cores.Azul.copy(alpha = .16f) else Cores.Superficie)
            .border(1.dp, if (on) Cores.Azul else Cores.Borda, shape)
            .toggleable(on, role = Role.Switch, onValueChange = prefs::setReviewBar)
            .semantics { contentDescription = tr("Barra de avaliação") }
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 5.dp, height = 14.dp).clip(RoundedCornerShape(2.dp))
            .background(if (on) Color.White else Cores.TextoSuave))
        Spacer(Modifier.width(5.dp))
        Text(tr("Barra"), style = MaterialTheme.typography.labelMedium, color = if (on) Cores.Azul else Cores.TextoSuave)
    }
}

@Composable
internal fun ReviewBarOption() {
    val prefs = appAtual().prefs
    val enabled by prefs.reviewBar.collectAsState()
    Option(tr("Barra de avaliação"), enabled, prefs::setReviewBar)
}

internal fun whiteFraction(cp: Int): Float = when {
    cp >= 90000 -> 1f
    cp <= -90000 -> 0f
    else -> .5f + .46f * tanh(cp / 450f)
}

@Composable
private fun EvaluationBar(cp: Int?, flipped: Boolean, modifier: Modifier) {
    val fraction by animateFloatAsState(whiteFraction(cp ?: 0), label = "vantagem")
    val value = abs(cp ?: 0)
    val label = when {
        cp == null -> "–"
        value == 100000 -> "1"
        value > 90000 -> "M${100000 - value}"
        value >= 1000 -> "${value / 100}"
        else -> umaCasa(value)
    }
    val description = when {
        cp == null -> tr("Sem avaliação")
        cp == 0 -> tr("Posição equilibrada")
        cp > 0 -> tr("Vantagem das brancas, %s", label)
        else -> tr("Vantagem das pretas, %s", label)
    }
    val whiteLeads = (cp ?: 0) >= 0
    val top = if (flipped) Color.White else Color.Black
    val bottom = if (flipped) Color.Black else Color.White
    val ink = if (whiteLeads) Color.Black else Color.White
    Box(modifier.clip(RoundedCornerShape(5.dp)).background(top)
        .border(1.dp, Cores.Borda, RoundedCornerShape(5.dp))
        .semantics { contentDescription = description }) {
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            .fillMaxHeight(if (flipped) 1f - fraction else fraction).background(bottom))
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(1.dp).background(Color.Gray))
        Text(label, fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            color = ink, modifier = Modifier.align(
                if (whiteLeads == flipped) Alignment.TopCenter else Alignment.BottomCenter
            ).background(if (whiteLeads) Color.White else Color.Black).padding(vertical = 3.dp))
    }
}

/** Interface única para a partida e a revisão. A revisão usa somente avaliações já calculadas. */
@Composable
internal fun AnalysisBoard(
    controller: BoardController,
    theme: BoardTheme,
    flipped: Boolean,
    facing: Side = Side.WHITE,
    effectsState: EffectsLayerState? = null,
    reviewing: Boolean = false,
    reviewCp: Int? = null,
    reviewGrade: ReviewQuality? = null,
    onEffect: (BoardEffect) -> Unit = {},
) {
    val app = appAtual()
    val bar by (if (reviewing) app.prefs.reviewBar else app.prefs.liveBar).collectAsState()
    val liveGrades by app.prefs.liveGrades.collectAsState()
    val state by controller.state.collectAsState()
    val variant = controller.game.variant
    val enabled = !reviewing && (bar || liveGrades)
    var result by remember(controller, state.position, enabled, liveGrades) {
        mutableStateOf<Pair<Int?, ReviewQuality?>>(null to null)
    }
    if (enabled) {
        val cache = remember(controller) { linkedMapOf<String, List<EngineLine>>() }
        LaunchedEffect(controller, state.position, liveGrades) {
            val feedback = CoachReviewer.live(controller.game, liveGrades) { fen, count ->
                ensureActive()
                cache[fen] ?: app.engine.analyze(fen, count, depth = 10, movetimeMs = 180, variant = variant).also {
                    if (it.isNotEmpty()) cache[fen] = it
                    if (cache.size > 8) cache.remove(cache.keys.first())
                }
            }
            ensureActive()
            if (controller.game.position === state.position) result = feedback
        }
    }
    val quality = if (reviewing) reviewGrade else if (liveGrades) result.second else null
    val target = controller.game.history.lastOrNull()?.landing
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gutter = if (bar) 32.dp else 0.dp
        val square = (maxWidth - gutter) / variant.files
        if (bar) EvaluationBar(if (reviewing) reviewCp else result.first, flipped,
            Modifier.width(27.dp).height(square * variant.ranks))
        Box(Modifier.fillMaxWidth().padding(start = gutter)) {
            ChessBoard(controller, theme, flipped, facing = facing,
                effectsState = effectsState, reviewColor = quality?.let { reviewColor(it) }, onEffect = onEffect)
            if (target != null && quality != null) {
                val col = if (flipped) variant.files - 1 - target.file else target.file
                val row = if (flipped) target.rank else variant.ranks - 1 - target.rank
                val diameter = minOf(square * 0.5f, 30.dp)
                Box(
                    Modifier.offset(
                        square * (col + 1) - if (col == variant.files - 1) diameter else diameter * 0.65f,
                        square * row - if (row == 0) 0.dp else diameter * 0.35f,
                    )
                        .size(diameter).background(reviewColor(quality), CircleShape)
                        .border(1.dp, Color.White, CircleShape)
                        .semantics { contentDescription = quality.label },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(quality.symbol, color = Color.Black, fontWeight = FontWeight.Black,
                        fontSize = 11.sp, lineHeight = 12.sp, maxLines = 1)
                }
            }
        }
    }
}
