package io.github.batatinha.xadrez.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Square
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** Estado animado de uma peça visível. Coordenadas em unidades de casa (file, rank). */
private class PieceAnim(sq: Square) {
    val x = Animatable(sq.file.toFloat())
    val y = Animatable(sq.rank.toFloat())
    val scale = Animatable(1f)
    val shake = Animatable(0f)
}

@Composable
fun ChessBoard(
    controller: BoardController,
    theme: BoardTheme,
    flipped: Boolean,
    modifier: Modifier = Modifier,
    rotateBlackPieces: Boolean = false,
    effectsState: EffectsLayerState? = null,
    onEffect: (BoardEffect) -> Unit = {},
) {
    val state by controller.state.collectAsState()
    val animator = remember(controller) { PieceAnimator(controller.game.position) }
    var visuals by remember(controller) { mutableStateOf(animator.pieces) }
    val anims = remember(controller) { HashMap<Int, PieceAnim>() }
    val scope = rememberCoroutineScope()
    val dotsAlpha = remember { Animatable(0f) }
    val invalidAlpha = remember { Animatable(0f) }
    var invalidSq by remember { mutableStateOf<Square?>(null) }
    var draggingId by remember { mutableStateOf<Int?>(null) }
    var squarePx by remember { mutableStateOf(1f) }
    val liftPx = with(LocalDensity.current) { BoardFeel.DRAG_LIFT_DP.dp.toPx() }
    val shakePx = with(LocalDensity.current) { 6.dp.toPx() }
    val currentOnEffect by rememberUpdatedState(onEffect)
    val currentFlipped by rememberUpdatedState(flipped)

    fun anim(v: VisualPiece) = anims.getOrPut(v.id) { PieceAnim(v.square) }
    fun visualAt(sq: Square) = visuals.firstOrNull { it.square == sq }

    /** Termina na hora qualquer viagem pendente (toda animação é interrompível). */
    fun CoroutineScope.finishAll(except: Int? = null) {
        for (v in visuals) {
            if (v.id == except || v.id == draggingId) continue
            val a = anim(v)
            if (a.x.value != v.square.file.toFloat() || a.y.value != v.square.rank.toFloat()) {
                launch { a.x.snapTo(v.square.file.toFloat()) }
                launch { a.y.snapTo(v.square.rank.toFloat()) }
            }
        }
    }

    fun CoroutineScope.lower(v: VisualPiece) {
        val a = anim(v)
        if (a.scale.targetValue != 1f) launch { a.scale.animateTo(1f, tween(BoardFeel.DESELECT_MS)) }
    }

    fun CoroutineScope.goHome(v: VisualPiece) {
        val a = anim(v)
        val from = Square.of(a.x.value.toInt().coerceIn(0, 7), a.y.value.toInt().coerceIn(0, 7))
        val ms = BoardFeel.travelMs(from, v.square)
        launch { a.x.animateTo(v.square.file.toFloat(), tween(ms, easing = FastOutSlowInEasing)) }
        launch { a.y.animateTo(v.square.rank.toFloat(), tween(ms, easing = FastOutSlowInEasing)) }
    }

    LaunchedEffect(controller) {
        controller.effects.collect { e ->
            currentOnEffect(e)
            when (e) {
                is BoardEffect.PickUp -> scope.launch {
                    finishAll()
                    visuals.filter { it.square != e.sq }.forEach { lower(it) }
                    val v = visualAt(e.sq) ?: return@launch
                    val a = anim(v)
                    launch {
                        a.scale.animateTo(BoardFeel.SELECT_OVERSHOOT, tween((BoardFeel.SELECT_MS * 0.6f).toInt(), easing = FastOutSlowInEasing))
                        a.scale.animateTo(BoardFeel.SELECT_SCALE, tween((BoardFeel.SELECT_MS * 0.4f).toInt()))
                    }
                    launch { dotsAlpha.snapTo(0f); dotsAlpha.animateTo(1f, tween(BoardFeel.DOT_IN_MS)) }
                }

                is BoardEffect.Deselect -> scope.launch {
                    draggingId = null
                    val v = visualAt(e.sq) ?: return@launch
                    lower(v)
                    goHome(v)
                }

                is BoardEffect.Moved -> {
                    // estado visual atualizado já, em ordem; só a animação é lançada
                    val pm = e.played
                    val captured = pm.capturedSquare?.let { visualAt(it) }
                    val change = animator.apply(pm)
                    val mover = animator.pieces.first { it.id == change.moverId }
                    val wasDragged = draggingId == mover.id
                    draggingId = null
                    // a vítima continua desenhada até o impacto
                    visuals = animator.pieces + listOfNotNull(captured)
                    scope.launch {
                    finishAll(except = mover.id)
                    val a = anim(mover)
                    val dragFrom = Square.of(a.x.value.roundToInt().coerceIn(0, 7), a.y.value.roundToInt().coerceIn(0, 7))
                    val ms = BoardFeel.travelMs(if (wasDragged) dragFrom else pm.move.from, pm.move.to)
                    val lift = launch { if (a.scale.value < BoardFeel.SELECT_SCALE) a.scale.animateTo(BoardFeel.SELECT_SCALE, tween(BoardFeel.SELECT_MS)) }
                    change.rookId?.let { rid ->
                        val ra = anims[rid]
                        val to = pm.rookMove!!.second
                        if (ra != null) {
                            launch { ra.x.animateTo(to.file.toFloat(), tween(ms, easing = FastOutSlowInEasing)) }
                            launch { ra.y.animateTo(to.rank.toFloat(), tween(ms, easing = FastOutSlowInEasing)) }
                        }
                    }
                    val travel = launch {
                        launch { a.x.animateTo(pm.move.to.file.toFloat(), tween(ms, easing = FastOutSlowInEasing)) }
                        a.y.animateTo(pm.move.to.rank.toFloat(), tween(ms, easing = FastOutSlowInEasing))
                    }
                    try {
                        travel.join()
                    } finally {
                        visuals = animator.pieces
                        captured?.let {
                            anims.remove(it.id)
                            effectsState?.capture(pm.capturedSquare!!, it.piece, pm.moved.side)
                        }
                    }
                    lift.cancel()
                    a.scale.animateTo(BoardFeel.SETTLE_SQUASH, tween(BoardFeel.SETTLE_MS / 2, easing = LinearEasing))
                    a.scale.animateTo(1f, tween(BoardFeel.SETTLE_MS / 2, easing = FastOutSlowInEasing))
                    }
                }

                is BoardEffect.Invalid -> scope.launch {
                    invalidSq = e.sq
                    state.selected?.let { visualAt(it) }?.let { v ->
                        launch { val a = anim(v); a.shake.snapTo(0f); a.shake.animateTo(1f, tween(BoardFeel.INVALID_SHAKE_MS, easing = LinearEasing)); a.shake.snapTo(0f) }
                    }
                    invalidAlpha.snapTo(1f)
                    invalidAlpha.animateTo(0f, tween(BoardFeel.INVALID_SHAKE_MS * 3))
                }

                is BoardEffect.AskPromotion -> Unit

                BoardEffect.Reset -> {
                    animator.reset(controller.game.position)
                    anims.clear()
                    visuals = animator.pieces
                }
            }
        }
    }

    val pulse by rememberInfiniteTransition(label = "xeque").animateFloat(
        0.35f, 0.85f, infiniteRepeatable(tween(BoardFeel.CHECK_PULSE_MS / 2), RepeatMode.Reverse), label = "pulso",
    )

    fun squareAt(p: Offset): Square? {
        val col = (p.x / squarePx).toInt()
        val row = (p.y / squarePx).toInt()
        if (p.x < 0 || p.y < 0 || col !in 0..7 || row !in 0..7) return null
        return if (currentFlipped) Square.of(7 - col, row) else Square.of(col, 7 - row)
    }

    Box(
        modifier.fillMaxWidth().aspectRatio(1f)
            .graphicsLayer { translationX = (effectsState?.shake ?: 0f) * squarePx }
            .clip(RoundedCornerShape(14.dp)),
    ) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(controller) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val startSq = squareAt(down.position) ?: return@awaitEachGesture
                    val st = controller.state.value
                    val wasSelected = st.selected == startSq
                    val own = st.interactive && st.pendingPromotion == null &&
                        st.position.pieceAt(startSq)?.side == st.position.sideToMove
                    if (own && !wasSelected) controller.dragStart(startSq)
                    var dragged = false
                    var last = down.position
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        last = ch.position
                        if (!dragged && own && (ch.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            dragged = true
                            if (wasSelected) controller.dragStart(startSq)
                            draggingId = visualAt(startSq)?.id
                        }
                        if (dragged) {
                            ch.consume()
                            val v = visuals.firstOrNull { it.id == draggingId }
                            if (v != null) {
                                val colF = ch.position.x / squarePx - 0.5f
                                val rowF = (ch.position.y - liftPx) / squarePx - 0.5f
                                val a = anim(v)
                                scope.launch { a.x.snapTo(if (currentFlipped) 7 - colF else colF) }
                                scope.launch { a.y.snapTo(if (currentFlipped) rowF else 7 - rowF) }
                            }
                            controller.dragOver(squareAt(ch.position))
                        }
                    }
                    when {
                        dragged -> {
                            val target = squareAt(last)
                            controller.drop(target)
                            if (target == startSq) {
                                visuals.firstOrNull { it.id == draggingId }?.let { v -> scope.launch { goHome(v) } }
                                draggingId = null
                            }
                        }
                        own && !wasSelected -> controller.drop(startSq)
                        else -> controller.tap(startSq)
                    }
                }
            },
        ) {
            squarePx = size.width / 8
            val sq = squarePx
            fun topLeft(s: Square): Offset {
                val col = if (flipped) 7 - s.file else s.file
                val row = if (flipped) s.rank else 7 - s.rank
                return Offset(col * sq, row * sq)
            }
            fun center(s: Square) = topLeft(s) + Offset(sq / 2, sq / 2)

            for (i in 0..63) {
                val s = Square(i)
                drawRect(if ((s.file + s.rank) % 2 == 0) theme.dark else theme.light, topLeft(s), Size(sq, sq))
            }
            state.lastMove?.let { (a, b) ->
                drawRect(theme.lastMove, topLeft(a), Size(sq, sq))
                drawRect(theme.lastMove, topLeft(b), Size(sq, sq))
            }
            state.selected?.let { drawRect(theme.selected, topLeft(it), Size(sq, sq)) }
            state.checkSquare?.let {
                drawRect(
                    Brush.radialGradient(listOf(theme.check.copy(alpha = pulse), theme.check.copy(alpha = 0f)), center(it), sq * 0.7f),
                    topLeft(it), Size(sq, sq),
                )
            }
            state.hover?.let { if (it != state.selected) drawRect(theme.hover, topLeft(it), Size(sq, sq)) }
            for (t in state.quietTargets) {
                drawCircle(theme.dot, radius = sq * 0.15f * (0.6f + 0.4f * dotsAlpha.value), center = center(t), alpha = dotsAlpha.value)
            }
            for (t in state.captureTargets) {
                drawCircle(theme.captureRing, radius = sq * 0.44f, center = center(t), alpha = dotsAlpha.value, style = Stroke(sq * 0.08f))
            }

            // peças: as levantadas por cima
            val ordered = visuals.sortedBy { if (it.id == draggingId) 3f else anim(it).scale.value }
            for (v in ordered) {
                val a = anim(v)
                val fx = if (flipped) 7 - a.x.value else a.x.value
                val fy = if (flipped) a.y.value else 7 - a.y.value
                val lift = ((a.scale.value - 1f) / (BoardFeel.SELECT_SCALE - 1f)).coerceIn(0f, 1f)
                val shake = a.shake.value
                val sx = if (shake > 0f) sin(shake * 6 * PI).toFloat() * shakePx * (1 - shake) else 0f
                val base = Offset((fx + 0.5f) * sq + sx, (fy + 0.5f) * sq)
                drawPieceShadow(base, sq, lift)
                val c = base + Offset(0f, -sq * 0.10f * lift - sq * 0.03f)
                val colors = if (v.piece.side == Side.WHITE) theme.whitePiece else theme.blackPiece
                val draw: DrawScope.() -> Unit = { drawPiece(v.piece, c, sq * 0.95f * a.scale.value, colors) }
                if (rotateBlackPieces && v.piece.side == Side.BLACK) rotate(180f, c) { draw() } else draw()
            }

            invalidSq?.let { s ->
                val al = invalidAlpha.value
                if (al > 0f) {
                    val c = center(s)
                    val r = sq * 0.16f
                    drawLine(theme.check, c + Offset(-r, -r), c + Offset(r, r), sq * 0.07f, StrokeCap.Round, alpha = al)
                    drawLine(theme.check, c + Offset(r, -r), c + Offset(-r, r), sq * 0.07f, StrokeCap.Round, alpha = al)
                }
            }
        }
        effectsState?.let { EffectsLayer(it, theme, flipped) }
    }
}
