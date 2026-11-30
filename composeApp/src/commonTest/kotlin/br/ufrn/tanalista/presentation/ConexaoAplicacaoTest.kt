package br.ufrn.tanalista.presentation

import androidx.lifecycle.viewModelScope
import br.ufrn.tanalista.data.MemoriaLocal
import br.ufrn.tanalista.data.remoto.criarCliente
import br.ufrn.tanalista.presentation.conexao.ConexaoAplicacao
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ConexaoAplicacaoTest {
    @Test
    fun `cadastro login e perfil selecionam cache sem persistir senha ou token`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val pedidos = mutableListOf<String>()
            val cliente =
                criarCliente(
                    MockEngine { pedido ->
                        val rota = pedido.url.encodedPath.substringAfterLast('/')
                        pedidos.add(rota)
                        val corpo =
                            when (rota) {
                                "cadastro" ->
                                    """{"id":"00000000-0000-4000-8000-000000000003","email":"teste@example.org"}"""
                                "login" ->
                                    """{"access_token":"token-sintetico","token_type":"Bearer","expires_in":1800}"""
                                "me" -> {
                                    assertEquals("Bearer token-sintetico", pedido.headers[HttpHeaders.Authorization])
                                    """{"id":"00000000-0000-4000-8000-000000000003","email":"teste@example.org"}"""
                                }
                                else -> error("Rota inesperada")
                            }
                        respond(corpo, headers = headersOf(HttpHeaders.ContentType, "application/json"))
                    },
                )
            val disco = MemoriaLocal()
            val conexao = ConexaoAplicacao(disco, cliente)
            try {
                conexao.entrar("https://api.test/api/v1/", "teste@example.org", "senha-sintetica", cadastrar = true)
                val estado = conexao.estado.first { !it.ocupada }
                assertNull(estado.mensagem)
                assertEquals(listOf("cadastro", "login", "me"), pedidos)
                assertEquals("https://api.test", estado.conta.url)
                assertEquals("teste@example.org", estado.conta.email)
                assertFalse(
                    disco.valores.values.any { it.contains("senha-sintetica") || it.contains("token-sintetico") },
                )
                val reaberta = ConexaoAplicacao(disco, cliente)
                try {
                    assertEquals(estado.conta, reaberta.estado.value.conta)
                } finally {
                    reaberta.viewModelScope.cancel()
                }
            } finally {
                conexao.viewModelScope.cancel()
                cliente.close()
                Dispatchers.resetMain()
            }
        }

    @Test
    fun `login recusado preserva configuracao anterior e mostra erro sem expor corpo`() =
        runTest {
            Dispatchers.setMain(UnconfinedTestDispatcher(testScheduler))
            val cliente =
                criarCliente(
                    MockEngine {
                        respond("detalhe-interno", HttpStatusCode.Unauthorized)
                    },
                )
            val disco = MemoriaLocal()
            val conexao = ConexaoAplicacao(disco, cliente)
            try {
                conexao.entrar("https://api.test", "teste@example.org", "senha-incorreta")
                val estado = conexao.estado.first { !it.ocupada }
                assertTrue(estado.mensagem.orEmpty().contains("inválidos"))
                assertFalse(estado.mensagem.orEmpty().contains("detalhe-interno"))
                assertTrue(disco.valores.isEmpty())
                assertEquals("", estado.conta.url)
            } finally {
                conexao.viewModelScope.cancel()
                cliente.close()
                Dispatchers.resetMain()
            }
        }
}
