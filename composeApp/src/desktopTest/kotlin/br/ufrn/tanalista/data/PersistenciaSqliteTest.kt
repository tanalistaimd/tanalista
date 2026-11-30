package br.ufrn.tanalista.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import br.ufrn.tanalista.data.local.ArmazenamentoSqlDelight
import br.ufrn.tanalista.data.local.BancoLocal
import br.ufrn.tanalista.domain.DadosItem
import br.ufrn.tanalista.domain.model.RegistroCompra
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class PersistenciaSqliteTest {
    @Test
    fun `fecha SQLite e reabre listas itens e preco encontrado`() =
        runTest {
            val arquivo = Files.createTempFile("tanalista-teste-", ".db").toFile()
            try {
                val url = "jdbc:sqlite:${arquivo.absolutePath}"
                JdbcSqliteDriver(url, schema = BancoLocal.Schema).use { driver ->
                    val repositorio = RepositorioListasPersistente(ArmazenamentoSqlDelight(BancoLocal(driver)), "local")
                    repositorio.criarLista("Casa")
                    repositorio.adicionarItem(1, DadosItem("Leite"))
                    repositorio.gravarRegistro(
                        repositorio.dados.value.itens
                            .single(),
                        RegistroCompra(599, 2000),
                    )
                }
                JdbcSqliteDriver(url, schema = BancoLocal.Schema).use { driver ->
                    val reaberto = RepositorioListasPersistente(ArmazenamentoSqlDelight(BancoLocal(driver)), "local")
                    reaberto.carregar()
                    assertEquals(
                        "Casa",
                        reaberto.dados.value.listas
                            .single()
                            .nome,
                    )
                    assertEquals(
                        "Leite",
                        reaberto.dados.value.itens
                            .single()
                            .nome,
                    )
                    assertEquals(
                        1198L,
                        reaberto.dados.value.compras
                            .getValue(1)
                            .totalCentavos,
                    )
                }
            } finally {
                check(arquivo.delete())
            }
        }
}
