package io.github.batatinha.xadrez.audio

import io.github.batatinha.xadrez.plataforma.Contexto
import io.github.batatinha.xadrez.plataforma.appDoIphone
import kotlin.random.Random

/** Sons do tabuleiro: variantes sorteadas e tom levemente aleatório. Volumes iguais aos do Android. */
@Suppress("UNUSED_PARAMETER")
class BoardSounds(contexto: Contexto) {
    private val aparelho = appDoIphone.aparelho

    private fun play(names: List<String>, volume: Float = 1f, varyPitch: Boolean = true) {
        val rate = if (varyPitch) 0.95f + Random.nextFloat() * 0.1f else 1f
        aparelho.tocarSom(names.random(), volume, rate)
    }

    fun play(sound: Sound) = when (sound) {
        Sound.PICK -> play(PICK, 0.8f)
        Sound.DROP -> play(DROP)
        Sound.CAPTURE -> play(CAPTURE)
        Sound.DESELECT -> play(listOf("som_desselecionar"), 0.7f)
        Sound.INVALID -> play(listOf("som_invalido"), 0.8f, varyPitch = false)
        Sound.CHECK -> play(listOf("som_xeque"), 0.7f, varyPitch = false)
        Sound.EXPLODE -> play(listOf("som_explosao"))
    }

    /** Escala do combo nos puzzles: passo 1..8. */
    fun combo(step: Int) = play(listOf("som_combo_${step.coerceIn(1, 8)}"), varyPitch = false)

    /** Aviso discreto de que o relógio do jogador está acabando. */
    fun lowTime() = play(listOf("som_pouco_tempo"), 0.75f, varyPitch = false)

    private companion object {
        val PICK = listOf("som_pegar_a", "som_pegar_b", "som_pegar_c")
        val DROP = listOf("som_soltar_a", "som_soltar_b", "som_soltar_c")
        val CAPTURE = listOf("som_capturar_a", "som_capturar_b")
    }
}
