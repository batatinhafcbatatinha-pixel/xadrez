package io.github.batatinha.xadrez.themes

import io.github.batatinha.xadrez.plataforma.idAleatorio
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import io.github.batatinha.xadrez.board.BoardTheme
import io.github.batatinha.xadrez.board.BoardThemes
import io.github.batatinha.xadrez.board.PieceColors

internal data class CustomTheme(
    val id: String, val base: String, val name: String,
    val colors: List<Int>, val shine: List<Int>,
) {
    fun board(): BoardTheme {
        val original = BoardThemes.byId(base)
        fun piece(index: Int, source: PieceColors): PieceColors {
            val body = Color(colors[index + 2])
            val highlight = Color.White.copy(alpha = shine[index] / 100f)
            if (body == source.body) return source.copy(highlight = highlight)
            val dark = body.luminance() < .18f
            fun scale(f: Float) = Color(body.red * f, body.green * f, body.blue * f)
            return PieceColors(body, scale(.65f), highlight,
                if (dark) Color.White.copy(alpha = .72f) else scale(.38f),
                if (dark) Color.White.copy(alpha = .64f) else scale(.32f))
        }
        val ink = if (colors.map { Color(it).luminance() }.take(2).average() < .22) Color.White else Color.Black
        return original.copy(id = id, name = name, light = Color(colors[0]), dark = Color(colors[1]),
            whitePiece = piece(0, original.whitePiece), blackPiece = piece(1, original.blackPiece),
            dot = ink.copy(alpha = .48f), captureRing = ink.copy(alpha = .62f))
    }

    fun encode() = (listOf(id, base) + colors + shine + name).joinToString("|")

    companion object {
        fun create(t: BoardTheme) = CustomTheme("custom-" + idAleatorio(), t.id, "",
            listOf(t.light, t.dark, t.whitePiece.body, t.blackPiece.body).map { it.toArgb() },
            listOf(t.whitePiece, t.blackPiece).map { (it.highlight.alpha * 100 + .5f).toInt() })

        fun decode(record: String): CustomTheme? {
            val parts = record.split('|', limit = 9)
            if (parts.size != 9 || !parts[0].startsWith("custom-") ||
                BoardThemes.all.none { it.id == parts[1] } || parts[8].isBlank()) return null
            val values = parts.subList(2, 8).map { it.toIntOrNull() ?: return null }
            if (values.take(4).any { it ushr 24 != 255 } || values.drop(4).any { it !in 0..100 }) return null
            return CustomTheme(parts[0], parts[1], parts[8], values.take(4), values.drop(4))
        }
    }
}
