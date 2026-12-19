package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.play
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

private fun engLine(uci: String, cp: Int, mate: Int? = null): EngineLine {
    val m = Move.parseUci(uci)
    return EngineLine(m, cp, mate, listOf(m))
}

class CoachesTest {
    @Test fun `todo treinador tem fala para todos os eventos`() {
        for (c in Coaches.all) for (e in CoachEvent.entries) {
            assertTrue("${c.id} sem fala para $e", c.lines[e].orEmpty().isNotEmpty())
        }
    }

    @Test fun `treinadores tem ids unicos, vozes validas e visuais diferentes`() {
        assertEquals(Coaches.all.size, Coaches.all.map { it.id }.toSet().size)
        assertEquals(Coaches.all.size, Coaches.all.map { it.face to it.accessory }.toSet().size)
        for (c in Coaches.all) {
            assertTrue(c.name.isNotBlank() && c.tagline.isNotBlank())
            assertTrue("${c.id} rate", c.speechRate in 0.5f..2f)
            assertTrue("${c.id} pitch", c.speechPitch in 0.5f..2f)
        }
        assertEquals(Coaches.GAMBITO, Coaches.byId("nao-existe"))
        assertEquals(Coaches.TEO, Coaches.byId("teo"))
    }

    @Test fun `niveis estao em ordem crescente e com forca progressiva`() {
        val all = CoachLevels.all
        assertEquals(all.sortedBy { it.elo }, all)
        assertEquals(all.size, all.map { it.elo }.toSet().size)
        assertEquals(all.map { it.elo }.sorted(), all.map { it.elo })
        for (i in 1 until all.size) {
            assertTrue("profundidade deveria crescer", all[i].depth >= all[i - 1].depth)
            assertTrue("ruido deveria diminuir", all[i].noiseCp <= all[i - 1].noiseCp)
            assertTrue("tolerancia deveria diminuir", all[i].toleranceCp <= all[i - 1].toleranceCp)
        }
        assertEquals(all.first(), CoachLevels.byElo(-1))
        assertEquals(all.first(), CoachLevels.byElo(9999))
        assertEquals(all.first(), CoachLevels.byElo(400))
        assertEquals(all.last(), CoachLevels.byElo(2000))
        assertEquals(all[2], CoachLevels.byElo(900))
        assertEquals(all[0].depth, all[0].profile.depth)
        assertEquals(all[0].multiPv, all[0].profile.multiPv)
    }
}

class CoachJudgeTest {
    @Test fun `faixas de qualidade cobrem os limites`() {
        assertTrue(CoachJudge.classify(0, playedBest = true) == MoveQuality.BEST)
        assertTrue(CoachJudge.classify(900, playedBest = true) == MoveQuality.BEST)
        assertEquals(MoveQuality.BEST, CoachJudge.classify(0, false))
        assertEquals(MoveQuality.BEST, CoachJudge.classify(20, false))
        assertEquals(MoveQuality.GOOD, CoachJudge.classify(21, false))
        assertEquals(MoveQuality.GOOD, CoachJudge.classify(49, false))
        assertEquals(MoveQuality.INACCURACY, CoachJudge.classify(50, false))
        assertEquals(MoveQuality.INACCURACY, CoachJudge.classify(99, false))
        assertEquals(MoveQuality.MISTAKE, CoachJudge.classify(100, false))
        assertEquals(MoveQuality.MISTAKE, CoachJudge.classify(249, false))
        assertEquals(MoveQuality.BLUNDER, CoachJudge.classify(250, false))
        assertEquals(MoveQuality.BLUNDER, CoachJudge.classify(5000, false))
    }

    @Test fun `perda de avaliacao satura no teto e nunca fica negativa`() {
        assertEquals(1500, CoachJudge.clampEval(99999))
        assertEquals(-1500, CoachJudge.clampEval(-99999))
        assertEquals(1500, CoachJudge.clampEval(1500))
        assertEquals(25, CoachJudge.cpLoss(50, 25))
        assertEquals(0, CoachJudge.cpLoss(20, 80))
        assertEquals(3000, CoachJudge.cpLoss(99999, -99999))
        assertEquals(0, CoachJudge.cpLoss(-99999, 99999))
    }

