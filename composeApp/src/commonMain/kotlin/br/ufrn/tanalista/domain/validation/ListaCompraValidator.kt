package br.ufrn.tanalista.domain.validation

import br.ufrn.tanalista.domain.model.ListaCompra

object ListaCompraValidator {
    const val LIMITE_NOME = 60

    /**
     * Normaliza o nome de uma lista para permitir comparações consistentes.
     *
     * Remove espaços extras, converte o texto para minúsculas e substitui
     * caracteres acentuados por versões sem acento.
     *
     * @param nome Nome informado pelo usuário.
     * @return Nome normalizado para comparação.
     */
    fun normalizarNome(nome: String): String = normalizarNomeUnicode(nome)

    /**
     * Verifica se o nome informado contém algum conteúdo válido.
     *
     * @param nome Nome digitado no formulário.
     * @return `true` quando o nome possui conteúdo diferente de espaços.
     */
    fun nomeEhValido(nome: String): Boolean = nome.isNotBlank() && nome.trim().length <= LIMITE_NOME

    /**
     * Verifica se já existe uma lista com o mesmo nome normalizado.
     *
     * A comparação ignora diferenças de maiúsculas, acentos e espaços extras.
     *
     * @param nome Nome que será verificado.
     * @param listasExistentes Listas já cadastradas.
     * @return `true` quando já existe uma lista equivalente.
     */

    fun nomeJaExiste(
        nome: String,
        listasExistentes: List<ListaCompra>,
    ): Boolean =
        normalizarNome(nome).let { nomeNormalizado ->
            listasExistentes.any { lista ->
                normalizarNome(lista.nome) == nomeNormalizado
            }
        }
}

internal expect fun normalizarNomeUnicode(nome: String): String
