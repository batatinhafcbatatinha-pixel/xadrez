package io.github.batatinha.xadrez.atualizacao

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.batatinha.xadrez.i18n.tr
import io.github.batatinha.xadrez.plataforma.Contexto
import io.github.batatinha.xadrez.plataforma.TIPO_DE_INSTALADOR
import io.github.batatinha.xadrez.plataforma.contextoAtual
import io.github.batatinha.xadrez.plataforma.instalarAtualizacao
import io.github.batatinha.xadrez.plataforma.lerDaInternet
import io.github.batatinha.xadrez.plataforma.versaoDoApp
import io.github.batatinha.xadrez.ui.theme.Cores
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private const val REPOSITORIO = "batatinhafcbatatinha-pixel/xadrez"

/** A versão do último release, se ele tiver o instalador deste aparelho. */
internal fun versaoPublicada(release: String, tipo: String): String? {
    val versao = Regex(""""tag_name"\s*:\s*"v(\d+(?:\.\d+)*)"""").find(release)?.groupValues?.get(1) ?: return null
    return versao.takeIf { enderecoDoInstalador(it, tipo) in release }
}

internal fun enderecoDoInstalador(versao: String, tipo: String) =
    "https://github.com/$REPOSITORIO/releases/download/v$versao/xadrez-$versao.$tipo"

/** Compara número por número: 0.10.0 é mais nova que 0.9.1. */
internal fun maisNova(nova: String, atual: String): Boolean {
    val a = nova.split('.').map { it.toIntOrNull() ?: 0 }
    val b = atual.split('.').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(a.size, b.size)) {
        val diferenca = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
        if (diferenca != 0) return diferenca > 0
    }
    return false
}

/** Só usa a internet quando a pessoa toca no botão. Vive com o app: fechar a janela não interrompe o download. */
internal object Atualizacao {
    sealed interface Estado {
        data object Parada : Estado
        data object Procurando : Estado
        data object EmDia : Estado
        data class Disponivel(val versao: String) : Estado
        data class Baixando(val porcento: Int) : Estado
        data object Falhou : Estado
    }

    var estado by mutableStateOf<Estado>(Estado.Parada)
        private set
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun tocar(contexto: Contexto) {
        when (val agora = estado) {
            Estado.Procurando, is Estado.Baixando -> Unit
            is Estado.Disponivel -> tentar(Estado.Baixando(0)) {
                instalarAtualizacao(contexto, agora.versao, enderecoDoInstalador(agora.versao, TIPO_DE_INSTALADOR)) {
                    if (estado != Estado.Baixando(it)) estado = Estado.Baixando(it)
                }
                // quem desistir na tela de instalação pode tocar de novo
                agora
            }
            else -> tentar(Estado.Procurando) {
                val publicada = versaoPublicada(lerDaInternet("https://api.github.com/repos/$REPOSITORIO/releases/latest"), TIPO_DE_INSTALADOR)
                when {
                    publicada == null -> Estado.Falhou
                    maisNova(publicada, versaoDoApp(contexto)) -> Estado.Disponivel(publicada)
                    else -> Estado.EmDia
                }
            }
        }
    }

    private fun tentar(durante: Estado, bloco: suspend () -> Estado) {
        estado = durante
        escopo.launch {
            estado = try {
                bloco()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Estado.Falhou
            }
        }
    }
}

/** Linha das configurações: a versão instalada e o que dá para fazer agora. */
@Composable
internal fun LinhaDaAtualizacao() {
    val contexto = contextoAtual()
    val (texto, cor) = when (val e = Atualizacao.estado) {
        Atualizacao.Estado.Parada -> tr("Procurar atualização") to Cores.Azul
        Atualizacao.Estado.Procurando -> tr("Procurando…") to Cores.TextoSuave
        Atualizacao.Estado.EmDia -> tr("Já é a mais nova") to Cores.Verde
        is Atualizacao.Estado.Disponivel -> tr("Atualizar para %s", e.versao) to Cores.Verde
        is Atualizacao.Estado.Baixando -> tr("Baixando %s%%", e.porcento) to Cores.TextoSuave
        Atualizacao.Estado.Falhou -> tr("Sem resposta. Tentar de novo") to Cores.Vermelho
    }
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button) { Atualizacao.tocar(contexto) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(tr("Versão %s", versaoDoApp(contexto)), Modifier.weight(1f), color = Cores.Texto, style = MaterialTheme.typography.bodyMedium)
        Text(texto, color = cor, style = MaterialTheme.typography.labelLarge)
    }
}
