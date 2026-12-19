package io.github.batatinha.xadrez.rules

/** Notação em português: C cavalo, B bispo, T torre, D dama, R rei. */
fun String.toPortugueseSan(): String = map {
    when (it) { 'N' -> 'C'; 'R' -> 'T'; 'Q' -> 'D'; 'K' -> 'R'; else -> it }
}.joinToString("")

/** Notação algébrica curta (SAN) de um lance legal nesta posição. */
fun Position.san(move: Move): String {
    val sb = StringBuilder()
    val castle = castleInfo(move)
    when {
        move.drop != null -> {
            if (move.drop != PieceType.PAWN) sb.append(move.drop.fenChar.uppercaseChar())
            sb.append('@').append(move.to.name)
        }
        castle != null -> sb.append(if (castle.rook.file > castle.king.file) "O-O" else "O-O-O")
        else -> {
            val piece = pieceAt(move.from) ?: throw IllegalArgumentException("Sem peça em ${move.from}")
            val capture = isCapture(move)
            if (piece.type == PieceType.PAWN) {
                if (capture) sb.append('a' + move.from.file).append('x')
                sb.append(move.to.name)
                move.promotion?.let { sb.append('=').append(it.fenChar.uppercaseChar()) }
            } else {
                sb.append(piece.type.fenChar.uppercaseChar())
                val rivals = legalMoves().filter {
                    it.drop == null && it.to == move.to && it.from != move.from && pieceAt(it.from) == piece && castleInfo(it) == null
                }
                if (rivals.isNotEmpty()) {
                    val sameFile = rivals.any { it.from.file == move.from.file }
                    val sameRank = rivals.any { it.from.rank == move.from.rank }
                    when {
                        !sameFile -> sb.append('a' + move.from.file)
                        !sameRank -> sb.append('1' + move.from.rank)
                        else -> sb.append(move.from.name)
                    }
                }
                if (capture) sb.append('x')
                sb.append(move.to.name)
            }
        }
    }
    val next = play(move)
    if (next.isInCheck()) sb.append(if (next.legalMoves().isEmpty()) '#' else '+')
    return sb.toString()
}
