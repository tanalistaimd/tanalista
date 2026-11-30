package br.ufrn.tanalista.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import br.ufrn.tanalista.AplicacaoComCliente
import br.ufrn.tanalista.data.MemoriaLocal
import br.ufrn.tanalista.data.RepositorioListasPersistente
import br.ufrn.tanalista.data.remoto.criarCliente
import br.ufrn.tanalista.data.remoto.jsonApi
import br.ufrn.tanalista.presentation.conexao.ContaSalva
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SessaoInterfaceTest {
    @Test
    fun `login na mesma conta substitui ViewModel sem sessao da abertura anterior`() =
        runComposeUiTest {
            val disco = MemoriaLocal()
            val conta = ContaSalva("https://api.test", "00000000-0000-4000-8000-000000000003", "teste@example.org")
            disco.salvar("conexao-v1", jsonApi.encodeToString(conta))
            runBlocking {
                RepositorioListasPersistente(disco, conta.chaveCache).criarLista("Cache antigo")
            }
            val autorizacoes = ConcurrentLinkedQueue<String>()
            val rotas = ConcurrentLinkedQueue<String>()
            val cliente =
                criarCliente(
                    MockEngine { pedido ->
                        rotas.add(pedido.url.encodedPath)
                        val corpo =
                            when (pedido.url.encodedPath.substringAfterLast('/')) {
                                "login" ->
                                    """{"access_token":"token-sintetico","token_type":"Bearer","expires_in":1800}"""
                                "me" -> """{"id":"${conta.usuarioId}","email":"${conta.email}"}"""
                                "listas" -> {
                                    autorizacoes.add(pedido.headers[HttpHeaders.Authorization].orEmpty())
                                    """{"items":[],"page":0,"size":100,"total":0}"""
                                }
                                else -> error("Rota inesperada")
                            }
                        respond(corpo, headers = headersOf(HttpHeaders.ContentType, "application/json"))
                    },
                )
            val owner =
                object : ViewModelStoreOwner, LifecycleOwner {
                    override val viewModelStore = ViewModelStore()

                    override val lifecycle =
                        LifecycleRegistry.createUnsafe(this).apply {
                            currentState = Lifecycle.State.RESUMED
                        }
                }
            setContent {
                CompositionLocalProvider(
                    LocalLifecycleOwner provides owner,
                    LocalViewModelStoreOwner provides owner,
                ) {
                    AplicacaoComCliente(disco, cliente)
                }
            }
            waitUntil {
                onAllNodes(hasText("Entre novamente", substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithText("API e conta").performClick()
            onNodeWithText("Senha").performTextInput("senha-sintetica")
            onNodeWithText("Entrar").performClick()
            try {
                waitUntil(timeoutMillis = 10_000) { autorizacoes.isNotEmpty() }
            } catch (falha: ComposeTimeoutException) {
                throw AssertionError("Login não recarregou dados. Rotas=$rotas\n${onRoot().printToString()}", falha)
            }
            assertTrue(autorizacoes.all { it == "Bearer token-sintetico" })
            waitUntil { onAllNodes(hasText("Nenhuma lista criada ainda.")).fetchSemanticsNodes().isNotEmpty() }
            assertTrue(onAllNodes(hasText("Entre novamente", substring = true)).fetchSemanticsNodes().isEmpty())
        }
}
