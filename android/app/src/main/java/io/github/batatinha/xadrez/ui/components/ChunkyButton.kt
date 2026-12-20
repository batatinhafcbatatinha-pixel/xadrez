package io.github.batatinha.xadrez.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.luminance
import io.github.batatinha.xadrez.ui.theme.Cores
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Botão "fofo": borda inferior escura que afunda ao apertar. */
@Composable
fun ChunkyButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textColor: Color = Color.White,
    horizontalPadding: Dp = 16.dp,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val sober = Cores.sobrio
    val depth = if (sober) 0.dp else 3.dp
    val haptics = LocalHapticFeedback.current
    val drop by animateDpAsState(if (pressed && enabled) depth else 0.dp, tween(60), label = "afundar")
    val face = if (!enabled) Cores.Borda else if (sober && pressed) lerp(color, Color.Black, 0.12f) else color
    val lip = lerp(face, Color.Black, 0.25f)
    val shape = RoundedCornerShape(if (sober) 6.dp else 12.dp)
    Box(
        modifier
            .height(52.dp + depth)
            .clickable(interactionSource = interactions, indication = null, enabled = enabled, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
    ) {
        Box(Modifier.fillMaxWidth().height(52.dp).offset(y = depth).background(lip, shape))
        Box(
            Modifier.fillMaxWidth().height(52.dp).offset(y = drop).background(face, shape).padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            val ink = when {
                !enabled -> Cores.TextoSuave
                sober && face.luminance() > 0.35f -> Cores.Fundo
                else -> textColor
            }
            Text(if (sober) text else text.uppercase(), color = ink,
                style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
        }
    }
}
