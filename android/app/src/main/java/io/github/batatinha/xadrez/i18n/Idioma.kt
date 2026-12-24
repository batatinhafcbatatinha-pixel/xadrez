package io.github.batatinha.xadrez.i18n

import io.github.batatinha.xadrez.plataforma.idiomaDoAparelho
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.batatinha.xadrez.rules.toPortugueseSan

/** Idioma do app. O português é o texto original, escrito no próprio código; o inglês vem dos mapas. */
object Idioma {
    var ingles by mutableStateOf(false)
        internal set

    /** Código do idioma atual, para escolher a voz do aparelho. */
    val codigo: String get() = if (ingles) "en-US" else "pt-BR"

    /** Na primeira vez segue o aparelho: português para quem o usa em português, inglês para o resto. */
    fun inglesNoAparelho(): Boolean = idiomaDoAparelho() != "pt"
}

private val INGLES by lazy { INTERFACE_EM_INGLES + FALAS_EM_INGLES }

internal fun temTraducao(texto: String) = texto in INGLES

/** O texto no idioma atual. Quem não tem tradução (nome dado pela pessoa a um tema) fica como está. */
fun tr(texto: String): String = if (Idioma.ingles) INGLES[texto] ?: texto else texto

/** Texto com valores: cada %s é trocado, em ordem. */
fun tr(texto: String, vararg valores: Any?): String = preencher(tr(texto), valores.toList())

/** Notação do lance no idioma atual: Cf3 em português, Nf3 em inglês. */
fun String.localSan(): String = if (Idioma.ingles) this else toPortugueseSan()
