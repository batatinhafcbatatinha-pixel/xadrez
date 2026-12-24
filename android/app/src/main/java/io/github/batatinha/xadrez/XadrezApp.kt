package io.github.batatinha.xadrez

import android.app.Application
import io.github.batatinha.xadrez.engine.EngineRouter
import io.github.batatinha.xadrez.engine.StockfishEngine
import io.github.batatinha.xadrez.puzzles.GamePuzzleQueue
import io.github.batatinha.xadrez.puzzles.OwnPuzzles
import io.github.batatinha.xadrez.puzzles.Puzzle
import io.github.batatinha.xadrez.puzzles.PuzzleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

/** Dependências do app (sem framework de injeção). */
class XadrezApp : Application() {
    val prefs by lazy { Prefs(this) }
    val engine by lazy {
        EngineRouter(
            StockfishEngine(applicationInfo.nativeLibraryDir),
            // sem rede neural embutida: avaliação clássica (forte o bastante para os bots)
            StockfishEngine(applicationInfo.nativeLibraryDir, "libfairy.so", writeVariantsIni(), mapOf("Use NNUE" to "false")),
        )
    }

    /** Variantes que o Fairy-Stockfish não traz prontas. */
    private fun writeVariantsIni(): String {
        val f = java.io.File(filesDir, "variantes.ini")
        f.writeText(
            """
            [tinychess:chess]
            maxRank = 5
            maxFile = 4
            startFen = knbr/p3/4/3P/RBNK w - - 0 1
            promotionRank = 5
            doubleStep = false
            castling = false
            """.trimIndent() + "\n",
        )
        return f.absolutePath
    }
    private val ownPuzzles by lazy { OwnPuzzles(File(filesDir, "puzzles_meus.csv")) }
    val puzzles by lazy {
        PuzzleRepository(ownPuzzles) { assets.open("puzzles.csv").bufferedReader().useLines { l -> l.mapNotNull(Puzzle::decode).toList() } }
    }

    /** Vive com o processo: a análise continua mesmo depois de sair da tela da partida. */
    val gamePuzzles by lazy {
        GamePuzzleQueue(CoroutineScope(SupervisorJob() + Dispatchers.IO), File(filesDir, "partidas_pendentes.txt"), ownPuzzles, { prefs.puzzleRating }) {
            fen, multiPv, depth, ms -> engine.analyzeWhenIdle(fen, multiPv, depth, ms)
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        gamePuzzles.resume()
    }

    companion object {
        lateinit var instance: XadrezApp
            private set
    }
}
