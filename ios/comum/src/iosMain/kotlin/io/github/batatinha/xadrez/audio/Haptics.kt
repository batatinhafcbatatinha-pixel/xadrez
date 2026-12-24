package io.github.batatinha.xadrez.audio

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import io.github.batatinha.xadrez.plataforma.Aparelho
import io.github.batatinha.xadrez.plataforma.Contexto
import io.github.batatinha.xadrez.plataforma.appDoIphone

@Suppress("UNUSED_PARAMETER")
class Haptics(contexto: Contexto) {
    private val aparelho = appDoIphone.aparelho

    fun play(h: Haptic) = aparelho.vibrar(h.ordinal)
}

/**
 * Vibração dos botões. As telas pedem TextHandleMove, que o Compose ignora no iPhone:
 * sem isto os botões ficariam mudos.
 */
internal class ToqueDosBotoes(private val aparelho: Aparelho) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = aparelho.vibrar(Haptic.LIGHT.ordinal)
}
