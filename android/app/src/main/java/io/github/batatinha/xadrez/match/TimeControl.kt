package io.github.batatinha.xadrez.match

import io.github.batatinha.xadrez.i18n.tr

/** Tempo por jogador + incremento por lance. minutes = 0 significa sem limite. */
data class TimeControl(val minutes: Int, val incrementSec: Int = 0) {
    val unlimited: Boolean get() = minutes == 0
    val initialMs: Long get() = minutes * 60_000L
    val incrementMs: Long get() = incrementSec * 1000L

    /** Rótulo principal: "3+2", "1h", "∞". */
    val label: String get() = when {
        unlimited -> "∞"
        minutes == 60 && incrementSec == 0 -> "1h"
        else -> "$minutes+$incrementSec"
    }

    /** Categoria pelo tempo estimado de uma partida de 40 lances. */
    val category: String get() {
        if (unlimited) return tr("livre")
        val est = minutes * 60 + 40 * incrementSec
        return when {
            est < 180 -> tr("bullet")
            est < 480 -> tr("blitz")
            est < 1500 -> tr("rápida")
            else -> tr("clássica")
        }
    }

    fun encode() = "$minutes+$incrementSec"

    companion object {
        fun decode(s: String): TimeControl {
            val p = s.split('+')
            return TimeControl(p.getOrNull(0)?.toIntOrNull() ?: 10, p.getOrNull(1)?.toIntOrNull() ?: 0)
        }

        val OPTIONS = listOf(
            TimeControl(1), TimeControl(2, 1), TimeControl(3), TimeControl(3, 2), TimeControl(5),
            TimeControl(10), TimeControl(15, 10), TimeControl(30), TimeControl(60), TimeControl(0),
        )
    }
}
