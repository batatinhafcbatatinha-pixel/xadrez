package io.github.batatinha.xadrez.engine

import io.github.batatinha.xadrez.plataforma.Trava
import io.github.batatinha.xadrez.plataforma.agoraNanos
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import kotlinx.coroutines.delay

/** Uma linha da análise. [cp] é do ponto de vista de quem joga; mate vira ±(100000 - lances). */
data class EngineLine(val move: Move, val cp: Int, val mate: Int?, val pv: List<Move>)

interface ChessEngine {
    suspend fun analyze(fen: String, multiPv: Int, depth: Int, movetimeMs: Int? = null, variant: Variant = Variants.STANDARD): List<EngineLine>
    fun close()
}

/** Escolhe o motor pela variante: Stockfish oficial no xadrez normal, Fairy-Stockfish nas variantes. */
class EngineRouter(private val stockfish: ChessEngine, private val fairy: ChessEngine) : ChessEngine {
    private val trava = Trava()
    private var inUse = 0
    private var lastUse = 0L

    override suspend fun analyze(fen: String, multiPv: Int, depth: Int, movetimeMs: Int?, variant: Variant): List<EngineLine> {
        trava.usar { inUse++ }
        try {
            return (if (variant.engineVariant == null) stockfish else fairy).analyze(fen, multiPv, depth, movetimeMs, variant)
        } finally {
            trava.usar {
                lastUse = agoraNanos()
                inUse--
            }
        }
    }

    /** Busca de segundo plano: espera o motor ficar parado, para nunca atrasar a partida ou a revisão. */
    suspend fun analyzeWhenIdle(fen: String, multiPv: Int, depth: Int, movetimeMs: Int): List<EngineLine> {
        while (trava.usar { inUse > 0 || agoraNanos() - lastUse < IDLE_NS }) delay(200)
        return stockfish.analyze(fen, multiPv, depth, movetimeMs)
    }

    suspend fun warmUp(variant: Variant) {
        ((if (variant.engineVariant == null) stockfish else fairy) as? StockfishEngine)?.warmUp(variant)
    }

    override fun close() { stockfish.close(); fairy.close() }

    private companion object {
        const val IDLE_NS = 1_500_000_000L
    }
}

/** Lê uma linha "info" do protocolo UCI: posição no multipv e a análise. Null se não trouxer uma variante. */
internal fun parseInfo(l: String): Pair<Int, EngineLine>? {
    if (!l.startsWith("info") || " pv " !in l || " score " !in l) return null
    val t = l.split(' ')
    val k = t.getOrNull(t.indexOf("multipv") + 1)?.toIntOrNull() ?: 1
    val si = t.indexOf("score")
    val kind = t[si + 1]
    val v = t[si + 2].toInt()
    val pv = t.drop(t.indexOf("pv") + 1).mapNotNull { runCatching { Move.parseUci(it) }.getOrNull() }
    if (pv.isEmpty()) return null
    val cp = if (kind == "mate") (if (v > 0) 100000 - v else -100000 - v) else v
    return k to EngineLine(pv.first(), cp, if (kind == "mate") v else null, pv)
}
