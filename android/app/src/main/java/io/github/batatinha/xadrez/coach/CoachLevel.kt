package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.i18n.tr
import io.github.batatinha.xadrez.bots.BotStyle
import io.github.batatinha.xadrez.bots.BrainProfile

/** Força do treinador (e do adversário que ele representa) em um nível amigável. */
data class CoachLevel(
    val elo: Int,
    private val namePt: String,
    val depth: Int,
    val multiPv: Int,
    val randomChance: Float,
    val worstChance: Float,
    val toleranceCp: Int,
    val noiseCp: Int,
    val thinkMs: Int,
    val style: BotStyle = BotStyle(),
    /** Tempo de busca por lance; só o nível máximo usa (sem limite de força). */
    val movetimeMs: Int? = null,
) {
    val name: String get() = tr(namePt)
    val profile: BrainProfile get() = BrainProfile(depth, multiPv, randomChance, worstChance, toleranceCp, noiseCp, style, movetimeMs)

    /** Stockfish sem nenhuma limitação: sempre o melhor lance que ele encontra. */
    val unlimited: Boolean get() = movetimeMs != null

    /** Como o nível aparece na tela. */
    val label: String get() = if (unlimited) tr("MÁX") else "$elo"
}

object CoachLevels {
    val all = listOf(
        CoachLevel(400, "Iniciante", depth = 1, multiPv = 6, randomChance = 0.35f, worstChance = 0.15f, toleranceCp = 500, noiseCp = 160, thinkMs = 500,
            style = BotStyle(aggression = 120, queenLove = 30)),
        CoachLevel(600, "Aprendiz", depth = 2, multiPv = 5, randomChance = 0.22f, worstChance = 0.12f, toleranceCp = 380, noiseCp = 130, thinkMs = 600),
        CoachLevel(900, "Intermediário", depth = 4, multiPv = 5, randomChance = 0.10f, worstChance = 0.08f, toleranceCp = 220, noiseCp = 80, thinkMs = 700,
            style = BotStyle(aggression = 50, pawnStorm = 25)),
        CoachLevel(1200, "Avançado", depth = 7, multiPv = 4, randomChance = 0.03f, worstChance = 0.05f, toleranceCp = 110, noiseCp = 45, thinkMs = 750),
        CoachLevel(1600, "Especialista", depth = 10, multiPv = 3, randomChance = 0f, worstChance = 0.03f, toleranceCp = 50, noiseCp = 22, thinkMs = 800,
            style = BotStyle(bishopLove = 20, defense = 10)),
        CoachLevel(2000, "Mestre", depth = 13, multiPv = 2, randomChance = 0f, worstChance = 0f, toleranceCp = 18, noiseCp = 8, thinkMs = 800,
            style = BotStyle(aggression = 25)),
        CoachLevel(2200, "Grande Mestre", depth = 16, multiPv = 2, randomChance = 0f, worstChance = 0f, toleranceCp = 8, noiseCp = 3, thinkMs = 800),
        // Sem sorteio, sem ruído, sem estilo: o lance que o Stockfish acha melhor, com tempo para pensar.
        CoachLevel(3500, "Stockfish total", depth = 60, multiPv = 2, randomChance = 0f, worstChance = 0f, toleranceCp = 0, noiseCp = 0, thinkMs = 600,
            movetimeMs = MAX_MOVETIME_MS),
    )

    fun byElo(elo: Int): CoachLevel = all.firstOrNull { it.elo == elo } ?: all.first()
}

/** Tempo de busca do nível máximo quando não há relógio apertando. */
const val MAX_MOVETIME_MS = 3000
