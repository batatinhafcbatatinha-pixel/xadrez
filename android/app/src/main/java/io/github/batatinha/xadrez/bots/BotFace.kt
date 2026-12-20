package io.github.batatinha.xadrez.bots

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.batatinha.xadrez.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlinx.coroutines.delay
import kotlin.random.Random

// Ordem das duas fileiras de retratos em drawable-nodpi/personas.png.
private val portraitIds = listOf(
    "pipoca", "gertrudes", "tico", "lucia", "barao",
    "madame", "gambito", "teo", "iris", "leo",
)

// Compensa a luz âmbar das duas folhas na renderização. Mantém sombras e alfa.
private fun portraitBalance(strength: Float): ColorFilter {
    val k = strength
    return ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
        1f - .13f*k, .06f*k, 0f, 0f, 0f,
        .04f*k, 1f - .04f*k, 0f, 0f, 0f,
        .12f*k, .06f*k, 1f - .07f*k, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )))
}

private val Tinta = Color(0xFF2A1F1A)

/** Rosto do bot, desenhado em vetor, com piscadas e "pulo" a cada mudança de humor. */
@Composable
fun BotFace(bot: Bot, mood: Mood, modifier: Modifier = Modifier, size: Dp = 72.dp) =
    PersonaFace(bot.id, bot.face, bot.accent, bot.accessory, mood, modifier, size)

/** Rosto genérico (bots e treinadores): rosto, cor de destaque e acessório. */
@Composable
fun PersonaFace(
    id: String,
    face: Color,
    accent: Color,
    accessory: Accessory,
    mood: Mood,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
) {
    if (Cores.sobrio) {
        val tile = portraitIds.indexOf(id)
        if (tile >= 0) {
            val reaction = when (mood) {
                Mood.SAD, Mood.SHOCKED, Mood.ANGRY -> 0
                Mood.HAPPY, Mood.SMUG -> 1
                else -> null
            }?.takeIf { tile < 6 }
            val columns = if (reaction != null) 6 else 5
            val row = reaction ?: (tile / columns)
            val balance = remember(id) {
                portraitBalance(when (id) {
                    "pipoca", "tico", "teo", "gambito" -> 1.05f
                    "barao", "madame", "leo" -> .76f
                    else -> .9f
                })
            }
            val sheet = ImageBitmap.imageResource(if (reaction != null) R.drawable.reacoes else R.drawable.personas)
            Canvas(modifier.size(size).clip(CircleShape).border(1.dp, Cores.Borda, CircleShape)) {
                val w = sheet.width / columns
                val h = sheet.height / 2
                drawImage(
                    sheet, colorFilter = balance, srcOffset = IntOffset(tile % columns * w + 2, row * h + 2),
                    srcSize = IntSize(w - 4, h - 4),
                    dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
                )
            }
            return
        }
    }
    val bounce = remember { Animatable(1f) }
    val blink = remember { Animatable(0f) }
    LaunchedEffect(mood) {
        bounce.snapTo(0.85f)
        bounce.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 600f))
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1800L + Random.nextLong(2500))
            blink.animateTo(1f, tween(70)); blink.animateTo(0f, tween(90))
        }
    }
    Canvas(modifier.size(size).graphicsLayer { scaleX = bounce.value; scaleY = 2f - bounce.value }) {
        scale(this.size.width, this.size.height, Offset.Zero) { drawFace(face, accent, accessory, mood, blink.value) }
    }
}

