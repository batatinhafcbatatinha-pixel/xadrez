package io.github.batatinha.xadrez.bots

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PhraseDeckTest {
    @Test
    fun usesEveryLineBeforeRepeatingAndNeverRepeatsBackToBack() {
        for (bot in Bots.all) for (seed in 0 until 20) {
            val deck = PhraseDeck(bot.lines, Random(seed))
            for ((event, lines) in bot.lines) {
                val unique = lines.distinct()
                val draws = List(unique.size * 4) { deck.draw(event)!! }
                draws.chunked(unique.size).forEach { assertEquals(unique.toSet(), it.toSet()) }
                if (unique.size > 1) assertTrue("${bot.id} $event repetiu", draws.zipWithNext().none { it.first == it.second })
            }
        }
    }

    @Test
    fun everyBotHasEnoughVarietyToAvoidRepeating() {
        for (bot in Bots.all) for ((event, lines) in bot.lines) {
            val min = when (event) {
                BotEvent.START, BotEvent.BOT_CAPTURES, BotEvent.BOT_LOSES_PIECE -> 5
                BotEvent.IDLE -> 6
                BotEvent.DRAW -> 2
                else -> 3
            }
            assertTrue("${bot.id} $event tem só ${lines.size} falas", lines.distinct().size >= min)
        }
    }

    @Test
    fun linesMatchThePortraits() {
        // O retrato do Barão não tem monóculo.
        assertTrue(Bots.BARAO.lines.values.flatten().none { it.contains("monóculo") })
    }

    @Test
    fun missingEventGivesNothing() {
        assertNull(PhraseDeck(emptyMap<BotEvent, List<String>>()).draw(BotEvent.IDLE))
    }

    @Test
    fun pipocaTalksLikeAPersonNotADog() {
        val words = listOf("rabo", "orelha", "biscoito", "petisco", "brinquedo", "au!", "quintal", "barriga")
        for (line in Bots.PIPOCA.lines.values.flatten()) {
            assertTrue(line, words.none { line.lowercase().contains(it) })
        }
    }
}
