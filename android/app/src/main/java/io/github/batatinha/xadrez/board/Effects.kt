package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.plataforma.agoraNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Square
import io.github.batatinha.xadrez.ui.theme.Cores
import io.github.batatinha.xadrez.ui.theme.Nunito
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val CONFETE = listOf(Cores.Verde, Cores.Azul, Cores.Amarelo, Cores.Roxo, Cores.Vermelho, Color.White)

internal class Chip(val angle: Float, val speed: Float, val spin: Float, val size: Float, val color: Color, val square: Boolean)

internal sealed class Fx(val at: Square, val startMs: Float, val durationMs: Int)

internal class CaptureFx(at: Square, start: Float, val piece: Piece, val good: Boolean, val chips: List<Chip>) :
    Fx(at, start, BoardFeel.FLOAT_NUMBER_MS)

enum class MarkKind { CORRECT, WRONG, HINT }

internal class MarkFx(at: Square, start: Float, val kind: MarkKind) : Fx(at, start, if (kind == MarkKind.HINT) 2400 else 1100)

internal class EpicFx(at: Square, start: Float, val confetti: List<Chip>) : Fx(at, start, BoardFeel.EPIC_MS)

/** Explosão atômica: bola de fogo no centro e clarões nas casas vizinhas que explodiram. */
internal class ExplosionFx(at: Square, start: Float, val blasts: List<Square>, val debris: List<Chip>) : Fx(at, start, 900)

private val FOGO = listOf(Color(0xFFFFE14D), Color(0xFFFF9600), Color(0xFFFF4B4B), Color(0xFFFFF4C2))

/** Efeitos por cima do tabuleiro: lascas, anel, número flutuante e o momento épico. */
class EffectsLayerState(private val rng: Random = Random.Default) {
    /** Lado do jogador; null = verde para quem capturou (2 jogadores no mesmo aparelho). */
    var perspective: Side? = null
    internal val items = mutableStateListOf<Fx>()
    internal var now by mutableFloatStateOf(nowMs())

    private fun nowMs() = agoraNanos() / 1_000_000f

    fun capture(at: Square, piece: Piece, capturer: Side) {
        val good = perspective?.let { it == capturer } ?: true
        val body = if (piece.side == Side.WHITE) Color(0xFFE8F1F5) else Color(0xFF6B8794)
        val shade = if (piece.side == Side.WHITE) Color(0xFFA9BCC6) else Color(0xFF445A64)
        val chips = List(12 + rng.nextInt(3)) {
            Chip(
                angle = (-PI / 2 + (rng.nextFloat() - 0.5f) * PI * 1.3f).toFloat(),
                speed = 1.6f + rng.nextFloat() * 1.6f,
                spin = (rng.nextFloat() - 0.5f) * 900f,
                size = 0.07f + rng.nextFloat() * 0.07f,
                color = if (rng.nextBoolean()) body else shade,
                square = rng.nextBoolean(),
            )
        }
        now = nowMs()
        items += CaptureFx(at, now, piece, good, chips)
        if (piece.type == PieceType.QUEEN) epic(at)
    }

    fun epic(at: Square) {
        val confetti = List(44) {
            Chip(
                angle = (rng.nextFloat() * 2 * PI).toFloat(),
                speed = 3f + rng.nextFloat() * 5f,
                spin = (rng.nextFloat() - 0.5f) * 1400f,
                size = 0.08f + rng.nextFloat() * 0.1f,
                color = CONFETE[rng.nextInt(CONFETE.size)],
                square = rng.nextFloat() < 0.6f,
            )
        }
        now = nowMs()
        items += EpicFx(at, now, confetti)
    }

    /** Explosão do atômico centrada em [at]; [blasts] são as outras casas que explodiram. */
    fun explode(at: Square, blasts: List<Square>) {
        val debris = List(36) {
            Chip(
                angle = (rng.nextFloat() * 2 * PI).toFloat(),
                speed = 2f + rng.nextFloat() * 4f,
                spin = (rng.nextFloat() - 0.5f) * 1200f,
                size = 0.06f + rng.nextFloat() * 0.09f,
                color = FOGO[rng.nextInt(FOGO.size)],
                square = rng.nextBoolean(),
            )
        }
        now = nowMs()
        items += ExplosionFx(at, now, blasts, debris)
    }

    /** Selo de certo/errado no canto da casa, ou anel azul pulsando de dica. */
    fun mark(at: Square, kind: MarkKind) {
        now = nowMs()
        items.removeAll { it is MarkFx && it.kind == kind }
        items += MarkFx(at, now, kind)
    }

    /** Remove os selos de feedback/dica sem mexer nas capturas em andamento. */
    fun clearMarks() {
        items.removeAll { it is MarkFx }
    }

