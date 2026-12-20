package io.github.batatinha.xadrez.coach

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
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
    BackHandler { onClose() }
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
    LaunchedEffect(safePly) {
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == safePly && it.offset >= 0 &&
                it.offset + it.size <= listState.layoutInfo.viewportEndOffset }) {
            listState.scrollToItem(safePly)
        }
    }
    val controller = remember(gameAt) { BoardController(gameAt, emptySet()) }
    val effects = remember(perspective) { EffectsLayerState().apply { this.perspective = perspective } }

    val bubbleText = when {
        preview -> "O motor sugere ${selected?.bestSan} nesta posição."
        selected != null -> selected.comment
        failure != null -> failure
        loading -> if (total > 0) "Analisando a partida... ${moves.size} de $total lances." else "Preparando a análise..."
        moves.isEmpty() -> "Não houve lances para analisar nesta partida."
        else -> "Use as setas ou toque em um lance para revisar a partida."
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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onClose)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Análise da partida", style = MaterialTheme.typography.titleLarge, color = Cores.Texto)
                Text(
                    "$opponent · ${moves.size}/${total.coerceAtLeast(moves.size)} lances",
                    style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave,
                )
            }
            if (playerSide == null) {
                Column(horizontalAlignment = Alignment.End) {
                    for (side in Side.entries) {
                        val losses = moves.filter {
                            it.side == side && it.quality != null && it.quality != ReviewQuality.FORCED
                        }.map { it.lossCp }
                        CoachReviewer.accuracyPercent(losses)?.let { acc ->
                            val label = if (side == Side.WHITE) "Brancas" else "Pretas"
                            Text("$label $acc%", style = MaterialTheme.typography.labelMedium, color = Cores.Verde)
                        }
                    }
                }
            } else review?.accuracy?.let { acc ->
                Text(
                    "Precisão $acc%",
                    style = MaterialTheme.typography.labelLarge,
                    color = Cores.Verde,
                    modifier = Modifier.background(Cores.Verde.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        ReviewBarOption()
        if (loading) {
            val done = moves.size
            val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(6.dp).background(Cores.Borda, RoundedCornerShape(3.dp))) {
                Box(Modifier.fillMaxWidth(fraction).height(6.dp).background(Cores.Azul, RoundedCornerShape(3.dp)))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (face != null) {
                face(if (selected?.quality?.isGood == true) Mood.HAPPY else Mood.NEUTRAL)
                Spacer(Modifier.width(8.dp))
            }
            if (Cores.sobrio || face == null) {
                Text(bubbleText, style = MaterialTheme.typography.bodyLarge, color = Cores.Texto,
                    modifier = Modifier.weight(1f).background(Cores.Superficie, RoundedCornerShape(6.dp)).padding(12.dp))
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
        if (selected != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (preview) ReviewBadge(ReviewQuality.BEST) else selected.quality?.let { ReviewBadge(it) }
                Spacer(Modifier.width(8.dp))
                Text(
                    "${if (selected.side == Side.WHITE) "${selected.ply / 2 + 1}." else "${selected.ply / 2 + 1}..."} ${if (preview) selected.bestSan else selected.san}",
                    style = MaterialTheme.typography.titleMedium, color = Cores.Texto,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    when {
                        preview -> "Motor"
                        playerSide == null -> if (selected.side == Side.WHITE) "Brancas" else "Pretas"
                        selected.isPlayer -> "Você"
                        else -> opponent
                    },
                    style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave,
                )
            }
        } else {
            Text(
                "Posição inicial",
                style = MaterialTheme.typography.labelLarge, color = Cores.TextoSuave,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChunkyButton(
                "◀ Anterior", Cores.Borda,
                { step(-1) },
                Modifier.weight(1f), enabled = safePly > 0, horizontalPadding = 8.dp,
            )
            ChunkyButton(
                "Avançar ▶", Cores.Azul,
                { step(1) },
                Modifier.weight(1f), enabled = safePly < moves.size, horizontalPadding = 8.dp,
            )
        }
        if (selected?.alternative != null) {
            TextButton(onClick = { preview = !preview }) {
                Text(
                    if (preview) "Voltar ao lance jogado · ${selected.san}"
                    else "Ver melhor lance · ${selected.bestSan}",
                    color = Cores.Azul,
                )
            }
        }
        LazyRow(
            Modifier.fillMaxWidth(), state = listState,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                ReviewMoveChip(
                    label = "Início",
                    symbol = null,
                    color = Cores.TextoSuave,
                    selected = safePly == 0,
                    onClick = { selectedPly = 0 },
                )
            }
            itemsIndexed(moves) { idx, m ->
                val number = idx / 2 + 1
                val prefix = if (m.side == Side.WHITE) "$number." else "$number..."
                ReviewMoveChip(
                    label = "$prefix ${m.san}",
                    symbol = m.quality?.symbol,
                    color = m.quality?.let { reviewColor(it) } ?: Cores.TextoSuave,
                    selected = safePly == idx + 1,
                    onClick = { selectedPly = idx + 1 },
                )
            }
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
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .clip(shape)
            .background(if (selected) Cores.SuperficieAlta else Cores.Superficie)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) Cores.Azul else Cores.Borda, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = Cores.Texto, maxLines = 1)
        if (symbol != null) {
            Spacer(Modifier.width(4.dp))
            Text(symbol, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Black, maxLines = 1)
        }
    }
}
