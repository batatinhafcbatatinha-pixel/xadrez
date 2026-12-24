package io.github.batatinha.xadrez.plataforma

import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.batatinha.xadrez.R
import io.github.batatinha.xadrez.XadrezApp
import io.github.batatinha.xadrez.game.LocalGameViewModel
import java.util.Locale
import java.util.UUID

// O que muda de um aparelho para o outro. A versão do iPhone tem os mesmos nomes, em
// ios/comum/src/iosMain/kotlin/io/github/batatinha/xadrez/plataforma/Plataforma.kt.

typealias Contexto = android.content.Context
typealias Arquivo = java.io.File

@Composable
fun contextoAtual(): Contexto = LocalContext.current

@Composable
fun appAtual(): XadrezApp = LocalContext.current.applicationContext as XadrezApp

@Composable
fun AoVoltar(onBack: () -> Unit) = BackHandler(onBack = onBack)

@Composable
fun localGameViewModel(): LocalGameViewModel = viewModel()

@Composable
fun folhaDeRetratos(reacoes: Boolean): ImageBitmap =
    ImageBitmap.imageResource(if (reacoes) R.drawable.reacoes else R.drawable.personas)

fun fonteNunito(peso: Int): Font = Font(
    R.font.nunito, FontWeight(peso),
    variationSettings = FontVariation.Settings(FontVariation.weight(peso)),
)

fun guardados(contexto: Contexto): SharedPreferences = contexto.getSharedPreferences("xadrez", android.content.Context.MODE_PRIVATE)

/** Idioma do aparelho, em duas letras. */
fun idiomaDoAparelho(): String = Locale.getDefault().language

fun idAleatorio(): String = UUID.randomUUID().toString()

fun agoraMs(): Long = System.currentTimeMillis()

/** Relógio que nunca volta atrás, na mesma base do relógio dos quadros da tela. */
fun agoraNanos(): Long = System.nanoTime()

/** Um acesso por vez, de qualquer thread. */
class Trava {
    fun <T> usar(bloco: () -> T): T = synchronized(this, bloco)
}
