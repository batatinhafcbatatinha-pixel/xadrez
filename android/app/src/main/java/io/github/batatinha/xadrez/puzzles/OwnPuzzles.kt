package io.github.batatinha.xadrez.puzzles

import io.github.batatinha.xadrez.plataforma.Arquivo
import io.github.batatinha.xadrez.plataforma.Trava

/** Puzzles tirados dos erros do próprio jogador. Ficam guardados até serem resolvidos de primeira. */
class OwnPuzzles(private val file: Arquivo) {
    private val items: MutableList<Puzzle> by lazy {
        if (!file.exists()) mutableListOf()
        else file.readLines().mapNotNull { Puzzle.decode(it) }.toMutableList()
    }

    private val trava = Trava()

    fun all(): List<Puzzle> = trava.usar { items.toList() }

    fun add(p: Puzzle) = trava.usar {
        if (items.none { it.id == p.id }) {
            items += p
            while (items.size > MAX) items.removeAt(0)
            save()
        }
    }

    fun remove(id: String) = trava.usar {
        if (items.removeAll { it.id == id }) save()
    }

    private fun save() {
        val tmp = Arquivo(file.path + ".tmp")
        tmp.writeText(items.joinToString("\n") { it.encode() })
        // renomear por cima: se o app morrer no meio, o arquivo antigo continua inteiro
        if (!tmp.renameTo(file)) { tmp.copyTo(file, overwrite = true); tmp.delete() }
    }

    private companion object {
        const val MAX = 300
    }
}
