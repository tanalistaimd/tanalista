package br.ufrn.tanalista.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNode
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import br.ufrn.tanalista.data.RepositorioListasEmMemoria
import br.ufrn.tanalista.domain.DadosItem
import br.ufrn.tanalista.domain.model.ListaComProgresso
import br.ufrn.tanalista.domain.model.ListaCompra
import br.ufrn.tanalista.domain.model.ProgressoCompra
import br.ufrn.tanalista.presentation.lista.ListaFormScreen
import br.ufrn.tanalista.presentation.mercado.MercadoDestino
import br.ufrn.tanalista.presentation.mercado.MercadoViewModel
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Exercita o que aparece nas telas e as ações disponíveis para quem usa o app.
 *
 * Os formulários usam estados controlados para isolar a interface. No Modo Mercado,
 * o teste usa o ViewModel e um repositório em memória para conferir o total real.
 */
@OptIn(ExperimentalTestApi::class)
class TelasUiTest {
    private val lista = ListaCompra(1, "Compras do mês")

    @Test
    fun telaInicialSemListasMostraEstadoVazio() =
        runComposeUiTest {
            setContent { telaListas(listas = emptyList()) }

            onNodeWithText("Nenhuma lista criada ainda.").assertIsDisplayed()
        }

    @Test
    fun formularioComNomeVazioBloqueiaCriacao() =
        runComposeUiTest {
            setContent {
                telaListas(
                    listas = emptyList(),
                    erro = "O nome da lista é obrigatório.",
                )
            }

            onNodeWithText("O nome da lista é obrigatório.").assertIsDisplayed()
            onNodeWithText("Criar lista").assertIsNotEnabled()
        }

    @Test
    fun formularioPermiteCriarEExibirListaValida() =
        runComposeUiTest {
            setContent {
                var nome by remember { mutableStateOf("") }
                var listas by remember { mutableStateOf(emptyList<ListaComProgresso>()) }

                // A tela recebe dados e callbacks; o estado controlado permite
                // testar a digitação e a resposta visual sem depender do banco.
                ListaFormScreen(
                    listas = listas,
                    nome = nome,
                    erro = null,
                    mensagemSucesso = null,
                    onNomeChange = { nome = it },
                    onCriar = {
                        if (nome.isNotBlank()) {
                            listas = listOf(ListaComProgresso(ListaCompra(1, nome), ProgressoCompra(0, 0)))
                            nome = ""
                        }
                    },
                    onAbrirLista = {},
                    onEditarLista = {},
                    onExcluirLista = {},
                )
            }

            onNode(hasSetTextAction()).performTextInput("Compras do mês")
            onNodeWithText("Criar lista").performClick()
            onNodeWithText("Compras do mês").assertIsDisplayed()
        }

    @Test
    fun clicarNaListaSolicitaAberturaDaListaCorreta() =
        runComposeUiTest {
            var listaAberta: Int? = null
            setContent {
                telaListas(
                    listas = listOf(ListaComProgresso(lista, ProgressoCompra(0, 0))),
                    onAbrirLista = { listaAberta = it.id },
                )
            }

            onNodeWithText("Compras do mês").performClick()
            runOnIdle { assertEquals(1, listaAberta) }
        }

    @Test
    fun estadoDeErroPermiteTentarNovamente() =
        runComposeUiTest {
            var tentou = false
            setContent {
                ConteudoPorEstado<String>(
                    estado = EstadoTela.Erro("Não foi possível carregar os dados."),
                    onTentarDeNovo = { tentou = true },
                ) { conteudo ->
                    Text(conteudo)
                }
            }

            onNodeWithText("Não foi possível carregar os dados.").assertIsDisplayed()
            onNodeWithText("Tentar de novo").performClick()
            runOnIdle { assertTrue(tentou) }
        }

    @Test
    fun modoMercadoAtualizaTotalEDesmarcarZeraCarrinho() =
        runComposeUiTest {
            val repositorio = RepositorioListasEmMemoria()
            runBlocking {
                repositorio.criarLista("Compras do mês")
                repositorio.adicionarItem(1, DadosItem(nome = "Arroz"))
            }
            val viewModel = MercadoViewModel(listaId = 1, repositorio = repositorio)
            setContent { MercadoDestino(viewModel = viewModel, onVoltar = {}) }

            // O estado é publicado por StateFlow. Esperar a tela evita fazer a
            // verificação enquanto o ViewModel ainda carrega os dados iniciais.
            waitUntil(10_000) {
                onAllNodesWithText("Total do carrinho · R$ 0,00").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithContentDescription("Marcar como comprado · Arroz").performClick()

            val campos = onAllNodes(hasSetTextAction())
            campos[0].performTextInput("7,50")
            campos[1].performTextReplacement("2")
            onNodeWithText("Marcar comprado").performClick()

            waitUntil(10_000) {
                onAllNodesWithText("Total do carrinho · R$ 15,00").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Total do carrinho · R$ 15,00").assertIsDisplayed()

            onNodeWithText("Desmarcar compra").performClick()
            waitUntil(10_000) {
                onAllNodesWithText("Total do carrinho · R$ 0,00").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Total do carrinho · R$ 0,00").assertIsDisplayed()
        }

    @Composable
    private fun telaListas(
        listas: List<ListaComProgresso>,
        erro: String? = null,
        onAbrirLista: (ListaCompra) -> Unit = {},
    ) {
        ListaFormScreen(
            listas = listas,
            nome = "",
            erro = erro,
            mensagemSucesso = null,
            onNomeChange = {},
            onCriar = {},
            onAbrirLista = onAbrirLista,
            onEditarLista = {},
            onExcluirLista = {},
        )
    }
}
