package io.github.batatinha.xadrez.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.StrokeCap
import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType

/**
 * Peças originais: silhuetas gordinhas desenhadas num quadrado 0..1 (y para baixo),
 * com "lábio" de sombra embaixo (como os botões fofos), brilho em cima e sem contorno.
 */
private object Shapes {
    private fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float) =
        Path().apply { addRoundRect(RoundRect(Rect(l, t, r, b), CornerRadius(rad))) }

    private fun circle(cx: Float, cy: Float, r: Float) =
        Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }

    private fun union(vararg ps: Path): Path = ps.reduce { a, b -> Path().apply { op(a, b, PathOperation.Union) } }
    private fun minus(a: Path, b: Path): Path = Path().apply { op(a, b, PathOperation.Difference) }

    private fun base() = rr(0.20f, 0.78f, 0.80f, 0.92f, 0.07f)

    val pawn: Path = union(
        circle(0.5f, 0.30f, 0.15f),
        Path().apply {
            moveTo(0.40f, 0.40f)
            lineTo(0.60f, 0.40f)
            cubicTo(0.62f, 0.55f, 0.70f, 0.66f, 0.72f, 0.80f)
            lineTo(0.28f, 0.80f)
            cubicTo(0.30f, 0.66f, 0.38f, 0.55f, 0.40f, 0.40f)
            close()
        },
        rr(0.33f, 0.42f, 0.67f, 0.50f, 0.04f),
        base(),
    )

    val rook: Path = minus(
        union(
            rr(0.25f, 0.14f, 0.75f, 0.38f, 0.06f),
            Path().apply {
                moveTo(0.33f, 0.36f); lineTo(0.67f, 0.36f)
                lineTo(0.70f, 0.80f); lineTo(0.30f, 0.80f); close()
            },
            base(),
        ),
        union(rr(0.37f, 0.10f, 0.44f, 0.24f, 0.02f), rr(0.56f, 0.10f, 0.63f, 0.24f, 0.02f)),
    )

    val knight: Path = union(
        Path().apply {
            moveTo(0.74f, 0.80f)
            cubicTo(0.78f, 0.62f, 0.78f, 0.40f, 0.66f, 0.24f)
            lineTo(0.62f, 0.08f) // orelha
            lineTo(0.52f, 0.18f)
            cubicTo(0.40f, 0.20f, 0.30f, 0.30f, 0.22f, 0.44f)
            cubicTo(0.18f, 0.52f, 0.24f, 0.58f, 0.32f, 0.56f)
            cubicTo(0.38f, 0.54f, 0.42f, 0.52f, 0.47f, 0.48f)
            cubicTo(0.42f, 0.60f, 0.32f, 0.68f, 0.30f, 0.80f)
            close()
        },
        base(),
    )

    val bishop: Path = union(
        circle(0.5f, 0.13f, 0.07f),
        Path().apply {
            moveTo(0.5f, 0.17f)
            cubicTo(0.70f, 0.28f, 0.72f, 0.48f, 0.62f, 0.58f)
            lineTo(0.38f, 0.58f)
            cubicTo(0.28f, 0.48f, 0.30f, 0.28f, 0.5f, 0.17f)
            close()
        },
        rr(0.34f, 0.56f, 0.66f, 0.64f, 0.04f),
        Path().apply {
            moveTo(0.42f, 0.62f); lineTo(0.58f, 0.62f)
            lineTo(0.66f, 0.80f); lineTo(0.34f, 0.80f); close()
        },
        base(),
    )

    val queen: Path = union(
        circle(0.22f, 0.24f, 0.065f), circle(0.36f, 0.15f, 0.065f), circle(0.5f, 0.11f, 0.07f),
        circle(0.64f, 0.15f, 0.065f), circle(0.78f, 0.24f, 0.065f),
        Path().apply {
            moveTo(0.22f, 0.26f); lineTo(0.36f, 0.42f); lineTo(0.36f, 0.17f)
            lineTo(0.5f, 0.38f); lineTo(0.64f, 0.17f); lineTo(0.64f, 0.42f)
            lineTo(0.78f, 0.26f); lineTo(0.70f, 0.62f); lineTo(0.30f, 0.62f); close()
        },
        rr(0.30f, 0.58f, 0.70f, 0.66f, 0.04f),
        Path().apply {
            moveTo(0.36f, 0.64f); lineTo(0.64f, 0.64f)
            lineTo(0.70f, 0.80f); lineTo(0.30f, 0.80f); close()
        },
        base(),
    )

    val king: Path = union(
        rr(0.455f, 0.04f, 0.545f, 0.26f, 0.03f),
        rr(0.39f, 0.10f, 0.61f, 0.18f, 0.03f),
        Path().apply {
            moveTo(0.5f, 0.24f)
            cubicTo(0.76f, 0.22f, 0.82f, 0.44f, 0.68f, 0.60f)
            lineTo(0.32f, 0.60f)
            cubicTo(0.18f, 0.44f, 0.24f, 0.22f, 0.5f, 0.24f)
            close()
        },
        rr(0.30f, 0.56f, 0.70f, 0.64f, 0.04f),
        Path().apply {
            moveTo(0.36f, 0.62f); lineTo(0.64f, 0.62f)
            lineTo(0.70f, 0.80f); lineTo(0.30f, 0.80f); close()
        },
        base(),
    )

    fun of(t: PieceType) = when (t) {
        PieceType.PAWN -> pawn
        PieceType.KNIGHT -> knight
        PieceType.BISHOP -> bishop
        PieceType.ROOK -> rook
        PieceType.QUEEN -> queen
        PieceType.KING -> king
    }
}

