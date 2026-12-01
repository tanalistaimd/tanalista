package br.ufrn.tanalista.data.local

/** Snapshot versionado e atômico, isolado por URL e identidade. Não armazena credenciais. */
interface ArmazenamentoLocal {
    fun ler(chave: String): String?

    fun salvar(
        chave: String,
        conteudo: String,
    )
}

class ArmazenamentoSqlDelight(
    private val banco: BancoLocal,
) : ArmazenamentoLocal {
    override fun ler(chave: String): String? = banco.cacheQueries.ler(chave).executeAsOneOrNull()

    override fun salvar(
        chave: String,
        conteudo: String,
    ) {
        banco.cacheQueries.salvar(chave, conteudo)
    }
}
