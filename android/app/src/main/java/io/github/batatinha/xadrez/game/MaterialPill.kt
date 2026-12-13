package io.github.batatinha.xadrez.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.ui.theme.Cores

/** Faixa de um jogador: nome, se é a vez dele e a vantagem de material. */
@Composable
fun PlayerStrip(name: String, isTurn: Boolean, advantage: Int, modifier: Modifier = Modifier) {
    val dot by animateFloatAsState(if (isTurn) 1f else 0f, spring(dampingRatio = 0.45f), label = "vez")
    Row(
        modifier
            .fillMaxWidth()
            .background(if (isTurn) Cores.Superficie else Color.Transparent, RoundedCornerShape(16.dp))
            .border(2.dp, if (isTurn) Cores.Borda else Color.Transparent, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).scale(dot).background(Cores.Verde, CircleShape))
        Spacer(Modifier.width(10.dp))
        Text(name, style = MaterialTheme.typography.titleMedium, color = if (isTurn) Cores.Texto else Cores.TextoSuave)
        Spacer(Modifier.weight(1f))
        MaterialPill(advantage)
    }
}

@Composable
fun MaterialPill(advantage: Int) {
    AnimatedContent(
        targetState = advantage,
        transitionSpec = { scaleIn(spring(dampingRatio = 0.5f)) togetherWith scaleOut() },
        label = "material",
    ) { adv ->
        val ahead = adv > 0
        Row(
            Modifier
                .background(if (ahead) Cores.Verde else Cores.Borda, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(if (ahead) "+$adv" else "0", style = MaterialTheme.typography.labelLarge, color = if (ahead) Color.White else Cores.TextoSuave)
        }
    }
}
