@file:OptIn(ExperimentalForeignApi::class)

package io.github.batatinha.xadrez.plataforma

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSBundle
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfFile
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fwrite
import platform.posix.memcpy
import platform.posix.rename

private fun lerBytes(caminho: String): ByteArray? {
    return NSData.dataWithContentsOfFile(caminho)?.emBytes()
}

internal fun NSData.emBytes(): ByteArray {
    val copia = ByteArray(length.toInt())
    if (copia.isNotEmpty()) copia.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return copia
}

/** Arquivo que vai dentro do app, por exemplo "font/nunito.ttf". */
internal fun recurso(nome: String): ByteArray =
    lerBytes("${NSBundle.mainBundle.resourcePath}/$nome") ?: error("Falta $nome no app")

/** Pasta dos dados da pessoa. Entra na cópia de segurança do iCloud. */
internal val pastaDeDados: String by lazy {
    NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
}

/** O pedaço de java.io.File que o app usa, com os mesmos nomes. */
class Arquivo(val path: String) {
    fun exists(): Boolean = NSFileManager.defaultManager.fileExistsAtPath(path)

    fun readText(): String = lerBytes(path)?.decodeToString() ?: error("Não consegui ler $path")

    fun readLines(): List<String> = readText().lines().dropLastWhile { it.isEmpty() }

    fun writeText(texto: String) = gravar(texto, "wb")

    fun appendText(texto: String) = gravar(texto, "ab")

    fun renameTo(destino: Arquivo): Boolean = rename(path, destino.path) == 0

    fun copyTo(destino: Arquivo, overwrite: Boolean = false): Arquivo {
        check(overwrite || !destino.exists()) { "Já existe ${destino.path}" }
        destino.writeText(readText())
        return destino
    }

    fun delete(): Boolean = NSFileManager.defaultManager.removeItemAtPath(path, error = null)

    private fun gravar(texto: String, modo: String) {
        val f = fopen(path, modo) ?: error("Não consegui abrir $path")
        try {
            val bytes = texto.encodeToByteArray()
            if (bytes.isEmpty()) return
            val gravados = bytes.usePinned { fwrite(it.addressOf(0), 1.convert(), bytes.size.convert(), f) }
            check(gravados.toLong() == bytes.size.toLong()) { "Não consegui gravar $path" }
        } finally {
            fclose(f)
        }
    }
}
