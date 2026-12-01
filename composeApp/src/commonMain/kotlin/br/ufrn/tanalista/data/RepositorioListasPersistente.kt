package br.ufrn.tanalista.data

import br.ufrn.tanalista.data.local.ArmazenamentoLocal
import br.ufrn.tanalista.data.local.Snapshot
import br.ufrn.tanalista.data.remoto.ClienteApi
import br.ufrn.tanalista.data.remoto.DadosItemDto
import br.ufrn.tanalista.data.remoto.ItemDto
import br.ufrn.tanalista.data.remoto.ListaDto
import br.ufrn.tanalista.data.remoto.NomeDto
import br.ufrn.tanalista.data.remoto.jsonApi
import br.ufrn.tanalista.data.remoto.traduzirFalha
import br.ufrn.tanalista.domain.DadosItem
import br.ufrn.tanalista.domain.DadosListas
import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import br.ufrn.tanalista.domain.RepositorioListas
import br.ufrn.tanalista.domain.model.Categoria
import br.ufrn.tanalista.domain.model.ItemLista
import br.ufrn.tanalista.domain.model.ListaCompra
import br.ufrn.tanalista.domain.model.RegistroCompra
import br.ufrn.tanalista.domain.model.Unidade
import io.ktor.http.HttpMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.Uuid

private const val AVISO_CACHE = "Conteúdo salvo, possivelmente desatualizado. Use Atualizar para tentar a rede."

/**
 * A interface mantém os IDs locais usados na navegação existente. O snapshot preserva
 * o vínculo inteiro ↔ UUID (não há hashes nem conversão de UUID para Int).
 * Uma atualização completa só substitui o cache depois de buscar todas as páginas.
 */
