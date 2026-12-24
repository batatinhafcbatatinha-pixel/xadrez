package io.github.batatinha.xadrez.variants

import io.github.batatinha.xadrez.plataforma.AoVoltar
import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.Prefs
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.bots.Bot
import io.github.batatinha.xadrez.bots.Bots
import io.github.batatinha.xadrez.home.BotCard
import io.github.batatinha.xadrez.home.SideChoice
import io.github.batatinha.xadrez.match.TimeControl
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.components.GridOption
import io.github.batatinha.xadrez.ui.components.OptionGrid
import io.github.batatinha.xadrez.ui.components.TimePicker
import io.github.batatinha.xadrez.ui.theme.Cores

/** Preparo de uma variante: regras, adversário, cor e tempo; ou duelo local. */
@Composable
fun VariantSetupScreen(
    variant: Variant,
    prefs: Prefs,
    theme: BoardTheme,
    onPlay: (Bot, Side, TimeControl) -> Unit,
    onDuel: () -> Unit,
    onBack: () -> Unit,
) {
    AoVoltar { onBack() }
    val pager = rememberPagerState(initialPage = 1) { Bots.all.size }
    var side by remember { mutableStateOf(SideChoice.WHITE) }
    var time by remember { mutableStateOf(TimeControl.decode(prefs.lastTime).takeIf { it in TimeControl.OPTIONS } ?: TimeControl(10)) }
    val preview = remember(variant) { variant.startPosition(kotlin.random.Random(960)) }

    Column(
        Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BackArrow(onBack)
            Spacer(Modifier.width(8.dp))
            Text(variant.name, style = MaterialTheme.typography.headlineMedium, color = Cores.Texto)
        }
        Row(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth().background(Cores.Superficie, RoundedCornerShape(14.dp)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(96.dp).height(96.dp)) { MiniBoard(preview, theme, Modifier.fillMaxSize()) }
            Spacer(Modifier.width(14.dp))
            Text(variant.rules, style = MaterialTheme.typography.bodyMedium, color = Cores.Texto, modifier = Modifier.weight(1f))
        }

        Label(tr("ADVERSÁRIO"))
        HorizontalPager(state = pager, contentPadding = PaddingValues(horizontal = 20.dp), pageSpacing = 10.dp) { page ->
            BotCard(Bots.all[page], locked = false, beaten = false, active = page == pager.currentPage)
        }
        Label(tr("COR"))
        OptionGrid(SideChoice.entries.map { GridOption(it.label) }, SideChoice.entries.indexOf(side), columns = 3, modifier = Modifier.padding(horizontal = 20.dp)) {
            side = SideChoice.entries[it]
        }
        Label(tr("TEMPO (MINUTOS + SEGUNDOS POR LANCE)"))
        TimePicker(time, Modifier.padding(horizontal = 20.dp)) { time = it }
        val bot = Bots.all[pager.currentPage]
        ChunkyButton(
            tr("Jogar contra %s", bot.name), Cores.Verde,
            {
                prefs.lastTime = time.encode()
                val s = when (side) {
                    SideChoice.WHITE -> Side.WHITE
                    SideChoice.BLACK -> Side.BLACK
                    SideChoice.RANDOM -> if (kotlin.random.Random.nextBoolean()) Side.WHITE else Side.BLACK
                }
                onPlay(bot, s, time)
            },
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        ChunkyButton(tr("Duelo no mesmo celular"), Cores.Azul, onDuel, Modifier.fillMaxWidth().padding(horizontal = 20.dp))
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = Cores.TextoSuave, modifier = Modifier.padding(start = 20.dp, top = 6.dp))
}
