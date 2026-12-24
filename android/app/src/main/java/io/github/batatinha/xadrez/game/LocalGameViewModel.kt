package io.github.batatinha.xadrez.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import io.github.batatinha.xadrez.board.BoardController
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Variant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Partida de 2 jogadores no mesmo aparelho; sobrevive a girar a tela e à morte do processo. */
class LocalGameViewModel(private val saved: SavedStateHandle) : ViewModel() {
    private val _controller = MutableStateFlow(create(saved.get<String>(KEY_GAME)?.let { runCatching { Game.fromSaved(it) }.getOrNull() } ?: Game()))
    val controllerFlow: StateFlow<BoardController> = _controller.asStateFlow()
    val controller: BoardController get() = _controller.value

    /** Peças e letras giram para ficar de frente para quem vai jogar. */
    private val _turnToPlayer = MutableStateFlow(saved.get<Boolean>(KEY_ROTATE) ?: false)
    val turnToPlayer: StateFlow<Boolean> = _turnToPlayer.asStateFlow()

    private fun create(game: Game) = BoardController(game, setOf(Side.WHITE, Side.BLACK)).also { c ->
        c.onGameChanged = { saved[KEY_GAME] = c.game.toSaved() }
    }

    fun newGame() {
        _controller.value = create(Game.of(controller.game.variant))
        saved[KEY_GAME] = controller.game.toSaved()
    }

    /** Garante que a partida salva é da variante pedida; senão começa uma nova. */
    fun ensureVariant(v: Variant) {
        if (controller.game.variant == v) return
        _controller.value = create(Game.of(v))
        saved[KEY_GAME] = controller.game.toSaved()
    }

    fun undo() = controller.undo()

    fun resign() {
        val c = controller
        c.game.resign(c.game.position.sideToMove)
        c.refresh()
    }

    fun toggleRotate() {
        _turnToPlayer.value = !_turnToPlayer.value
        saved[KEY_ROTATE] = _turnToPlayer.value
    }

    private companion object {
        const val KEY_GAME = "game"
        const val KEY_ROTATE = "rotate"
    }
}
