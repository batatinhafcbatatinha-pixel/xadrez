package io.github.batatinha.xadrez.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.match.TimeControl
import io.github.batatinha.xadrez.ui.theme.Cores

/** Opção de grade: texto principal e legenda opcional embaixo. */
data class GridOption(val label: String, val caption: String? = null)

/** Grade de opções com seleção única (contorno verde na escolhida). */
@Composable
fun OptionGrid(options: List<GridOption>, selected: Int, columns: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val hasCaption = options.any { it.caption != null }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.withIndex().chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (i, o) ->
                    val sel = i == selected
                    val bg by animateColorAsState(if (sel) Cores.SuperficieAlta else Cores.Superficie, tween(120), label = "fundo")
                    Column(
                        Modifier.weight(1f).height(if (hasCaption) 54.dp else 44.dp)
                            .background(bg, RoundedCornerShape(10.dp))
                            .border(1.5.dp, if (sel) Cores.Verde else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); onSelect(i) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(o.label, style = MaterialTheme.typography.bodyLarge, color = if (sel) Cores.Texto else Cores.TextoSuave, maxLines = 1, textAlign = TextAlign.Center)
                        if (o.caption != null) Text(o.caption, style = MaterialTheme.typography.bodyMedium, color = Cores.TextoSuave, maxLines = 1)
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun TimePicker(selected: TimeControl, modifier: Modifier = Modifier, onSelect: (TimeControl) -> Unit) {
    val opts = TimeControl.OPTIONS
    OptionGrid(
        opts.map { GridOption(it.label, it.category) },
        opts.indexOf(selected), columns = 5, modifier = modifier,
    ) { onSelect(opts[it]) }
}