@Suppress("TooManyFunctions")
internal class RepositorioListasPersistente(
    private val armazenamento: ArmazenamentoLocal,
    private val chave: String,
    private val api: ClienteApi? = null,
) : RepositorioListas {
    private val local = RepositorioListasEmMemoria()
    private val mutex = Mutex()
    private var inicializado = false
    private var possuiCache = false
    private var listasRemotas = mutableMapOf<Int, ListaDto>()
    private var itensRemotos = mutableMapOf<Int, ItemDto>()
    override val dados = local.dados

    override suspend fun carregar() =
        executar {
            if (api == null) return@executar
            try {
                exigirSessao()
                atualizarDaRede()
                persistir()
            } catch (falha: FalhaRepositorio) {
                if (!possuiCache || falha.motivo == MotivoFalha.ARMAZENAMENTO) throw falha
                val aviso =
                    when (falha.motivo) {
                        MotivoFalha.SESSAO_EXPIRADA -> "$AVISO_CACHE Entre novamente em API e conta."
                        MotivoFalha.SEM_CONEXAO -> "$AVISO_CACHE Sem conexão."
                        MotivoFalha.SERVIDOR_INDISPONIVEL -> "$AVISO_CACHE Servidor indisponível."
                        else -> "$AVISO_CACHE Resposta inválida."
                    }
                local.substituir(dados.value.copy(aviso = aviso))
            }
        }

    override suspend fun criarLista(nome: String) =
        escrever(
            remoto = {
                val lista = receberLista(HttpMethod.Post, "listas", nome)
                require(listasRemotas.values.none { it.id == lista.id })
                val id = (listasRemotas.keys.maxOrNull() ?: 0) + 1
                val dominio = lista.dominio(id)
                listasRemotas[id] = lista
                local.substituir(dados.value.copy(listas = dados.value.listas + dominio))
            },
            falso = { local.criarLista(nome) },
        )

    override suspend fun renomearLista(
        listaId: Int,
        nome: String,
    ) = escrever(
        remoto = {
            val lista = receberLista(HttpMethod.Patch, caminhoLista(listaId), nome)
            require(lista.id == listasRemotas.getValue(listaId).id)
            val dominio = lista.dominio(listaId)
            listasRemotas[listaId] = lista
            local.substituir(
                dados.value.copy(
                    listas =
                        dados.value.listas.map {
                            if (it.id ==
                                listaId
                            ) {
                                dominio
                            } else {
                                it
                            }
                        },
                ),
            )
        },
        falso = { local.renomearLista(listaId, nome) },
    )

    override suspend fun excluirLista(listaId: Int) =
        escrever(
            remoto = {
                apiObrigatoria().enviar(HttpMethod.Delete, caminhoLista(listaId))
                local.excluirLista(listaId)
                // Preserva o maior ID já alocado; IDs nunca são reaproveitados nesta origem.
            },
            falso = { local.excluirLista(listaId) },
        )

    override suspend fun adicionarItem(
        listaId: Int,
        item: DadosItem,
    ) = escrever(
        item = true,
        remoto = { criarItemRemoto(listaId, item) },
        falso = { local.adicionarItem(listaId, item) },
    )

    override suspend fun editarItem(
        item: ItemLista,
        novosDados: DadosItem,
    ) = escrever(
        item = true,
        remoto = {
            verificarItem(item)
            val anterior = itensRemotos.getValue(item.id)
            val dto =
                DadosItemDto(
                    novosDados.nome,
                    novosDados.quantidade,
                    if (novosDados.unidade == item.unidade) anterior.unidade else novosDados.unidade?.name,
                    if (novosDados.categoria == item.categoria) anterior.categoria else novosDados.categoria?.name,
                )
            val resposta = apiObrigatoria().enviar(HttpMethod.Patch, caminhoItem(item), jsonApi.encodeToString(dto))
            val atualizado = jsonApi.decodeFromString<ItemDto>(resposta)
            require(atualizado.id == anterior.id)
            substituirItem(item.id, atualizado, item.listaId)
        },
        falso = { local.editarItem(item, novosDados) },
    )

    override suspend fun removerItem(item: ItemLista) =
        escrever(
            item = true,
            remoto = {
                verificarItem(item)
                apiObrigatoria().enviar(HttpMethod.Delete, caminhoItem(item))
                local.removerItem(item)
            },
            falso = { local.removerItem(item) },
        )

    override suspend fun restaurarItem(item: ItemLista) =
        escrever(
            item = true,
            remoto = {
                val anteriores = itensRemotos[item.id]
                val dto =
                    DadosItemDto(
                        item.nome,
                        item.quantidade,
                        anteriores?.unidade ?: item.unidade?.name,
                        anteriores?.categoria ?: item.categoria?.name,
                    )
                val resposta =
                    apiObrigatoria().enviar(
                        HttpMethod.Post,
                        "${caminhoLista(item.listaId)}/itens",
                        JsonObject(
                            jsonApi.encodeToJsonElement(dto).jsonObject +
                                listOfNotNull(anteriores?.precoEstimado?.let { "precoEstimado" to it }).toMap(),
                        ).toString(),
                    )
                substituirItem(item.id, jsonApi.decodeFromString<ItemDto>(resposta), item.listaId)
            },
            falso = { local.restaurarItem(item) },
        )

    override suspend fun gravarRegistro(
        item: ItemLista,
        registro: RegistroCompra?,
    ) = executar {
        alterarLocal { local.gravarRegistro(item, registro) }
    }

    private suspend fun escrever(
        item: Boolean = false,
        remoto: suspend () -> Unit,
        falso: suspend () -> Unit,
    ) = executar {
        if (api == null) {
            alterarLocal(falso)
        } else {
            exigirSessao()
            traduzirFalha(item, remoto)
            // A escrita já foi confirmada pelo servidor. Falha de disco não deve sugerir repetir POST.
            try {
                persistir()
            } catch (_: FalhaRepositorio) {
                local.substituir(
                    dados.value.copy(aviso = "Salvo no servidor, mas não no aparelho. Atualize antes de fechar."),
                )
            }
        }
    }

    private suspend fun alterarLocal(acao: suspend () -> Unit) {
        val anterior = dados.value
        try {
            acao()
            persistir()
        } catch (falha: FalhaRepositorio) {
            local.substituir(anterior)
            throw falha
        }
    }

    private suspend fun executar(acao: suspend () -> Unit) =
        withContext(Dispatchers.Default) {
            mutex.withLock {
                inicializar()
                acao()
            }
        }

    @Suppress("TooGenericExceptionCaught") // Drivers Android/JDBC têm tipos de erro diferentes.
    private fun inicializar() {
        if (inicializado) return
        try {
            armazenamento.ler(chave)?.let {
                val snapshot = jsonApi.decodeFromString<Snapshot>(it)
                listasRemotas = snapshot.listasRemotas.toMutableMap()
                itensRemotos = snapshot.itensRemotos.toMutableMap()
                local.substituir(snapshot.dados().copy(aviso = if (api == null) null else AVISO_CACHE))
                possuiCache = true
            }
            inicializado = true
        } catch (falha: Exception) {
            throw FalhaRepositorio(MotivoFalha.ARMAZENAMENTO, falha)
        }
    }

    @Suppress("TooGenericExceptionCaught") // Traduz falhas de serialização e de ambos os drivers.
    private fun persistir() {
        try {
            val snapshot = Snapshot.de(dados.value, listasRemotas, itensRemotos)
            armazenamento.salvar(chave, jsonApi.encodeToString(snapshot))
            possuiCache = true
        } catch (falha: Exception) {
            throw FalhaRepositorio(MotivoFalha.ARMAZENAMENTO, falha)
        }
    }

    private suspend fun atualizarDaRede() =
        traduzirFalha {
            val listas = apiObrigatoria().paginas<ListaDto>("listas")
            require(listas.map { it.id }.distinct().size == listas.size)
            val uuidsItens = mutableSetOf<String>()
            val novosItens = mutableMapOf<Int, ItemDto>()
            val novasListas = mutableMapOf<Int, ListaDto>()
            var proximaLista = (listasRemotas.keys.maxOrNull() ?: 0) + 1
            var proximoItem = (itensRemotos.keys.maxOrNull() ?: 0) + 1
            listas.forEach { lista ->
                validarUuid(lista.id)
                val id = listasRemotas.entries.find { it.value.id == lista.id }?.key ?: proximaLista++
                novasListas[id] = lista
                apiObrigatoria().paginas<ItemDto>("listas/${lista.id}/itens").forEach { item ->
                    validarUuid(item.id)
                    require(item.listaId == lista.id)
                    require(uuidsItens.add(item.id))
                    val itemId = itensRemotos.entries.find { it.value.id == item.id }?.key ?: proximoItem++
                    require(novosItens.put(itemId, item) == null)
                }
            }
            require(novasListas.size == listas.size)
            val itens =
                novosItens.map { (id, item) ->
                    val listaId = novasListas.entries.first { it.value.id == item.listaId }.key
                    item.dominio(id, listaId)
                }
            val compras =
                dados.value.compras
                    .filterKeys { it in novasListas }
                    .mapValues { (id, compra) -> compra.limitarA(itens.filter { it.listaId == id }) }
            val atualizados = DadosListas(novasListas.map { (id, lista) -> lista.dominio(id) }, itens, compras)
            // Mantém vínculos antigos para não reutilizar IDs de destinos removidos.
            listasRemotas.putAll(novasListas)
            itensRemotos.putAll(novosItens)
            local.substituir(atualizados)
        }

    private suspend fun receberLista(
        metodo: HttpMethod,
        caminho: String,
        nome: String,
    ): ListaDto =
        jsonApi
            .decodeFromString<ListaDto>(
                apiObrigatoria().enviar(metodo, caminho, jsonApi.encodeToString(NomeDto(nome))),
            ).also { validarUuid(it.id) }

    private suspend fun criarItemRemoto(
        listaId: Int,
        item: DadosItem,
    ) {
        val dto = DadosItemDto(item.nome, item.quantidade, item.unidade?.name, item.categoria?.name)
        val resposta =
            apiObrigatoria().enviar(
                HttpMethod.Post,
                "${caminhoLista(listaId)}/itens",
                jsonApi.encodeToString(dto),
            )
        val id = (itensRemotos.keys.maxOrNull() ?: 0) + 1
        substituirItem(id, jsonApi.decodeFromString<ItemDto>(resposta), listaId)
    }

    private fun substituirItem(
        id: Int,
        dto: ItemDto,
        listaId: Int,
    ) {
        validarUuid(dto.id)
        require(dto.listaId == listasRemotas.getValue(listaId).id)
        val item = dto.dominio(id, listaId)
        itensRemotos[id] = dto
        local.substituir(
            dados.value.copy(
                itens = dados.value.itens.filterNot { it.id == id } + item,
                listas =
                    dados.value.listas.map {
                        if (it.id == listaId) it.copy(atualizadaEm = Clock.System.now().toEpochMilliseconds()) else it
                    },
            ),
        )
    }

    private fun caminhoLista(id: Int): String =
        "listas/${listasRemotas[id]?.id ?: throw FalhaRepositorio(MotivoFalha.LISTA_INEXISTENTE)}"

    private fun caminhoItem(item: ItemLista): String =
        "${caminhoLista(item.listaId)}/itens/" +
            (itensRemotos[item.id]?.id ?: throw FalhaRepositorio(MotivoFalha.ITEM_INEXISTENTE))

    private fun verificarItem(item: ItemLista) {
        if (dados.value.itens.find { it.id == item.id } != item) throw FalhaRepositorio(MotivoFalha.ITEM_MODIFICADO)
    }

    private fun apiObrigatoria(): ClienteApi = checkNotNull(api)

    private fun exigirSessao() {
        if (apiObrigatoria().token == null) throw FalhaRepositorio(MotivoFalha.SESSAO_EXPIRADA)
    }
}

private fun ListaDto.dominio(idLocal: Int): ListaCompra {
    require(nome.isNotBlank())
    return ListaCompra(idLocal, nome, Instant.parse(atualizadaEm).toEpochMilliseconds())
}

private fun ItemDto.dominio(
    idLocal: Int,
    listaLocal: Int,
): ItemLista {
    require(quantidade == null || quantidade.isFinite() && quantidade > 0)
    require(nome.isNotBlank())
    return ItemLista(
        idLocal,
        listaLocal,
        nome,
        quantidade,
        unidade?.let { valor -> Unidade.entries.find { it.name == valor || it.medida == valor } ?: Unidade.OUTROS },
        categoria?.let { valor ->
            Categoria.entries.find { it.name == valor || it.classe == valor } ?: Categoria.OUTROS
        },
    )
}

@OptIn(kotlin.uuid.ExperimentalUuidApi::class)
private fun validarUuid(valor: String) {
    Uuid.parse(valor)
}
