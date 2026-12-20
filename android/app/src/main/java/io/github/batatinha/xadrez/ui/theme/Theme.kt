package io.github.batatinha.xadrez.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.batatinha.xadrez.R

object Cores {
    var sobrio by mutableStateOf(false)
        internal set


    val Fundo get() = if (sobrio) Color(0xFF141619) else Color(0xFF131F24)
    val Superficie get() = if (sobrio) Color(0xFF202429) else Color(0xFF1C2B32)
    val Borda get() = if (sobrio) Color(0xFF394046) else Color(0xFF37464F)
    val Texto get() = if (sobrio) Color(0xFFF1EFE9) else Color(0xFFF1F7FB)
    val TextoSuave get() = if (sobrio) Color(0xFFAAB2B8) else Color(0xFF8FA3AD)
    val Verde get() = if (sobrio) Color(0xFF91BCA5) else Color(0xFF58CC02)
    val Vermelho get() = if (sobrio) Color(0xFFF08E83) else Color(0xFFFF4B4B)
    val Azul get() = if (sobrio) Color(0xFF98B9DA) else Color(0xFF1CB0F6)
    val Amarelo get() = if (sobrio) Color(0xFFE4BE83) else Color(0xFFFFC800)
    val Roxo get() = if (sobrio) Color(0xFFB7ACCE) else Color(0xFFCE82FF)
    val SuperficieAlta get() = if (sobrio) Color(0xFF2A3036) else Color(0xFF243640)
}

private fun nunito(weight: Int) = Font(
    R.font.nunito, FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Nunito = FontFamily(nunito(500), nunito(600), nunito(700), nunito(800), nunito(900))

private val tipografia = Typography(
    displayLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp),
    headlineMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 23.sp),
    titleLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 17.sp),
    bodyLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, letterSpacing = 0.6.sp),
    labelMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.2.sp),
)

private val tipografiaSobria = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp),
)

@Composable
fun XadrezTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Cores.Fundo, surface = Cores.Superficie, primary = Cores.Verde,
            onBackground = Cores.Texto, onSurface = Cores.Texto,
        ),
        typography = if (Cores.sobrio) tipografiaSobria else tipografia,
        content = content,
    )
}
