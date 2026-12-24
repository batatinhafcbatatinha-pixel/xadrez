package io.github.batatinha.xadrez.board

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import io.github.batatinha.xadrez.themes.CustomTheme
import org.junit.Assert.assertTrue
import org.junit.Test

class CoordinateInkTest {
    private fun check(t: BoardTheme) {
        for (onDark in listOf(true, false)) {
            val c = contrast(t.coordinateInk(onDark), if (onDark) t.dark else t.light)
            assertTrue("${t.name} (casa ${if (onDark) "escura" else "clara"}): contraste $c", c >= COORDINATE_CONTRAST - 0.05f)
        }
    }

    @Test
    fun `letras legíveis em todos os temas do app`() = BoardThemes.all.forEach(::check)

    @Test
    fun `letras legíveis em temas criados com qualquer par de cores`() {
        val tones = listOf(Color.White, Color.Black, Color.Gray, Color.Red, Color.Yellow, Color.Blue, Color(0xFF757575))
        val base = CustomTheme.create(BoardThemes.NOITE).copy(name = "x")
        for (a in tones) for (b in tones) {
            check(base.copy(colors = listOf(a.toArgb(), b.toArgb()) + base.colors.drop(2)).board())
        }
    }
}
