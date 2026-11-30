package br.ufrn.tanalista.data

import br.ufrn.tanalista.data.local.ArmazenamentoLocal
import br.ufrn.tanalista.data.remoto.ClienteApi
import br.ufrn.tanalista.data.remoto.criarCliente
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.io.IOException

internal class MemoriaLocal : ArmazenamentoLocal {
    val valores = mutableMapOf<String, String>()
    var falhar = false

    override fun ler(chave: String): String? {
        check(!falhar)
        return valores[chave]
    }

    override fun salvar(
        chave: String,
        conteudo: String,
    ) {
        check(!falhar)
        valores[chave] = conteudo
    }
}

internal const val LISTA_UUID = "00000000-0000-4000-8000-000000000001"
internal const val ITEM_UUID = "00000000-0000-4000-8000-000000000002"
internal val listaJson =
    """{"id":"$LISTA_UUID","donoId":"00000000-0000-4000-8000-000000000003",
        "nome":"Casa","atualizadaEm":"2026-11-30T12:00:00Z"}"""
internal val itemJson =
    """{"id":"$ITEM_UUID","listaId":"$LISTA_UUID","nome":"Leite",
        "quantidade":2,"unidade":"UNIDADE","categoria":"ALIMENTOS","precoEstimado":6.50}"""

internal fun pagina(json: String): String = """{"items":[$json],"page":0,"size":100,"total":1}"""

internal class FixtureApi {
    val pedidos = mutableListOf<HttpRequestData>()
    var offline = false
    var status = HttpStatusCode.OK
    var resposta: String? = null
    val cliente =
        criarCliente(
            MockEngine { pedido ->
                if (offline) throw IOException("offline")
                pedidos.add(pedido)
                val corpo =
                    resposta ?: when {
                        pedido.method.value == "DELETE" -> ""
                        pedido.method.value == "GET" ->
                            pagina(if (pedido.url.encodedPath.endsWith("/itens")) itemJson else listaJson)
                        pedido.url.encodedPath.contains("/itens") -> itemJson
                        else -> listaJson
                    }
                respond(
                    corpo,
                    if (pedido.method.value == "DELETE" &&
                        status == HttpStatusCode.OK
                    ) {
                        HttpStatusCode.NoContent
                    } else {
                        status
                    },
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            },
        )
    val api = ClienteApi("https://api.test", cliente, "teste")

    fun repositorio(
        disco: MemoriaLocal = MemoriaLocal(),
        chave: String = "conta",
    ): RepositorioListasPersistente = RepositorioListasPersistente(disco, chave, api)
}
