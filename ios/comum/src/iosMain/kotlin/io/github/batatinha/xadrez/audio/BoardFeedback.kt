package io.github.batatinha.xadrez.audio

import io.github.batatinha.xadrez.board.BoardEffect
import io.github.batatinha.xadrez.board.BoardFeel
import io.github.batatinha.xadrez.plataforma.Contexto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Toca som e vibração de cada efeito; o do lance espera a peça pousar. */
class BoardFeedback(contexto: Contexto) {
    val sounds = BoardSounds(contexto)
    private val haptics = Haptics(contexto)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun onEffect(e: BoardEffect) {
        val cues = e.cues()
        if (cues.isEmpty()) return
        val wait = if (e is BoardEffect.Moved && !e.played.isDrop) BoardFeel.travelMs(e.played.move.from, e.played.landing).toLong() else 0L
        if (wait == 0L) play(cues) else scope.launch {
            delay(wait)
            play(cues)
        }
    }

    private fun play(cues: List<Cue>) = cues.forEach { c ->
        sounds.play(c.sound)
        c.haptic?.let(haptics::play)
    }

    fun release() = scope.cancel()
}
