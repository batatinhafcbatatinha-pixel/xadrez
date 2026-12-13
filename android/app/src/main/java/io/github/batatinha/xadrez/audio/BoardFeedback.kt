package io.github.batatinha.xadrez.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import io.github.batatinha.xadrez.board.BoardEffect
import io.github.batatinha.xadrez.board.BoardFeel

/** Toca som e vibração de cada efeito; o do lance espera a peça pousar. */
class BoardFeedback(context: Context) {
    val sounds = BoardSounds(context)
    private val haptics = Haptics(context)
    private val handler = Handler(Looper.getMainLooper())

    fun onEffect(e: BoardEffect) {
        val cues = e.cues()
        if (cues.isEmpty()) return
        val delay = if (e is BoardEffect.Moved && !e.played.isDrop) BoardFeel.travelMs(e.played.move.from, e.played.landing).toLong() else 0L
        val run = Runnable {
            cues.forEach { c ->
                sounds.play(c.sound)
                c.haptic?.let(haptics::play)
            }
        }
        if (delay == 0L) run.run() else handler.postDelayed(run, delay)
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        sounds.release()
    }
}
