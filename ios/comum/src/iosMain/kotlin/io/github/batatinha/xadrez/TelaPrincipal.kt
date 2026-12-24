package io.github.batatinha.xadrez

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.window.ComposeUIViewController
import io.github.batatinha.xadrez.audio.ToqueDosBotoes
import io.github.batatinha.xadrez.i18n.Idioma
import io.github.batatinha.xadrez.plataforma.Aparelho
import io.github.batatinha.xadrez.plataforma.appDoIphone
import io.github.batatinha.xadrez.ui.theme.Cores
import io.github.batatinha.xadrez.ui.theme.XadrezTheme
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIViewController

/** Porta de entrada do iPhone, chamada uma vez pelo Swift (ios/App/AppDoXadrez.swift). */
fun criarTela(aparelho: Aparelho): UIViewController {
    val app = XadrezApp(aparelho)
    appDoIphone = app
    Idioma.ingles = app.prefs.english
    Cores.sobrio = app.prefs.soberInterface
    app.gamePuzzles.resume()
    // só o teste no simulador escolhe a tela inicial: simctl launch ... -tela puzzles
    val inicio = NSUserDefaults.standardUserDefaults.stringForKey("tela") ?: "home"
    val toque = ToqueDosBotoes(aparelho)
    return ComposeUIViewController {
        CompositionLocalProvider(LocalHapticFeedback provides toque) {
            XadrezTheme { App(app, inicio) }
        }
    }
}
