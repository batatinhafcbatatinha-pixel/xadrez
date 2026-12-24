package io.github.batatinha.xadrez.plataforma

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.Foundation.NSURLSession
import platform.Foundation.dataTaskWithURL
import platform.UIKit.UIApplication
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// Só a atualização do app usa a internet. A versão do Android tem os mesmos nomes.

const val TIPO_DE_INSTALADOR = "ipa"

@Suppress("UNUSED_PARAMETER")
fun versaoDoApp(contexto: Contexto): String =
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""

suspend fun lerDaInternet(endereco: String): String = suspendCancellableCoroutine { espera ->
    val pedido = NSURLSession.sharedSession.dataTaskWithURL(NSURL(string = endereco)) { dados, _, erro ->
        if (dados != null) espera.resume(dados.emBytes().decodeToString())
        else espera.resumeWithException(IllegalStateException(erro?.localizedDescription ?: "sem resposta"))
    }
    espera.invokeOnCancellation { pedido.cancel() }
    pedido.resume()
}

private suspend fun abrirEndereco(endereco: String): Boolean = suspendCancellableCoroutine { espera ->
    UIApplication.sharedApplication.openURL(NSURL(string = endereco), emptyMap<Any?, Any>()) { abriu -> espera.resume(abriu) }
}

/** O iPhone não deixa um app instalar outro: quem instala é o SideStore ou o AltStore. Sem eles, abre o download no Safari. */
@Suppress("UNUSED_PARAMETER")
suspend fun instalarAtualizacao(contexto: Contexto, versao: String, endereco: String, aoBaixar: (Int) -> Unit) {
    val abriu = abrirEndereco("sidestore://install?url=$endereco") ||
        abrirEndereco("altstore://install?url=$endereco") ||
        abrirEndereco(endereco)
    check(abriu) { "não consegui abrir $endereco" }
}
