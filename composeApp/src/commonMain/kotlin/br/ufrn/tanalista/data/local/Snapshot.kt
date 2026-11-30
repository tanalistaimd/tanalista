package br.ufrn.tanalista.data.local

import br.ufrn.tanalista.data.remoto.ItemDto
import br.ufrn.tanalista.data.remoto.ListaDto
import br.ufrn.tanalista.domain.DadosListas
import br.ufrn.tanalista.domain.model.Categoria
import br.ufrn.tanalista.domain.model.Compra
import br.ufrn.tanalista.domain.model.ItemLista
import br.ufrn.tanalista.domain.model.ListaCompra
import br.ufrn.tanalista.domain.model.RegistroCompra
import br.ufrn.tanalista.domain.model.Unidade
import kotlinx.serialization.Serializable

@Serializable
internal data class Snapshot(
    val listas: List<ListaCache>,
    val itens: List<ItemCache>,
    val registros: List<RegistroCache>,
    val listasRemotas: Map<Int, ListaDto> = emptyMap(),
    val itensRemotos: Map<Int, ItemDto> = emptyMap(),
) {
    fun dados(): DadosListas {
        val itensLocais = itens.map { it.dominio() }
        val compras = mutableMapOf<Int, Compra>()
        registros.forEach { registro ->
            val item = itensLocais.first { it.id == registro.itemId }
            val compra = compras[item.listaId] ?: Compra(item.listaId)
            compras[item.listaId] = compra.marcarComprado(item, registro.dominio())
        }
        return DadosListas(listas.map { it.dominio() }, itensLocais, compras)
    }

    companion object {
        fun de(
            dados: DadosListas,
            listasRemotas: Map<Int, ListaDto>,
            itensRemotos: Map<Int, ItemDto>,
        ): Snapshot =
            Snapshot(
                listas = dados.listas.map { ListaCache(it.id, it.nome, it.atualizadaEm) },
                itens =
                    dados.itens.map {
                        ItemCache(it.id, it.listaId, it.nome, it.quantidade, it.unidade?.name, it.categoria?.name)
                    },
                registros =
                    dados.itens.mapNotNull { item ->
                        dados.compras[item.listaId]?.registroDoItem(item)?.let {
                            RegistroCache(item.id, it.precoUnitarioCentavos, it.quantidadeMilesimos)
                        }
                    },
                listasRemotas = listasRemotas,
                itensRemotos = itensRemotos,
            )
    }
}

@Serializable
internal data class ListaCache(
    val id: Int,
    val nome: String,
    val atualizadaEm: Long,
) {
    fun dominio(): ListaCompra = ListaCompra(id, nome, atualizadaEm)
}

@Serializable
internal data class ItemCache(
    val id: Int,
    val listaId: Int,
    val nome: String,
    val quantidade: Double?,
    val unidade: String?,
    val categoria: String?,
) {
    fun dominio(): ItemLista =
        ItemLista(id, listaId, nome, quantidade, unidade?.let(Unidade::valueOf), categoria?.let(Categoria::valueOf))
}

@Serializable
internal data class RegistroCache(
    val itemId: Int,
    val preco: Int,
    val quantidade: Int,
) {
    fun dominio(): RegistroCompra = RegistroCompra(preco, quantidade)
}
