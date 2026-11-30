package br.ufrn.tanalista.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import br.ufrn.tanalista.data.local.ArmazenamentoSqlDelight
import br.ufrn.tanalista.data.local.BancoLocal
import br.ufrn.tanalista.data.remoto.ClienteApi
import br.ufrn.tanalista.data.remoto.CredenciaisDto
import br.ufrn.tanalista.data.remoto.ItemDto
import br.ufrn.tanalista.data.remoto.ListaDto
import br.ufrn.tanalista.data.remoto.PerfilDto
import br.ufrn.tanalista.data.remoto.TokenDto
import br.ufrn.tanalista.data.remoto.criarCliente
import br.ufrn.tanalista.data.remoto.jsonApi
import br.ufrn.tanalista.data.remoto.normalizarUrl
import br.ufrn.tanalista.data.remoto.traduzirFalha
import br.ufrn.tanalista.domain.DadosItem
import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import br.ufrn.tanalista.domain.model.Categoria
import br.ufrn.tanalista.domain.model.RegistroCompra
import br.ufrn.tanalista.domain.model.Unidade
import io.ktor.http.HttpMethod
import io.ktor.http.Url
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import org.junit.Assume.assumeTrue
import java.nio.file.Files
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

/**
 * Opt-in com escrita: somente via túnel loopback e com autorização explícita.
 * Cria um usuário sintético (não há exclusão de conta na API) e limpa suas listas.
 * Senha e token são aleatórios/em memória; não há credenciais no relatório.
 */
class ApiRealTest {
    @Test
    fun `cliente real integra autenticacao CRUD e cache SQLite pelo tunel`() =
        runTest(timeout = 120.seconds) {
            val base = origemLive()
            val cliente = criarCliente()
            val api = ClienteApi(base, cliente)
            val arquivo = Files.createTempFile("tanalista-api-real-", ".db").toFile()
            val listasCriadas = mutableSetOf<String>()
            try {
                assertEquals(
                    MotivoFalha.SESSAO_EXPIRADA,
                    assertFailsWith<FalhaRepositorio> { traduzirFalha { api.enviar(HttpMethod.Get, "listas") } }.motivo,
                )
                autenticarContaSintetica(api)
                val urlSqlite = "jdbc:sqlite:${arquivo.absolutePath}"
                JdbcSqliteDriver(urlSqlite, schema = BancoLocal.Schema).use { driver ->
                    val repositorio = repositorio(driver, api)
                    repositorio.carregar()
                    assertTrue(
                        repositorio.dados.value.listas
                            .isEmpty(),
                    )
                    repositorio.criarLista("Compra de integração")
                    val lista = api.paginas<ListaDto>("listas").single()
                    listasCriadas.add(lista.id)
                    assertEquals("Compra de integração", lista.nome)
                    verificarPlanejamento(repositorio, api, lista.id)
                }
                JdbcSqliteDriver(urlSqlite, schema = BancoLocal.Schema).use { driver ->
                    verificarReabertura(driver, api, cliente = ClienteApi(base, cliente))
                    val repositorio = repositorio(driver, api)
                    repositorio.carregar()
                    val item =
                        repositorio.dados.value.itens
                            .single()
                    val listaId = listasCriadas.single()
                    val remotoAntes = api.paginas<ItemDto>("listas/$listaId/itens").single()
                    repositorio.removerItem(item)
                    assertTrue(api.paginas<ItemDto>("listas/$listaId/itens").isEmpty())
                    repositorio.restaurarItem(item)
                    val remotoDepois = api.paginas<ItemDto>("listas/$listaId/itens").single()
                    assertNotEquals(remotoAntes.id, remotoDepois.id)
                    assertEquals(
                        item.id,
                        repositorio.dados.value.itens
                            .single()
                            .id,
                    )
                    repositorio.excluirLista(item.listaId)
                    assertTrue(api.paginas<ListaDto>("listas").isEmpty())
                    listasCriadas.remove(listaId)
                }
            } finally {
                try {
                    // Só IDs criados por esta execução; nunca limpa listas de uma conta existente.
                    for (id in listasCriadas) api.enviar(HttpMethod.Delete, "listas/$id")
                } finally {
                    cliente.close()
                    check(arquivo.delete())
                }
            }
        }

