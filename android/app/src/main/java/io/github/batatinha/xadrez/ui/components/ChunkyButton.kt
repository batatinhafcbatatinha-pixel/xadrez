package io.github.batatinha.xadrez.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val Profundidade = 3.dp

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
    var pressed by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val drop by animateDpAsState(if (pressed && enabled) Profundidade else 0.dp, tween(60), label = "afundar")
    val face = if (enabled) color else Color(0xFF37464F)
    val lip = lerp(face, Color.Black, 0.25f)
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .height(52.dp + Profundidade)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        pressed = true
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onClick() },
                )
            },
    ) {
        Box(Modifier.fillMaxWidth().height(52.dp).offset(y = Profundidade).background(lip, shape))
        Box(
            Modifier.fillMaxWidth().height(52.dp).offset(y = drop).background(face, shape).padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(text.uppercase(), color = if (enabled) textColor else Color(0xFF8FA3AD), style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
        }
    }
}
