package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.i18n.Idioma
import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

/**
 * Escolha da voz do TTS: procura uma voz no idioma do app com pistas de gênero no nome/recursos
 * (ex.: "female", "masculina", nomes próprios), priorizando vozes locais e de qualidade alta.
 */
object CoachVoicePicker {
    private val FEMALE_HINTS = listOf(
        "female", "femin", "mulher", "woman", "femea", "fêmea",
        "luciana", "maria", "helena", "camila", "francisca", "vitoria", "vitória",
        "fernanda", "juliana", "larissa", "patricia", "patrícia", "beatriz",
        "carolina", "raquel", "isabela", "clara", "alice", "rosa",
    )
    private val MALE_HINTS = listOf(
        "male", "mascul", "homem", " man", "macho",
        "ricardo", "daniel", "felipe", "thiago", "tiago", "carlos", "joao", "joão",
        "paulo", "pedro", "marcos", "bruno", "rafael", "lucas", "gabriel",
        "andre", "andré", "antonio", "antônio",
    )

    /** Infere o gênero pelo nome/recursos da voz; [CoachGender] ou null se não houver pista. */
    fun genderOf(name: String, features: Collection<String> = emptyList()): CoachGender? {
        val text = (name + " " + features.joinToString(" ")).lowercase(Locale.ROOT)
        // "female" contém "male": checar primeiro as pistas femininas.
        if (FEMALE_HINTS.any { it in text }) return CoachGender.FEMALE
        if (MALE_HINTS.any { it in text }) return CoachGender.MALE
        return null
    }

    /**
     * Pontuação de uma voz: gênero compatível vale muito; depois região BR, voz local
     * (funciona offline) e qualidade do motor.
     */
    fun score(quality: Int, local: Boolean, regionBr: Boolean, genderMatch: Boolean?): Int {
        val gender = when (genderMatch) {
            true -> 10_000
            false -> -10_000
            null -> 0
        }
        return gender +
            (if (regionBr) 2_000 else 0) +
            (if (local) 1_000 else 0) +
            quality.coerceIn(0, 500)
    }
}

private fun localeDoApp() = Locale.forLanguageTag(Idioma.codigo)

/** Prioriza o áudio neural do APK e só inicia o TTS local se faltar uma fala. */
class CoachVoice(context: Context) {
    private val app = context.applicationContext
    private val recorded = RecordedVoice(context)
    private var tts: TextToSpeech? = null
    private var ready = false
    private var released = false
    private var pending: Pair<String, Coach>? = null

    private var configuredCoachId: String? = null

    private fun initFallback() {
        tts = runCatching {
            TextToSpeech(app) { status ->
                if (released) return@TextToSpeech
                if (status == TextToSpeech.SUCCESS) {
                    ready = true
                    configureLocale()
                    pending?.let { (text, coach) ->
                        pending = null
                        speakNow(text, coach)
                    }
                }
            }
        }.getOrNull()
    }

    private fun configureLocale() {
        val engine = tts ?: return
        val result = runCatching { engine.setLanguage(localeDoApp()) }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            runCatching { engine.setLanguage(Locale.getDefault()) }
        }
    }

    private fun configureVoice(coach: Coach) {
        if (configuredCoachId == coach.id) return
        configuredCoachId = coach.id
        val engine = tts ?: return
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val localVoices = voices.filter {
            it.locale.language == localeDoApp().language && !it.isNetworkConnectionRequired &&
                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features
        }
        val best: Voice? = localVoices.maxByOrNull { v ->
            val voiceGender = CoachVoicePicker.genderOf(v.name, v.features)
            val match = when {
                voiceGender == null -> null
                voiceGender == coach.gender -> true
                else -> false
            }
            CoachVoicePicker.score(
                quality = v.quality,
                local = !v.isNetworkConnectionRequired,
                regionBr = v.locale.country.equals(localeDoApp().country, ignoreCase = true),
                genderMatch = match,
            )
        }
        if (best != null) {
            val ok = runCatching { engine.setVoice(best) }.getOrDefault(TextToSpeech.ERROR)
            if (ok == TextToSpeech.SUCCESS) return
        }
        // Sem voz específica: volta ao idioma padrão e ajusta o tom.
        configureLocale()
    }

    fun speak(text: String, coach: Coach) {
        if (released || text.isBlank()) return
        stop()
        if (recorded.play(coach.id, text)) return
        if (!ready) {
            pending = text to coach
            if (tts == null) initFallback()
            return
        }
        speakNow(text, coach)
    }

    private fun speakNow(text: String, coach: Coach) {
        val engine = tts ?: return
        runCatching {
            configureVoice(coach)
            engine.setSpeechRate(coach.speechRate.coerceIn(0.5f, 2f))
            engine.setPitch(coach.speechPitch.coerceIn(0.92f, 1.08f))
            engine.speak(text.replace("(a)", ""), TextToSpeech.QUEUE_FLUSH, null, "treinador-${System.nanoTime()}")
        }
    }

    fun stop() {
        recorded.stop()
        pending = null
        runCatching { tts?.stop() }
    }

    fun release() {
        stop()
        released = true
        pending = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}
