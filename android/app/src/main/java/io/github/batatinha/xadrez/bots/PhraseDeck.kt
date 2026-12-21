package io.github.batatinha.xadrez.bots

import kotlin.random.Random

/**
 * Embaralha as falas de cada evento e só repete depois de usar todas, como um baralho.
 * Ao reembaralhar, a última frase dita nunca vem primeiro.
 */
class PhraseDeck<E>(private val lines: Map<E, List<String>>, private val rng: Random = Random.Default) {
    private val remaining = mutableMapOf<E, MutableList<String>>()
    private val last = mutableMapOf<E, String>()

    fun draw(event: E): String? {
        val pool = remaining.getOrPut(event) { mutableListOf() }
        if (pool.isEmpty()) {
            val options = lines[event].orEmpty().distinct()
            if (options.isEmpty()) return null
            pool.addAll(options.shuffled(rng))
            if (pool.size > 1 && pool.last() == last[event]) pool.add(0, pool.removeAt(pool.lastIndex))
        }
        return pool.removeAt(pool.lastIndex).also { last[event] = it }
    }
}
