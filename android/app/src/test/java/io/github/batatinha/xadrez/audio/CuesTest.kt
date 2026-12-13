package io.github.batatinha.xadrez.audio

import io.github.batatinha.xadrez.board.BoardEffect
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Square
import org.junit.Assert.assertEquals
import org.junit.Test

class CuesTest {
    private fun moved(fen: String, uci: String) =
        BoardEffect.Moved(Game(Position.fromFen(fen)).play(Move.parseUci(uci)), byLocalSide = true)

    @Test fun pickUpIsLightTick() =
        assertEquals(listOf(Cue(Sound.PICK, Haptic.LIGHT)), BoardEffect.PickUp(Square.parse("e2")).cues())

    @Test fun quietMoveIsDrop() =
        assertEquals(listOf(Cue(Sound.DROP, Haptic.MEDIUM)), moved(Position.START.toFen(), "e2e4").cues())

    @Test fun captureIsHeavy() =
        assertEquals(listOf(Cue(Sound.CAPTURE, Haptic.HEAVY)), moved("4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1", "e4d5").cues())

    @Test fun checkAddsBell() =
        assertEquals(listOf(Cue(Sound.DROP, Haptic.MEDIUM), Cue(Sound.CHECK, null)), moved("4k3/8/8/8/8/8/8/R3K3 w - - 0 1", "a1a8").cues())

    @Test fun invalidAndDeselect() {
        assertEquals(listOf(Cue(Sound.INVALID, Haptic.MEDIUM)), BoardEffect.Invalid(Square.parse("e5")).cues())
        assertEquals(listOf(Cue(Sound.DESELECT, Haptic.LIGHT)), BoardEffect.Deselect(Square.parse("e2")).cues())
    }

    @Test fun resetIsSilent() = assertEquals(emptyList<Cue>(), BoardEffect.Reset.cues())
}
