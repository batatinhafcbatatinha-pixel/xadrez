package io.github.batatinha.xadrez.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.batatinha.xadrez.R

object Cores {
    val Fundo = Color(0xFF131F24)
    val Superficie = Color(0xFF1C2B32)
    val Borda = Color(0xFF37464F)
    val Texto = Color(0xFFF1F7FB)
    val TextoSuave = Color(0xFF8FA3AD)
    val Verde = Color(0xFF58CC02)
    val Vermelho = Color(0xFFFF4B4B)
    val Azul = Color(0xFF1CB0F6)
    val Amarelo = Color(0xFFFFC800)
    val Roxo = Color(0xFFCE82FF)
}

private fun nunito(weight: Int) = Font(
    R.font.nunito, FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Nunito = FontFamily(nunito(700), nunito(800), nunito(900))

private val tipografia = Typography(
    displayLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 40.sp),
    headlineMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 26.sp),
    titleMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp),
    bodyLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 17.sp),
    labelLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 0.8.sp),
)

@Composable
fun XadrezTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Cores.Fundo, surface = Cores.Superficie, primary = Cores.Verde,
            onBackground = Cores.Texto, onSurface = Cores.Texto,
        ),
        typography = tipografia,
        content = content,
    )
}
