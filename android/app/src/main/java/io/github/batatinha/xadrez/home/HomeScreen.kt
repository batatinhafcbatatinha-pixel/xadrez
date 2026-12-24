package io.github.batatinha.xadrez.home

import io.github.batatinha.xadrez.i18n.Idioma
import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.Prefs
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.board.PieceColors
import io.github.batatinha.xadrez.board.drawPiece
import io.github.batatinha.xadrez.bots.Bot
import io.github.batatinha.xadrez.bots.BotEvent
import io.github.batatinha.xadrez.bots.BotFace
import io.github.batatinha.xadrez.bots.Bots
import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.match.TimeControl
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.components.GridOption
import io.github.batatinha.xadrez.ui.components.OptionGrid
import io.github.batatinha.xadrez.ui.components.TimePicker
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlinx.coroutines.delay

enum class SideChoice(private val pt: String) {
    WHITE("Brancas"), RANDOM("Sorteio"), BLACK("Pretas");

    val label: String get() = tr(pt)
}

@Composable
fun HomeScreen(
    prefs: Prefs,
    theme: BoardTheme,
    onPlay: (Bot, Side, TimeControl) -> Unit,
    onPuzzles: () -> Unit,
    onLocal: () -> Unit,
    onThemes: () -> Unit,
    onCrazy: () -> Unit = {},
    onCoach: () -> Unit = {},
) {
    val unlocked by prefs.unlocked.collectAsState()
    val beaten by prefs.beaten.collectAsState()
    val pager = rememberPagerState(initialPage = (unlocked - 1).coerceIn(0, Bots.all.lastIndex)) { Bots.all.size }
    var side by remember { mutableStateOf(SideChoice.WHITE) }
    var time by remember { mutableStateOf(TimeControl.decode(prefs.lastTime).takeIf { it in TimeControl.OPTIONS } ?: TimeControl(10)) }
    val bot = Bots.all[pager.currentPage]
    val locked = pager.currentPage >= unlocked

    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Xadrez"), style = MaterialTheme.typography.displayLarge, color = Cores.Texto)
            Spacer(Modifier.weight(1f))
            Stat("${prefs.puzzleRating}", tr("rating"))
            Spacer(Modifier.width(18.dp))
            Stat("${beaten.size}/${Bots.all.size}", tr("vencidos"))
            Spacer(Modifier.width(10.dp))
            // Configurações: só a engrenagem, no cabeçalho
            io.github.batatinha.xadrez.coach.AnalysisOptions(Modifier.size(48.dp), compact = true)
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .background(Cores.Superficie, RoundedCornerShape(10.dp))
                .clickable {
                    Cores.sobrio = !Cores.sobrio
                    prefs.soberInterface = Cores.sobrio
                }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tr("Interface"), color = Cores.TextoSuave, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.weight(1f))
            Text(if (Cores.sobrio) tr("Voltar ao visual original") else tr("Usar visual sóbrio"),
                color = Cores.Azul, style = MaterialTheme.typography.labelLarge)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                .background(Cores.Superficie, RoundedCornerShape(10.dp))
                .clickable {
                    Idioma.ingles = !Idioma.ingles
                    prefs.english = Idioma.ingles
                }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tr("Idioma"), color = Cores.TextoSuave, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.weight(1f))
            // no idioma de destino, para quem não lê o atual
            Text(if (Idioma.ingles) "Mudar para português" else "Switch to English",
                color = Cores.Azul, style = MaterialTheme.typography.labelLarge)
        }
        SectionLabel(tr("ADVERSÁRIO"))
        HorizontalPager(state = pager, contentPadding = PaddingValues(horizontal = 20.dp), pageSpacing = 10.dp) { page ->
            val b = Bots.all[page]
            BotCard(b, locked = page >= unlocked, beaten = b.id in beaten, active = page == pager.currentPage)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(Bots.all.size) { i ->
                val w by animateFloatAsState(if (i == pager.currentPage) 16f else 6f, spring(dampingRatio = 0.7f), label = "ponto")
                Box(Modifier.padding(3.dp).size(w.dp, 6.dp).background(if (i == pager.currentPage) Cores.Texto else Cores.Borda, CircleShape))
            }
        }

        SectionLabel(tr("COR"))
        OptionGrid(SideChoice.entries.map { GridOption(it.label) }, SideChoice.entries.indexOf(side), columns = 3, modifier = Modifier.padding(horizontal = 20.dp)) { side = SideChoice.entries[it] }
        SectionLabel(tr("TEMPO (MINUTOS + SEGUNDOS POR LANCE)"))
        TimePicker(time, Modifier.padding(horizontal = 20.dp)) { time = it }

        ChunkyButton(
            if (locked) tr("Vença %s antes", Bots.all[(pager.currentPage - 1).coerceAtLeast(0)].name) else tr("Jogar"),
            Cores.Verde,
            {
                prefs.lastTime = time.encode()
                val s = when (side) {
                    SideChoice.WHITE -> Side.WHITE
                    SideChoice.BLACK -> Side.BLACK
                    SideChoice.RANDOM -> if (kotlin.random.Random.nextBoolean()) Side.WHITE else Side.BLACK
                }
                onPlay(bot, s, time)
            },
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
            enabled = !locked,
        )

        SectionLabel(tr("MODOS"))
        Column(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                .background(Cores.Superficie, RoundedCornerShape(14.dp)),
        ) {
            ModeRow(tr("Puzzles"), tr("Rating %s", prefs.puzzleRating), Cores.Amarelo, PieceType.KNIGHT, onPuzzles)
            Divider()
            ModeRow(tr("Duelo"), tr("Dois jogadores no mesmo celular"), Cores.Azul, PieceType.ROOK, onLocal)
            Divider()
            ModeRow(tr("Temas"), tr(theme.name), Cores.Roxo, PieceType.BISHOP, onThemes)
            Divider()
            ModeRow(tr("Modos malucos"), tr("Chess960, crazyhouse, atômico e mais"), Cores.Vermelho, PieceType.QUEEN, onCrazy)
            Divider()
            ModeRow(tr("Treinador"), tr("Partida comentada com dicas e voz"), Cores.Verde, PieceType.KING, onCoach)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave, modifier = Modifier.padding(start = 20.dp, top = 6.dp))
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.End) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave)
    }
}

