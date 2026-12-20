package io.github.batatinha.xadrez.themes

import androidx.compose.ui.graphics.Color
import io.github.batatinha.xadrez.board.BoardThemes
import org.junit.Assert.*
import org.junit.Test

class CustomThemeTest {
    private val item = CustomTheme.create(BoardThemes.NOITE).copy(name = "Maré | Lua",
        colors = listOf(0xff101015.toInt(), 0xff252531.toInt(), 0xff000000.toInt(), 0xff00ffef.toInt()),
        shine = listOf(0, 100))

    @Test fun roundTrip() {
        assertEquals(item, CustomTheme.decode(item.encode()))
        val board = item.board()
        assertEquals(Color(0xff101015), board.light)
        assertEquals(Color(0xff252531), board.dark)
        assertEquals(Color.Black, board.whitePiece.body)
        assertEquals(Color(0xff00ffef), board.blackPiece.body)
        assertEquals(0f, board.whitePiece.highlight.alpha, .001f)
        assertEquals(1f, board.blackPiece.highlight.alpha, .001f)
    }

    @Test fun builtInsCannotBeOverwritten() {
        for (base in BoardThemes.all) {
            assertNull(CustomTheme.decode(item.copy(id = base.id).encode()))
            assertNotEquals(base.id, CustomTheme.create(base).id)
        }
    }

    @Test fun editKeepsIdentity() {
        val updated = item.copy(name = "Noite fria", shine = listOf(15, 65))
        val restored = CustomTheme.decode(updated.encode())!!
        assertEquals(item.id, restored.id)
        assertEquals(updated, restored)
        assertNotEquals(CustomTheme.create(BoardThemes.NOITE).id, restored.id)
    }

    @Test fun badRecordsAreIgnored() {
        assertNull(CustomTheme.decode("incompleto"))
        assertNull(CustomTheme.decode(item.copy(shine = listOf(101, 1)).encode()))
        assertNull(CustomTheme.decode(item.copy(base = "outro").encode()))
    }
}
