package br.ufrn.tanalista.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import br.ufrn.tanalista.AplicacaoComCliente
import br.ufrn.tanalista.data.MemoriaLocal
import br.ufrn.tanalista.data.remoto.criarCliente
import io.ktor.client.engine.mock.MockEngine
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ApiFixaInterfaceTest {
    @Test
    fun primeiraAberturaMostraLoginComUrlFixaEMantemModoLocal() =
        runComposeUiTest {
            val cliente = criarCliente(MockEngine { error("Nao deveria acessar a rede sem login") })
            val disco = MemoriaLocal()
            setContent {
                ComLifecycleDeTeste {
                    AplicacaoComCliente(disco, cliente, urlApiFixa = "https://fixa.test")
                }
            }
            onNodeWithText("https://fixa.test").assertIsDisplayed().assert(hasSetTextAction().not())
            onNodeWithText("Criar conta e entrar").assertIsDisplayed()
            onNodeWithText("Usar somente neste aparelho").performClick()
            waitUntil(timeoutMillis = 10_000) {
                onAllNodes(hasText("Minhas listas")).fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("Modo local").assertIsDisplayed()
            onNodeWithText("API e conta").performClick()
            onNodeWithText("https://fixa.test").assertIsDisplayed().assert(hasSetTextAction().not())
        }
}
