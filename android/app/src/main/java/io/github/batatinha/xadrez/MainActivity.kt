package io.github.batatinha.xadrez

import io.github.batatinha.xadrez.i18n.Idioma
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.batatinha.xadrez.board.BoardThemes
import io.github.batatinha.xadrez.bots.Bots
import io.github.batatinha.xadrez.coach.CoachLevels
import io.github.batatinha.xadrez.coach.CoachScreen
import io.github.batatinha.xadrez.coach.CoachSetupScreen
import io.github.batatinha.xadrez.coach.CoachViewModel
import io.github.batatinha.xadrez.coach.Coaches
import io.github.batatinha.xadrez.game.LocalGameScreen
import io.github.batatinha.xadrez.home.HomeScreen
import io.github.batatinha.xadrez.match.MatchScreen
import io.github.batatinha.xadrez.match.MatchViewModel
import io.github.batatinha.xadrez.match.TimeControl
import io.github.batatinha.xadrez.puzzles.PuzzleScreen
import io.github.batatinha.xadrez.puzzles.PuzzleViewModel
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.variants.CrazyModesScreen
import io.github.batatinha.xadrez.variants.VariantSetupScreen
import io.github.batatinha.xadrez.themes.ThemesScreen
import io.github.batatinha.xadrez.ui.theme.Cores
import io.github.batatinha.xadrez.ui.theme.XadrezTheme

/** Telas do app. Codificadas em texto para sobreviver à rotação/morte do processo. */
sealed interface Screen {
    data object Home : Screen
    data object Puzzles : Screen
    data class Local(val variant: String = Variants.STANDARD.id) : Screen
    data object Themes : Screen
    data object Crazy : Screen
    data class VariantSetup(val variant: String) : Screen
    data class Match(val botId: String, val side: Side, val time: String, val serial: Int, val variant: String = Variants.STANDARD.id) : Screen
    data object CoachSetup : Screen
    data class Coach(val coachId: String, val elo: Int, val side: Side, val time: String, val serial: Int) : Screen

    fun encode(): String = when (this) {
        Home -> "home"
        Puzzles -> "puzzles"
        is Local -> "local:$variant"
        Themes -> "temas"
        Crazy -> "malucos"
        is VariantSetup -> "variante:$variant"
        is Match -> "partida:$botId:${side.name}:$time:$serial:$variant"
        CoachSetup -> "treinador"
        is Coach -> "treino:$coachId:$elo:${side.name}:$time:$serial"
    }

    companion object {
        fun decode(s: String): Screen {
            val p = s.split(':')
            return when (p[0]) {
                "puzzles" -> Puzzles
                "local" -> Local(p.getOrNull(1) ?: Variants.STANDARD.id)
                "temas" -> Themes
                "malucos" -> Crazy
                "variante" -> VariantSetup(p[1])
                "partida" -> Match(p[1], Side.valueOf(p[2]), p[3], p[4].toInt(), p.getOrNull(5) ?: Variants.STANDARD.id)
                "treinador" -> CoachSetup
                "treino" -> Coach(p[1], p[2].toInt(), Side.valueOf(p[3]), p[4], p[5].toInt())
                else -> Home
            }
        }
    }
}

private fun <T : ViewModel> factory(make: () -> T) = object : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <V : ViewModel> create(modelClass: Class<V>): V = make() as V
}

/** Escopo de ViewModel que vive só enquanto a tela está na composição. */
@Composable
private fun rememberScreenOwner(key: String): ViewModelStoreOwner {
    val owner = remember(key) { object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() } }
    DisposableEffect(owner) { onDispose { owner.viewModelStore.clear() } }
    return owner
}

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

