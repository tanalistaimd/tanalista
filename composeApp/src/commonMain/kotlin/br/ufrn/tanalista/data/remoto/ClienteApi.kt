package br.ufrn.tanalista.data.remoto

import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.accept
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

internal val jsonApi =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

internal expect fun criarEngine(): HttpClientEngine

internal fun criarCliente(engine: HttpClientEngine = criarEngine()): HttpClient =
    HttpClient(engine) {
        expectSuccess = true
        followRedirects = false
        install(ContentNegotiation) { json(jsonApi) }
        install(HttpTimeout) {
            requestTimeoutMillis = TEMPO_REQUISICAO_MS
            connectTimeoutMillis = TEMPO_CONEXAO_MS
        }
    }

private const val TEMPO_REQUISICAO_MS = 15_000L
private const val TEMPO_CONEXAO_MS = 5_000L
private const val TAMANHO_PAGINA = 100
private const val LIMITE_PAGINAS = 10_000

/** Não faz retry automático de POST: o servidor ainda não implementa Idempotency-Key. */
internal class ClienteApi(
    val baseUrl: String,
    private val cliente: HttpClient,
    var token: String? = null,
) {
    suspend inline fun <reified T> consultar(caminho: String): T =
        jsonApi.decodeFromString(enviar(HttpMethod.Get, caminho))

    suspend inline fun <reified T> paginas(caminho: String): List<T> {
        val resultado = mutableListOf<T>()
        var pagina = 0
        do {
            val resposta = consultar<PaginaDto<T>>("$caminho?page=$pagina&size=$TAMANHO_PAGINA")
            require(resposta.page == pagina && resposta.size in 1..TAMANHO_PAGINA && resposta.total >= 0)
            require(resposta.items.size <= resposta.size)
            resultado.addAll(resposta.items)
            require(resultado.size.toLong() <= resposta.total)
            if (resultado.size.toLong() == resposta.total) return resultado
            require(resposta.items.size == resposta.size && ++pagina < LIMITE_PAGINAS)
        } while (true)
    }

    suspend fun enviar(
        metodo: HttpMethod,
        caminho: String,
        corpo: String? = null,
    ): String =
        cliente
            .request("$baseUrl/api/v1/$caminho") {
                method = metodo
                accept(ContentType.Application.Json)
                token?.let { bearerAuth(it) }
                if (corpo != null) {
                    contentType(ContentType.Application.Json)
                    setBody(corpo)
                }
            }.also {
                // Redirecionamentos do proxy privado do Codespaces não são respostas da API.
                if (!it.status.isSuccess()) throw FalhaRepositorio(MotivoFalha.RESPOSTA_INVALIDA)
            }.bodyAsText()
}

internal fun normalizarUrl(valor: String): String {
    val url = Url(valor.trim())
    require(url.protocol == URLProtocol.HTTPS || url.protocol == URLProtocol.HTTP)
    require(
        url.protocol == URLProtocol.HTTPS ||
            url.host in setOf("localhost", "127.0.0.1", "::1", "[::1]", "10.0.2.2"),
    ) { "HTTP é permitido somente em loopback ou no emulador. Use HTTPS no servidor." }
    require(url.host.isNotBlank() && url.user == null && url.password == null)
    require(url.parameters.isEmpty() && url.fragment.isEmpty())
    val base = valor.trim().trimEnd('/').removeSuffix("/api/v1")
    require(Url(base).encodedPath in listOf("", "/")) { "Informe somente a origem da API." }
    return base
}

internal suspend fun <T> traduzirFalha(
    item: Boolean = false,
    bloco: suspend () -> T,
): T =
    try {
        bloco()
    } catch (cancelada: CancellationException) {
        throw cancelada
    } catch (falha: ResponseException) {
        throw FalhaRepositorio(motivoHttp(falha.response.status, item), falha)
    } catch (falha: HttpRequestTimeoutException) {
        throw FalhaRepositorio(MotivoFalha.SEM_CONEXAO, falha)
    } catch (falha: IOException) {
        throw FalhaRepositorio(MotivoFalha.SEM_CONEXAO, falha)
    } catch (falha: SerializationException) {
        throw FalhaRepositorio(MotivoFalha.RESPOSTA_INVALIDA, falha)
    } catch (falha: IllegalArgumentException) {
        throw FalhaRepositorio(MotivoFalha.RESPOSTA_INVALIDA, falha)
    }

private fun motivoHttp(
    status: HttpStatusCode,
    item: Boolean,
): MotivoFalha =
    when (status) {
        HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden -> MotivoFalha.SESSAO_EXPIRADA
        HttpStatusCode.NotFound -> if (item) MotivoFalha.ITEM_INEXISTENTE else MotivoFalha.LISTA_INEXISTENTE
        HttpStatusCode.Conflict -> if (item) MotivoFalha.ITEM_DUPLICADO else MotivoFalha.LISTA_DUPLICADA
        HttpStatusCode.BadRequest, HttpStatusCode.UnprocessableEntity ->
            if (item) MotivoFalha.ITEM_INVALIDO else MotivoFalha.LISTA_INVALIDA
        HttpStatusCode.TooManyRequests -> MotivoFalha.SERVIDOR_INDISPONIVEL
        else ->
            if (status.value >= HttpStatusCode.InternalServerError.value) {
                MotivoFalha.SERVIDOR_INDISPONIVEL
            } else {
                MotivoFalha.RESPOSTA_INVALIDA
            }
    }
