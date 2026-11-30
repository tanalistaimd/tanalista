package br.ufrn.tanalista.data

import br.ufrn.tanalista.data.remoto.ClienteApi
import br.ufrn.tanalista.data.remoto.criarCliente
import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import br.ufrn.tanalista.domain.model.RegistroCompra
import kotlinx.coroutines.test.runTest
import org.junit.Assume.assumeTrue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Opt-in: usa o cliente CIO real contra a simulação local, nunca contra uma API pública. */
class SimulacaoHttpTest {
    @Test
    fun `HTTP real guarda cache e preserva compra quando API ou proxy falham`() =
        runTest {
            val origem = System.getenv("TANALISTA_SIMULATION_URL")
            assumeTrue("Teste HTTP opt-in: configure TANALISTA_SIMULATION_URL.", origem != null)
            checkNotNull(origem)
            val cliente = criarCliente()
            try {
                val disco = MemoriaLocal()
                val api = ClienteApi("$origem/api", cliente, "token-sintetico")
                val repositorio = RepositorioListasPersistente(disco, "simulacao", api)
                repositorio.carregar()
                assertEquals(
                    "Leite",
                    repositorio.dados.value.itens
                        .single()
                        .nome,
                )
                repositorio.gravarRegistro(
                    repositorio.dados.value.itens
                        .single(),
                    RegistroCompra(629, 2000),
                )
                for (membro in listOf("indisponivel", "proxy")) {
                    val falhando = ClienteApi("$origem/$membro", cliente, "token-sintetico")
                    val reaberto = RepositorioListasPersistente(disco, "simulacao", falhando)
                    reaberto.carregar()
                    assertTrue(
                        reaberto.dados.value.aviso
                            .orEmpty()
                            .contains("Servidor indisponível"),
                    )
                    assertEquals(
                        1258L,
                        reaberto.dados.value.compras
                            .getValue(1)
                            .totalCentavos,
                    )
                    val vazio = RepositorioListasPersistente(disco, "sem-cache-$membro", falhando)
                    assertEquals(
                        MotivoFalha.SERVIDOR_INDISPONIVEL,
                        assertFailsWith<FalhaRepositorio> { vazio.carregar() }.motivo,
                    )
                }
                val inatingivel = ClienteApi("http://127.0.0.1:1", cliente, "token-sintetico")
                val offline = RepositorioListasPersistente(disco, "simulacao", inatingivel)
                offline.carregar()
                assertTrue(
                    offline.dados.value.aviso
                        .orEmpty()
                        .contains("Sem conexão"),
                )
            } finally {
                cliente.close()
            }
        }
}
