package io.github.batatinha.xadrez.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.Prefs
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.board.drawPiece
import io.github.batatinha.xadrez.bots.Bot
import io.github.batatinha.xadrez.bots.BotEvent
import io.github.batatinha.xadrez.bots.BotFace
import io.github.batatinha.xadrez.bots.Bots
import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.bots.SpeechBubble
import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.components.pointerTap
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlinx.coroutines.delay

enum class SideChoice(val label: String) { WHITE("Brancas"), RANDOM("Sorteio"), BLACK("Pretas") }

@Composable
fun HomeScreen(
    prefs: Prefs,
    theme: BoardTheme,
    onPlay: (Bot, Side, Int) -> Unit,
    onPuzzles: () -> Unit,
    onLocal: () -> Unit,
    onThemes: () -> Unit,
) {
    val unlocked by prefs.unlocked.collectAsState()
    val beaten by prefs.beaten.collectAsState()
    val pager = rememberPagerState(initialPage = (unlocked - 1).coerceIn(0, Bots.all.lastIndex)) { Bots.all.size }
    var side by remember { mutableStateOf(SideChoice.WHITE) }
    var clock by remember { mutableIntStateOf(prefs.lastClock) }
    val bot = Bots.all[pager.currentPage]
    val locked = pager.currentPage >= unlocked

    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // topo
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Xadrez", style = MaterialTheme.typography.displayLarge, color = Cores.Texto)
            Spacer(Modifier.weight(1f))
            StatChip("${prefs.puzzleRating}", Cores.Amarelo, PieceType.KNIGHT, theme)
            Spacer(Modifier.width(8.dp))
            StatChip("${beaten.size}/${Bots.all.size}", Cores.Verde, PieceType.KING, theme)
        }

        // carrossel de bots
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 36.dp),
            pageSpacing = 12.dp,
        ) { page ->
            val b = Bots.all[page]
            val isCurrent = page == pager.currentPage
            val s by animateFloatAsState(if (isCurrent) 1f else 0.9f, spring(dampingRatio = 0.6f), label = "carta")
            BotCard(b, locked = page >= unlocked, beaten = b.id in beaten, active = isCurrent, modifier = Modifier.scale(s))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(Bots.all.size) { i ->
                val w by animateFloatAsState(if (i == pager.currentPage) 22f else 8f, spring(dampingRatio = 0.6f), label = "ponto")
                Box(Modifier.padding(3.dp).size(w.dp, 8.dp).background(if (i == pager.currentPage) Cores.Verde else Cores.Borda, CircleShape))
            }
        }

        // cor e relógio
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Segmented(SideChoice.entries.map { it.label }, SideChoice.entries.indexOf(side)) { side = SideChoice.entries[it] }
            val clocks = listOf(0, 3, 5, 10, 15)
            Segmented(clocks.map { if (it == 0) "Livre" else "$it min" }, clocks.indexOf(clock).coerceAtLeast(0)) { clock = clocks[it] }
        }
        ChunkyButton(
            if (locked) "Vença ${Bots.all[(pager.currentPage - 1).coerceAtLeast(0)].name}" else "Jogar contra ${bot.name}",
            Cores.Verde,
            {
                prefs.lastClock = clock
                val s = when (side) {
                    SideChoice.WHITE -> Side.WHITE
                    SideChoice.BLACK -> Side.BLACK
                    SideChoice.RANDOM -> if (Math.random() < 0.5) Side.WHITE else Side.BLACK
                }
                onPlay(bot, s, clock)
            },
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            enabled = !locked,
        )

        // modos
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ModeTile("Puzzles", "Rating ${prefs.puzzleRating}", Cores.Amarelo, PieceType.KNIGHT, theme, onPuzzles, Modifier.weight(1f))
            ModeTile("Duelo", "2 no mesmo celular", Cores.Roxo, PieceType.ROOK, theme, onLocal, Modifier.weight(1f))
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ModeTile("Temas", theme.name, Cores.Azul, PieceType.BISHOP, theme, onThemes, Modifier.weight(1f))
            ModeTile("Modos malucos", "Em breve", Cores.Borda, PieceType.QUEEN, theme, {}, Modifier.weight(1f), enabled = false)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun BotCard(bot: Bot, locked: Boolean, beaten: Boolean, active: Boolean, modifier: Modifier) {
    var mood by remember { mutableStateOf(Mood.NEUTRAL) }
    var line by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(active) {
        if (active && !locked) {
            mood = Mood.HAPPY
            line = bot.lines.getValue(BotEvent.START).random()
            delay(3500); line = null; mood = Mood.NEUTRAL
        } else line = null
    }
    val shade = lerp(bot.accent, Color.Black, 0.35f)
    Box(modifier) {
        Box(Modifier.matchParentSize().offset(y = 6.dp).background(shade, RoundedCornerShape(28.dp)))
        Column(
            Modifier.fillMaxWidth()
                .background(lerp(Cores.Superficie, bot.accent, 0.18f), RoundedCornerShape(28.dp))
                .border(3.dp, lerp(Cores.Borda, bot.accent, 0.5f), RoundedCornerShape(28.dp))
                .clickable(remember { MutableInteractionSource() }, null, enabled = !locked) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    mood = Mood.entries.filter { it != mood && it != Mood.THINKING }.random()
                    line = bot.lines.getValue(BotEvent.IDLE).random()
                }
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.height(64.dp), contentAlignment = Alignment.Center) {
                androidx.compose.animation.AnimatedVisibility(line != null, enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(), exit = fadeOut()) {
                    Text(
                        line ?: "", style = MaterialTheme.typography.bodyLarge, color = Cores.Texto, textAlign = TextAlign.Center,
                        modifier = Modifier.background(Cores.Fundo.copy(alpha = 0.6f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Box(contentAlignment = Alignment.TopEnd) {
                BotFace(bot, mood, size = 140.dp, modifier = Modifier.alpha(if (locked) 0.35f else 1f))
                if (beaten) CrownBadge()
            }
            Spacer(Modifier.height(8.dp))
            Text(bot.name, style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
            Text(if (locked) "Bloqueado" else bot.tagline, style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSuave, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(
                "NÍVEL ${bot.elo}", style = MaterialTheme.typography.labelLarge, color = Color.White,
                modifier = Modifier.background(bot.accent, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
        if (locked) {
            Canvas(Modifier.align(Alignment.Center).size(56.dp).offset(y = (-20).dp)) {
                drawRoundRect(Cores.TextoSuave, Offset(size.width * 0.15f, size.height * 0.42f), androidx.compose.ui.geometry.Size(size.width * 0.7f, size.height * 0.5f), androidx.compose.ui.geometry.CornerRadius(size.width * 0.1f))
                drawArc(Cores.TextoSuave, 180f, 180f, false, Offset(size.width * 0.28f, size.height * 0.12f), androidx.compose.ui.geometry.Size(size.width * 0.44f, size.height * 0.6f), style = androidx.compose.ui.graphics.drawscope.Stroke(size.width * 0.1f))
            }
        }
    }
}

@Composable
private fun CrownBadge() {
    Canvas(Modifier.size(40.dp).background(Cores.Amarelo, CircleShape).padding(8.dp)) {
        val p = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, size.height * 0.85f); lineTo(0f, size.height * 0.3f); lineTo(size.width * 0.3f, size.height * 0.55f)
            lineTo(size.width * 0.5f, size.height * 0.1f); lineTo(size.width * 0.7f, size.height * 0.55f); lineTo(size.width, size.height * 0.3f)
            lineTo(size.width, size.height * 0.85f); close()
        }
        drawPath(p, Color.White)
    }
}

@Composable
private fun StatChip(text: String, color: Color, icon: PieceType, theme: BoardTheme) {
    Row(
        Modifier.background(Cores.Superficie, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(22.dp)) {
            drawPiece(Piece(Side.WHITE, icon), Offset(size.width / 2, size.height / 2), size.width * 1.1f,
                io.github.batatinha.xadrez.board.PieceColors(color, lerp(color, Color.Black, 0.3f), Color(0x66FFFFFF), lerp(color, Color.Black, 0.5f)))
        }
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Composable
private fun ModeTile(
    title: String, subtitle: String, color: Color, icon: PieceType, theme: BoardTheme,
    onClick: () -> Unit, modifier: Modifier, enabled: Boolean = true,
) {
    var pressed by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val drop by animateFloatAsState(if (pressed) 4f else 0f, spring(stiffness = 2000f), label = "afundar")
    val face = if (enabled) color else Cores.Borda
    Box(modifier.height(116.dp)) {
        Box(Modifier.fillMaxWidth().height(112.dp).offset(y = 4.dp).background(lerp(face, Color.Black, 0.3f), RoundedCornerShape(22.dp)))
        Row(
            Modifier.fillMaxWidth().height(112.dp).offset(y = drop.dp)
                .background(face, RoundedCornerShape(22.dp))
                .pointerTap(enabled, onPress = { pressed = it; if (it) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }, onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.85f))
            }
            Canvas(Modifier.size(48.dp)) {
                drawPiece(Piece(Side.WHITE, icon), Offset(size.width / 2, size.height / 2), size.width * 1.1f, theme.whitePiece)
            }
        }
    }
}

@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().background(Cores.Superficie, RoundedCornerShape(16.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).height(40.dp)
                    .background(if (sel) Cores.Azul else Color.Transparent, RoundedCornerShape(12.dp))
                    .clickable { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) Color.White else Cores.TextoSuave, maxLines = 1)
            }
        }
    }
}
