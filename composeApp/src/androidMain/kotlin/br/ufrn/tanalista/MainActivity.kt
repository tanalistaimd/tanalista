package br.ufrn.tanalista

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import br.ufrn.tanalista.data.local.ArmazenamentoSqlDelight
import br.ufrn.tanalista.data.local.BancoLocal
import br.ufrn.tanalista.presentation.navigation.ExternalUriHandler

private const val URL_API_ANDROID = "https://opulent-space-lamp-jj599jg5qwpgf5q6q-8081.app.github.dev"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val driver = AndroidSqliteDriver(BancoLocal.Schema, applicationContext, "tanalista.db")
        val armazenamento = ArmazenamentoSqlDelight(BancoLocal(driver))
        setContent { App(armazenamento, urlApiFixa = URL_API_ANDROID) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.let { ExternalUriHandler.receber(it.toString()) }
    }
}
