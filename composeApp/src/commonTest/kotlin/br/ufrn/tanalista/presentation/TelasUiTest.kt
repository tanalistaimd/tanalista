package br.ufrn.tanalista.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.ufrn.tanalista.App
import br.ufrn.tanalista.data.RepositorioListasEmMemoria
import br.ufrn.tanalista.domain.DadosItem
import br.ufrn.tanalista.presentation.mercado.MercadoDestino
import br.ufrn.tanalista.presentation.mercado.MercadoViewModel
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Confere as telas enquanto o app é usado.
 *
 * Os cenários de listas passam pelo App, pelo ListasViewModel e pelo NavHost.
 * O Modo Mercado usa um ViewModel com repositório em memória para conferir o total.
 */
@OptIn(ExperimentalTestApi::class)
class TelasUiTest {
    @Test
    fun telaInicialSemListasMostraEstadoVazio() =
        runComposeUiTest {
            setContent { App() }

            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Nenhuma lista criada ainda.").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Nenhuma lista criada ainda.").assertIsDisplayed()
        }

    @Test
    fun formularioComNomeVazioBloqueiaCriacao() =
        runComposeUiTest {
            setContent { App() }

            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Criar lista").fetchSemanticsNodes().isNotEmpty()
            }
            // O próprio ListasViewModel valida o formulário após a tentativa.
            onNodeWithText("Criar lista").performClick()
            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("O nome da lista é obrigatório.").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("O nome da lista é obrigatório.").assertIsDisplayed()
            onNodeWithText("Criar lista").assertIsNotEnabled()
        }

    @Test
    fun formularioPermiteCriarEExibirListaValida() =
        runComposeUiTest {
            setContent { App() }

            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Nova lista").fetchSemanticsNodes().isNotEmpty()
            }
            // Digitar e criar passa pela tela, pelo ViewModel e pelo repositório real em memória.
            onNode(hasSetTextAction()).performTextInput("Compras do mês")
            onNodeWithText("Criar lista").performClick()

            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Lista criada com sucesso.").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Compras do mês").assertIsDisplayed()
        }

    @Test
    fun clicarNaListaAbreOsDetalhesDaListaCorreta() =
        runComposeUiTest {
            // Evita que o encerramento do cenário desktop force o NavController
            // a destruir uma entrada de navegação ainda em INITIALIZED.
            val donoCicloDeVida =
                object : LifecycleOwner {
                    override val lifecycle =
                        LifecycleRegistry.createUnsafe(this).apply {
                            currentState = Lifecycle.State.RESUMED
                        }
                }
            setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides donoCicloDeVida) {
                    App()
                }
            }

            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Nova lista").fetchSemanticsNodes().isNotEmpty()
            }
            onNode(hasSetTextAction()).performTextInput("Lista Casa")
            onNodeWithText("Criar lista").performClick()
            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Lista Casa").fetchSemanticsNodes().isNotEmpty()
            }

            onNode(hasSetTextAction()).performTextInput("Lista Trabalho")
            onNodeWithText("Criar lista").performClick()
            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Lista Trabalho").fetchSemanticsNodes().isNotEmpty()
            }

            // O clique percorre o NavHost. Conferimos a tela que abriu,
            // não apenas o ID que um callback recebeu.
            onNodeWithText("Lista Trabalho").performClick()
            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Nenhum item adicionado ainda.").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Lista Trabalho").assertIsDisplayed()
            onNodeWithText("Itens").assertIsDisplayed()
            onNodeWithText("Lista Casa").assertDoesNotExist()
            onNodeWithText("Nova lista").assertDoesNotExist()

            // Avança as transições do NavHost antes de navegar e encerrar o teste.
            // Sem isso, o ambiente desktop pode destruir uma entrada ainda INITIALIZED.
            mainClock.advanceTimeBy(2_000)
            waitForIdle()
            onNodeWithContentDescription("Voltar para as listas").performClick()
            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Nova lista").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Lista Casa").assertIsDisplayed()
            onNodeWithText("Lista Trabalho").assertIsDisplayed()
            mainClock.advanceTimeBy(2_000)
            waitForIdle()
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
            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Total do carrinho · R$ 0,00").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithContentDescription("Marcar como comprado · Arroz").performClick()

            val campos = onAllNodes(hasSetTextAction())
            campos[0].performTextInput("7,50")
            campos[1].performTextReplacement("2")
            onNodeWithText("Marcar comprado").performClick()

            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Total do carrinho · R$ 15,00").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Total do carrinho · R$ 15,00").assertIsDisplayed()

            onNodeWithText("Desmarcar compra").performClick()
            waitUntil(timeoutMillis = 10_000) {
                onAllNodesWithText("Total do carrinho · R$ 0,00").fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Total do carrinho · R$ 0,00").assertIsDisplayed()
        }
}
