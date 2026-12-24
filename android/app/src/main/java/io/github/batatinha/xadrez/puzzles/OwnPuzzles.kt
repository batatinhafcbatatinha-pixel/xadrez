package io.github.batatinha.xadrez.puzzles

import java.io.File

/** Puzzles tirados dos erros do próprio jogador. Ficam guardados até serem resolvidos de primeira. */
class OwnPuzzles(private val file: File) {
    private val items: MutableList<Puzzle> by lazy {
        if (!file.exists()) mutableListOf()
        else file.readLines().mapNotNull { Puzzle.decode(it) }.toMutableList()
    }

    @Synchronized
    fun all(): List<Puzzle> = items.toList()

    @Synchronized
    fun add(p: Puzzle) {
        if (items.any { it.id == p.id }) return
        items += p
        while (items.size > MAX) items.removeAt(0)
        save()
    }

    @Synchronized
    fun remove(id: String) {
        if (items.removeAll { it.id == id }) save()
    }

    private fun save() {
        val tmp = File(file.path + ".tmp")
        tmp.writeText(items.joinToString("\n") { it.encode() })
        // renomear por cima: se o app morrer no meio, o arquivo antigo continua inteiro
        if (!tmp.renameTo(file)) { tmp.copyTo(file, overwrite = true); tmp.delete() }
    }

    private companion object {
        const val MAX = 300
    }
}
