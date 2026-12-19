package io.github.batatinha.xadrez.nav

import io.github.batatinha.xadrez.Screen
import io.github.batatinha.xadrez.rules.Side
import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenTest {
    @Test
    fun `telas sobrevivem a ida e volta pelo texto salvo`() {
        val all = listOf(
            Screen.Home, Screen.Puzzles, Screen.Local(), Screen.Local("atomic"), Screen.Themes, Screen.Crazy, Screen.VariantSetup("crazyhouse"),
            Screen.Match("barao", Side.BLACK, "3+2", 3), Screen.Match("pipoca", Side.WHITE, "1+0", 0, "960"),
            Screen.CoachSetup, Screen.Coach("teo", 1200, Side.BLACK, "10+0", 2), Screen.Coach("gambito", 400, Side.WHITE, "0+0", 0),
        )
        for (s in all) assertEquals(s, Screen.decode(s.encode()))
    }

    @Test
    fun `texto desconhecido volta para o início`() {
        assertEquals(Screen.Home, Screen.decode("lixo"))
    }
}
