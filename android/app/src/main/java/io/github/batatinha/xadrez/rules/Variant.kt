package io.github.batatinha.xadrez.rules

import io.github.batatinha.xadrez.i18n.tr
import kotlin.random.Random

enum class CastlingMode { NONE, STANDARD, CHESS960 }

/** Regras de uma variante. Tudo que muda em relação ao xadrez normal fica aqui. */
data class Variant(
    val id: String,
    private val namePt: String,
    /** Uma linha para a lista. */
    private val taglinePt: String,
    /** Como se joga, em poucas frases. */
    private val rulesPt: String,
    val files: Int = 8,
    val ranks: Int = 8,
    val startFen: String = STANDARD_FEN,
    /** Nome no Fairy-Stockfish (UCI_Variant); null = Stockfish oficial. */
    val engineVariant: String? = null,
    val doubleStep: Boolean = true,
    val castling: CastlingMode = CastlingMode.STANDARD,
    val promotions: List<PieceType> = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
    /** Xeques para vencer (0 = desligado). */
    val checksToWin: Int = 0,
    /** Rei no centro vence. */
    val hill: Boolean = false,
    /** Peças capturadas vão para o bolso e podem ser colocadas no tabuleiro. */
    val drops: Boolean = false,
    /** Toda captura explode as peças em volta. */
    val atomic: Boolean = false,
    /** Captura obrigatória; vence quem perder todas as peças. */
    val antichess: Boolean = false,
    /** Posição inicial sorteada (Chess960). */
    val randomStart: Boolean = false,
    /** Horda: brancas só com peões (sem rei); peões da 1ª fileira também andam duas. */
    val horde: Boolean = false,
    /** Corrida de reis: xeque proibido; vence quem chega com o rei na última fileira. */
    val racingKings: Boolean = false,
) {
    val name: String get() = tr(namePt)
    val tagline: String get() = tr(taglinePt)
    val rules: String get() = tr(rulesPt)

    fun startPosition(rng: Random = Random.Default): Position =
        Position.fromFen(if (randomStart) Variants.random960Fen(rng) else startFen, this)

    fun inBounds(file: Int, rank: Int) = file in 0 until files && rank in 0 until ranks

    /** Board squares of this variant, from a1 on (computed once, not on every call). */
    val squares: List<Square> = (0 until ranks).flatMap { r -> (0 until files).map { f -> Square.of(f, r) } }

    override fun toString() = id
}

const val STANDARD_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

