package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Square
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Todos os tempos e escalas da sensação do tabuleiro, medidos na gravação do Duolingo
 * (pesquisa/NOTAS.md). Ajuste fino só aqui.
 */
object BoardFeel {
    const val SELECT_SCALE = 1.3f
    const val SELECT_OVERSHOOT = 1.38f
    const val SELECT_MS = 70

    const val TRAVEL_MIN_MS = 100
    const val TRAVEL_MAX_MS = 180

    const val SETTLE_MS = 90
    const val SETTLE_SQUASH = 0.95f
    const val DESELECT_MS = 80
    const val DOT_IN_MS = 120

    const val CAPTURE_RING_MS = 400
    const val CAPTURE_CHIPS_MS = 450
    const val FLOAT_NUMBER_MS = 700
    const val EPIC_MS = 700
    const val INVALID_SHAKE_MS = 200
    const val CHECK_PULSE_MS = 800

    const val BOT_DELAY_MIN_MS = 400
    const val BOT_DELAY_MAX_MS = 700

    const val DRAG_LIFT_DP = 28

    private val MAX_DIST = sqrt(98.0)

    /** Duração da viagem: 1 casa = mínimo, diagonal inteira = máximo, linear no meio. */
    fun travelMs(from: Square, to: Square): Int {
        val d = hypot((to.file - from.file).toDouble(), (to.rank - from.rank).toDouble())
        val t = ((d - 1.0) / (MAX_DIST - 1.0)).coerceIn(0.0, 1.0)
        return (TRAVEL_MIN_MS + t * (TRAVEL_MAX_MS - TRAVEL_MIN_MS)).roundToInt()
    }
}
