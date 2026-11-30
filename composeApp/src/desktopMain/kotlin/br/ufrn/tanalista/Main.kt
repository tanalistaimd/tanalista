package br.ufrn.tanalista

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import br.ufrn.tanalista.data.local.ArmazenamentoSqlDelight
import br.ufrn.tanalista.data.local.BancoLocal
import java.io.File

fun main() {
    val pasta = File(System.getProperty("user.home"), ".tanalista")
    check(pasta.isDirectory || pasta.mkdirs()) { "Não foi possível criar a pasta de dados." }
    val arquivo = File(pasta, "tanalista.db")
    val driver = JdbcSqliteDriver("jdbc:sqlite:${arquivo.absolutePath}", schema = BancoLocal.Schema)
    val armazenamento = ArmazenamentoSqlDelight(BancoLocal(driver))
    application {
        Window(onCloseRequest = ::exitApplication, title = "TáNaLista") {
            App(armazenamento)
        }
    }
}
