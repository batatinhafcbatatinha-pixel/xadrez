package io.github.batatinha.xadrez

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.batatinha.xadrez.debug.ArtPreviewScreen
import io.github.batatinha.xadrez.ui.theme.XadrezTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { XadrezTheme { ArtPreviewScreen() } }
    }
}