@Composable
private fun App(app: XadrezApp) {
    var route by rememberSaveable { mutableStateOf("home") }
    val screen = Screen.decode(route)
    val themeId by app.prefs.theme.collectAsState()
    val custom by app.prefs.custom.collectAsState()
    val theme = remember(themeId, custom) {
        custom.firstOrNull { it.id == themeId }?.board() ?: BoardThemes.byId(themeId)
    }
    val go: (Screen) -> Unit = { route = it.encode() }
    val home = { go(Screen.Home) }

    Box(Modifier.fillMaxSize().background(Cores.Fundo)) {
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                if (targetState == Screen.Home) {
                    (slideInHorizontally(tween(220)) { -it / 4 } + fadeIn(tween(220))) togetherWith (slideOutHorizontally(tween(200)) { it / 3 } + fadeOut(tween(160)))
                } else {
                    (slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 500f)) { it / 3 } + fadeIn(tween(200))) togetherWith (slideOutHorizontally(tween(200)) { -it / 4 } + fadeOut(tween(160)))
                }
            },
            contentKey = { it.encode() },
            label = "navegacao",
        ) { s ->
            when (s) {
                Screen.Home -> HomeScreen(
                    prefs = app.prefs, theme = theme,
                    onPlay = { bot, side, time -> go(Screen.Match(bot.id, side, time.encode(), 0)) },
                    onPuzzles = { go(Screen.Puzzles) },
                    onLocal = { go(Screen.Local()) },
                    onThemes = { go(Screen.Themes) },
                    onCrazy = { go(Screen.Crazy) },
                    onCoach = { go(Screen.CoachSetup) },
                )
                Screen.Puzzles -> {
                    val vm: PuzzleViewModel = viewModel(rememberScreenOwner("puzzles"), factory = remember { factory { PuzzleViewModel(app.puzzles, app.prefs) } })
                    PuzzleScreen(vm, theme, onExit = home)
                }
                is Screen.Local -> {
                    val v = Variants.byId(s.variant)
                    LocalGameScreen(engine = app.engine, theme = theme, variant = v, onExit = if (v == Variants.STANDARD) home else ({ go(Screen.VariantSetup(v.id)) }))
                }
                Screen.Crazy -> CrazyModesScreen(theme, onPick = { go(Screen.VariantSetup(it.id)) }, onBack = home)
                is Screen.VariantSetup -> {
                    val v = Variants.byId(s.variant)
                    VariantSetupScreen(
                        v, app.prefs, theme,
                        onPlay = { bot, side, time -> go(Screen.Match(bot.id, side, time.encode(), 0, v.id)) },
                        onDuel = { go(Screen.Local(v.id)) },
                        onBack = { go(Screen.Crazy) },
                    )
                }
                Screen.Themes -> ThemesScreen(app.prefs, onBack = home)
                is Screen.Match -> {
                    val bot = Bots.byId(s.botId)
                    val vm: MatchViewModel = viewModel(
                        rememberScreenOwner(s.encode()),
                        factory = remember(s) { factory { MatchViewModel(bot, s.side, TimeControl.decode(s.time), app.engine, app.prefs, Variants.byId(s.variant), app.gamePuzzles::submit) } },
                    )
                    val exit = if (s.variant == Variants.STANDARD.id) home else ({ go(Screen.VariantSetup(s.variant)) })
                    MatchScreen(vm, theme, onExit = exit, onRematch = { go(s.copy(side = s.side.other, serial = s.serial + 1)) })
                }
                Screen.CoachSetup -> CoachSetupScreen(
                    prefs = app.prefs,
                    onPlay = { coach, level, side, time -> go(Screen.Coach(coach.id, level.elo, side, time.encode(), 0)) },
                    onBack = home,
                )
                is Screen.Coach -> {
                    val vm: CoachViewModel = viewModel(
                        rememberScreenOwner(s.encode()),
                        factory = remember(s) {
                            factory {
                                CoachViewModel(
                                    coach = Coaches.byId(s.coachId),
                                    level = CoachLevels.byElo(s.elo),
                                    playerSide = s.side,
                                    time = TimeControl.decode(s.time),
                                    engine = app.engine,
                                    voiceEnabled = app.prefs.coachVoiceEnabled,
                                    onVoiceChanged = { app.prefs.coachVoiceEnabled = it },
                                    humanPace = { app.prefs.humanPace.value },
                                    onMistakes = app.gamePuzzles::submit,
                                )
                            }
                        },
                    )
                    CoachScreen(
                        vm, theme,
                        onExit = home,
                        onRematch = { go(s.copy(side = s.side.other, serial = s.serial + 1)) },
                        onHome = home,
                    )
                }
            }
        }
    }
}
