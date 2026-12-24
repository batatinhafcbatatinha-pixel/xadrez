package io.github.batatinha.xadrez.board

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** [outline]: contorno opcional, para a peça clara não sumir na casa clara. */
data class PieceColors(val body: Color, val shade: Color, val highlight: Color, val detail: Color, val outline: Color? = null)

data class BoardTheme(
    val id: String,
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
) {
    /**
     * Cor das letras e números sobre uma casa: a da casa oposta, puxada para o claro ou o escuro
     * só até ficar legível. Assim vale para qualquer tema, inclusive os criados pela pessoa.
     */
    fun coordinateInk(onDark: Boolean): Color {
        val square = if (onDark) dark else light
        val other = if (onDark) light else dark
        val end = if (square.luminance() < 0.18f) Color.White else Color.Black
        return (0..20).map { lerp(other, end, it / 20f) }.first { contrast(it, square) >= COORDINATE_CONTRAST || it == end }
    }
}

/** Contraste mínimo recomendado para texto pequeno (WCAG AA). */
const val COORDINATE_CONTRAST = 4.5f

fun contrast(a: Color, b: Color): Float {
    val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (hi + 0.05f) / (lo + 0.05f)
}

object BoardThemes {
    val NOITE = BoardTheme(
        id = "noite",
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

    val FLORESTA = BoardTheme(
        id = "floresta", name = "Floresta",
        light = Color(0xFFE6F2C8), dark = Color(0xFF8BBF5A),
        lastMove = Color(0x66FFE14D), selected = Color(0x80FFE14D),
        dot = Color(0x66355A1E), captureRing = Color(0x80355A1E), hover = Color(0x40FFFFFF),
        check = Color(0xFFFF4B4B), background = Color(0xFF131F24),
        whitePiece = PieceColors(Color(0xFFFFFFFF), Color(0xFFA9BE8E), Color(0xAAFFFFFF), Color(0xFF6E8752), Color(0xFF3F5A2C)),
        blackPiece = PieceColors(Color(0xFF3F6A2A), Color(0xFF26431A), Color(0x40FFFFFF), Color(0xFF1C3212)),
    )

    val DOCE = BoardTheme(
        id = "doce", name = "Doce",
        light = Color(0xFFFFEAF1), dark = Color(0xFFF5AFCB),
        lastMove = Color(0x6680D8FF), selected = Color(0x8080D8FF),
        dot = Color(0x66A0527A), captureRing = Color(0x80A0527A), hover = Color(0x40FFFFFF),
        check = Color(0xFFFF4B4B), background = Color(0xFF131F24),
        whitePiece = PieceColors(Color(0xFFFFFFFF), Color(0xFFD9AFC5), Color(0xAAFFFFFF), Color(0xFFB07A95), Color(0xFF8A5274)),
        blackPiece = PieceColors(Color(0xFF8A63C2), Color(0xFF5E3F92), Color(0x50FFFFFF), Color(0xFF452C70)),
    )

    val MADEIRA = BoardTheme(
        id = "madeira", name = "Madeira",
        light = Color(0xFFF0D9B5), dark = Color(0xFFB98A5E),
        lastMove = Color(0x66FFF06B), selected = Color(0x80FFF06B),
        dot = Color(0x665A3B22), captureRing = Color(0x805A3B22), hover = Color(0x40FFFFFF),
        check = Color(0xFFFF4B4B), background = Color(0xFF131F24),
        whitePiece = PieceColors(Color(0xFFFFF8EC), Color(0xFFC9AD86), Color(0xAAFFFFFF), Color(0xFF9A7D59), Color(0xFF5E4428)),
        blackPiece = PieceColors(Color(0xFF5E3D24), Color(0xFF3B2614), Color(0x40FFFFFF), Color(0xFF2A1A0D)),
    )

    val NEON = BoardTheme(
        id = "neon", name = "Neon",
        light = Color(0xFF241547), dark = Color(0xFF160D30),
        lastMove = Color(0x4D00F0FF), selected = Color(0x6600F0FF),
        dot = Color(0x99FF5FD2), captureRing = Color(0xCCFF5FD2), hover = Color(0x33FFFFFF),
        check = Color(0xFFFF3B6B), background = Color(0xFF131F24),
        whitePiece = PieceColors(Color(0xFF8DFBFF), Color(0xFF2AA9B8), Color(0xAAFFFFFF), Color(0xFF1C7F8C)),
        blackPiece = PieceColors(Color(0xFFFF6AD5), Color(0xFFA62A8C), Color(0x66FFFFFF), Color(0xFF7A1C67)),
    )

    val all = listOf(NOITE, FLORESTA, DOCE, MADEIRA, NEON)

    fun byId(id: String) = all.firstOrNull { it.id == id } ?: NOITE
}
