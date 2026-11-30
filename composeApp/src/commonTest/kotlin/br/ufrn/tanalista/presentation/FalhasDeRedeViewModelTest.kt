package br.ufrn.tanalista.presentation

import androidx.lifecycle.viewModelScope
import br.ufrn.tanalista.data.RepositorioListasEmMemoria
import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import br.ufrn.tanalista.domain.RepositorioListas
import br.ufrn.tanalista.presentation.lista.ConteudoListas
import br.ufrn.tanalista.presentation.lista.ListasViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class FalhasDeRedeViewModelTest {
    @Test
    fun `falhas de conexao JSON e HTTP 500 geram mensagens distintas e permitem retentar`() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val mensagens =
                mapOf(
                    MotivoFalha.SEM_CONEXAO to "Sem conexão. Confira a rede e tente de novo.",
                    MotivoFalha.RESPOSTA_INVALIDA to "O servidor retornou uma resposta inválida.",
                    MotivoFalha.SERVIDOR_INDISPONIVEL to "O servidor está indisponível. Tente de novo mais tarde.",
                )
            try {
                for ((motivo, mensagem) in mensagens) {
                    val repositorio = RepositorioComFalhaConfiguravel(RepositorioListasEmMemoria())
                    repositorio.falhaCarga = motivo
                    val viewModel = ListasViewModel(repositorio)
                    try {
                        assertIs<EstadoTela.Carregando>(viewModel.estado.value)
                        runCurrent()
                        assertEquals(mensagem, assertIs<EstadoTela.Erro>(viewModel.estado.value).mensagem)
                        repositorio.falhaCarga = null
                        viewModel.tentarDeNovo()
                        runCurrent()
                        assertIs<EstadoTela.Vazio<*>>(viewModel.estado.value)
                    } finally {
                        viewModel.viewModelScope.cancel()
                    }
                }
            } finally {
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `falha ao salvar preserva formulario e listas ate nova tentativa`() =
        runTest {
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            val memoria = RepositorioListasEmMemoria()
            memoria.criarLista("Casa")
            val repositorio = RepositorioComFalhaConfiguravel(memoria)
            val viewModel = ListasViewModel(repositorio)
            try {
                runCurrent()
                viewModel.alterarNome("Festa")
                repositorio.falhaEscrita = MotivoFalha.SEM_CONEXAO
                viewModel.criarLista()
                runCurrent()
                val falhou = assertIs<EstadoTela.Sucesso<ConteudoListas>>(viewModel.estado.value).conteudo
                assertEquals("Festa", falhou.nome)
                assertEquals(listOf("Casa"), falhou.listas.map { it.lista.nome })
                assertEquals("Sem conexão. Confira a rede e tente de novo.", falhou.aviso)
                assertNull(falhou.mensagemSucesso)
                repositorio.falhaEscrita = null
                viewModel.criarLista()
                runCurrent()
                val salvou = assertIs<EstadoTela.Sucesso<ConteudoListas>>(viewModel.estado.value).conteudo
                assertEquals("", salvou.nome)
                assertEquals(setOf("Casa", "Festa"), salvou.listas.map { it.lista.nome }.toSet())
                assertNull(salvou.aviso)
            } finally {
                viewModel.viewModelScope.cancel()
                Dispatchers.resetMain()
            }
        }
}

private class RepositorioComFalhaConfiguravel(
    private val memoria: RepositorioListas,
) : RepositorioListas by memoria {
    var falhaCarga: MotivoFalha? = null
    var falhaEscrita: MotivoFalha? = null

    override suspend fun carregar() {
        falhaCarga?.let { throw FalhaRepositorio(it) }
        memoria.carregar()
    }

    override suspend fun criarLista(nome: String) {
        falhaEscrita?.let { throw FalhaRepositorio(it) }
        memoria.criarLista(nome)
    }
}
