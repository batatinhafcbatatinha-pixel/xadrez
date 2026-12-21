package io.github.batatinha.xadrez.bots

import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.legalMoves
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Tempo de pensar "humano" em partidas com relógio: o bot gasta o próprio relógio como uma pessoa.
 *
 * - Dificuldade: rápido em lances óbvios (lance único, só uma opção boa, mate), devagar quando
 *   várias opções parecidas competem.
 * - Nível: quem é forte joga a abertura quase de memória e concentra o tempo nas posições
 *   difíceis; o iniciante é mais impulsivo e pensa de forma mais uniforme (e às vezes trava
 *   logo no começo).
 * - Imprevisibilidade: de vez em quando trava num lance ou joga na hora, como gente.
 *
 * Nunca arrisca perder no tempo: no máximo 10% do relógio restante, bem menos no aperto.
 */
object HumanPace {
    fun thinkMs(
        pos: Position,
        lines: List<EngineLine>,
        chosen: Move,
        remainingMs: Long,
        incrementMs: Long,
        plies: Int,
        elo: Int,
        rng: Random = Random.Default,
    ): Long {
        if (remainingMs <= 0) return 0
        val legal = pos.legalMoves().size
        if (legal <= 1) return rng.nextLong(350, 800).coerceAtMost(remainingMs / 10)
        val panic = remainingMs < 20_000
        // 0 = iniciante (400), 1 = mestre de verdade (2800+)
        val skill = ((elo - 400) / 2400.0).coerceIn(0.0, 1.0)

        val moveNo = plies / 2 + 1
        val movesLeft = max(25, 45 - moveNo)
        val budget = remainingMs / movesLeft + incrementMs * 4 / 5

        var difficulty = 1.0
        val best = lines.firstOrNull()
        if (best != null) {
            val second = lines.getOrNull(1)
            val gap = if (second != null) best.cp - second.cp else 0
            val close = lines.count { best.cp - it.cp <= 40 }
            difficulty = when {
                best.mate != null && best.mate > 0 -> .6
                second != null && gap >= 300 -> .4 // só um lance presta: óbvio
                close >= 3 -> 1.6 // várias opções equivalentes: dúvida
                gap <= 80 -> 1.2
                else -> 1.0
            }
            if (chosen != best.move) difficulty *= .8 // erro de quem nem pensou direito
        }
        if (legal <= 3) difficulty *= .6
        if (legal >= 35) difficulty *= 1.15
        // Fortes percebem o que é difícil e dosam o tempo; iniciantes pensam de forma mais uniforme.
        // Na abertura o forte joga de memória, mesmo com várias opções parecidas.
        val sensitivity = if (moveNo <= 10) lerp(.45, .1, skill) else lerp(.45, 1.25, skill)
        difficulty = 1 + (difficulty - 1) * sensitivity

        val phase = when {
            moveNo <= 6 -> lerp(.55, .15, skill) // abertura: o forte joga de memória
            moveNo <= 12 -> lerp(.8, .45, skill)
            else -> 1.0
        }
        val temperament = lerp(.7, 1.0, skill) // iniciante é mais impulsivo

        val roll = rng.nextDouble()
        val stuckChance = .07 + (1 - skill) * .06
        val mood = when {
            panic -> 1.0
            roll < stuckChance -> 2.2 // travou pensando
            roll < stuckChance + .1 -> .35 // jogou na hora
            else -> .75 + rng.nextDouble() * .6
        }

        val wanted = (budget * difficulty * phase * temperament * mood).toLong()
        val cap = if (panic) remainingMs / 25 else min(remainingMs / 10, 45_000L)
        val floor = if (panic) 250L else 600L
        return wanted.coerceIn(min(floor, cap), max(cap, 0))
    }

    private fun lerp(a: Double, b: Double, t: Double) = a + (b - a) * t
}
