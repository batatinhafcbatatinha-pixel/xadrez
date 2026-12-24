package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.plataforma.AoVoltar
import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.batatinha.xadrez.board.BoardController
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.board.EffectsLayerState
import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.bots.PersonaFace
import io.github.batatinha.xadrez.bots.SpeechBubble
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.theme.Cores
import io.github.batatinha.xadrez.variants.BackArrow
import io.github.batatinha.xadrez.variants.ChecksIndicator
import io.github.batatinha.xadrez.variants.Pocket

internal fun reviewColor(quality: ReviewQuality): Color = when (quality) {
    ReviewQuality.BRILLIANT -> Color(0xFF2BC4C4)
    ReviewQuality.TRICKY -> Color(0xFFC299FF)
    ReviewQuality.GREAT -> Color(0xFF4AA8FF)
    ReviewQuality.BEST -> Color(0xFF81B64C)
    ReviewQuality.EXCELLENT -> Color(0xFF8BDA3C)
    ReviewQuality.FORCED -> Cores.TextoSuave
    ReviewQuality.GOOD -> Color(0xFFA1B68B)
    ReviewQuality.INACCURACY -> Cores.Amarelo
    ReviewQuality.MISTAKE -> Color(0xFFFF9600)
    ReviewQuality.BLUNDER -> Color(0xFFFF5454)
}

/** Revisão pós-partida: tabuleiro navegável, lances com símbolos e comentário do treinador. */
@Composable
fun CoachReviewScreen(
    vm: CoachViewModel,
    theme: BoardTheme,
    onClose: () -> Unit,
) {
    val review by vm.review.collectAsState()
    LaunchedEffect(vm) { vm.startReview() }
    GameReviewScreen(review, vm.controller.game.start, vm.playerSide, vm.coach.name, theme, onClose) { mood ->
        PersonaFace(vm.coach.id, vm.coach.face, vm.coach.accent, vm.coach.accessory, mood, size = 52.dp)
    }
}

