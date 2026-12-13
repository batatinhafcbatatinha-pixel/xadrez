package io.github.batatinha.xadrez

import android.app.Application
import io.github.batatinha.xadrez.engine.EngineRouter
import io.github.batatinha.xadrez.engine.StockfishEngine
import io.github.batatinha.xadrez.puzzles.PuzzleRepository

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
    val puzzles by lazy { PuzzleRepository(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: XadrezApp
            private set
    }
}
