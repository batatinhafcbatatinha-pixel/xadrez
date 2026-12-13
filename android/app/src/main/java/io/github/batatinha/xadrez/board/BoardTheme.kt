package io.github.batatinha.xadrez.board

import androidx.compose.ui.graphics.Color

data class PieceColors(val body: Color, val shade: Color, val highlight: Color, val detail: Color)

data class BoardTheme(
    val name: String,
    val light: Color,
    val dark: Color,
    val lastMove: Color,
    val selected: Color,
    val dot: Color,
    val captureRing: Color,
    val hover: Color,
    val check: Color,
    val background: Color,
    val whitePiece: PieceColors,
    val blackPiece: PieceColors,
)

object BoardThemes {
    val NOITE = BoardTheme(
        name = "Noite",
        light = Color(0xFF22333B),
        dark = Color(0xFF1A272D),
        lastMove = Color(0x3389E3FF),
        selected = Color(0x4D89E3FF),
        dot = Color(0x80A9BCC6),
        captureRing = Color(0x99A9BCC6),
        hover = Color(0x40FFFFFF),
        check = Color(0xFFFF4B4B),
        background = Color(0xFF131F24),
        whitePiece = PieceColors(Color(0xFFE8F1F5), Color(0xFFA9BCC6), Color(0x99FFFFFF), Color(0xFF8AA0AB)),
        blackPiece = PieceColors(Color(0xFF6B8794), Color(0xFF445A64), Color(0x40FFFFFF), Color(0xFF34464E)),
    )

    val all = listOf(NOITE)
}
