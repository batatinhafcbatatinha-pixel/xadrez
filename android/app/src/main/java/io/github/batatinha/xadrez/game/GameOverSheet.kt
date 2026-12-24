package io.github.batatinha.xadrez.game

import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.rules.Outcome
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.winner
import io.github.batatinha.xadrez.ui.components.ChunkyButton
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlin.random.Random

fun Outcome.title(): String = when (this) {
    is Outcome.Checkmate -> tr("Xeque-mate!")
    Outcome.Stalemate -> tr("Afogamento!")
    Outcome.Threefold -> tr("Empate por repetição")
    Outcome.FiftyMoves -> tr("Empate (50 lances)")
    Outcome.Insufficient -> tr("Empate: material insuficiente")
    is Outcome.Resign -> tr("Desistência")
    is Outcome.Timeout -> tr("Tempo esgotado!")
    is Outcome.VariantWin -> tr(reason).replaceFirstChar { it.uppercase() } + "!"
    is Outcome.VariantDraw -> tr("Empate: %s", tr(reason))
}

fun Outcome.winner(): Side? = winner

private fun Side.nome() = if (this == Side.WHITE) tr("Brancas") else tr("Pretas")

@Composable
fun GameOverSheet(outcome: Outcome, onPlayAgain: () -> Unit, onViewBoard: () -> Unit, onAnalyze: () -> Unit) {
    val slide = remember { Animatable(1f) }
    val confetti = remember { Animatable(0f) }
    LaunchedEffect(outcome) {
        slide.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 400f))
    }
    LaunchedEffect(outcome) { confetti.animateTo(1f, tween(1800, easing = LinearEasing)) }
    val pieces = remember {
        val r = Random(outcome.hashCode())
        val cores = listOf(Cores.Verde, Cores.Azul, Cores.Amarelo, Cores.Roxo, Cores.Vermelho)
        List(60) { Triple(Offset(r.nextFloat(), -r.nextFloat() * 0.6f), cores[r.nextInt(cores.size)], r.nextFloat()) }
    }
    Box(Modifier.fillMaxSize().background(Color(0x88000000)), contentAlignment = Alignment.BottomCenter) {
        if (outcome.winner() != null) {
            Canvas(Modifier.fillMaxSize()) {
                val t = confetti.value
                for ((start, color, spin) in pieces) {
                    val p = Offset(start.x * size.width, (start.y + t * 1.6f) * size.height)
                    rotate(spin * 720f * t, p) { drawRect(color, p, Size(14f, 24f), alpha = 1f - t * t) }
                }
            }
        }
        Column(
            Modifier.fillMaxWidth()
                .offset(y = (slide.value * 420).dp)
                .background(Cores.Superficie, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(outcome.title(), style = MaterialTheme.typography.displayLarge, color = Cores.Texto)
            Text(
                outcome.winner()?.let { tr("%s venceram!", it.nome()) } ?: tr("Ninguém venceu desta vez."),
                style = MaterialTheme.typography.bodyLarge, color = Cores.TextoSuave,
            )
            ChunkyButton(tr("Analisar partida"), Cores.Azul, onAnalyze, Modifier.fillMaxWidth())
            ChunkyButton(tr("Jogar de novo"), Cores.Verde, onPlayAgain, Modifier.fillMaxWidth().padding(top = 8.dp))
            ChunkyButton(tr("Ver tabuleiro"), Cores.Borda, onViewBoard, Modifier.fillMaxWidth())
        }
    }
}
