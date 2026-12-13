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

private val Tinta = Color(0xFF2A1F1A)

/** Rosto do bot, desenhado em vetor, com piscadas e "pulo" a cada mudança de humor. */
@Composable
fun BotFace(bot: Bot, mood: Mood, modifier: Modifier = Modifier, size: Dp = 72.dp) {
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
        scale(this.size.width, this.size.height, Offset.Zero) { drawFace(bot, mood, blink.value) }
    }
}

private fun DrawScope.drawFace(bot: Bot, mood: Mood, blink: Float) {
    val face = bot.face
    val shade = lerp(face, Color.Black, 0.22f)
    // acessórios atrás da cabeça
    when (bot.accessory) {
        Accessory.DOG_EARS -> {
            drawOval(bot.accent, Offset(0.02f, 0.18f), Size(0.24f, 0.5f))
            drawOval(bot.accent, Offset(0.74f, 0.18f), Size(0.24f, 0.5f))
        }
        Accessory.GRANNY -> drawCircle(bot.accent, 0.17f, Offset(0.5f, 0.13f))
        Accessory.TEACHER -> drawCircle(Color(0xFF3B2418), 0.15f, Offset(0.5f, 0.12f))
        else -> Unit
    }
    // cabeça com "lábio" de sombra
    drawCircle(shade, 0.38f, Offset(0.5f, 0.57f))
    drawCircle(face, 0.38f, Offset(0.5f, 0.53f))
    when (bot.accessory) {
        Accessory.GRANNY -> drawArc(bot.accent, 180f, 180f, true, Offset(0.13f, 0.16f), Size(0.74f, 0.42f))
        Accessory.TEACHER -> drawArc(Color(0xFF3B2418), 180f, 180f, true, Offset(0.12f, 0.15f), Size(0.76f, 0.4f))
        Accessory.DOG_EARS -> drawOval(lerp(face, Color.White, 0.45f), Offset(0.3f, 0.55f), Size(0.4f, 0.3f))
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
    if (bot.accessory == Accessory.DOG_EARS) drawOval(Tinta, Offset(0.45f, 0.6f), Size(0.1f, 0.07f))

    // boca
    val mouth = Offset(0.5f, 0.73f)
    val lips = if (bot.accessory == Accessory.MADAME) Color(0xFFD7263D) else Tinta
    when (mood) {
        Mood.HAPPY -> {
            drawArc(Color(0xFF7A1F2B), 0f, 180f, true, Offset(mouth.x - 0.11f, mouth.y - 0.07f), Size(0.22f, 0.15f))
            drawArc(Color(0xFFFF8A9A), 20f, 140f, true, Offset(mouth.x - 0.06f, mouth.y - 0.0f), Size(0.12f, 0.07f))
        }
        Mood.SAD -> drawArc(lips, 200f, 140f, false, Offset(mouth.x - 0.08f, mouth.y - 0.01f), Size(0.16f, 0.1f), style = Stroke(0.03f, cap = StrokeCap.Round))
        Mood.SHOCKED -> drawOval(Color(0xFF7A1F2B), Offset(mouth.x - 0.05f, mouth.y - 0.05f), Size(0.1f, 0.12f))
        Mood.SMUG -> drawArc(lips, 10f, 110f, false, Offset(mouth.x - 0.05f, mouth.y - 0.06f), Size(0.15f, 0.08f), style = Stroke(0.03f, cap = StrokeCap.Round))
        Mood.THINKING -> drawLine(lips, Offset(mouth.x - 0.06f, mouth.y), Offset(mouth.x + 0.05f, mouth.y - 0.01f), 0.03f, StrokeCap.Round)
        Mood.NEUTRAL -> drawArc(lips, 20f, 140f, false, Offset(mouth.x - 0.07f, mouth.y - 0.06f), Size(0.14f, 0.08f), style = Stroke(0.03f, cap = StrokeCap.Round))
    }

    // acessórios na frente
    when (bot.accessory) {
        Accessory.GRANNY -> {
            for (x in listOf(0.36f, 0.64f)) drawCircle(Color(0xFF8C6E5A), 0.09f, Offset(x, eyeY), style = Stroke(0.02f))
            drawLine(Color(0xFF8C6E5A), Offset(0.45f, eyeY), Offset(0.55f, eyeY), 0.02f)
        }
        Accessory.TEACHER -> {
            for (x in listOf(0.36f, 0.64f)) drawRoundRect(bot.accent, Offset(x - 0.09f, eyeY - 0.07f), Size(0.18f, 0.14f), CornerRadius(0.03f), style = Stroke(0.022f))
            drawLine(bot.accent, Offset(0.45f, eyeY), Offset(0.55f, eyeY), 0.022f)
        }
        Accessory.CAP -> {
            drawArc(bot.accent, 180f, 180f, true, Offset(0.13f, 0.12f), Size(0.74f, 0.44f))
            drawRoundRect(lerp(bot.accent, Color.Black, 0.2f), Offset(0.42f, 0.3f), Size(0.5f, 0.07f), CornerRadius(0.035f))
            drawCircle(Color.White, 0.04f, Offset(0.5f, 0.2f))
        }
        Accessory.BARON -> {
            drawRoundRect(bot.accent, Offset(0.26f, 0.0f), Size(0.48f, 0.24f), CornerRadius(0.03f))
            drawRoundRect(lerp(bot.accent, Color.Black, 0.25f), Offset(0.16f, 0.21f), Size(0.68f, 0.06f), CornerRadius(0.03f))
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
            drawOval(bot.accent, Offset(0.02f, 0.14f), Size(0.96f, 0.16f))
            drawArc(bot.accent, 180f, 180f, true, Offset(0.22f, 0.02f), Size(0.56f, 0.34f))
            drawRect(Color(0xFFD7263D), Offset(0.24f, 0.14f), Size(0.52f, 0.035f))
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
