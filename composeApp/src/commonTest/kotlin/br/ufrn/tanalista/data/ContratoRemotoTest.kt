package br.ufrn.tanalista.data

import br.ufrn.tanalista.data.remoto.ClienteApi
import br.ufrn.tanalista.data.remoto.criarCliente
import br.ufrn.tanalista.data.remoto.normalizarUrl
import br.ufrn.tanalista.domain.DadosItem
import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import io.ktor.client.engine.mock.MockEngine
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContratoRemotoTest {
    @Test
    fun `sem cache diferencia conexao resposta invalida e erro HTTP`() =
        runTest {
            val fixture = FixtureApi()
            try {
                fixture.offline = true
                verificarFalha(fixture, MotivoFalha.SEM_CONEXAO)
                fixture.offline = false
                for (corpo in listOf("<html>proxy</html>", "{}", """{"items":[]}""")) {
                    fixture.resposta = corpo
                    verificarFalha(fixture, MotivoFalha.RESPOSTA_INVALIDA)
                }
                fixture.resposta = ""
                fixture.status = HttpStatusCode.InternalServerError
                verificarFalha(fixture, MotivoFalha.SERVIDOR_INDISPONIVEL)
                fixture.status = HttpStatusCode.Unauthorized
                verificarFalha(fixture, MotivoFalha.SESSAO_EXPIRADA)
            } finally {
                fixture.cliente.close()
            }
        }

    @Test
    fun `nao transforma cancelamento em falha de rede`() =
        runTest {
            val cliente = criarCliente(MockEngine { throw CancellationException("cancelado") })
            try {
                val api = ClienteApi("https://api.test", cliente, "t")
                val repositorio = RepositorioListasPersistente(MemoriaLocal(), "conta", api)
                assertFailsWith<CancellationException> { repositorio.carregar() }
            } finally {
                cliente.close()
            }
        }

    @Test
    fun `crud usa UUID e patch nao apaga categoria desconhecida ou preco estimado`() =
        runTest {
            val fixture = FixtureApi()
            try {
                val repositorio = fixture.repositorio()
                repositorio.carregar()
                val item =
                    repositorio.dados.value.itens
                        .single()
                repositorio.editarItem(item, DadosItem("Leite", 3.0, item.unidade, item.categoria))
                val patch = fixture.pedidos.last()
                assertEquals("/api/v1/listas/$LISTA_UUID/itens/$ITEM_UUID", patch.url.encodedPath)
                val corpo = Json.parseToJsonElement((patch.body as TextContent).text).jsonObject
                assertEquals("ALIMENTOS", corpo.getValue("categoria").jsonPrimitive.content)
                assertNull(corpo["precoEstimado"])
                repositorio.removerItem(
                    repositorio.dados.value.itens
                        .single(),
                )
                assertTrue(
                    repositorio.dados.value.itens
                        .isEmpty(),
                )
                repositorio.restaurarItem(item)
                assertEquals(
                    1,
                    repositorio.dados.value.itens
                        .single()
                        .id,
                )
                val restaurado = Json.parseToJsonElement((fixture.pedidos.last().body as TextContent).text).jsonObject
                assertEquals("6.50", restaurado.getValue("precoEstimado").jsonPrimitive.content)
                repositorio.renomearLista(1, "Nova")
                assertEquals(
                    "PATCH",
                    fixture.pedidos
                        .last()
                        .method.value,
                )
                repositorio.excluirLista(1)
                assertTrue(
                    repositorio.dados.value.listas
                        .isEmpty(),
                )
            } finally {
                fixture.cliente.close()
            }
        }

    @Test
    fun `falha de escrita preserva conteudo e mapeia conflito de item`() =
        runTest {
            val fixture = FixtureApi()
            try {
                val repositorio = fixture.repositorio()
                repositorio.carregar()
                val antes = repositorio.dados.value
                fixture.status = HttpStatusCode.Conflict
                assertEquals(
                    MotivoFalha.ITEM_DUPLICADO,
                    assertFailsWith<FalhaRepositorio> { repositorio.adicionarItem(1, DadosItem("Leite")) }.motivo,
                )
                assertEquals(antes, repositorio.dados.value)
            } finally {
                fixture.cliente.close()
            }
        }

    @Test
    fun `url aceita origem e prefixo opcional mas rejeita credenciais query e caminhos`() {
        assertEquals("https://api.test", normalizarUrl(" https://api.test/api/v1/ "))
        assertEquals("http://10.0.2.2:8081", normalizarUrl("http://10.0.2.2:8081"))
        listOf(
            "https://a:b@api.test",
            "https://api.test?token=segredo",
            "https://api.test/q/swagger-ui",
            "http://api.test",
        ).forEach {
            assertFailsWith<IllegalArgumentException> { normalizarUrl(it) }
        }
    }

    private suspend fun verificarFalha(
        fixture: FixtureApi,
        motivo: MotivoFalha,
    ) {
        assertEquals(motivo, assertFailsWith<FalhaRepositorio> { fixture.repositorio().carregar() }.motivo)
    }
}
