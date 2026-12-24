package io.github.batatinha.xadrez

import io.github.batatinha.xadrez.plataforma.guardados
import io.github.batatinha.xadrez.plataforma.Contexto
import io.github.batatinha.xadrez.i18n.Idioma
import io.github.batatinha.xadrez.themes.CustomTheme
import io.github.batatinha.xadrez.board.BoardThemes
import io.github.batatinha.xadrez.coach.CoachLevels
import io.github.batatinha.xadrez.coach.Coaches
import io.github.batatinha.xadrez.puzzles.PuzzleProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Preferências e progresso, guardados localmente. */
class Prefs(contexto: Contexto) : PuzzleProgress {
    private val sp = guardados(contexto)

    private val _liveBar = MutableStateFlow(sp.getBoolean("barra_partida", false))
    private val _reviewBar = MutableStateFlow(sp.getBoolean("barra_analise", true))
    private val _liveGrades = MutableStateFlow(sp.getBoolean("notas_partida", false))
    val liveBar = _liveBar.asStateFlow()
    val reviewBar = _reviewBar.asStateFlow()
    val liveGrades = _liveGrades.asStateFlow()

    fun setLiveBar(on: Boolean) {
        _liveBar.value = on
        sp.edit().putBoolean("barra_partida", on).apply()
    }

    fun setReviewBar(on: Boolean) {
        _reviewBar.value = on
        sp.edit().putBoolean("barra_analise", on).apply()
    }

    fun setLiveGrades(on: Boolean) {
        _liveGrades.value = on
        sp.edit().putBoolean("notas_partida", on).apply()
    }

    var english: Boolean
        get() = sp.getBoolean("ingles", Idioma.inglesNoAparelho())
        set(value) = sp.edit().putBoolean("ingles", value).apply()

    var soberInterface: Boolean
        get() = sp.getBoolean("interface_sobria", false)
        set(value) = sp.edit().putBoolean("interface_sobria", value).apply()

    private val _custom = MutableStateFlow(
        sp.getStringSet("temas_custom", emptySet()).orEmpty().mapNotNull { CustomTheme.decode(it) }
            .distinctBy { it.id }.sortedBy { it.name.lowercase() }
    )
    internal val custom = _custom.asStateFlow()

    private fun updateThemes(items: List<CustomTheme>, selected: String) {
        sp.edit().putStringSet("temas_custom", items.map { it.encode() }.toSet())
            .putString("tema", selected).apply()
        _custom.value = items.sortedBy { it.name.lowercase() }
        _theme.value = selected
    }

    internal fun saveTheme(item: CustomTheme) {
        require(CustomTheme.decode(item.encode()) == item)
        updateThemes(_custom.value.filterNot { it.id == item.id } + item, item.id)
    }

    internal fun deleteTheme(id: String) {
        if (_custom.value.none { it.id == id }) return
        updateThemes(_custom.value.filterNot { it.id == id },
            if (theme.value == id) BoardThemes.NOITE.id else theme.value)
    }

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

    override var puzzleRating: Int
        get() = sp.getInt("puzzle_rating", 800)
        set(v) = sp.edit().putInt("puzzle_rating", v).apply()

    override var puzzleStreakBest: Int
        get() = sp.getInt("puzzle_melhor_seq", 0)
        set(v) = sp.edit().putInt("puzzle_melhor_seq", v).apply()

    override var puzzlesSolved: Int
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

    private val _humanPace = MutableStateFlow(sp.getBoolean("tempo_humano", true))
    /** Bots e treinadores gastam o relógio como uma pessoa nas partidas com tempo. */
    val humanPace = _humanPace.asStateFlow()

    fun setHumanPace(on: Boolean) {
        _humanPace.value = on
        sp.edit().putBoolean("tempo_humano", on).apply()
    }

    private val _lowTimeSound = MutableStateFlow(sp.getBoolean("som_pouco_tempo", true))
    /** Som curto quando o relógio do jogador está acabando. */
    val lowTimeSound = _lowTimeSound.asStateFlow()

    fun setLowTimeSound(on: Boolean) {
        _lowTimeSound.value = on
        sp.edit().putBoolean("som_pouco_tempo", on).apply()
    }

    private val _premoves = MutableStateFlow(sp.getBoolean("pre_moves", true))
    /** Permite antecipar o lance enquanto o adversário pensa. */
    val premoves = _premoves.asStateFlow()

    fun setPremoves(on: Boolean) {
        _premoves.value = on
        sp.edit().putBoolean("pre_moves", on).apply()
    }

    var botVoiceEnabled: Boolean
        get() = sp.getBoolean("voz_bots", true)
        set(value) = sp.edit().putBoolean("voz_bots", value).apply()
}
