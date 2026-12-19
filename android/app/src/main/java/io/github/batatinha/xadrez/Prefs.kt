package io.github.batatinha.xadrez

import android.content.Context
import io.github.batatinha.xadrez.coach.CoachLevels
import io.github.batatinha.xadrez.coach.Coaches
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferências e progresso, guardados localmente. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("xadrez", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(sp.getString("tema", "noite") ?: "noite")
    val theme: StateFlow<String> = _theme.asStateFlow()
    fun setTheme(id: String) { _theme.value = id; sp.edit().putString("tema", id).apply() }

    /** Quantos bots estão liberados (o primeiro sempre está). */
    private val _unlocked = MutableStateFlow(sp.getInt("bots_liberados", 1))
    val unlocked: StateFlow<Int> = _unlocked.asStateFlow()
    fun unlockUpTo(n: Int) {
        if (n > _unlocked.value) { _unlocked.value = n; sp.edit().putInt("bots_liberados", n).apply() }
    }

    private val _beaten = MutableStateFlow(sp.getStringSet("bots_vencidos", emptySet())!!.toSet())
    val beaten: StateFlow<Set<String>> = _beaten.asStateFlow()
    fun markBeaten(id: String) {
        _beaten.value = _beaten.value + id
        sp.edit().putStringSet("bots_vencidos", _beaten.value).apply()
    }

    var puzzleRating: Int
        get() = sp.getInt("puzzle_rating", 800)
        set(v) = sp.edit().putInt("puzzle_rating", v).apply()

    var puzzleStreakBest: Int
        get() = sp.getInt("puzzle_melhor_seq", 0)
        set(v) = sp.edit().putInt("puzzle_melhor_seq", v).apply()

    var puzzlesSolved: Int
        get() = sp.getInt("puzzles_resolvidos", 0)
        set(v) = sp.edit().putInt("puzzles_resolvidos", v).apply()

    var lastTime: String
        get() = sp.getString("tempo", "10+0") ?: "10+0"
        set(v) = sp.edit().putString("tempo", v).apply()

    /** Último treinador e nível usados no modo Treinador. */
    var coachId: String
        get() = sp.getString("treinador", Coaches.all.first().id) ?: Coaches.all.first().id
        set(v) = sp.edit().putString("treinador", v).apply()

    var coachLevel: Int
        get() = sp.getInt("treinador_nivel", CoachLevels.all.first().elo)
        set(v) = sp.edit().putInt("treinador_nivel", v).apply()

    /** Se a voz do treinador (TTS) está ligada. */
    var coachVoiceEnabled: Boolean
        get() = sp.getBoolean("treinador_voz", true)
        set(v) = sp.edit().putBoolean("treinador_voz", v).apply()
}