    @Test fun `avalia lance melhor, bom, impreciso e vacilo`() {
        val start = Position.START
        val before = listOf(engLine("e2e4", 40), engLine("d2d4", 25))

        val best = CoachJudge.evaluate(start, before, listOf(engLine("e7e5", -40)), Move.parseUci("e2e4"))
        assertEquals(MoveQuality.BEST, best.quality)
        assertEquals(0, best.lossCp)
        assertEquals("e4", best.playedSan)
        assertEquals("e4", best.bestSan)
        assertEquals(Move.parseUci("e2e4"), best.bestMove)

        val good = CoachJudge.evaluate(start, before, listOf(engLine("e7e5", 0)), Move.parseUci("d2d4"))
        assertEquals(MoveQuality.GOOD, good.quality)
        assertEquals(40, good.lossCp)
        assertEquals("d4", good.playedSan)
        assertEquals("e4", good.bestSan)

        val inaccurate = CoachJudge.evaluate(start, before, listOf(engLine("e7e5", 20)), Move.parseUci("d2d4"))
        assertEquals(MoveQuality.INACCURACY, inaccurate.quality)
        assertEquals(60, inaccurate.lossCp)

        val mistake = CoachJudge.evaluate(start, before, listOf(engLine("e7e5", 80)), Move.parseUci("d2d4"))
        assertEquals(MoveQuality.MISTAKE, mistake.quality)
        assertEquals(120, mistake.lossCp)

        val blunder = CoachJudge.evaluate(start, before, listOf(engLine("e7e5", 400)), Move.parseUci("f2f3"))
        assertEquals(MoveQuality.BLUNDER, blunder.quality)
        assertEquals(440, blunder.lossCp)
        assertEquals("f3", blunder.playedSan)
    }

    @Test fun `sem analise do motor nao inventa qualidade`() {
        val fb = CoachJudge.evaluate(Position.START, emptyList(), listOf(engLine("e7e5", 0)), Move.parseUci("e2e4"))
        assertNull(fb.quality)
        assertEquals("e4", fb.playedSan)
        assertNull(fb.bestSan)
    }

    @Test fun `xeque-mate entra como avaliacao saturada`() {
        // Ra8# na posição abaixo
        val pos = Position.fromFen("6k1/5ppp/8/8/8/8/5PPP/R5K1 w - - 0 1")
        val ra8 = Move.parseUci("a1a8")
        val fb = CoachJudge.evaluate(pos, listOf(engLine("a1a8", 99999, mate = 1)), listOf(engLine("g8h8", -99999, mate = -1)), ra8)
        assertEquals(MoveQuality.BEST, fb.quality)
        assertEquals(0, fb.lossCp)
        assertTrue(fb.playedSan.contains("#") || fb.playedSan.contains("mate"))
        // deixar escapar o mate (jogar outro lance) é vacilo
        val missed = CoachJudge.evaluate(pos, listOf(engLine("a1a8", 99999, mate = 1)), listOf(engLine("g8h8", -900, mate = null)), Move.parseUci("a1a2"))
        assertEquals(MoveQuality.BLUNDER, missed.quality)
    }

