@file:OptIn(ExperimentalForeignApi::class, ExperimentalUnsignedTypes::class)

package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.bots.Temperament
import io.github.batatinha.xadrez.plataforma.Contexto
import io.github.batatinha.xadrez.plataforma.appDoIphone
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH

/** Falas neurais pré-geradas, as mesmas do Android: o nome do arquivo vem do texto da fala. */
@Suppress("UNUSED_PARAMETER")
internal class RecordedVoice(contexto: Contexto) {
    private val voz = appDoIphone.aparelho.criarVoz()
    /** Muda a cada fala: o aviso de fim de uma fala antiga é ignorado. */
    private var vez = 0
    private var playing = false
    private var playingCapture = false
    private var nextCapture: (() -> Unit)? = null

    fun play(id: String, text: String, temperament: Temperament? = null, capture: Boolean = false): Boolean {
        // Em trocas rápidas, termine a reação atual e guarde apenas a captura mais recente.
        if (capture && playingCapture && playing) {
            nextCapture = { play(id, text, temperament, capture = true) }
            return true
        }
        stop()
        if (text.isEmpty()) return false
        val minha = ++vez
        playing = voz.tocar("$id/${nomeDaFala(text)}.flac", temperament?.volume ?: 1f) {
            if (minha == vez) {
                val next = nextCapture
                stop()
                next?.invoke()
            }
        }
        playingCapture = capture && playing
        return playing
    }

    fun stop() {
        vez++
        nextCapture = null
        playingCapture = false
        playing = false
        voz.parar()
    }

    /** Voz do sistema, para uma fala sem gravação. */
    fun speakFallback(text: String, language: String, coach: Coach) = voz.falar(
        text, language, coach.gender == CoachGender.FEMALE,
        coach.speechRate.coerceIn(0.5f, 2f), coach.speechPitch.coerceIn(0.92f, 1.08f),
    )
}

/** Os 8 primeiros bytes do SHA-256 do texto, em hexadecimal. */
private fun nomeDaFala(text: String): String {
    val bytes = text.encodeToByteArray()
    val hash = UByteArray(CC_SHA256_DIGEST_LENGTH)
    bytes.usePinned { entrada ->
        hash.usePinned { saida -> CC_SHA256(entrada.addressOf(0), bytes.size.convert(), saida.addressOf(0)) }
    }
    return hash.take(8).joinToString("") { it.toString(16).padStart(2, '0') }
}
