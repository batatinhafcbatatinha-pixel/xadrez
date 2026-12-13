package io.github.batatinha.xadrez

import android.app.Application
import io.github.batatinha.xadrez.engine.StockfishEngine
import io.github.batatinha.xadrez.puzzles.PuzzleRepository

/** Dependências do app (sem framework de injeção). */
class XadrezApp : Application() {
    val prefs by lazy { Prefs(this) }
    val engine by lazy { StockfishEngine(applicationInfo.nativeLibraryDir) }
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
