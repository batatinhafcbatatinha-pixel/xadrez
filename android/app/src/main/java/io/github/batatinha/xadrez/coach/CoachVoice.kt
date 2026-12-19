package io.github.batatinha.xadrez.coach

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Voz do treinador via TextToSpeech do Android (pt-BR). Cada treinador tem ritmo e tom próprios.
 * A inicialização é assíncrona: a primeira fala fica pendente até o motor ficar pronto.
 */
class CoachVoice(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var released = false
    private var pending: Pair<String, Coach>? = null

    init {
        tts = runCatching {
            TextToSpeech(context.applicationContext) { status ->
                if (released) return@TextToSpeech
                if (status == TextToSpeech.SUCCESS) {
                    ready = true
                    configureLocale()
                    pending?.let { (text, coach) ->
                        pending = null
                        speakNow(text, coach)
                    }
                }
            }
        }.getOrNull()
    }

    private fun configureLocale() {
        val engine = tts ?: return
        val ptBr = Locale.Builder().setLanguage("pt").setRegion("BR").build()
        val result = runCatching { engine.setLanguage(ptBr) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            runCatching { engine.setLanguage(Locale.getDefault()) }
        }
    }

    fun speak(text: String, coach: Coach) {
        if (released || text.isBlank()) return
        if (!ready) {
            pending = text to coach
            return
        }
        speakNow(text, coach)
    }

    private fun speakNow(text: String, coach: Coach) {
        val engine = tts ?: return
        runCatching {
            engine.setSpeechRate(coach.speechRate)
            engine.setPitch(coach.speechPitch)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "treinador-${System.nanoTime()}")
        }
    }

    fun stop() {
        pending = null
        runCatching { tts?.stop() }
    }

    fun release() {
        released = true
        pending = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}
