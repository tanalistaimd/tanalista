package br.ufrn.tanalista.data.remoto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
internal data class PaginaDto<T>(
    val items: List<T>,
    val page: Int,
    val size: Int,
    val total: Long,
)

@Serializable
internal data class ListaDto(
    val id: String,
    val donoId: String,
    val nome: String,
    val atualizadaEm: String,
)

@Serializable
internal data class ItemDto(
    val id: String,
    val listaId: String,
    val nome: String,
    val quantidade: Double? = null,
    val unidade: String? = null,
    val categoria: String? = null,
    val precoEstimado: JsonElement? = null,
)

@Serializable
internal data class NomeDto(
    val nome: String,
)

@Serializable
internal data class DadosItemDto(
    val nome: String,
    val quantidade: Double?,
    val unidade: String?,
    val categoria: String?,
)

@Serializable
internal data class CredenciaisDto(
    val email: String,
    val senha: String,
) {
    override fun toString(): String = "CredenciaisDto[omitidas]"
}

@Serializable
internal data class TokenDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String,
    @SerialName("expires_in") val expiresIn: Long,
) {
    override fun toString(): String = "TokenDto[omitido]"
}

@Serializable
internal data class PerfilDto(
    val id: String,
    val email: String,
)