object Variants {
    val STANDARD = Variant(
        "padrao", "Xadrez", "O clássico", "As regras de sempre.",
    )
    val CHESS960 = Variant(
        "960", "Chess960", "Peças de trás embaralhadas",
        "As peças da última fileira começam em ordem sorteada (igual para os dois lados). Esqueça a teoria de aberturas. " +
            "Para rocar, toque no rei e depois na torre.",
        engineVariant = "chess", castling = CastlingMode.CHESS960, randomStart = true,
    )
    val THREE_CHECK = Variant(
        "3check", "Três xeques", "Dê 3 xeques e vença",
        "Xadrez normal, mas quem der três xeques primeiro vence na hora. Xeque-mate também vale.",
        startFen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 3+3 0 1",
        engineVariant = "3check", checksToWin = 3,
    )
    val KING_OF_THE_HILL = Variant(
        "koth", "Rei da colina", "Leve o rei ao centro",
        "Vence quem levar o próprio rei a uma das quatro casas centrais (d4, e4, d5, e5). Xeque-mate também vale.",
        engineVariant = "kingofthehill", hill = true,
    )
    val CRAZYHOUSE = Variant(
        "crazyhouse", "Crazyhouse", "Peças capturadas voltam pro seu lado",
        "Toda peça que você captura vai para o seu bolso. Na sua vez, em vez de mover, você pode colocar uma peça do bolso em qualquer casa vazia. " +
            "Peões não podem ser colocados na primeira nem na última fileira.",
        startFen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR[] w KQkq - 0 1",
        engineVariant = "crazyhouse", drops = true,
    )
    val ATOMIC = Variant(
        "atomic", "Atômico", "Toda captura explode",
        "Capturar explode a casa: somem a peça capturada, a que capturou e todas as peças em volta, menos peões. " +
            "Exploda o rei adversário para vencer. O rei não pode capturar.",
        engineVariant = "atomic", atomic = true,
    )
    val ANTICHESS = Variant(
        "antichess", "Antixadrez", "Perca todas as peças",
        "Capturar é obrigatório. O rei é uma peça comum, sem xeque. Vence quem ficar sem peças ou sem lances.",
        startFen = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w - - 0 1",
        engineVariant = "antichess", castling = CastlingMode.NONE, antichess = true,
        promotions = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT, PieceType.KING),
    )
    val MINICHESS = Variant(
        "gardner", "Minichess", "Tabuleiro 5x5",
        "Xadrez completo num tabuleiro 5x5 (Gardner). Peões andam uma casa só e não há roque.",
        files = 5, ranks = 5, startFen = "rnbqk/ppppp/5/PPPPP/RNBQK w - - 0 1",
        engineVariant = "gardner", doubleStep = false, castling = CastlingMode.NONE,
    )
    val LOS_ALAMOS = Variant(
        "losalamos", "Los Alamos", "6x6, sem bispos",
        "Tabuleiro 6x6 sem bispos, como no primeiro jogo de xadrez de computador (1956). Peões andam uma casa, sem roque nem en passant.",
        files = 6, ranks = 6, startFen = "rnqknr/pppppp/6/6/PPPPPP/RNQKNR w - - 0 1",
        engineVariant = "losalamos", doubleStep = false, castling = CastlingMode.NONE,
        promotions = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.KNIGHT),
    )
    val TINY = Variant(
        "tiny", "Tinychess", "Só 4x5 casas",
        "Microchess: tabuleiro 4x5 com rei, torre, bispo, cavalo e um peão de cada lado. Rápido e tático.",
        files = 4, ranks = 5, startFen = "knbr/p3/4/3P/RBNK w - - 0 1",
        engineVariant = "tinychess", doubleStep = false, castling = CastlingMode.NONE,
    )

    val HORDE = Variant(
        "horde", "Horda", "36 peões contra um exército",
        "As brancas têm só peões (36!) e nenhum rei; as pretas, o exército normal. Brancas vencem dando xeque-mate; " +
            "pretas vencem capturando todos os peões. Peões na primeira fileira também podem andar duas casas.",
        startFen = "rnbqkbnr/pppppppp/8/1PP2PP1/PPPPPPPP/PPPPPPPP/PPPPPPPP/PPPPPPPP w kq - 0 1",
        engineVariant = "horde", horde = true,
    )
    val RACING_KINGS = Variant(
        "racingkings", "Corrida de reis", "Primeiro rei na última fileira vence",
        "Sem peões e sem xeque: nenhum lance pode dar xeque. Vence quem levar o rei à 8ª fileira primeiro. " +
            "Se as brancas chegarem e as pretas puderem chegar no lance seguinte, é empate.",
        startFen = "8/8/8/8/8/8/krbnNBRK/qrbnNBRQ w - - 0 1",
        engineVariant = "racingkings", castling = CastlingMode.NONE, racingKings = true,
    )

    /** Variantes da tela "Modos malucos", na ordem de exibição. */
    val crazy = listOf(CHESS960, THREE_CHECK, KING_OF_THE_HILL, CRAZYHOUSE, ATOMIC, ANTICHESS, HORDE, RACING_KINGS, MINICHESS, LOS_ALAMOS, TINY)
    val all = listOf(STANDARD) + crazy

    fun byId(id: String) = all.firstOrNull { it.id == id } ?: STANDARD

    /** Posição inicial sorteada do Chess960 (bispos em cores opostas, rei entre as torres). */
    fun random960Fen(rng: Random = Random.Default): String {
        val row = CharArray(8)
        val free = (0..7).toMutableList()
        fun place(c: Char, sq: Int) { row[sq] = c; free.remove(sq) }
        place('b', listOf(0, 2, 4, 6).random(rng))
        place('b', listOf(1, 3, 5, 7).random(rng))
        place('q', free.random(rng))
        place('n', free.random(rng))
        place('n', free.random(rng))
        val (a, k, b) = free.sorted()
        place('r', a); place('k', k); place('r', b)
        val black = row.concatToString()
        return "$black/pppppppp/8/8/8/8/PPPPPPPP/${black.uppercase()} w KQkq - 0 1"
    }
}