    private fun origemLive(): String {
        val origem = System.getenv("TANALISTA_LIVE_API_URL")
        assumeTrue("Teste live opt-in: configure TANALISTA_LIVE_API_URL.", origem != null)
        checkNotNull(origem)
        require(System.getenv("TANALISTA_LIVE_API_ALLOW_WRITES") == "true")
        return normalizarUrl(origem).also {
            require(Url(it).host in setOf("127.0.0.1", "localhost"))
        }
    }

    private suspend fun autenticarContaSintetica(api: ClienteApi) {
        val email = "mobile-${UUID.randomUUID()}@example.org"
        val credenciais = jsonApi.encodeToString(CredenciaisDto(email, UUID.randomUUID().toString()))
        val cadastro = jsonApi.decodeFromString<PerfilDto>(api.enviar(HttpMethod.Post, "auth/cadastro", credenciais))
        val token = jsonApi.decodeFromString<TokenDto>(api.enviar(HttpMethod.Post, "auth/login", credenciais))
        assertEquals("Bearer", token.tokenType)
        api.token = token.accessToken
        val perfil = api.consultar<PerfilDto>("auth/me")
        assertEquals(cadastro.id, perfil.id)
        assertEquals(email, perfil.email)
    }

    private suspend fun verificarPlanejamento(
        repositorio: RepositorioListasPersistente,
        api: ClienteApi,
        listaId: String,
    ) {
        val idLocal =
            repositorio.dados.value.listas
                .single()
                .id
        repositorio.renomearLista(idLocal, "Compra renomeada")
        assertEquals("Compra renomeada", api.consultar<ListaDto>("listas/$listaId").nome)
        assertEquals(
            MotivoFalha.LISTA_DUPLICADA,
            assertFailsWith<FalhaRepositorio> { repositorio.criarLista("  COMPRA RENOMEADA ") }.motivo,
        )
        repositorio.adicionarItem(idLocal, DadosItem("Leite", 2.0, Unidade.UNIDADE, Categoria.LATICINIOS))
        val item =
            repositorio.dados.value.itens
                .single()
        repositorio.editarItem(item, DadosItem("Leite integral", 3.0, item.unidade, item.categoria))
        val remoto = api.paginas<ItemDto>("listas/$listaId/itens").single()
        assertEquals("Leite integral", remoto.nome)
        assertEquals(3.0, remoto.quantidade)
        repositorio.gravarRegistro(
            repositorio.dados.value.itens
                .single(),
            RegistroCompra(629, 2000),
        )
        assertEquals(
            1258L,
            repositorio.dados.value.compras
                .getValue(idLocal)
                .totalCentavos,
        )
    }

    private suspend fun verificarReabertura(
        driver: JdbcSqliteDriver,
        api: ClienteApi,
        cliente: ClienteApi,
    ) {
        val offline = repositorio(driver, cliente)
        offline.carregar()
        val dados = offline.dados.value
        assertEquals("Compra renomeada", dados.listas.single().nome)
        assertEquals("Leite integral", dados.itens.single().nome)
        assertTrue(dados.aviso.orEmpty().contains("Entre novamente"))
        assertEquals(1258L, dados.compras.getValue(dados.listas.single().id).totalCentavos)
        assertEquals(
            MotivoFalha.SESSAO_EXPIRADA,
            assertFailsWith<FalhaRepositorio> { offline.criarLista("Não deve enviar") }.motivo,
        )
        offline.gravarRegistro(dados.itens.single(), RegistroCompra(799, 1000))
        val online = repositorio(driver, api)
        online.carregar()
        assertEquals(
            799L,
            online.dados.value.compras
                .getValue(dados.listas.single().id)
                .totalCentavos,
        )
    }

    private fun repositorio(
        driver: JdbcSqliteDriver,
        api: ClienteApi,
    ): RepositorioListasPersistente =
        RepositorioListasPersistente(ArmazenamentoSqlDelight(BancoLocal(driver)), "conta-sintetica", api)
}
