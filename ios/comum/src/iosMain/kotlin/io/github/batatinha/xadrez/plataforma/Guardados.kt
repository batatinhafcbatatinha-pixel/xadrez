package io.github.batatinha.xadrez.plataforma

import platform.Foundation.NSUserDefaults

/** Preferências no iPhone, com os mesmos nomes do SharedPreferences que o Prefs usa. */
class Guardados {
    private val d = NSUserDefaults.standardUserDefaults

    fun getBoolean(chave: String, padrao: Boolean): Boolean =
        if (d.objectForKey(chave) == null) padrao else d.boolForKey(chave)

    fun getInt(chave: String, padrao: Int): Int =
        if (d.objectForKey(chave) == null) padrao else d.integerForKey(chave).toInt()

    fun getString(chave: String, padrao: String?): String? = d.stringForKey(chave) ?: padrao

    fun getStringSet(chave: String, padrao: Set<String>?): Set<String>? =
        d.arrayForKey(chave)?.filterIsInstance<String>()?.toSet() ?: padrao

    fun edit() = Editor()

    inner class Editor {
        fun putBoolean(chave: String, valor: Boolean): Editor { d.setBool(valor, forKey = chave); return this }
        fun putInt(chave: String, valor: Int): Editor { d.setInteger(valor.toLong(), forKey = chave); return this }
        fun putString(chave: String, valor: String?): Editor { d.setObject(valor, forKey = chave); return this }
        fun putStringSet(chave: String, valor: Set<String>?): Editor { d.setObject(valor?.toList(), forKey = chave); return this }

        /** O iOS grava sozinho; existe para o código comum ser o mesmo. */
        fun apply() = Unit
    }
}
