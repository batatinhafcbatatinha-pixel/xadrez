package io.github.batatinha.xadrez.engine

import io.github.batatinha.xadrez.rules.Move
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter

/** Uma linha da análise. [cp] é do ponto de vista de quem joga; mate vira ±(100000 - lances). */
data class EngineLine(val move: Move, val cp: Int, val mate: Int?, val pv: List<Move>)

interface ChessEngine {
    suspend fun analyze(fen: String, multiPv: Int, depth: Int, movetimeMs: Int? = null): List<EngineLine>
    fun close()
}

/** Stockfish rodando como processo (libstockfish.so é um executável), falando UCI. */
class StockfishEngine(private val nativeDir: String) : ChessEngine {
    private var process: Process? = null
    private lateinit var input: BufferedWriter
    private lateinit var output: BufferedReader
    private val mutex = Mutex()

    private fun send(cmd: String) {
        input.write(cmd); input.newLine(); input.flush()
    }

    private fun waitFor(token: String): List<String> {
        val lines = ArrayList<String>()
        while (true) {
            val l = output.readLine() ?: error("Stockfish fechou")
            lines += l
            if (l.startsWith(token)) return lines
        }
    }

    private fun ensureStarted() {
        if (process?.isAlive == true) return
        val p = ProcessBuilder("$nativeDir/libstockfish.so").redirectErrorStream(true).start()
        process = p
        input = p.outputStream.bufferedWriter()
        output = p.inputStream.bufferedReader()
        send("uci"); waitFor("uciok")
        send("setoption name Threads value 2")
        send("setoption name Hash value 32")
        send("isready"); waitFor("readyok")
    }

    /** Aquece o motor (carrega a rede) sem bloquear a interface. */
    suspend fun warmUp() = mutex.withLock { withContext(Dispatchers.IO) { ensureStarted() } }

    override suspend fun analyze(fen: String, multiPv: Int, depth: Int, movetimeMs: Int?): List<EngineLine> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                ensureStarted()
                send("setoption name MultiPV value $multiPv")
                send("position fen $fen")
                send(if (movetimeMs != null) "go depth $depth movetime $movetimeMs" else "go depth $depth")
                val best = HashMap<Int, EngineLine>()
                while (true) {
                    val l = output.readLine() ?: error("Stockfish fechou")
                    if (l.startsWith("bestmove")) break
                    if (!l.startsWith("info") || " pv " !in l || " score " !in l) continue
                    val t = l.split(' ')
                    val k = t.getOrNull(t.indexOf("multipv") + 1)?.toIntOrNull() ?: 1
                    val si = t.indexOf("score")
                    val kind = t[si + 1]
                    val v = t[si + 2].toInt()
                    val pv = t.drop(t.indexOf("pv") + 1).mapNotNull { runCatching { Move.parseUci(it) }.getOrNull() }
                    if (pv.isEmpty()) continue
                    val cp = if (kind == "mate") (if (v > 0) 100000 - v else -100000 - v) else v
                    best[k] = EngineLine(pv.first(), cp, if (kind == "mate") v else null, pv)
                }
                best.toSortedMap().values.toList()
            }
        }

    override fun close() {
        runCatching { send("quit") }
        process?.destroy()
        process = null
    }
}