/** Desenha a peça centrada em [center], ocupando um quadrado de lado [size]. */
fun DrawScope.drawPiece(piece: Piece, center: Offset, size: Float, colors: PieceColors, alpha: Float = 1f) {
    val path = Shapes.of(piece.type)
    withTransform({
        translate(center.x - size / 2, center.y - size / 2)
        scale(size, size, Offset.Zero)
    }) {
        // contorno por baixo de tudo (só metade da largura aparece, por fora)
        colors.outline?.let { o ->
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.05f, join = androidx.compose.ui.graphics.StrokeJoin.Round)
            drawPath(path, o, alpha = alpha, style = stroke)
            translate(0f, 0.06f) { drawPath(path, o, alpha = alpha, style = stroke) }
        }
        // Lábio de sombra: a mesma forma, deslocada para baixo
        translate(0f, 0.06f) { drawPath(path, colors.shade, alpha = alpha) }
        drawPath(path, colors.body, alpha = alpha)
        clipPath(path) {
            // brilho no alto à esquerda
            drawOval(colors.highlight, topLeft = Offset(0.28f, 0.10f), size = androidx.compose.ui.geometry.Size(0.18f, 0.10f), alpha = alpha)
            // faixa de sombra na base, dá volume
            drawRect(colors.shade.copy(alpha = 0.55f), topLeft = Offset(0f, 0.86f), size = androidx.compose.ui.geometry.Size(1f, 0.1f), alpha = alpha)
        }
        when (piece.type) {
            PieceType.KNIGHT -> drawCircle(colors.detail, radius = 0.035f, center = Offset(0.48f, 0.32f), alpha = alpha)
            PieceType.BISHOP -> drawLine(colors.detail, Offset(0.55f, 0.30f), Offset(0.47f, 0.42f), strokeWidth = 0.035f, cap = StrokeCap.Round, alpha = alpha)
            else -> Unit
        }
    }
}

/** Sombra suave no chão, usada quando a peça está levantada. */
fun DrawScope.drawPieceShadow(center: Offset, size: Float, lift: Float) {
    if (lift <= 0f) return
    val w = size * (0.62f + 0.1f * lift)
    val h = size * 0.16f
    drawOval(
        Color.Black.copy(alpha = 0.28f * lift),
        topLeft = Offset(center.x - w / 2, center.y + size * 0.36f - h / 2),
        size = androidx.compose.ui.geometry.Size(w, h),
    )
}
