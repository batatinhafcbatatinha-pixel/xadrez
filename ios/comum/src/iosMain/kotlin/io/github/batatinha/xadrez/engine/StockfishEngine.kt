package io.github.batatinha.xadrez.engine

import io.github.batatinha.xadrez.plataforma.Motor
import io.github.batatinha.xadrez.rules.CastlingMode
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Motor UCI rodando dentro do app, numa thread própria: o iPhone não deixa abrir outro programa.
 * O protocolo é o mesmo do Android. O motor é ligado uma vez e fica até o app fechar.
 */
class StockfishEngine(
    private val abrir: () -> Motor,
    private val variantsIni: String? = null,
    /** Opções UCI extras enviadas ao iniciar. */
    private val options: Map<String, String> = emptyMap(),
) : ChessEngine {
    private var currentVariant: String? = null
    private var motor: Motor? = null
    private val mutex = Mutex()

    private fun send(cmd: String) = motor!!.enviar(cmd)

    private fun readLine(): String = motor!!.ler() ?: error("Stockfish parou")

    private fun waitFor(token: String) {
        while (!readLine().startsWith(token)) Unit
    }

    private fun ensureStarted() {
        if (motor != null) return
        motor = abrir()
        send("uci"); waitFor("uciok")
        send("setoption name Threads value 2")
        send("setoption name Hash value 32")
        variantsIni?.let { send("setoption name VariantPath value $it") }
        options.forEach { (k, v) -> send("setoption name $k value $v") }
        send("isready"); waitFor("readyok")
    }

    private fun selectVariant(v: Variant) {
        val name = v.engineVariant ?: return
        val chess960 = v.castling == CastlingMode.CHESS960
        val key = name + if (chess960) "/960" else ""
        if (key == currentVariant) return
        send("setoption name UCI_Variant value $name")
        send("setoption name UCI_Chess960 value $chess960")
        send("ucinewgame")
        send("isready"); waitFor("readyok")
        currentVariant = key
    }

    /** Aquece o motor (carrega a rede) sem bloquear a interface. */
    suspend fun warmUp(variant: Variant = Variants.STANDARD) = mutex.withLock {
        withContext(Dispatchers.IO) { ensureStarted(); selectVariant(variant) }
    }

    override suspend fun analyze(fen: String, multiPv: Int, depth: Int, movetimeMs: Int?, variant: Variant): List<EngineLine> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                ensureStarted()
                selectVariant(variant)
                send("setoption name MultiPV value $multiPv")
                send("position fen $fen")
                send(if (movetimeMs != null) "go depth $depth movetime $movetimeMs" else "go depth $depth")
                val best = HashMap<Int, EngineLine>()
                while (true) {
                    val l = readLine()
                    if (l.startsWith("bestmove")) break
                    val (k, line) = parseInfo(l) ?: continue
                    best[k] = line
                }
                best.entries.sortedBy { it.key }.map { it.value }
            }
        }

    /** O motor divide a memória com o app e não pode ser religado: só para a busca atual. */
    override fun close() { motor?.enviar("stop") }
}
