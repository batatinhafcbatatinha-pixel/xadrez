package io.github.batatinha.xadrez.engine

import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter

/**
 * Motor UCI rodando como processo (os .so em jniLibs são executáveis).
 * [binary] = "libstockfish.so" ou "libfairy.so"; [variantsIni] = arquivo de variantes extras do Fairy.
 */
class StockfishEngine(
    private val nativeDir: String,
    private val binary: String = "libstockfish.so",
    private val variantsIni: String? = null,
    /** Opções UCI extras enviadas ao iniciar. */
    private val options: Map<String, String> = emptyMap(),
) : ChessEngine {
    private var currentVariant: String? = null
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
        val p = ProcessBuilder("$nativeDir/$binary").redirectErrorStream(true).start()
        currentVariant = null
        process = p
        input = p.outputStream.bufferedWriter()
        output = p.inputStream.bufferedReader()
        send("uci"); waitFor("uciok")
        send("setoption name Threads value 2")
        send("setoption name Hash value 32")
        variantsIni?.let { send("setoption name VariantPath value $it") }
        options.forEach { (k, v) -> send("setoption name $k value $v") }
        send("isready"); waitFor("readyok")
    }

    private fun selectVariant(v: Variant) {
        val name = v.engineVariant ?: return
        val key = name + if (v.castling == io.github.batatinha.xadrez.rules.CastlingMode.CHESS960) "/960" else ""
        if (key == currentVariant) return
        send("setoption name UCI_Variant value $name")
        send("setoption name UCI_Chess960 value ${v.castling == io.github.batatinha.xadrez.rules.CastlingMode.CHESS960}")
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
                    val l = output.readLine() ?: error("Stockfish fechou")
                    if (l.startsWith("bestmove")) break
                    val (k, line) = parseInfo(l) ?: continue
                    best[k] = line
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
