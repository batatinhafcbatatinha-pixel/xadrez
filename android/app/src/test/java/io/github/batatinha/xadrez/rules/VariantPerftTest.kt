package io.github.batatinha.xadrez.rules

import org.junit.Assert.assertEquals
import org.junit.Test

/** Contagens conferidas com o Fairy-Stockfish 14 ("go perft"). */
class VariantPerftTest {
    private fun perft(p: Position, depth: Int): Long {
        val moves = p.legalMoves()
        if (depth == 1) return moves.size.toLong()
        return moves.sumOf { perft(p.play(it), depth - 1) }
    }

    private fun check(v: Variant, fen: String, depth: Int, expected: Long) =
        assertEquals("${v.id} d$depth", expected, perft(Position.fromFen(fen, v), depth))

    @Test fun chess960() = check(Variants.CHESS960, "bqnbrkrn/pppppppp/8/8/8/8/PPPPPPPP/BQNBRKRN w GEge - 0 1", 4, 197094)
    @Test fun chess960Castling() = check(Variants.CHESS960, "1r2k1r1/8/8/8/8/8/8/R3K2R w HAgb - 0 1", 3, 15138)
    @Test fun threeCheck() = check(Variants.THREE_CHECK, Variants.THREE_CHECK.startFen, 4, 197281)
    @Test fun kingOfTheHill() = check(Variants.KING_OF_THE_HILL, STANDARD_FEN, 4, 197281)
    @Test fun crazyhouseStart() = check(Variants.CRAZYHOUSE, Variants.CRAZYHOUSE.startFen, 4, 197281)
    @Test fun crazyhouseDrops() = check(Variants.CRAZYHOUSE, "r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/2N2N2/PPPP1PPP/R1BQK2R[Pn] w KQkq - 4 5", 3, 200223)
    @Test fun atomicStart() = check(Variants.ATOMIC, STANDARD_FEN, 4, 197326)
    @Test fun atomicCaptures() = check(Variants.ATOMIC, "rnbqkb1r/pppp1ppp/5n2/4p3/4P3/5N2/PPPP1PPP/RNBQKB1R w KQkq - 2 3", 3, 20797)
    @Test fun antichess() = check(Variants.ANTICHESS, Variants.ANTICHESS.startFen, 4, 153299)
    @Test fun gardner() = check(Variants.MINICHESS, Variants.MINICHESS.startFen, 5, 52512)
    @Test fun losAlamos() = check(Variants.LOS_ALAMOS, Variants.LOS_ALAMOS.startFen, 4, 14332)
    @Test fun tiny() = check(Variants.TINY, Variants.TINY.startFen, 6, 549943)
}
