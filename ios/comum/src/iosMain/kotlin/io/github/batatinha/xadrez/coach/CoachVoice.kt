package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.i18n.Idioma
import io.github.batatinha.xadrez.plataforma.Contexto

/** Prioriza o áudio gravado e só usa a voz do sistema se faltar uma fala. */
class CoachVoice(contexto: Contexto) {
    private val recorded = RecordedVoice(contexto)
    private var released = false

    fun speak(text: String, coach: Coach) {
        if (released || text.isBlank()) return
        if (recorded.play(coach.id, text)) return
        recorded.speakFallback(text.replace("(a)", ""), Idioma.codigo, coach)
    }

    fun stop() = recorded.stop()

    fun release() {
        stop()
        released = true
    }
}
