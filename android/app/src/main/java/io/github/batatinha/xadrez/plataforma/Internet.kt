package io.github.batatinha.xadrez.plataforma

import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Só a atualização do app usa a internet. A versão do iPhone tem os mesmos nomes.

const val TIPO_DE_INSTALADOR = "apk"

fun versaoDoApp(contexto: Contexto): String =
    contexto.packageManager.getPackageInfo(contexto.packageName, 0).versionName.orEmpty()

private fun abrir(endereco: String): HttpURLConnection {
    val c = URL(endereco).openConnection() as HttpURLConnection
    c.connectTimeout = 15_000
    c.readTimeout = 30_000
    if (c.responseCode != HttpURLConnection.HTTP_OK) {
        val codigo = c.responseCode
        c.disconnect()
        throw IOException("HTTP $codigo")
    }
    return c
}

suspend fun lerDaInternet(endereco: String): String = withContext(Dispatchers.IO) {
    val c = abrir(endereco)
    try {
        c.inputStream.bufferedReader().readText()
    } finally {
        c.disconnect()
    }
}

/** Baixa o APK e abre a tela de instalação do Android, que confere a assinatura antes de trocar o app. */
suspend fun instalarAtualizacao(contexto: Contexto, versao: String, endereco: String, aoBaixar: (Int) -> Unit) {
    val pasta = File(contexto.cacheDir, "atualizacao").apply { mkdirs() }
    val apk = File(pasta, "xadrez-$versao.apk")
    // já baixado: a pessoa voltou da tela de instalação ou da permissão
    if (!apk.exists()) withContext(Dispatchers.IO) {
        pasta.listFiles()?.forEach { it.delete() }
        val parte = File(pasta, "baixando")
        val c = abrir(endereco)
        try {
            val total = c.contentLengthLong
            var lidos = 0L
            c.inputStream.use { entrada ->
                parte.outputStream().use { saida ->
                    val pedaco = ByteArray(1 shl 16)
                    var mostrado = 0
                    while (true) {
                        val n = entrada.read(pedaco)
                        if (n < 0) break
                        saida.write(pedaco, 0, n)
                        lidos += n
                        val porcento = if (total > 0) (lidos * 100 / total).toInt() else 0
                        if (porcento != mostrado) {
                            mostrado = porcento
                            withContext(Dispatchers.Main) { aoBaixar(porcento) }
                        }
                    }
                }
            }
            if (total > 0 && lidos != total) throw IOException("download incompleto")
        } finally {
            c.disconnect()
        }
        if (!parte.renameTo(apk)) throw IOException("não consegui guardar o APK")
    }
    val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.atualizacao", apk)
    contexto.startActivity(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
