package br.ufrn.tanalista.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.viewModelScope
import br.ufrn.tanalista.data.RepositorioListasEmMemoria
import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import br.ufrn.tanalista.domain.RepositorioListas
import br.ufrn.tanalista.presentation.lista.ListasDestino
import br.ufrn.tanalista.presentation.lista.ListasViewModel
import kotlinx.coroutines.cancel
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class FalhasInterfaceTest {
    @Test
    fun semConexaoExibeMensagemERecuperaPelaInterface() =
        verificarFalha(MotivoFalha.SEM_CONEXAO, "Sem conexão. Confira a rede e tente de novo.")

    @Test
    fun respostaInvalidaExibeMensagemERecuperaPelaInterface() =
        verificarFalha(MotivoFalha.RESPOSTA_INVALIDA, "O servidor retornou uma resposta inválida.")

    @Test
    fun servidorIndisponivelExibeMensagemERecuperaPelaInterface() =
        verificarFalha(
            MotivoFalha.SERVIDOR_INDISPONIVEL,
            "O servidor está indisponível. Tente de novo mais tarde.",
        )

    private fun verificarFalha(
        motivo: MotivoFalha,
        mensagem: String,
    ) = runComposeUiTest {
        val repositorio = RepositorioComErroDeCarga(motivo)
        val viewModel = ListasViewModel(repositorio)
        try {
            setContent {
                ComLifecycleDeTeste {
                    ListasDestino(viewModel, onAbrirLista = {}, onAbrirMercado = {})
                }
            }
            waitUntil(timeoutMillis = 10_000) {
                onAllNodes(hasText(mensagem)).fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText(mensagem).assertIsDisplayed()
            runOnIdle { repositorio.falhar = false }
            onNodeWithText("Tentar de novo").performClick()
            waitUntil(timeoutMillis = 10_000) {
                onAllNodes(hasText("Nenhuma lista criada ainda.")).fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Nenhuma lista criada ainda.").assertIsDisplayed()
            onNodeWithText(mensagem).assertDoesNotExist()
        } finally {
            runOnIdle { viewModel.viewModelScope.cancel() }
        }
    }
}

private class RepositorioComErroDeCarga(
    private val motivo: MotivoFalha,
) : RepositorioListas by RepositorioListasEmMemoria() {
    var falhar = true

    override suspend fun carregar() {
        if (falhar) throw FalhaRepositorio(motivo)
    }
}
