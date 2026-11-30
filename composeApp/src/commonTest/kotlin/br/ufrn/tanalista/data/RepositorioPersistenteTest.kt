package br.ufrn.tanalista.data

import br.ufrn.tanalista.domain.DadosItem
import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import br.ufrn.tanalista.domain.model.RegistroCompra
import br.ufrn.tanalista.domain.model.Unidade
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RepositorioPersistenteTest {
    @Test
    fun `cache e snapshot permanecem intactos em resposta invalida ou HTTP 500`() =
        runTest {
            val fixture = FixtureApi()
            try {
                val disco = MemoriaLocal()
                fixture.repositorio(disco).carregar()
                val snapshot = disco.valores.toMap()
                for (status in listOf(HttpStatusCode.OK, HttpStatusCode.InternalServerError)) {
                    fixture.status = status
                    fixture.resposta = "<html>proxy</html>"
                    val reaberto = fixture.repositorio(disco)
                    reaberto.carregar()
                    val dados = reaberto.dados.value
                    assertEquals("Casa", dados.listas.single().nome)
                    assertEquals("Leite", dados.itens.single().nome)
                    val esperado = if (status == HttpStatusCode.OK) "Resposta inválida" else "Servidor indisponível"
                    assertTrue(dados.aviso.orEmpty().contains(esperado))
                    assertEquals(snapshot, disco.valores)
                }
            } finally {
                fixture.cliente.close()
            }
        }

    @Test
    fun `modo local persiste planejamento e total apos nova instancia`() =
        runTest {
            val disco = MemoriaLocal()
            val repositorio = RepositorioListasPersistente(disco, "local")
            repositorio.criarLista("Casa")
            repositorio.adicionarItem(1, DadosItem("Leite", 2.0, Unidade.UNIDADE))
            repositorio.gravarRegistro(
                repositorio.dados.value.itens
                    .single(),
                RegistroCompra(629, 2000),
            )
            val reaberto = RepositorioListasPersistente(disco, "local")
            reaberto.carregar()
            assertEquals(
                "Casa",
                reaberto.dados.value.listas
                    .single()
                    .nome,
            )
            assertEquals(
                1258L,
                reaberto.dados.value.compras
                    .getValue(1)
                    .totalCentavos,
            )
            reaberto.criarLista("Festa")
            assertEquals(
                listOf(1, 2),
                reaberto.dados.value.listas
                    .map { it.id },
            )
        }

    @Test
    fun `falha de disco reverte escrita local sem perder conteudo anterior`() =
        runTest {
            val disco = MemoriaLocal()
            val repositorio = RepositorioListasPersistente(disco, "local")
            repositorio.criarLista("Casa")
            disco.falhar = true
            assertEquals(
                MotivoFalha.ARMAZENAMENTO,
                assertFailsWith<FalhaRepositorio> { repositorio.criarLista("Festa") }.motivo,
            )
            assertEquals(
                "Casa",
                repositorio.dados.value.listas
                    .single()
                    .nome,
            )
        }

    @Test
    fun `remoto reabre offline com compra e ids estaveis sem misturar preco estimado`() =
        runTest {
            val fixture = FixtureApi()
            try {
                val disco = MemoriaLocal()
                val repositorio = fixture.repositorio(disco)
                repositorio.carregar()
                assertEquals("Bearer teste", fixture.pedidos.first().headers[HttpHeaders.Authorization])
                repositorio.gravarRegistro(
                    repositorio.dados.value.itens
                        .single(),
                    RegistroCompra(629, 2000),
                )
                fixture.offline = true
                val reaberto = fixture.repositorio(disco)
                reaberto.carregar()
                assertEquals(
                    1258L,
                    reaberto.dados.value.compras
                        .getValue(1)
                        .totalCentavos,
                )
                assertTrue(
                    reaberto.dados.value.aviso
                        .orEmpty()
                        .contains("Sem conexão"),
                )
                fixture.offline = false
                reaberto.carregar()
                assertNull(reaberto.dados.value.aviso)
                assertEquals(
                    1,
                    reaberto.dados.value.itens
                        .single()
                        .id,
                )
                assertEquals(
                    1258L,
                    reaberto.dados.value.compras
                        .getValue(1)
                        .totalCentavos,
                )
            } finally {
                fixture.cliente.close()
            }
        }

    @Test
    fun `cache nao vaza entre origens ou usuarios`() =
        runTest {
            val disco = MemoriaLocal()
            RepositorioListasPersistente(disco, "servidor1-usuario1").criarLista("Privada")
            for (chave in listOf("servidor1-usuario2", "servidor2-usuario1")) {
                val outro = RepositorioListasPersistente(disco, chave)
                outro.carregar()
                assertTrue(
                    outro.dados.value.listas
                        .isEmpty(),
                )
            }
        }

    @Test
    fun `sem token reabre ultimo cache e permite mercado sem enviar requisicoes`() =
        runTest {
            val fixture = FixtureApi()
            try {
                val disco = MemoriaLocal()
                fixture.repositorio(disco).carregar()
                fixture.api.token = null
                fixture.pedidos.clear()
                val offline = fixture.repositorio(disco)
                offline.carregar()
                assertNotNull(offline.dados.value.aviso)
                offline.gravarRegistro(
                    offline.dados.value.itens
                        .single(),
                    RegistroCompra(100, 1000),
                )
                assertEquals(
                    100L,
                    offline.dados.value.compras
                        .getValue(1)
                        .totalCentavos,
                )
                assertEquals(
                    MotivoFalha.SESSAO_EXPIRADA,
                    assertFailsWith<FalhaRepositorio> { offline.criarLista("Festa") }.motivo,
                )
                assertTrue(fixture.pedidos.isEmpty())
            } finally {
                fixture.cliente.close()
            }
        }
}
