package io.github.batatinha.xadrez

import io.github.batatinha.xadrez.i18n.Idioma
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.batatinha.xadrez.ui.theme.Cores
import io.github.batatinha.xadrez.ui.theme.XadrezTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as XadrezApp
        Idioma.ingles = app.prefs.english
        Cores.sobrio = app.prefs.soberInterface
        setContent { XadrezTheme { App(app) } }
    }
}