@Composable
private fun Divider() {
    Box(Modifier.padding(start = 64.dp).fillMaxWidth().height(1.dp).background(Cores.Borda.copy(alpha = 0.6f)))
}

@Composable
internal fun BotCard(bot: Bot, locked: Boolean, beaten: Boolean, active: Boolean) {
    var mood by remember { mutableStateOf(Mood.NEUTRAL) }
    var line by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(active) {
        if (active && !locked) {
            mood = Mood.HAPPY
            delay(1600); mood = Mood.NEUTRAL
        } else line = null
    }
    LaunchedEffect(line) { if (line != null) { delay(3500); line = null; mood = Mood.NEUTRAL } }
    val accent = if (Cores.sobrio) Cores.Verde else bot.accent
    val border by animateColorAsState(if (active) lerp(Cores.Borda, accent, 0.55f) else Cores.Borda, tween(200), label = "borda")
    Row(
        Modifier.fillMaxWidth().height(132.dp)
            .background(Cores.Superficie, RoundedCornerShape(16.dp))
            .border(1.5.dp, border, RoundedCornerShape(16.dp))
            .clickable(remember { MutableInteractionSource() }, null, enabled = !locked) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                mood = listOf(Mood.HAPPY, Mood.SMUG, Mood.SHOCKED, Mood.SAD).filter { it != mood }.random()
                line = bot.lines.getValue(BotEvent.IDLE).random()
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            BotFace(bot, mood, size = 88.dp, modifier = Modifier.alpha(if (locked) 0.3f else 1f))
            if (beaten) Check()
            if (locked) Lock()
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(bot.name, style = MaterialTheme.typography.titleLarge, color = if (locked) Cores.TextoSuave else Cores.Texto, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                Text("${bot.elo}", style = MaterialTheme.typography.titleMedium, color = Cores.TextoSuave)
            }
            Spacer(Modifier.height(4.dp))
            AnimatedContent(line, transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) }, label = "fala") { l ->
                Text(
                    when {
                        locked -> tr("Vença o anterior para liberar")
                        l != null -> "“$l”"
                        Cores.sobrio && bot.id == "pipoca" -> tr("Iniciante curioso e imprevisível")
                        else -> bot.tagline
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = if (l != null && !locked) FontStyle.Italic else FontStyle.Normal,
                    color = if (l != null && !locked) Cores.Texto else Cores.TextoSuave,
                    maxLines = 3,
                )
            }
        }
    }
}

@Composable
private fun Check() {
    Canvas(Modifier.size(26.dp).background(Cores.Verde, CircleShape).border(2.dp, Cores.Superficie, CircleShape).padding(7.dp)) {
        drawLine(Color.White, Offset(0f, size.height * 0.55f), Offset(size.width * 0.38f, size.height * 0.92f), 4.5f, StrokeCap.Round)
        drawLine(Color.White, Offset(size.width * 0.38f, size.height * 0.92f), Offset(size.width, size.height * 0.1f), 4.5f, StrokeCap.Round)
    }
}

@Composable
private fun Lock() {
    Canvas(Modifier.size(26.dp).background(Cores.Borda, CircleShape).padding(6.dp)) {
        drawRoundRect(Cores.Texto, Offset(size.width * 0.1f, size.height * 0.45f), Size(size.width * 0.8f, size.height * 0.55f), CornerRadius(size.width * 0.12f))
        drawArc(Cores.Texto, 180f, 180f, false, Offset(size.width * 0.25f, 0f), Size(size.width * 0.5f, size.height * 0.8f), style = Stroke(size.width * 0.14f))
    }
}

@Composable
private fun ModeRow(title: String, subtitle: String, color: Color, icon: PieceType, onClick: () -> Unit, enabled: Boolean = true) {
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth()
            .clickable(enabled = enabled) { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .alpha(if (enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).background(color.copy(alpha = 0.16f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(28.dp)) {
                drawPiece(Piece(Side.WHITE, icon), Offset(size.width / 2, size.height / 2), size.width,
                    PieceColors(color, lerp(color, Color.Black, 0.3f), Color(0x55FFFFFF), lerp(color, Color.Black, 0.5f)))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave)
        }
        if (enabled) Canvas(Modifier.size(14.dp)) {
            drawLine(Cores.TextoSuave, Offset(size.width * 0.3f, 0f), Offset(size.width * 0.8f, size.height / 2), 4f, StrokeCap.Round)
            drawLine(Cores.TextoSuave, Offset(size.width * 0.8f, size.height / 2), Offset(size.width * 0.3f, size.height), 4f, StrokeCap.Round)
        }
    }
}