@Composable
internal fun GameReviewScreen(
    review: CoachReviewState?,
    start: Position,
    playerSide: Side?,
    opponent: String,
    theme: BoardTheme,
    onClose: () -> Unit,
    face: (@Composable (Mood) -> Unit)? = null,
) {
    AoVoltar { onClose() }
    var selectedPly by remember(start) { mutableIntStateOf(0) }
    val variant = start.variant
    val perspective = playerSide ?: Side.WHITE
    val moves = review?.moves.orEmpty()
    val total = review?.total ?: moves.size
    val loading = review?.loading ?: true
    val failure = review?.failure
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    fun step(delta: Int) {
        selectedPly = (selectedPly + delta).coerceIn(0, moves.size)
    }
    val safePly = selectedPly.coerceIn(0, moves.size)
    val selected = moves.getOrNull(safePly - 1)

    var preview by remember(selected) { mutableStateOf(false) }
    val gameAt = remember(selected, preview) {
        if (selected == null) Game(start)
        else Game(Position.fromFen(selected.fenBefore, variant)).apply {
            play(if (preview) selected.alternative ?: selected.move else selected.move)
        }
    }
    val listState = rememberLazyListState()
    // Uma linha por número de lance: "12. Ce4  Dxd4".
    val rows = (moves.size + 1) / 2
    LaunchedEffect(safePly, rows) {
        if (safePly == 0 || rows == 0) return@LaunchedEffect
        val row = (safePly - 1) / 2
        val info = listState.layoutInfo
        if (info.visibleItemsInfo.none { it.index == row && it.offset >= 0 && it.offset + it.size <= info.viewportEndOffset }) {
            listState.animateScrollToItem((row - 1).coerceAtLeast(0))
        }
    }
    val controller = remember(gameAt) { BoardController(gameAt, emptySet()) }
    val effects = remember(perspective) { EffectsLayerState().apply { this.perspective = perspective } }

    val bubbleText = when {
        preview -> tr("O motor sugere %s nesta posição.", selected?.bestSan)
        selected != null -> selected.comment
        failure != null -> failure
        loading -> if (total > 0) tr("Analisando a partida... %s de %s lances.", moves.size, total) else tr("Preparando a análise...")
        moves.isEmpty() -> tr("Não houve lances para analisar nesta partida.")
        else -> tr("Use as setas ou toque em um lance para revisar a partida.")
    }

    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding()
            .onPreviewKeyEvent {
                if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (it.key) {
                    Key.DirectionRight -> step(1)
                    Key.DirectionLeft -> step(-1)
                    else -> return@onPreviewKeyEvent false
                }
                true
            }
            .focusRequester(focus).focusable()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Cabeçalho: voltar, título e precisão; a barra vira uma pílula compacta.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onClose)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("Análise da partida"), style = MaterialTheme.typography.titleLarge, color = Cores.Texto, maxLines = 1)
                Text(
                    tr("%s · %s/%s lances", opponent, moves.size, total.coerceAtLeast(moves.size)),
                    style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave, maxLines = 1,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (playerSide == null) {
                    for (side in Side.entries) {
                        val losses = moves.filter {
                            it.side == side && it.quality != null && it.quality != ReviewQuality.FORCED
                        }.map { it.lossCp }
                        CoachReviewer.accuracyPercent(losses)?.let { acc ->
                            val label = if (side == Side.WHITE) tr("Brancas") else tr("Pretas")
                            Text("$label $acc%", style = MaterialTheme.typography.labelMedium, color = Cores.Verde)
                        }
                    }
                } else review?.accuracy?.let { acc ->
                    Text(
                        tr("Precisão %s%%", acc),
                        style = MaterialTheme.typography.labelLarge,
                        color = Cores.Verde,
                        modifier = Modifier.background(Cores.Verde.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                ReviewBarToggle()
            }
        }
        if (loading) {
            val done = moves.size
            val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(4.dp).background(Cores.Borda, RoundedCornerShape(2.dp))) {
                Box(Modifier.fillMaxWidth(fraction).height(4.dp).background(Cores.Azul, RoundedCornerShape(2.dp)))
            }
        }
        // Comentário com altura mínima fixa: o tabuleiro não pula quando o texto muda de tamanho.
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
            if (face != null) {
                face(if (selected?.quality?.isGood == true) Mood.HAPPY else Mood.NEUTRAL)
                Spacer(Modifier.width(10.dp))
            }
            if (Cores.sobrio || face == null) {
                Text(bubbleText, style = MaterialTheme.typography.bodyLarge, color = Cores.Texto,
                    modifier = Modifier.weight(1f).background(Cores.Superficie, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp))
            } else {
                SpeechBubble(bubbleText, Modifier.weight(1f))
            }
        }
        val flipped = perspective == Side.BLACK
        if (variant.drops) Pocket(gameAt.position, perspective.other, controller, theme, null, canUse = false)
        if (variant.checksToWin > 0) ChecksIndicator(gameAt.position.checksBy(perspective.other), variant.checksToWin)
        val score = when {
            selected == null -> moves.firstOrNull()?.whiteBefore
            preview -> selected.whiteBefore
            else -> selected.whiteAfter
        }
        AnalysisBoard(controller, theme, flipped, effectsState = effects, reviewing = true,
            reviewCp = score, reviewGrade = if (preview) ReviewQuality.BEST else selected?.quality)
        if (variant.drops) Pocket(gameAt.position, perspective, controller, theme, null, canUse = false)
        if (variant.checksToWin > 0) ChecksIndicator(gameAt.position.checksBy(perspective), variant.checksToWin)

        // Lance atual: classificação, notação, quem jogou e o atalho para o melhor lance.
        Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selected != null) {
                if (preview) ReviewBadge(ReviewQuality.BEST) else selected.quality?.let { ReviewBadge(it) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${if (selected.side == Side.WHITE) "${selected.ply / 2 + 1}." else "${selected.ply / 2 + 1}..."} ${if (preview) selected.bestSan else selected.san}",
                        style = MaterialTheme.typography.titleMedium, color = Cores.Texto, maxLines = 1,
                    )
                    Text(
                        when {
                            preview -> tr("Motor")
                            playerSide == null -> if (selected.side == Side.WHITE) tr("Brancas") else tr("Pretas")
                            selected.isPlayer -> tr("Você")
                            else -> opponent
                        },
                        style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave, maxLines = 1,
                    )
                }
                if (selected.alternative != null) {
                    TextButton(onClick = { preview = !preview }) {
                        Text(
                            if (preview) tr("Ver jogado · %s", selected.san) else tr("Melhor · %s", selected.bestSan),
                            color = Cores.Azul, maxLines = 1,
                        )
                    }
                }
            } else {
                Text(tr("Posição inicial"), style = MaterialTheme.typography.titleMedium, color = Cores.TextoSuave)
            }
        }

        // Lista de lances ocupa o espaço que sobra, em colunas como numa súmula.
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f)
                .clip(RoundedCornerShape(12.dp)).background(Cores.Superficie)
                .border(1.dp, Cores.Borda, RoundedCornerShape(12.dp)),
            state = listState,
            contentPadding = PaddingValues(vertical = 6.dp),
        ) {
            items(rows) { row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("${row + 1}.", Modifier.width(34.dp), style = MaterialTheme.typography.labelLarge,
                        color = Cores.TextoSuave, maxLines = 1)
                    for (i in listOf(row * 2, row * 2 + 1)) {
                        val m = moves.getOrNull(i)
                        if (m == null) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            ReviewMoveChip(
                                label = m.san,
                                symbol = m.quality?.symbol,
                                color = m.quality?.let { reviewColor(it) } ?: Cores.TextoSuave,
                                selected = safePly == i + 1,
                                onClick = { selectedPly = i + 1 },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Navegação fixa no rodapé, ao alcance do polegar.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ChunkyButton("⏮", Cores.Borda, { selectedPly = 0 }, Modifier.width(56.dp),
                enabled = safePly > 0, horizontalPadding = 4.dp)
            ChunkyButton(tr("◀ Anterior"), Cores.Borda, { step(-1) }, Modifier.weight(1f),
                enabled = safePly > 0, horizontalPadding = 8.dp)
            ChunkyButton(tr("Avançar ▶"), Cores.Azul, { step(1) }, Modifier.weight(1f),
                enabled = safePly < moves.size, horizontalPadding = 8.dp)
            ChunkyButton("⏭", Cores.Borda, { selectedPly = moves.size }, Modifier.width(56.dp),
                enabled = safePly < moves.size, horizontalPadding = 4.dp)
        }
    }
}

private val ReviewQuality.isGood: Boolean
    get() = this == ReviewQuality.BRILLIANT || this == ReviewQuality.GREAT || this == ReviewQuality.TRICKY ||
        this == ReviewQuality.BEST || this == ReviewQuality.EXCELLENT || this == ReviewQuality.GOOD

@Composable
internal fun ReviewBadge(quality: ReviewQuality) {
    val color = reviewColor(quality)
    Row(
        Modifier.background(color.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(24.dp).background(color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                quality.symbol,
                color = Color.White,
                fontSize = if (quality.symbol.length >= 2) 9.sp else 13.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(quality.label, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
    }
}

@Composable
private fun ReviewMoveChip(
    label: String,
    symbol: String?,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier
            .clip(shape)
            .background(if (selected) Cores.SuperficieAlta else Cores.Superficie)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Cores.Azul else Cores.Borda, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = Cores.Texto, maxLines = 1)
        if (symbol != null) {
            Spacer(Modifier.width(4.dp))
            Text(symbol, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}