    /** Deslocamento horizontal da tela no momento épico, em casas. */
    val shake: Float
        get() {
            val e = items.lastOrNull { it is EpicFx || it is ExplosionFx } ?: return 0f
            val t = ((now - e.startMs) / e.durationMs).coerceIn(0f, 1f)
            val amp = if (e is ExplosionFx) 0.2f else 0.12f
            return sin(t * 38f) * amp * (1 - t) * (1 - t)
        }

    internal fun tick(frameMs: Float) {
        now = frameMs
        items.removeAll { frameMs - it.startMs > it.durationMs }
    }
}

@Composable
fun EffectsLayer(state: EffectsLayerState, theme: BoardTheme, flipped: Boolean, files: Int = 8, ranks: Int = 8) {
    val measurer = rememberTextMeasurer()
    val active = state.items.isNotEmpty()
    LaunchedEffect(active) {
        while (active) withFrameNanos { state.tick(it / 1_000_000f) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val sq = size.width / files
        fun center(s: Square): Offset {
            val col = if (flipped) files - 1 - s.file else s.file
            val row = if (flipped) s.rank else ranks - 1 - s.rank
            return Offset((col + 0.5f) * sq, (row + 0.5f) * sq)
        }
        for (fx in state.items) {
            val elapsed = state.now - fx.startMs
            if (elapsed < 0) continue
            val c = center(fx.at)
            when (fx) {
                is CaptureFx -> {
                    // lascas voando em arco com gravidade
                    val tc = (elapsed / BoardFeel.CAPTURE_CHIPS_MS).coerceIn(0f, 1f)
                    if (tc < 1f) for (ch in fx.chips) {
                        val tt = tc * 0.45f
                        val p = c + Offset(cos(ch.angle) * ch.speed * tt * sq, sin(ch.angle) * ch.speed * tt * sq + 6f * tt * tt * sq)
                        val s = ch.size * sq * (1 - tc * 0.5f)
                        rotate(ch.spin * tc, p) {
                            if (ch.square) drawRoundRect(ch.color, p - Offset(s / 2, s / 2), Size(s, s), CornerRadius(s * 0.25f), alpha = 1 - tc)
                            else drawCircle(ch.color, s / 2, p, alpha = 1 - tc)
                        }
                    }
                    // anel
                    val tr = (elapsed / BoardFeel.CAPTURE_RING_MS).coerceIn(0f, 1f)
                    val ringColor = if (fx.good) Cores.Verde else Cores.Vermelho
                    if (tr < 1f) {
                        val ease = 1 - (1 - tr) * (1 - tr)
                        drawCircle(ringColor, radius = sq * (0.3f + 0.42f * ease), center = c, alpha = 1 - tr, style = Stroke(sq * (0.12f * (1 - tr) + 0.02f)))
                    }
                    // número flutuante
                    val tn = (elapsed / BoardFeel.FLOAT_NUMBER_MS).coerceIn(0f, 1f)
                    val value = fx.piece.type.value
                    if (value > 0) {
                        val text = (if (fx.good) "+" else "−") + value
                        val layout = measurer.measure(
                            text,
                            TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = (sq / density * 0.42f).sp, color = ringColor),
                        )
                        val pop = if (tn < 0.15f) 0.6f + tn / 0.15f * 0.5f else 1.1f - 0.1f * ((tn - 0.15f) / 0.85f)
                        val pos = c + Offset(-layout.size.width / 2f, -sq * 0.55f - tn * sq * 0.6f - layout.size.height / 2f)
                        val alpha = if (tn < 0.7f) 1f else 1 - (tn - 0.7f) / 0.3f
                        val pivot = pos + Offset(layout.size.width / 2f, layout.size.height / 2f)
                        scale(pop, pivot) {
                            drawText(layout, topLeft = pos, alpha = alpha.coerceIn(0f, 1f))
                        }
                    }
                }

                is MarkFx -> {
                    val t = (elapsed / fx.durationMs).coerceIn(0f, 1f)
                    val tin = (elapsed / 160f).coerceIn(0f, 1f)
                    val pop = if (tin < 1f) 0.4f + 0.8f * tin else 1.2f - 0.2f * ((elapsed - 160f) / 120f).coerceIn(0f, 1f)
                    val fade = if (t < 0.75f) 1f else 1 - (t - 0.75f) / 0.25f
                    if (fx.kind == MarkKind.HINT) {
                        val pulse = 0.5f + 0.5f * sin(elapsed / 140f)
                        drawCircle(Cores.Azul, radius = sq * (0.42f + 0.05f * pulse), center = c, alpha = fade, style = Stroke(sq * 0.09f))
                    } else {
                        val color = if (fx.kind == MarkKind.CORRECT) Cores.Verde else Cores.Vermelho
                        val bc = c + Offset(sq * 0.32f, -sq * 0.32f)
                        val r = sq * 0.2f * pop
                        drawCircle(Color.White, r * 1.12f, bc, alpha = fade)
                        drawCircle(color, r, bc, alpha = fade)
                        if (fx.kind == MarkKind.CORRECT) {
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(bc.x - r * 0.45f, bc.y); lineTo(bc.x - r * 0.1f, bc.y + r * 0.38f); lineTo(bc.x + r * 0.5f, bc.y - r * 0.35f)
                            }
                            drawPath(path, Color.White, alpha = fade, style = Stroke(r * 0.28f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                        } else {
                            val k = r * 0.4f
                            drawLine(Color.White, bc + Offset(-k, -k), bc + Offset(k, k), r * 0.28f, androidx.compose.ui.graphics.StrokeCap.Round, alpha = fade)
                            drawLine(Color.White, bc + Offset(k, -k), bc + Offset(-k, k), r * 0.28f, androidx.compose.ui.graphics.StrokeCap.Round, alpha = fade)
                        }
                    }
                }

                is ExplosionFx -> {
                    val t = (elapsed / fx.durationMs).coerceIn(0f, 1f)
                    // clarão em cada casa que explodiu
                    for (b in fx.blasts) {
                        val bt = ((elapsed - 40f) / 380f).coerceIn(0f, 1f)
                        if (bt in 0.001f..0.999f) {
                            drawCircle(FOGO[1], sq * (0.2f + 0.45f * bt), center(b), alpha = 1 - bt)
                            drawCircle(FOGO[0], sq * (0.1f + 0.25f * bt), center(b), alpha = 1 - bt)
                        }
                    }
                    // bola de fogo crescendo e esmaecendo
                    val ft = (elapsed / 520f).coerceIn(0f, 1f)
                    if (ft < 1f) {
                        val r = sq * (0.3f + 1.4f * (1 - (1 - ft) * (1 - ft)))
                        drawCircle(FOGO[2], r, c, alpha = (1 - ft) * 0.55f)
                        drawCircle(FOGO[1], r * 0.72f, c, alpha = (1 - ft) * 0.8f)
                        drawCircle(FOGO[3], r * 0.38f, c, alpha = (1 - ft))
                    }
                    // onda de choque
                    drawCircle(Color.White, sq * (0.4f + 2.6f * t), c, alpha = (1 - t) * 0.5f, style = Stroke(sq * 0.06f * (1 - t) + 1f))
                    // fumaça
                    val st = ((elapsed - 200f) / 700f).coerceIn(0f, 1f)
                    if (st > 0f) drawCircle(Color(0xFF3A3A3A), sq * (0.5f + 0.9f * st), c - Offset(0f, sq * 0.6f * st), alpha = 0.35f * (1 - st))
                    // estilhaços
                    for (ch in fx.debris) {
                        val tt = t * 0.5f
                        val p = c + Offset(cos(ch.angle) * ch.speed * tt * sq, sin(ch.angle) * ch.speed * tt * sq + 4f * tt * tt * sq)
                        val s = ch.size * sq * (1 - t * 0.6f)
                        rotate(ch.spin * t, p) {
                            drawRect(ch.color, p - Offset(s / 2, s / 2), Size(s, s), alpha = 1 - t)
                        }
                    }
                }

                is EpicFx -> {
                    val t = (elapsed / fx.durationMs).coerceIn(0f, 1f)
                    // clarão
                    drawCircle(Color.White, radius = sq * (0.5f + 3.5f * t), center = c, alpha = (1 - t) * 0.35f)
                    drawCircle(Cores.Amarelo, radius = sq * (0.4f + 2.6f * t), center = c, alpha = (1 - t) * 0.9f, style = Stroke(sq * 0.18f * (1 - t)))
                    for (ch in fx.confetti) {
                        val tt = t * 0.5f
                        val p = c + Offset(cos(ch.angle) * ch.speed * tt * sq, sin(ch.angle) * ch.speed * tt * sq + 4f * tt * tt * sq)
                        val s = ch.size * sq
                        rotate(ch.spin * t, p) {
                            if (ch.square) drawRect(ch.color, p - Offset(s / 2, s / 4), Size(s, s / 2), alpha = 1 - t * t)
                            else drawStar(ch.color, p, s * 0.7f, 1 - t * t)
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStar(color: Color, c: Offset, r: Float, alpha: Float) {
    val path = androidx.compose.ui.graphics.Path()
    for (i in 0 until 10) {
        val rad = if (i % 2 == 0) r else r * 0.45f
        val a = -PI / 2 + i * PI / 5
        val p = Offset(c.x + cos(a).toFloat() * rad, c.y + sin(a).toFloat() * rad)
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    path.close()
    drawPath(path, color, alpha = alpha)
}
