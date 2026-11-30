package br.ufrn.tanalista.presentation.conexao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufrn.tanalista.data.RepositorioListasPersistente
import br.ufrn.tanalista.data.local.ArmazenamentoLocal
import br.ufrn.tanalista.data.remoto.ClienteApi
import br.ufrn.tanalista.data.remoto.CredenciaisDto
import br.ufrn.tanalista.data.remoto.PerfilDto
import br.ufrn.tanalista.data.remoto.TokenDto
import br.ufrn.tanalista.data.remoto.jsonApi
import br.ufrn.tanalista.data.remoto.normalizarUrl
import br.ufrn.tanalista.data.remoto.traduzirFalha
import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import br.ufrn.tanalista.domain.RepositorioListas
import io.ktor.client.HttpClient
import io.ktor.http.HttpMethod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

private const val CHAVE_CONEXAO = "conexao-v1"

@Serializable
internal data class ContaSalva(
    val url: String = "",
    val usuarioId: String = "",
    val email: String = "",
) {
    val chaveCache: String
        get() = jsonApi.encodeToString(listOf("dados-v1", url, usuarioId))
}

internal data class EstadoConexao(
    val conta: ContaSalva = ContaSalva(),
    val ocupada: Boolean = false,
    val mensagem: String? = null,
    val revisao: Int = 0,
)

/**
 * Coordena a sessão na borda da aplicação. Senha e Bearer vivem somente em memória.
 * O estado de configuração é separado dos ViewModels de listas/itens.
 */
internal class ConexaoAplicacao(
    private val armazenamento: ArmazenamentoLocal,
    private val cliente: HttpClient,
    urlApiFixa: String? = null,
) : ViewModel() {
    private val origemFixa = urlApiFixa?.let(::normalizarUrl)
    private val mutavel = MutableStateFlow(EstadoConexao(conta = ContaSalva(url = origemFixa.orEmpty())))
    val estado = mutavel.asStateFlow()
    private var token: String? = null

    init {
        try {
            armazenamento.ler(CHAVE_CONEXAO)?.let {
                val conta = jsonApi.decodeFromString<ContaSalva>(it)
                // Não associa uma identidade/cache de outro servidor à origem fixa.
                if (origemFixa == null || conta.url.isBlank() || conta.url == origemFixa) {
                    mutavel.value = EstadoConexao(conta = conta)
                }
            }
        } catch (_: Exception) {
            mutavel.value =
                mutavel.value.copy(mensagem = "Não foi possível ler a configuração salva.")
        }
    }

    fun repositorio(): RepositorioListas {
        val conta = estado.value.conta
        val api = if (conta.url.isBlank()) null else ClienteApi(conta.url, cliente, token)
        return RepositorioListasPersistente(armazenamento, conta.chaveCache, api)
    }

    fun usarLocal() {
        if (estado.value.ocupada) return
        try {
            selecionar(ContaSalva(), null)
        } catch (_: Exception) {
            mutavel.value = estado.value.copy(mensagem = "Não foi possível salvar a configuração.")
        }
    }

    fun entrar(
        url: String,
        email: String,
        senha: String,
        cadastrar: Boolean = false,
    ) {
        if (estado.value.ocupada) return
        mutavel.value = estado.value.copy(ocupada = true, mensagem = null)
        viewModelScope.launch {
            try {
                val resultado =
                    withContext(Dispatchers.Default) {
                        autenticar(origemFixa ?: normalizarUrl(url), email, senha, cadastrar)
                    }
                selecionar(resultado.first, resultado.second)
            } catch (cancelada: CancellationException) {
                throw cancelada
            } catch (falha: FalhaRepositorio) {
                mutavel.value = estado.value.copy(ocupada = false, mensagem = mensagemLogin(falha.motivo))
            } catch (_: IllegalArgumentException) {
                mutavel.value =
                    estado.value.copy(
                        ocupada = false,
                        mensagem = "Confira a URL (https://servidor, sem caminhos), o e-mail e a senha.",
                    )
            } catch (_: Exception) {
                mutavel.value = estado.value.copy(ocupada = false, mensagem = "Não foi possível salvar a sessão.")
            }
        }
    }

    private suspend fun autenticar(
        url: String,
        email: String,
        senha: String,
        cadastrar: Boolean,
    ): Pair<ContaSalva, String> =
        traduzirFalha {
            val api = ClienteApi(url, cliente)
            val corpo = jsonApi.encodeToString(CredenciaisDto(email.trim(), senha))
            if (cadastrar) api.enviar(HttpMethod.Post, "auth/cadastro", corpo)
            val resposta = api.enviar(HttpMethod.Post, "auth/login", corpo)
            val acesso = jsonApi.decodeFromString<TokenDto>(resposta)
            require(acesso.tokenType.equals("Bearer", ignoreCase = true) && acesso.accessToken.isNotBlank())
            api.token = acesso.accessToken
            val perfil = api.consultar<PerfilDto>("auth/me")
            require(perfil.id.isNotBlank())
            ContaSalva(url, perfil.id, perfil.email) to acesso.accessToken
        }

    private fun selecionar(
        conta: ContaSalva,
        acesso: String?,
    ) {
        armazenamento.salvar(CHAVE_CONEXAO, jsonApi.encodeToString(conta))
        token = acesso
        mutavel.value = EstadoConexao(conta = conta, revisao = estado.value.revisao + 1)
    }
}

private fun mensagemLogin(motivo: MotivoFalha): String =
    when (motivo) {
        MotivoFalha.SEM_CONEXAO -> "Sem conexão com a API. Confira a URL e o acesso à porta do Codespaces."
        MotivoFalha.SESSAO_EXPIRADA -> "E-mail ou senha inválidos, ou acesso ao servidor não autorizado."
        MotivoFalha.LISTA_DUPLICADA -> "Este e-mail já está cadastrado. Use Entrar."
        MotivoFalha.LISTA_INVALIDA -> "Confira o e-mail e a senha (12 a 128 caracteres no cadastro)."
        MotivoFalha.SERVIDOR_INDISPONIVEL -> "Servidor indisponível ou limite de tentativas. Aguarde e tente de novo."
        else -> "Resposta inválida. Confira se a URL aponta para a API, não para a página de login do GitHub."
    }
