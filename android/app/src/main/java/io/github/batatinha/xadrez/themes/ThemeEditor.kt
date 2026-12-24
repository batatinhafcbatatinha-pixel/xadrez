package io.github.batatinha.xadrez.themes

import io.github.batatinha.xadrez.plataforma.AoVoltar
import io.github.batatinha.xadrez.i18n.corEmHexa
import io.github.batatinha.xadrez.i18n.tr
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlin.math.roundToInt

private val labels = listOf("Casa A", "Casa B", "Brancas", "Pretas")
private val rounded = RoundedCornerShape(12.dp)

@Composable
internal fun ThemeEditor(initial: CustomTheme, names: List<String>, close: () -> Unit, save: (CustomTheme) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var colors by rememberSaveable { mutableStateOf(initial.colors.toIntArray()) }
    var shine by rememberSaveable { mutableStateOf(initial.shine.toIntArray()) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var reset by rememberSaveable { mutableIntStateOf(0) }
    val draft = initial.copy(name = name.trim(), colors = colors.toList(), shine = shine.toList())
    val conflict = names.any { it.equals(draft.name, ignoreCase = true) }
    AoVoltar { close() }
    Column(Modifier.fillMaxSize().background(Cores.Fundo).systemBarsPadding().imePadding()
        .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = close) { Text(tr("Cancelar"), color = Cores.TextoSuave) }
            Spacer(Modifier.weight(1f))
            Button(enabled = draft.name.isNotBlank() && !conflict, onClick = { save(draft) }) {
                Text(tr("Salvar e usar"))
            }
        }
        OutlinedTextField(name, { if (it.length <= 32) name = it.replace("\n", " ") },
            Modifier.fillMaxWidth(), singleLine = true, isError = conflict,
            label = { Text(if (conflict) tr("Esse nome já existe") else tr("Nome do tema")) })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            BoardSample(draft.board(), Modifier.weight(1f))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                labels.map { tr(it) }.forEachIndexed { i, title ->
                    Row(Modifier.fillMaxWidth().clip(rounded).background(Cores.Superficie)
                        .border(2.dp, if (selected == i) Cores.Azul else Color.Transparent, rounded)
                        .clickable { selected = i }.padding(8.dp).heightIn(min = 28.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(24.dp).background(Color(colors[i]), rounded)
                            .border(1.dp, Cores.TextoSuave, rounded))
                        Spacer(Modifier.width(8.dp))
                        Text(title, color = Cores.Texto, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        key(selected, reset) {
            Picker(colors[selected]) { argb -> colors = colors.copyOf().also { it[selected] = argb } }
        }
        if (selected >= 2) {
            val index = selected - 2
            Text(tr("Reflexo da peça · %s%%", shine[index]), color = Cores.Texto)
            Slider(shine[index].toFloat(), { v -> shine = shine.copyOf().also { it[index] = v.roundToInt() } },
                valueRange = 0f..100f)
        }
        TextButton(onClick = {
            colors = colors.copyOf().also { it[selected] = initial.colors[selected] }
            if (selected >= 2) shine = shine.copyOf().also { it[selected-2] = initial.shine[selected-2] }
            reset++
        }) { Text(tr("Restaurar esta cor"), color = Cores.TextoSuave) }
    }
}

/** Matiz (0 a 360), saturação e brilho (0 a 1). */
internal fun Color.toHsv(): FloatArray {
    val max = maxOf(red, green, blue)
    val range = max - minOf(red, green, blue)
    val hue = when {
        range == 0f -> 0f
        max == red -> 60f * ((green - blue) / range)
        max == green -> 60f * ((blue - red) / range + 2f)
        else -> 60f * ((red - green) / range + 4f)
    }
    return floatArrayOf(if (hue < 0f) hue + 360f else hue, if (max == 0f) 0f else range / max, max)
}

@Composable
private fun Picker(argb: Int, change: (Int) -> Unit) {
    val hsv = remember { Color(argb).toHsv() }
    var hue by rememberSaveable { mutableFloatStateOf(hsv[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(hsv[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(hsv[2]) }
    fun update() { change(Color.hsv(hue, saturation, brightness).toArgb()) }
    Text(tr("Cor · %s", corEmHexa(argb)), color = Cores.Texto)
    Canvas(Modifier.fillMaxWidth().height(124.dp).clip(rounded)
        .semantics { contentDescription = tr("Ajustar saturação e brilho") }
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                var pointer = down
                while (pointer.pressed) {
                    pointer.consume()
                    saturation = (pointer.position.x / size.width).coerceIn(0f, 1f)
                    brightness = (1f - pointer.position.y / size.height).coerceIn(0f, 1f)
                    update()
                    pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                }
            }
        }) {
        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f))))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val center = Offset(size.width * saturation, size.height * (1f - brightness))
        drawCircle(Color.Black, 8.dp.toPx(), center, style = Stroke(4.dp.toPx()))
        drawCircle(Color.White, 8.dp.toPx(), center, style = Stroke(2.dp.toPx()))
    }
    ColorTrack(tr("Matiz"), hue / 360f, (0..6).map { Color.hsv(it * 60f, 1f, 1f) }) {
        hue = it * 360f
        update()
    }
    ColorTrack(tr("Saturação"), saturation, listOf(Color.White, Color.hsv(hue, 1f, 1f))) {
        saturation = it
        update()
    }
    ColorTrack(tr("Brilho"), brightness, listOf(Color.Black, Color.hsv(hue, saturation, 1f))) {
        brightness = it
        update()
    }
}

@Composable
private fun ColorTrack(title: String, value: Float, stops: List<Color>, change: (Float) -> Unit) {
    Column {
        Text(if (title == tr("Matiz")) "$title · ${(value * 360).roundToInt()}°"
            else "$title · ${(value * 100).roundToInt()}%", color = Cores.Texto)
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth().height(14.dp).background(Brush.horizontalGradient(stops), rounded))
            Slider(value, change, modifier = Modifier.semantics { contentDescription = title },
                colors = SliderDefaults.colors(activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent, thumbColor = Cores.Texto))
        }
    }
}
