package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.plataforma.AoVoltar
import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.Prefs
import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.bots.PersonaFace
import io.github.batatinha.xadrez.bots.SpeechBubble
import io.github.batatinha.xadrez.home.SideChoice
import io.github.batatinha.xadrez.match.TimeControl
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.components.GridOption
import io.github.batatinha.xadrez.ui.components.OptionGrid
import io.github.batatinha.xadrez.ui.components.TimePicker
import io.github.batatinha.xadrez.ui.theme.Cores
import io.github.batatinha.xadrez.variants.BackArrow
import kotlinx.coroutines.delay

/** Preparo do modo Treinador: personalidade, nível, cor e tempo. */
@Composable
fun CoachSetupScreen(
    prefs: Prefs,
    onPlay: (Coach, CoachLevel, Side, TimeControl) -> Unit,
    onBack: () -> Unit,
) {
    AoVoltar { onBack() }
    val pager = rememberPagerState(
        initialPage = Coaches.all.indexOfFirst { it.id == prefs.coachId }.coerceAtLeast(0),
    ) { Coaches.all.size }
    var level by remember { mutableStateOf(CoachLevels.byElo(prefs.coachLevel)) }
    var side by remember { mutableStateOf(SideChoice.WHITE) }
    var time by remember {
        mutableStateOf(TimeControl.decode(prefs.lastTime).takeIf { it in TimeControl.OPTIONS } ?: TimeControl(0))
    }
    val coach = Coaches.all[pager.currentPage]

    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onBack)
            Spacer(Modifier.width(8.dp))
            Text(tr("Treinador"), style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
        }
        Text(
            tr("Escolha seu treinador e jogue uma partida com comentários em tempo real, dicas e voz."),
            style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        SetupLabel(tr("TREINADOR"))
        HorizontalPager(state = pager, contentPadding = PaddingValues(horizontal = 20.dp), pageSpacing = 10.dp) { page ->
            CoachCard(Coaches.all[page], active = page == pager.currentPage)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(Coaches.all.size) { i ->
                val w by animateFloatAsState(if (i == pager.currentPage) 16f else 6f, spring(dampingRatio = 0.7f), label = "ponto")
                Box(Modifier.padding(3.dp).size(w.dp, 6.dp).background(if (i == pager.currentPage) Cores.Texto else Cores.Borda, CircleShape))
            }
        }
        SetupLabel(tr("NÍVEL DO TREINADOR"))
        OptionGrid(
            CoachLevels.all.map { GridOption(it.label, it.name) },
            CoachLevels.all.indexOf(level),
            columns = 3,
            modifier = Modifier.padding(horizontal = 20.dp),
        ) { level = CoachLevels.all[it] }
        SetupLabel(tr("SUA COR"))
        OptionGrid(
            SideChoice.entries.map { GridOption(it.label) },
            SideChoice.entries.indexOf(side),
            columns = 3,
            modifier = Modifier.padding(horizontal = 20.dp),
        ) { side = SideChoice.entries[it] }
        SetupLabel(tr("TEMPO (MINUTOS + SEGUNDOS POR LANCE)"))
        TimePicker(time, Modifier.padding(horizontal = 20.dp)) { time = it }

        ChunkyButton(
            tr("Treinar com %s", coach.name), Cores.Verde,
            {
                prefs.coachId = coach.id
                prefs.coachLevel = level.elo
                prefs.lastTime = time.encode()
                val chosenSide = when (side) {
                    SideChoice.WHITE -> Side.WHITE
                    SideChoice.BLACK -> Side.BLACK
                    SideChoice.RANDOM -> if (kotlin.random.Random.nextBoolean()) Side.WHITE else Side.BLACK
                }
                onPlay(coach, level, chosenSide, time)
            },
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SetupLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave, modifier = Modifier.padding(start = 20.dp, top = 6.dp))
}

@Composable
private fun CoachCard(coach: Coach, active: Boolean) {
    var mood by remember { mutableStateOf(Mood.NEUTRAL) }
    LaunchedEffect(active) {
        if (active) {
            mood = Mood.HAPPY
            delay(1400)
            mood = Mood.NEUTRAL
        }
    }
    val border by animateColorAsState(
        if (active) lerp(Cores.Borda, coach.accent, 0.55f) else Cores.Borda,
        tween(200), label = "borda",
    )
    Row(
        Modifier.fillMaxWidth().height(126.dp)
            .background(Cores.Superficie, RoundedCornerShape(16.dp))
            .border(1.5.dp, border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PersonaFace(coach.id, coach.face, coach.accent, coach.accessory, mood, size = 88.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(coach.name, style = MaterialTheme.typography.titleLarge, color = Cores.Texto, maxLines = 1)
            SpeechBubble(coach.tagline, Modifier.fillMaxWidth())
        }
    }
}
