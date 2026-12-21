package io.github.batatinha.xadrez.match

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.batatinha.xadrez.XadrezApp
import io.github.batatinha.xadrez.audio.BoardSounds
import io.github.batatinha.xadrez.board.BoardController

object LowTime {
    /** Quando avisar: 10% do tempo inicial, entre 10 e 30 segundos (1 min → 10 s, 3 min → 18 s, 10 min → 30 s). */
    fun thresholdMs(time: TimeControl): Long = (time.initialMs / 10).coerceIn(10_000, 30_000)

    /** Depois de avisar, só avisa de novo se o acréscimo devolver uma folga boa. */
    const val REARM_MARGIN_MS = 10_000L
}

/** Toca um aviso curto, uma vez, quando o relógio do jogador entra na reserva durante a vez dele. */
@Composable
fun LowTimeAlarm(remainingMs: Long, time: TimeControl, myTurn: Boolean, sounds: BoardSounds) {
    if (time.unlimited) return
    val prefs = (LocalContext.current.applicationContext as XadrezApp).prefs
    val enabled by prefs.lowTimeSound.collectAsState()
    val limit = remember(time) { LowTime.thresholdMs(time) }
    var armed by remember(time) { mutableStateOf(true) }
    val low = remainingMs in 1..limit
    LaunchedEffect(low, myTurn, enabled, armed) {
        if (low && myTurn && enabled && armed) {
            sounds.lowTime()
            armed = false
        }
    }
    val recovered = remainingMs > limit + LowTime.REARM_MARGIN_MS
    LaunchedEffect(recovered) { if (recovered) armed = true }
}

/** Mantém o tabuleiro em sincronia com a configuração de pre-moves. */
@Composable
fun BindPremoves(controller: BoardController) {
    val prefs = (LocalContext.current.applicationContext as XadrezApp).prefs
    val on by prefs.premoves.collectAsState()
    LaunchedEffect(controller, on) { controller.premovesEnabled = on }
}
