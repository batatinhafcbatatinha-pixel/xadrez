package io.github.batatinha.xadrez.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import io.github.batatinha.xadrez.R
import kotlin.random.Random

/** Sons do tabuleiro: variantes sorteadas e tom levemente aleatório, como no Duolingo. */
class BoardSounds(private val context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        ).build()

    private fun load(vararg ids: Int) = ids.map { pool.load(context, it, 1) }

    private val pick = load(R.raw.som_pegar_a, R.raw.som_pegar_b, R.raw.som_pegar_c)
    private val drop = load(R.raw.som_soltar_a, R.raw.som_soltar_b, R.raw.som_soltar_c)
    private val capture = load(R.raw.som_capturar_a, R.raw.som_capturar_b)
    private val deselect = load(R.raw.som_desselecionar)
    private val invalid = load(R.raw.som_invalido)
    private val check = load(R.raw.som_xeque)
    private val explode = load(R.raw.som_explosao)
    private val lowTime = load(R.raw.som_pouco_tempo)
    private val combo = load(
        R.raw.som_combo_1, R.raw.som_combo_2, R.raw.som_combo_3, R.raw.som_combo_4,
        R.raw.som_combo_5, R.raw.som_combo_6, R.raw.som_combo_7, R.raw.som_combo_8,
    )

    private fun play(ids: List<Int>, volume: Float = 1f, varyPitch: Boolean = true) {
        val rate = if (varyPitch) 0.95f + Random.nextFloat() * 0.1f else 1f
        pool.play(ids.random(), volume, volume, 1, 0, rate)
    }

    fun play(sound: Sound) = when (sound) {
        Sound.PICK -> play(pick, 0.8f)
        Sound.DROP -> play(drop)
        Sound.CAPTURE -> play(capture)
        Sound.DESELECT -> play(deselect, 0.7f)
        Sound.INVALID -> play(invalid, 0.8f, varyPitch = false)
        Sound.CHECK -> play(check, 0.7f, varyPitch = false)
        Sound.EXPLODE -> play(explode)
    }

    /** Escala do combo nos puzzles: passo 1..8. */
    fun combo(step: Int) = play(listOf(combo[(step - 1).coerceIn(0, 7)]), varyPitch = false)

    /** Aviso discreto de que o relógio do jogador está acabando. */
    fun lowTime() = play(lowTime, 0.75f, varyPitch = false)

    fun release() = pool.release()
}
