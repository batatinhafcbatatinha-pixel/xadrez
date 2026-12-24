package io.github.batatinha.xadrez.plataforma

import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.decodeToImageBitmap
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.LoadedFont
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.batatinha.xadrez.XadrezApp
import io.github.batatinha.xadrez.game.LocalGameViewModel
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.launch
import platform.Foundation.NSDate
import platform.Foundation.NSLocale
import platform.Foundation.NSRecursiveLock
import platform.Foundation.NSUUID
import platform.Foundation.preferredLanguages
import platform.Foundation.timeIntervalSince1970
import platform.QuartzCore.CACurrentMediaTime

// Os mesmos nomes de android/app/src/main/java/io/github/batatinha/xadrez/plataforma/Plataforma.kt.

/** No Android as telas precisam de um contexto; aqui o app é um só e basta uma marca. */
object Contexto

/** Criado em TelaPrincipal.kt, antes de qualquer tela. */
internal lateinit var appDoIphone: XadrezApp

@Composable
fun contextoAtual(): Contexto = Contexto

@Composable
fun appAtual(): XadrezApp = appDoIphone

/** Voltar no iPhone é arrastar a partir da borda da tela. */
@OptIn(ExperimentalComposeUiApi::class)
@Suppress("DEPRECATION")
@Composable
fun AoVoltar(onBack: () -> Unit) = BackHandler(enabled = true, onBack = onBack)

/** A partida de dois jogadores fica guardada: o iOS fecha apps parados sem avisar. */
@Composable
fun localGameViewModel(): LocalGameViewModel = viewModel {
    val sp = Guardados()
    val inicial = buildMap<String, Any?> {
        sp.getString("dupla_partida", null)?.let { put("game", it) }
        put("rotate", sp.getBoolean("dupla_virar", false))
    }
    val estado = SavedStateHandle(inicial)
    LocalGameViewModel(estado).also { vm ->
        vm.viewModelScope.launch {
            estado.getStateFlow<String?>("game", null).collect { if (it != null) sp.edit().putString("dupla_partida", it).apply() }
        }
        vm.viewModelScope.launch {
            estado.getStateFlow("rotate", false).collect { sp.edit().putBoolean("dupla_virar", it).apply() }
        }
    }
}

private val retratos by lazy { recurso("drawable-nodpi/personas.png").decodeToImageBitmap() }
private val retratosReacoes by lazy { recurso("drawable-nodpi/reacoes.png").decodeToImageBitmap() }

@Composable
fun folhaDeRetratos(reacoes: Boolean): ImageBitmap = if (reacoes) retratosReacoes else retratos

private val nunito by lazy { recurso("font/nunito.ttf") }

// O construtor público não recebe a variação, e sem ela todos os pesos da fonte saem iguais.
@OptIn(InternalComposeUiApi::class)
fun fonteNunito(peso: Int): Font = LoadedFont(
    identity = "nunito-$peso",
    getData = { nunito },
    weight = FontWeight(peso),
    style = FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(peso)),
)

@Suppress("UNUSED_PARAMETER")
fun guardados(contexto: Contexto): Guardados = Guardados()

/** Idioma do aparelho, em duas letras. */
fun idiomaDoAparelho(): String = (NSLocale.preferredLanguages.firstOrNull() as? String).orEmpty().substringBefore('-')

fun idAleatorio(): String = NSUUID().UUIDString.lowercase()

fun agoraMs(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

/** Relógio que nunca volta atrás, na mesma base do relógio dos quadros da tela (CADisplayLink). */
@OptIn(ExperimentalForeignApi::class)
fun agoraNanos(): Long = (CACurrentMediaTime() * 1_000_000_000).toLong()

/** Um acesso por vez, de qualquer thread. */
class Trava {
    private val trava = NSRecursiveLock()

    fun <T> usar(bloco: () -> T): T {
        trava.lock()
        try {
            return bloco()
        } finally {
            trava.unlock()
        }
    }
}
