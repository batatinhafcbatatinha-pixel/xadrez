package io.github.batatinha.xadrez.coach

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import io.github.batatinha.xadrez.bots.Temperament
import java.security.MessageDigest

/** Falas neurais pré-geradas. Uma alteração na frase invalida apenas aquele áudio. */
internal class RecordedVoice(context: Context) {
    private val assets = context.applicationContext.assets
    private var player: MediaPlayer? = null
    private var playingCapture = false
    private var nextCapture: (() -> Unit)? = null

    fun play(id: String, text: String, temperament: Temperament? = null, capture: Boolean = false): Boolean {
        // Em trocas rápidas, termine a reação atual e guarde apenas a captura mais recente.
        if (capture && playingCapture && player != null) {
            nextCapture = { play(id, text, temperament, capture = true) }
            return true
        }
        stop()
        playingCapture = capture
        val hash = MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
            .take(8).joinToString("") { "%02x".format(it) }
        return try {
            assets.openFd("voices/$id/$hash.flac").use { file ->
                val audio = MediaPlayer()
                player = audio
                audio.setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                audio.setDataSource(file.fileDescriptor, file.startOffset, file.length)
                audio.setOnPreparedListener { ready ->
                    if (player !== ready) return@setOnPreparedListener
                    if (temperament != null) {
                        ready.setVolume(temperament.volume, temperament.volume)
                    }
                    ready.start()
                }
                audio.setOnCompletionListener {
                    if (player === it) {
                        val next = nextCapture
                        stop()
                        next?.invoke()
                    }
                }
                audio.setOnErrorListener { mp, _, _ ->
                    if (player === mp) stop()
                    true
                }
                audio.prepareAsync()
            }
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    fun stop() {
        nextCapture = null
        playingCapture = false
        player?.release()
        player = null
    }
}