private fun DrawScope.drawFace(face: Color, accent: Color, accessory: Accessory, mood: Mood, blink: Float) {
    val shade = lerp(face, Color.Black, 0.22f)
    // acessórios atrás da cabeça
    when (accessory) {
        Accessory.DOG_EARS -> {
            drawOval(accent, Offset(0.02f, 0.18f), Size(0.24f, 0.5f))
            drawOval(accent, Offset(0.74f, 0.18f), Size(0.24f, 0.5f))
        }
        Accessory.GRANNY -> drawCircle(accent, 0.17f, Offset(0.5f, 0.13f))
        Accessory.TEACHER -> drawCircle(Color(0xFF3B2418), 0.15f, Offset(0.5f, 0.12f))
        Accessory.BERET -> drawCircle(Color(0xFF2B1D18), 0.2f, Offset(0.5f, 0.14f))
        Accessory.HEADSET -> Unit
        else -> Unit
    }
    // cabeça com "lábio" de sombra
    drawCircle(shade, 0.38f, Offset(0.5f, 0.57f))
    drawCircle(face, 0.38f, Offset(0.5f, 0.53f))
    when (accessory) {
        Accessory.GRANNY -> drawArc(accent, 180f, 180f, true, Offset(0.13f, 0.16f), Size(0.74f, 0.42f))
        Accessory.TEACHER -> drawArc(Color(0xFF3B2418), 180f, 180f, true, Offset(0.12f, 0.15f), Size(0.76f, 0.4f))
        Accessory.DOG_EARS -> drawOval(lerp(face, Color.White, 0.45f), Offset(0.3f, 0.55f), Size(0.4f, 0.3f))
        Accessory.BERET -> drawArc(Color(0xFF2B1D18), 180f, 180f, true, Offset(0.14f, 0.15f), Size(0.72f, 0.36f))
        Accessory.HEADSET -> drawArc(Color(0xFF3A2A20), 180f, 180f, true, Offset(0.15f, 0.15f), Size(0.7f, 0.35f))
        else -> Unit
    }
    // bochechas
    drawCircle(Color(0x55FF6B81), 0.055f, Offset(0.27f, 0.64f))
    drawCircle(Color(0x55FF6B81), 0.055f, Offset(0.73f, 0.64f))

    // olhos
    val eyeY = 0.5f
    val open = 1f - blink
    for (x in listOf(0.36f, 0.64f)) {
        when {
            mood == Mood.HAPPY -> drawArc(Tinta, 200f, 140f, false, Offset(x - 0.06f, eyeY - 0.04f), Size(0.12f, 0.1f), style = Stroke(0.03f, cap = StrokeCap.Round))
            mood == Mood.SMUG -> {
                drawOval(Color.White, Offset(x - 0.06f, eyeY - 0.03f * open), Size(0.12f, 0.08f * open + 0.005f))
                drawCircle(Tinta, 0.03f * open, Offset(x + 0.01f, eyeY + 0.005f))
                drawLine(Tinta, Offset(x - 0.07f, eyeY - 0.035f), Offset(x + 0.07f, eyeY - 0.035f), 0.025f, StrokeCap.Round)
            }
            else -> {
                val big = mood == Mood.SHOCKED
                val w = if (big) 0.15f else 0.12f
                val h = (if (big) 0.17f else 0.14f) * open + 0.008f
                drawOval(Color.White, Offset(x - w / 2, eyeY - h / 2), Size(w, h))
                val pupilShift = if (mood == Mood.THINKING) Offset(0.025f, -0.03f) else Offset(0f, 0.01f)
                if (open > 0.3f) {
                    drawCircle(Tinta, if (big) 0.03f else 0.042f, Offset(x, eyeY) + pupilShift)
                    drawCircle(Color.White, 0.012f, Offset(x + 0.014f, eyeY - 0.016f) + pupilShift)
                }
            }
        }
    }
    // sobrancelhas
    val browY = 0.38f
    when (mood) {
        Mood.ANGRY -> {
            drawLine(Tinta, Offset(0.27f, browY - 0.03f), Offset(0.43f, browY + 0.04f), 0.035f, StrokeCap.Round)
            drawLine(Tinta, Offset(0.57f, browY + 0.04f), Offset(0.73f, browY - 0.03f), 0.035f, StrokeCap.Round)
        }
        Mood.SAD -> {
            drawLine(Tinta, Offset(0.29f, browY + 0.02f), Offset(0.42f, browY - 0.03f), 0.025f, StrokeCap.Round)
            drawLine(Tinta, Offset(0.58f, browY - 0.03f), Offset(0.71f, browY + 0.02f), 0.025f, StrokeCap.Round)
        }
        Mood.SHOCKED -> {
            drawLine(Tinta, Offset(0.29f, browY - 0.04f), Offset(0.42f, browY - 0.05f), 0.025f, StrokeCap.Round)
            drawLine(Tinta, Offset(0.58f, browY - 0.05f), Offset(0.71f, browY - 0.04f), 0.025f, StrokeCap.Round)
        }
        Mood.SMUG -> {
            drawLine(Tinta, Offset(0.29f, browY + 0.01f), Offset(0.42f, browY + 0.01f), 0.025f, StrokeCap.Round)
            drawLine(Tinta, Offset(0.58f, browY - 0.01f), Offset(0.71f, browY - 0.05f), 0.025f, StrokeCap.Round)
        }
        Mood.THINKING -> drawLine(Tinta, Offset(0.58f, browY - 0.04f), Offset(0.71f, browY - 0.02f), 0.025f, StrokeCap.Round)
        else -> Unit
    }
    // nariz do filhote
    if (accessory == Accessory.DOG_EARS) drawOval(Tinta, Offset(0.45f, 0.6f), Size(0.1f, 0.07f))

    // boca
    val mouth = Offset(0.5f, 0.73f)
    val lips = if (accessory == Accessory.MADAME) Color(0xFFD7263D) else Tinta
    when (mood) {
        Mood.HAPPY -> {
            drawArc(Color(0xFF7A1F2B), 0f, 180f, true, Offset(mouth.x - 0.11f, mouth.y - 0.07f), Size(0.22f, 0.15f))
            drawArc(Color(0xFFFF8A9A), 20f, 140f, true, Offset(mouth.x - 0.06f, mouth.y - 0.0f), Size(0.12f, 0.07f))
        }
        Mood.ANGRY, Mood.SAD -> drawArc(lips, 200f, 140f, false, Offset(mouth.x - 0.08f, mouth.y - 0.01f), Size(0.16f, 0.1f), style = Stroke(0.03f, cap = StrokeCap.Round))
        Mood.SHOCKED -> drawOval(Color(0xFF7A1F2B), Offset(mouth.x - 0.05f, mouth.y - 0.05f), Size(0.1f, 0.12f))
        Mood.SMUG -> drawArc(lips, 10f, 110f, false, Offset(mouth.x - 0.05f, mouth.y - 0.06f), Size(0.15f, 0.08f), style = Stroke(0.03f, cap = StrokeCap.Round))
        Mood.THINKING -> drawLine(lips, Offset(mouth.x - 0.06f, mouth.y), Offset(mouth.x + 0.05f, mouth.y - 0.01f), 0.03f, StrokeCap.Round)
        Mood.NEUTRAL -> drawArc(lips, 20f, 140f, false, Offset(mouth.x - 0.07f, mouth.y - 0.06f), Size(0.14f, 0.08f), style = Stroke(0.03f, cap = StrokeCap.Round))
    }

    // acessórios na frente
    when (accessory) {
        Accessory.GRANNY -> {
            for (x in listOf(0.36f, 0.64f)) drawCircle(Color(0xFF8C6E5A), 0.09f, Offset(x, eyeY), style = Stroke(0.02f))
            drawLine(Color(0xFF8C6E5A), Offset(0.45f, eyeY), Offset(0.55f, eyeY), 0.02f)
        }
        Accessory.TEACHER -> {
            for (x in listOf(0.36f, 0.64f)) drawRoundRect(accent, Offset(x - 0.09f, eyeY - 0.07f), Size(0.18f, 0.14f), CornerRadius(0.03f), style = Stroke(0.022f))
            drawLine(accent, Offset(0.45f, eyeY), Offset(0.55f, eyeY), 0.022f)
        }
        Accessory.CAP -> {
            drawArc(accent, 180f, 180f, true, Offset(0.13f, 0.12f), Size(0.74f, 0.44f))
            drawRoundRect(lerp(accent, Color.Black, 0.2f), Offset(0.42f, 0.3f), Size(0.5f, 0.07f), CornerRadius(0.035f))
            drawCircle(Color.White, 0.04f, Offset(0.5f, 0.2f))
        }
        Accessory.BARON -> {
            drawRoundRect(accent, Offset(0.26f, 0.0f), Size(0.48f, 0.24f), CornerRadius(0.03f))
            drawRoundRect(lerp(accent, Color.Black, 0.25f), Offset(0.16f, 0.21f), Size(0.68f, 0.06f), CornerRadius(0.03f))
            drawRect(Cores.Amarelo, Offset(0.26f, 0.15f), Size(0.48f, 0.04f))
            drawCircle(Cores.Amarelo, 0.085f, Offset(0.64f, eyeY), style = Stroke(0.018f))
            drawLine(Cores.Amarelo, Offset(0.71f, eyeY + 0.04f), Offset(0.76f, 0.8f), 0.01f)
            // bigode
            val m = Path().apply {
                moveTo(0.5f, 0.66f)
                cubicTo(0.42f, 0.62f, 0.3f, 0.64f, 0.27f, 0.7f); cubicTo(0.34f, 0.68f, 0.42f, 0.7f, 0.5f, 0.69f)
                cubicTo(0.58f, 0.7f, 0.66f, 0.68f, 0.73f, 0.7f); cubicTo(0.7f, 0.64f, 0.58f, 0.62f, 0.5f, 0.66f)
                close()
            }
            drawPath(m, Color(0xFF5A3A26))
        }
        Accessory.MADAME -> {
            drawOval(accent, Offset(0.02f, 0.14f), Size(0.96f, 0.16f))
            drawArc(accent, 180f, 180f, true, Offset(0.22f, 0.02f), Size(0.56f, 0.34f))
            drawRect(Color(0xFFD7263D), Offset(0.24f, 0.14f), Size(0.52f, 0.035f))
        }
        Accessory.BERET -> {
            drawOval(accent, Offset(0.07f, 0.07f), Size(0.86f, 0.25f))
            drawRoundRect(lerp(accent, Color.Black, 0.28f), Offset(0.24f, 0.22f), Size(0.52f, 0.045f), CornerRadius(0.02f))
            drawLine(lerp(accent, Color.Black, 0.15f), Offset(0.52f, 0.08f), Offset(0.57f, 0.025f), 0.025f, StrokeCap.Round)
        }
        Accessory.HEADSET -> {
            drawArc(accent, 190f, 160f, false, Offset(0.12f, 0.12f), Size(0.76f, 0.78f), style = Stroke(0.075f, cap = StrokeCap.Round))
            drawRoundRect(accent, Offset(0.06f, 0.40f), Size(0.12f, 0.22f), CornerRadius(0.05f))
            drawRoundRect(accent, Offset(0.82f, 0.40f), Size(0.12f, 0.22f), CornerRadius(0.05f))
            drawLine(accent, Offset(0.87f, 0.62f), Offset(0.70f, 0.79f), 0.045f, StrokeCap.Round)
            drawCircle(accent, 0.045f, Offset(0.68f, 0.81f))
        }
        else -> Unit
    }
}

/** Balão de fala com "rabinho" apontando para o rosto; cada fala nova surge com pop. */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier) {
    val tail = remember {
        GenericShape { size, _ ->
            moveTo(size.width, 0f); lineTo(size.width, size.height); lineTo(0f, size.height * 0.5f); close()
        }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(10.dp).size(10.dp, 16.dp).background(Cores.Borda, tail))
        AnimatedContent(
            targetState = text,
            transitionSpec = { (scaleIn(spring(dampingRatio = 0.55f, stiffness = 700f), initialScale = 0.7f) + fadeIn(tween(90))) togetherWith fadeOut(tween(60)) },
            label = "fala",
        ) { t ->
            Box(
                Modifier
                    .border(2.dp, Cores.Borda, RoundedCornerShape(16.dp))
                    .background(Cores.Superficie, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(t, style = MaterialTheme.typography.bodyLarge, color = Cores.Texto)
            }
        }
    }
}
