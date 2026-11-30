package br.ufrn.tanalista.data

import br.ufrn.tanalista.data.remoto.ClienteApi
import br.ufrn.tanalista.data.remoto.ItemDto
import br.ufrn.tanalista.data.remoto.criarCliente
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaginacaoTest {
    @Test
    fun `busca tambem os itens alem da primeira pagina`() =
        runTest {
            val paginas = mutableListOf<Int>()
            val cliente =
                criarCliente(
                    MockEngine { pedido ->
                        val page = pedido.url.parameters["page"]!!.toInt()
                        paginas.add(page)
                        assertEquals("100", pedido.url.parameters["size"])
                        val itens = if (page == 0) List(100) { itemJson } else listOf(itemJson)
                        respond(
                            """{"items":[${itens.joinToString(",")}],"page":$page,"size":100,"total":101}""",
                            headers = headersOf(HttpHeaders.ContentType, "application/json"),
                        )
                    },
                )
            try {
                assertEquals(101, ClienteApi("https://api.test", cliente).paginas<ItemDto>("itens").size)
                assertEquals(listOf(0, 1), paginas)
            } finally {
                cliente.close()
            }
        }

    @Test
    fun `refresh invalido nao substitui conteudo completo por dados parciais`() =
        runTest {
            val fixture = FixtureApi()
            try {
                val repositorio = fixture.repositorio()
                repositorio.carregar()
                val antes = repositorio.dados.value
                fixture.resposta = "{}"
                repositorio.carregar()
                assertEquals(antes.listas, repositorio.dados.value.listas)
                assertEquals(antes.itens, repositorio.dados.value.itens)
                assertTrue(
                    repositorio.dados.value.aviso
                        .orEmpty()
                        .contains("Resposta inválida"),
                )
            } finally {
                fixture.cliente.close()
            }
        }
}
