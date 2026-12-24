package io.github.batatinha.xadrez.puzzles

import io.github.batatinha.xadrez.plataforma.Arquivo
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Variants
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Fila das partidas à espera de virar puzzles. Fica em disco: se o app fechar no meio,
 * a partida é retomada quando ele abrir de novo.
 */
class GamePuzzleQueue(
    private val scope: CoroutineScope,
    private val file: Arquivo,
    private val own: OwnPuzzles,
    private val rating: () -> Int,
    search: PuzzleSearch,
) {
    private val miner = GamePuzzleMiner(search)
    private val disk = Mutex()
    private val working = Mutex()

    /** Guarda a partida como está agora; [onlyLast] = só o último lance de [side] interessa. */
    fun submit(game: Game, side: Side, onlyLast: Boolean = false) {
        if (game.variant != Variants.STANDARD || game.history.size < 2) return
        val record = "${side.name};$onlyLast;${game.toSaved()}"
        scope.launch {
            disk.withLock { file.appendText(record + "\n") }
            work()
        }
    }

    /** Continua o que ficou pendente da última vez. */
    fun resume() { scope.launch { work() } }

    private suspend fun work() = working.withLock {
        while (true) {
            val record = disk.withLock { pending().firstOrNull() } ?: break
            try {
                val (side, onlyLast, saved) = record.split(';', limit = 3)
                miner.mine(Game.fromSaved(saved), Side.valueOf(side), rating(), onlyLast.toBoolean()).forEach(own::add)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // registro ilegível ou motor indisponível: segue para a próxima partida
            }
            disk.withLock { file.writeText(pending().drop(1).joinToString("") { it + "\n" }) }
        }
    }

    private fun pending(): List<String> = if (file.exists()) file.readLines().filter { it.isNotBlank() } else emptyList()
}
