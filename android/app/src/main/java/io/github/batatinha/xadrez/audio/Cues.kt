package io.github.batatinha.xadrez.audio

import io.github.batatinha.xadrez.board.BoardEffect

enum class Sound { PICK, DROP, CAPTURE, DESELECT, INVALID, CHECK, EXPLODE }
enum class Haptic { LIGHT, MEDIUM, HEAVY }

data class Cue(val sound: Sound, val haptic: Haptic?)

/** O que se ouve e se sente em cada evento do tabuleiro. */
fun BoardEffect.cues(): List<Cue> = when (this) {
    is BoardEffect.PickUp -> listOf(Cue(Sound.PICK, Haptic.LIGHT))
    is BoardEffect.Deselect -> listOf(Cue(Sound.DESELECT, Haptic.LIGHT))
    is BoardEffect.Invalid -> listOf(Cue(Sound.INVALID, Haptic.MEDIUM))
    is BoardEffect.Moved -> buildList {
        add(
            when {
                played.moverExplodes -> Cue(Sound.EXPLODE, Haptic.HEAVY)
                played.captured != null -> Cue(Sound.CAPTURE, Haptic.HEAVY)
                else -> Cue(Sound.DROP, Haptic.MEDIUM)
            },
        )
        if (played.givesCheck) add(Cue(Sound.CHECK, null))
    }
    is BoardEffect.DropPicked -> listOf(if (type != null) Cue(Sound.PICK, Haptic.LIGHT) else Cue(Sound.DESELECT, Haptic.LIGHT))
    is BoardEffect.AskPromotion, BoardEffect.Reset -> emptyList()
}
