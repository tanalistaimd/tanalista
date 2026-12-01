package br.ufrn.tanalista.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import br.ufrn.tanalista.App
import br.ufrn.tanalista.data.MemoriaLocal
import br.ufrn.tanalista.data.RepositorioListasPersistente
import br.ufrn.tanalista.domain.DadosItem
import br.ufrn.tanalista.domain.model.RegistroCompra
import br.ufrn.tanalista.presentation.conexao.ContaSalva
import br.ufrn.tanalista.presentation.mercado.MercadoDestino
import br.ufrn.tanalista.presentation.mercado.MercadoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FluxosInterfaceTest {
    @Test
    fun `primeira abertura mostra estado vazio`() =
        runComposeUiTest {
            setContent { AplicacaoDeTeste() }
            waitUntil { onAllNodes(hasText("Nenhuma lista criada ainda.")).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Nenhuma lista criada ainda.").assertIsDisplayed()
        }

    @Test
    fun `formulario invalido nao permite criar lista`() =
        runComposeUiTest {
            setContent { AplicacaoDeTeste() }
            waitUntil { onAllNodes(hasText("Nome da lista")).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Nome da lista").performTextInput("   ")
            onNodeWithText("Criar lista").performClick()
            waitUntil {
                onAllNodes(hasText("O nome da lista é obrigatório.")).fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("O nome da lista é obrigatório.").assertIsDisplayed()
        }

    @Test
    fun `formulario valido cria lista e navega para itens`() =
        runComposeUiTest {
            setContent { AplicacaoDeTeste() }
            waitUntil { onAllNodes(hasText("Nome da lista")).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Nome da lista").performTextInput("Casa")
            onNodeWithText("Criar lista").performClick()
            waitUntil { onAllNodes(hasText("Casa")).fetchSemanticsNodes().isNotEmpty() }
            withContext(Dispatchers.Main) { onNodeWithText("Casa").performClick() }
            mainClock.advanceTimeBy(1000)
            waitUntil { onAllNodes(hasText("Itens")).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Itens").assertIsDisplayed()
            withContext(Dispatchers.Main) { onNodeWithContentDescription("Voltar para as listas").performClick() }
            mainClock.advanceTimeBy(1000)
            onNodeWithText("Minhas listas").assertIsDisplayed()
        }

    @Test
    fun `estado de erro apresenta nova tentativa funcional`() =
        runComposeUiTest {
            var tentou = false
            setContent {
                ConteudoPorEstado<String>(
                    EstadoTela.Erro("Sem conexão"),
                    onTentarDeNovo = { tentou = true },
                ) { Text(it) }
            }
            onNodeWithText("Sem conexão").assertIsDisplayed()
            onNodeWithText("Tentar de novo").performClick()
            assertTrue(tentou)
        }

    @Test
    fun `configuracao apresenta URL editavel e login sem campos preenchidos`() =
        runComposeUiTest {
            setContent { AplicacaoDeTeste() }
            onNodeWithText("API e conta").performClick()
            onNodeWithText("URL da API").assertIsDisplayed()
            onNodeWithText("Entrar").assertIsNotEnabled()
            onNodeWithText("URL da API").performTextInput("https://teste-8081.app.github.dev")
            onNodeWithText("E-mail").performTextInput("teste@example.org")
            onNodeWithText("Senha").performTextInput("senha-ficticia")
            onNodeWithText("Voltar").performClick()
            waitUntil { onAllNodes(hasText("Minhas listas")).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Minhas listas").assertIsDisplayed()
        }

    @Test
    fun `mercado mostra preco encontrado e atualiza total ao desmarcar`() =
        runComposeUiTest {
            val repositorio = RepositorioListasPersistente(MemoriaLocal(), ContaSalva().chaveCache)
            runBlocking {
                repositorio.criarLista("Casa")
                repositorio.adicionarItem(1, DadosItem("Leite"))
                repositorio.gravarRegistro(
                    repositorio.dados.value.itens
                        .single(),
                    RegistroCompra(629, 2000),
                )
            }
            val viewModel = MercadoViewModel(1, repositorio)
            setContent { MercadoDestino(viewModel, onVoltar = {}) }
            waitUntil { onAllNodes(hasText("Total do carrinho · R$ 12,58")).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Total do carrinho · R$ 12,58").assertIsDisplayed()
            onNodeWithText("Desmarcar compra").performClick()
            waitUntil { onAllNodes(hasText("Total do carrinho · R$ 0,00")).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithText("Total do carrinho · R$ 0,00").assertIsDisplayed()
        }
}

@Composable
internal fun AplicacaoDeTeste() {
    ComLifecycleDeTeste {
        val disco = remember { MemoriaLocal() }
        App(disco)
    }
}

@Composable
internal fun ComLifecycleDeTeste(conteudo: @Composable () -> Unit) {
    // O host headless não é uma Window: explicita o lifecycle de uma janela visível.
    val owner =
        remember {
            object : LifecycleOwner {
                override val lifecycle =
                    LifecycleRegistry.createUnsafe(this).apply {
                        currentState = Lifecycle.State.RESUMED
                    }
            }
        }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        conteudo()
    }
}
