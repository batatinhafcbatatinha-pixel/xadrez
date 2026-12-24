package io.github.batatinha.xadrez

import io.github.batatinha.xadrez.engine.EngineRouter
import io.github.batatinha.xadrez.engine.StockfishEngine
import io.github.batatinha.xadrez.plataforma.Aparelho
import io.github.batatinha.xadrez.plataforma.Arquivo
import io.github.batatinha.xadrez.plataforma.Contexto
import io.github.batatinha.xadrez.plataforma.pastaDeDados
import io.github.batatinha.xadrez.plataforma.recurso
import io.github.batatinha.xadrez.puzzles.GamePuzzleQueue
import io.github.batatinha.xadrez.puzzles.OwnPuzzles
import io.github.batatinha.xadrez.puzzles.Puzzle
import io.github.batatinha.xadrez.puzzles.PuzzleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob

/** Dependências do app no iPhone. A versão do Android tem as mesmas peças. */
class XadrezApp(val aparelho: Aparelho) {
    val prefs by lazy { Prefs(Contexto) }
    val engine by lazy {
        EngineRouter(
            StockfishEngine({ aparelho.abrirMotor("stockfish") }),
            // sem rede neural embutida: avaliação clássica (forte o bastante para os bots)
            StockfishEngine({ aparelho.abrirMotor("fairy") }, writeVariantsIni(), mapOf("Use NNUE" to "false")),
        )
    }

    /** Variantes que o Fairy-Stockfish não traz prontas. */
    private fun writeVariantsIni(): String {
        val f = Arquivo("$pastaDeDados/variantes.ini")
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
        return f.path
    }

    private val ownPuzzles by lazy { OwnPuzzles(Arquivo("$pastaDeDados/puzzles_meus.csv")) }
    val puzzles by lazy {
        PuzzleRepository(ownPuzzles) { recurso("puzzles.csv").decodeToString().lines().mapNotNull(Puzzle::decode) }
    }

    /** Vive com o app: a análise continua mesmo depois de sair da tela da partida. */
    val gamePuzzles by lazy {
        GamePuzzleQueue(CoroutineScope(SupervisorJob() + Dispatchers.IO), Arquivo("$pastaDeDados/partidas_pendentes.txt"), ownPuzzles, { prefs.puzzleRating }) {
            fen, multiPv, depth, ms -> engine.analyzeWhenIdle(fen, multiPv, depth, ms)
        }
    }
}
