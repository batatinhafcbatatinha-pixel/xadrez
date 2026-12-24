package io.github.batatinha.xadrez.i18n

import io.github.batatinha.xadrez.board.BoardThemes
import io.github.batatinha.xadrez.bots.Bots
import io.github.batatinha.xadrez.coach.CoachLevels
import io.github.batatinha.xadrez.coach.Coaches
import io.github.batatinha.xadrez.coach.MoveQuality
import io.github.batatinha.xadrez.coach.ReviewQuality
import io.github.batatinha.xadrez.home.SideChoice
import io.github.batatinha.xadrez.puzzles.describe
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Variants
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IdiomaTest {
    @After fun after() { Idioma.ingles = false }

    /** Tudo que aparece vindo de listas: nomes, descrições, regras, níveis e falas. */
    private fun listed(): List<String> =
        Bots.all.flatMap { listOf(it.name, it.tagline) + it.lines.values.flatten() } +
            Coaches.all.flatMap { listOf(it.name, it.tagline) + it.lines.values.flatten() } +
            Variants.all.flatMap { listOf(it.name, it.tagline, it.rules) } +
            CoachLevels.all.map { it.name } + BoardThemes.all.map { it.name } +
            MoveQuality.entries.map { it.label } + ReviewQuality.entries.map { it.label } +
            SideChoice.entries.map { it.label }

    @Test
    fun `nada fica sem tradução`() {
        val source = File("src/main/java").walk().filter { it.extension == "kt" }.joinToString("\n") { it.readText() }
        val direct = Regex("""\btr\("((?:[^"\\]|\\.)*)"""").findAll(source).map { it.groupValues[1] }.toList()
        val reasons = Regex("""Variant(?:Win|Draw)\((?:[^"\n]*, )?"([^"]+)"\)""").findAll(source).map { it.groupValues[1] }.toList()
        assertTrue(direct.size > 150 && reasons.size >= 8)
        assertEquals(emptyList<String>(), (listed() + direct + reasons).filterNot(::temTraducao).distinct())
    }

    @Test
    fun `tradução mantém os espaços para valores`() {
        val slot = Regex("""%.|\{\w+\}""")
        for ((pt, en) in INTERFACE_EM_INGLES + FALAS_EM_INGLES) {
            assertEquals(pt, slot.findAll(pt).map { it.value.lowercase() }.sorted().toList(), slot.findAll(en).map { it.value.lowercase() }.sorted().toList())
            assertTrue("sobrou português: $en", en.none { it in "ãõçáéíóúâêô" })
        }
    }

    @Test
    fun `trocar de idioma muda textos e notação`() {
        val knight = Move.parseUci("g1f3")
        assertEquals("Cavalo de g1 para f3 (Cf3)", Position.START.describe(knight))
        Idioma.ingles = true
        assertEquals("Knight from g1 to f3 (Nf3)", Position.START.describe(knight))
        assertEquals("Granny Gertrude", Bots.GERTRUDES.name)
        assertEquals("Accuracy 87%", tr("Precisão %s%%", 87))
        assertEquals("tema da pessoa", tr("tema da pessoa"))
    }

    @Test
    fun `toda fala fixa tem áudio nos dois idiomas`() {
        fun missing(id: String, lines: Collection<List<String>>) = lines.flatten().filter { '{' !in it }.filter {
            val hash = java.security.MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).take(8).joinToString("") { b -> "%02x".format(b) }
            !File("src/main/assets/voices/$id/$hash.flac").exists()
        }
        for (english in listOf(false, true)) {
            Idioma.ingles = english
            for (b in Bots.all) assertEquals(b.id, emptyList<String>(), missing(b.id, b.lines.values))
            for (c in Coaches.all) assertEquals(c.id, emptyList<String>(), missing(c.id, c.lines.values))
        }
    }
}
