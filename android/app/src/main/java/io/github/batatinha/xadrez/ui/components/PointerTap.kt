package io.github.batatinha.xadrez.ui.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/** Toque com estado de "apertado", para superfícies fofas que afundam. */
fun Modifier.pointerTap(enabled: Boolean, onPress: (Boolean) -> Unit, onClick: () -> Unit): Modifier =
    if (!enabled) this else pointerInput(Unit) {
        detectTapGestures(
            onPress = {
                onPress(true)
                tryAwaitRelease()
                onPress(false)
            },
            onTap = { onClick() },
        )
    }