    @Test fun `rotulos das pecas e humor por evento`() {
        assertEquals("o peão", pieceLabel(PieceType.PAWN))
        assertEquals("o cavalo", pieceLabel(PieceType.KNIGHT))
        assertEquals("o bispo", pieceLabel(PieceType.BISHOP))
        assertEquals("a torre", pieceLabel(PieceType.ROOK))
        assertEquals("a dama", pieceLabel(PieceType.QUEEN))
        assertEquals("o rei", pieceLabel(PieceType.KING))
        assertEquals(Mood.HAPPY, moodFor(CoachEvent.START))
        assertEquals(Mood.HAPPY, moodFor(CoachEvent.PRAISE_BEST))
        assertEquals(Mood.HAPPY, moodFor(CoachEvent.PRAISE_GOOD))
        assertEquals(Mood.THINKING, moodFor(CoachEvent.INACCURACY))
        assertEquals(Mood.THINKING, moodFor(CoachEvent.HINT_PIECE))
        assertEquals(Mood.SAD, moodFor(CoachEvent.MISTAKE))
        assertEquals(Mood.SHOCKED, moodFor(CoachEvent.BLUNDER))
        assertEquals(Mood.SHOCKED, moodFor(CoachEvent.CHECK_WARNING))
        assertEquals(Mood.SAD, moodFor(CoachEvent.LOSE))
        assertEquals(Mood.HAPPY, moodFor(CoachEvent.WIN))
        assertEquals(Mood.NEUTRAL, moodFor(CoachEvent.UNDO))
        assertEquals(Mood.NEUTRAL, moodFor(CoachEvent.DRAW))
    }
}

class CoachCommentaryTest {
    private val vars = mapOf(
        "lance" to "Cf3", "melhor" to "d4", "peca" to "o cavalo", "Peca" to "O cavalo", "casa" to "g1",
    )

    @Test fun `todas as falas ficam completas depois de preencher os espacos`() {
        for (c in Coaches.all) {
            val commentary = CoachCommentary(c, Random(3))
            for (e in CoachEvent.entries) {
                repeat(4) {
                    val text = commentary.line(e, vars)
                    assertTrue("${c.id}/$e ficou com espaço: $text", '{' !in text && '}' !in text)
                    assertTrue(text.isNotBlank())
                }
            }
        }
    }

    @Test fun `falas repetidas evitam a mesma frase em seguida`() {
        for (c in Coaches.all) {
            val commentary = CoachCommentary(c, Random(5))
            for (e in CoachEvent.entries) {
                if (c.lines.getValue(e).size < 2) continue
                val a = commentary.line(e, vars)
                val b = commentary.line(e, vars)
                assertNotEquals("${c.id}/$e repetiu", a, b)
            }
        }
    }

    @Test fun `preenchimento troca todos os marcadores`() {
        val c = CoachCommentary(Coaches.GAMBITO)
        assertEquals("Cf3? Não: d4 em g1.", c.fill("{lance}? Não: {melhor} em {casa}.", vars))
        assertEquals("sem marcador", c.fill("sem marcador", vars))
    }

    @Test fun `detalhe extra da dica reconhece roque, captura, xeque e promocao`() {
        val castlePos = Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1")
        val castle = CoachCommentary.hintDetail(castlePos, Move.parseUci("e1g1"))
        assertNotNull(castle)
        assertTrue(castle!!.contains("roque"))

        val capturePos = Position.fromFen("rnbqkbnr/ppp1pppp/8/3p4/4P3/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 2")
        val capture = CoachCommentary.hintDetail(capturePos, Move.parseUci("e4d5"))
        assertNotNull(capture)
        assertTrue(capture!!.contains("captura"))

        val checkPos = Position.fromFen("4k3/8/8/8/8/8/8/R6K w - - 0 1")
        val checkMove = Move.parseUci("a1a8")
        assertTrue(checkPos.play(checkMove).isInCheck())
        val check = CoachCommentary.hintDetail(checkPos, checkMove)
        assertNotNull(check)
        assertTrue(check!!.contains("xeque"))

        val promoPos = Position.fromFen("7k/P7/8/8/8/8/8/7K w - - 0 1")
        val promo = CoachCommentary.hintDetail(promoPos, Move.parseUci("a7a8q"))
        assertNotNull(promo)
        assertTrue(promo!!.contains("dama"))

        val quiet = CoachCommentary.hintDetail(Position.START, Move.parseUci("e2e4"))
        assertNull(quiet)
    }
}
