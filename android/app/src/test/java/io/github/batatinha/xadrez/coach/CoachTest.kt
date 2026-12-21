package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.play
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals(CoachGender.FEMALE, Coaches.IRIS.gender)
        assertEquals(CoachGender.MALE, Coaches.GAMBITO.gender)
        assertEquals(CoachGender.MALE, Coaches.TEO.gender)
        assertEquals(CoachGender.MALE, Coaches.LEO.gender)
        assertEquals(Coaches.GAMBITO, Coaches.byId("nao-existe"))
        assertEquals(Coaches.TEO, Coaches.byId("teo"))
    }

    @Test fun `falas do treinador nao entregam o lance certo durante a partida`() {
        for (c in Coaches.all) {
            for (event in listOf(CoachEvent.INACCURACY, CoachEvent.MISTAKE, CoachEvent.BLUNDER)) {
                for (line in c.lines.getValue(event)) {
                    assertFalse("${c.id}/$event ainda usa {melhor}: $line", "{melhor}" in line)
                }
            }
            for (line in c.lines.getValue(CoachEvent.HINT_MOVE)) {
                assertFalse("${c.id}/HINT_MOVE não pode dizer o lance: $line", "{lance}" in line)
            }
        }
    }

    @Test fun `dicas servem para qualquer peca e falas tem variedade`() {
        for (c in Coaches.all) {
            for (event in listOf(CoachEvent.HINT_PIECE, CoachEvent.HINT_MOVE)) for (line in c.lines.getValue(event)) {
                // {peca} pode ser "a torre" ou "o cavalo": nada de "ele"/"dele" se referindo a ela.
                assertFalse("${c.id}/$event: $line", Regex("""\b(ele|dele|ela|dela)\b""").containsMatchIn(line))
                assertFalse("${c.id}/$event: $line", "(a)" in line)
            }
            for (event in listOf(CoachEvent.START, CoachEvent.PRAISE_BEST, CoachEvent.PRAISE_GOOD,
                CoachEvent.INACCURACY, CoachEvent.MISTAKE, CoachEvent.BLUNDER)) {
                assertTrue("${c.id}/$event com poucas falas", c.lines.getValue(event).distinct().size >= 5)
            }
        }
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
        assertEquals("Mestre", CoachLevels.byElo(2000).name)
        assertEquals(all.last(), CoachLevels.byElo(3500))
        assertTrue(all.last().unlimited && all.last().toleranceCp == 0 && all.last().noiseCp == 0)
        assertEquals(listOf(true), all.map { it.unlimited }.distinct().takeLast(1))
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

    @Test fun `esgota cada grupo antes de repetir mesmo entre ciclos`() {
        for (coach in Coaches.all) {
            val commentary = CoachCommentary(coach, Random(8))
            for ((event, lines) in coach.lines) {
                val draws = List(lines.size * 3) { commentary.line(event) }
                draws.chunked(lines.size).forEach { assertEquals(lines.toSet(), it.toSet()) }
                if (lines.size > 1) assertTrue(draws.zipWithNext().none { it.first == it.second })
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
        assertFalse(castle!!.contains("roque"))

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
        val extra = CoachCommentary.hintExtra(Position.START, Move.parseUci("e2e4"))
        assertNotNull(extra)
        assertFalse(extra!!.contains("e4"))
    }
}

class CoachVoicePickerTest {
    @Test fun `detecta genero pelo nome e recursos da voz`() {
        assertEquals(CoachGender.FEMALE, CoachVoicePicker.genderOf("pt-br-luciana"))
        assertEquals(CoachGender.FEMALE, CoachVoicePicker.genderOf("voz", listOf("gender=female")))
        assertEquals(CoachGender.MALE, CoachVoicePicker.genderOf("pt-br-ricardo"))
        assertEquals(CoachGender.MALE, CoachVoicePicker.genderOf("voz", listOf("gender=male")))
        assertNull(CoachVoicePicker.genderOf("pt-br-x-ptd-local"))
    }

    @Test fun `pontuacao prefere voz do genero certo local e de qualidade`() {
        val match = CoachVoicePicker.score(400, local = true, regionBr = true, genderMatch = true)
        val unknown = CoachVoicePicker.score(400, local = true, regionBr = true, genderMatch = null)
        val wrong = CoachVoicePicker.score(500, local = true, regionBr = true, genderMatch = false)
        assertTrue(match > unknown)
        assertTrue(unknown > wrong)
        assertTrue(
            CoachVoicePicker.score(400, local = true, regionBr = true, genderMatch = null) >
                CoachVoicePicker.score(400, local = false, regionBr = false, genderMatch = null),
        )
        assertTrue(
            CoachVoicePicker.score(400, local = false, regionBr = true, genderMatch = null) >
                CoachVoicePicker.score(400, local = false, regionBr = false, genderMatch = null),
        )
    }
}

class CoachReviewTest {
    @Test fun `garfo inesperado e astuto apenas quando a defesa e dificil e o custo e baixo`() {
        fun review(loss: Int, gap: Int): ReviewedMove = runBlocking {
            val fen = "6k1/8/1r3r2/8/8/2N5/8/6K1 w - - 0 1"
            CoachReviewer.analyze(fen, listOf(Move.parseUci("c3d5")), Side.WHITE,
                analyze = { position, _ ->
                    if (position == fen) listOf(engLine("c3e4", 0), engLine("c3d5", -loss))
                    else listOf(engLine("f6f5", loss), engLine("b6b5", loss - gap))
                }).moves.single()
        }
        assertEquals("!?", ReviewQuality.TRICKY.symbol)
        assertEquals(ReviewQuality.TRICKY, review(35, 150).quality)
        assertTrue(review(60, 150).comment.contains("ataque duplo"))
        assertEquals(ReviewQuality.GOOD, review(35, 20).quality)
        assertEquals(ReviewQuality.MISTAKE, review(120, 150).quality)
    }

    @Test fun `troca de cavalos com recaptura nao e sacrificio`() {
        val pos = Position.fromFen("4k3/8/5p2/6n1/8/5N2/8/4K3 w - - 0 1")
        assertFalse(CoachReviewer.losesMaterialBySacrifice(pos, Move.parseUci("f3g5"), Side.WHITE))
    }

    @Test fun `compara as linhas da mesma busca mesmo se a avaliacao seguinte oscilar`() {
        val replies = listOf(
            listOf(engLine("e2e4", 40)),
            listOf(engLine("c7c5", 250), engLine("e7e5", 140)),
            listOf(engLine("g1f3", 400)),
        ).iterator()
        val result = runBlocking {
            CoachReviewer.analyze(Position.START.toFen(), listOf(Move.parseUci("e2e4"), Move.parseUci("e7e5")),
                Side.BLACK, analyze = { _, _ -> replies.next() })
        }
        assertEquals(0, result.moves.first().lossCp)
        val black = result.moves.last()
        assertEquals(110, black.lossCp)
        assertEquals(ReviewQuality.MISTAKE, black.quality)
        assertEquals(Move.parseUci("c7c5"), black.alternative)
        assertEquals(CoachReviewer.accuracyPercent(listOf(110)), result.accuracy)
    }

    @Test fun `mate das pretas sem motor recebe nota e dispensa busca final`() {
        var calls = 0
        val result = runBlocking {
            CoachReviewer.analyze(Position.START.toFen(),
                listOf("f2f3", "e7e5", "g2g4", "d8h4").map { Move.parseUci(it) },
                Side.BLACK, analyze = { _, _ -> calls++; emptyList() })
        }
        assertEquals(4, calls)
        assertEquals(ReviewQuality.BEST, result.moves.last().quality)
        assertTrue(result.moves.last().comment.contains("Xeque-mate"))
        assertEquals(100, result.accuracy)
    }

    @Test fun `resposta unica nao infla precisao`() {
        val result = runBlocking {
            CoachReviewer.analyze("k7/8/2K5/8/8/8/8/R7 b - - 0 1",
                listOf(Move.parseUci("a8b8")), Side.BLACK, analyze = { _, _ -> emptyList() })
        }
        assertEquals(ReviewQuality.FORCED, result.moves.single().quality)
        assertNull(result.accuracy)
    }

    @Test fun `afogamento em posicao ganha e vacilo`() {
        val result = runBlocking {
            CoachReviewer.analyze("k7/2Q5/2K5/8/8/8/8/8 w - - 0 1",
                listOf(Move.parseUci("c7b6")), Side.WHITE,
                analyze = { _, _ -> listOf(engLine("c7b7", 99999, 1)) })
        }
        assertEquals(ReviewQuality.BLUNDER, result.moves.single().quality)
        assertTrue(result.moves.single().comment.contains("afoga"))
    }


    @Test fun `classificacao da revisao usa simbolos e faixas`() {
        val start = Position.START
        val e4 = Move.parseUci("e2e4")
        val before = listOf(engLine("e2e4", 40), engLine("d2d4", 25))
        assertEquals(
            ReviewQuality.BEST,
            CoachReviewer.classifyReview(true, 0, before, start, e4, Side.WHITE, 40),
        )
        assertEquals(
            ReviewQuality.GREAT,
            CoachReviewer.classifyReview(
                true, 0, listOf(engLine("e2e4", 500), engLine("d2d4", 100)),
                start, e4, Side.WHITE, 400,
            ),
        )
        assertEquals(
            ReviewQuality.EXCELLENT,
            CoachReviewer.classifyReview(false, 20, before, start, e4, Side.WHITE, 20),
        )
        assertEquals(
            ReviewQuality.GOOD,
            CoachReviewer.classifyReview(false, 30, before, start, e4, Side.WHITE, 10),
        )
        assertEquals(
            ReviewQuality.INACCURACY,
            CoachReviewer.classifyReview(false, 50, before, start, e4, Side.WHITE, 0),
        )
        assertEquals(
            ReviewQuality.MISTAKE,
            CoachReviewer.classifyReview(false, 100, before, start, e4, Side.WHITE, -60),
        )
        assertEquals(
            ReviewQuality.BLUNDER,
            CoachReviewer.classifyReview(false, 250, before, start, e4, Side.WHITE, -210),
        )
        assertEquals("!!", ReviewQuality.BRILLIANT.symbol)
        assertEquals("??", ReviewQuality.BLUNDER.symbol)
        assertEquals("?!", ReviewQuality.INACCURACY.symbol)
        assertEquals("?", ReviewQuality.MISTAKE.symbol)
    }

    @Test fun `detecta sacrificio e classifica como brilhante quando vence`() {
        // Cavalo branco em f3 salta para g5, onde o peão preto de f6 captura.
        val pos = Position.fromFen("4k3/8/5p2/8/8/5N2/8/4K3 w - - 0 1")
        val ng5 = Move.parseUci("f3g5")
        assertTrue(CoachReviewer.losesMaterialBySacrifice(pos, ng5, Side.WHITE))
        assertEquals(
            ReviewQuality.BRILLIANT,
            CoachReviewer.classifyReview(
                playedBest = true,
                lossCp = 0,
                beforeLines = listOf(engLine("f3g5", 300)),
                beforePos = pos,
                played = ng5,
                mover = Side.WHITE,
                afterEvalForMover = 300,
            ),
        )
    }

    @Test fun `analisa a partida inteira e devolve precisao e comentarios`() {
        val e4 = Move.parseUci("e2e4")
        val e5 = Move.parseUci("e7e5")
        val startFen = Position.START.toFen()
        val afterE4 = Position.START.play(e4).toFen()
        val afterE5 = Position.START.play(e4).play(e5).toFen()
        val answers = mapOf(
            startFen to listOf(engLine("e2e4", 40), engLine("d2d4", 25)),
            afterE4 to listOf(engLine("e7e5", -40), engLine("c7c5", -45)),
            afterE5 to listOf(engLine("g1f3", 20), engLine("d2d4", 15)),
        )
        val progress = mutableListOf<Int>()
        val result = runBlocking {
            CoachReviewer.analyze(
                startFen = startFen,
                moves = listOf(e4, e5),
                playerSide = Side.WHITE,
                analyze = { fen, _ -> answers[fen].orEmpty() },
                onProgress = { moves, _, _ -> progress += moves.size },
            )
        }
        assertEquals(2, result.moves.size)
        assertEquals(listOf(1, 2), progress)
        assertEquals(ReviewQuality.BEST, result.moves[0].quality)
        assertEquals(ReviewQuality.BEST, result.moves[1].quality)
        assertTrue(result.moves[0].isPlayer)
        assertFalse(result.moves[1].isPlayer)
        assertEquals("e4", result.moves[0].san)
        assertEquals("e5", result.moves[1].san)
        assertEquals(100, result.accuracy)
        assertTrue(result.moves[0].comment.contains("Melhor lance"))
    }

    @Test fun `sem motor a revisao nao quebra e mantem os lances`() {
        val e4 = Move.parseUci("e2e4")
        val result = runBlocking {
            CoachReviewer.analyze(
                startFen = Position.START.toFen(),
                moves = listOf(e4),
                playerSide = Side.WHITE,
                analyze = { _, _ -> emptyList() },
            )
        }
        assertEquals(1, result.moves.size)
        assertEquals("e4", result.moves[0].san)
        assertNull(result.moves[0].quality)
        assertNull(result.accuracy)
        assertTrue(result.moves[0].comment.contains("Sem análise"))
    }
}
