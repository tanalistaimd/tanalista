package br.ufrn.tanalista.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import br.ufrn.tanalista.data.RepositorioListasEmMemoria
import br.ufrn.tanalista.domain.DadosListas
import br.ufrn.tanalista.domain.FalhaRepositorio
import br.ufrn.tanalista.domain.MotivoFalha
import br.ufrn.tanalista.domain.RepositorioListas
import br.ufrn.tanalista.domain.model.ItemLista
import br.ufrn.tanalista.domain.model.ListaCompra
import br.ufrn.tanalista.presentation.item.ConteudoDetalhe
import br.ufrn.tanalista.presentation.item.ListaDetalheViewModel
import br.ufrn.tanalista.presentation.lista.ConteudoListas
import br.ufrn.tanalista.presentation.lista.ListasViewModel
import br.ufrn.tanalista.presentation.mercado.MercadoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsTurbineTest {
    private val lista = ListaCompra(id = 1, nome = "Compras da semana")
    private val leite = ItemLista(id = 1, listaId = lista.id, nome = "Leite", quantidade = 4.0)

    @Test
    fun `mostra carregamento enquanto espera e depois mostra as listas`() =
        runTest {
            val repositorio = RepositorioComCargaVirtual(DadosListas(listas = listOf(lista)))
            comViewModel({ ListasViewModel(repositorio) }) {
                estado.test {
                    assertEquals(EstadoTela.Carregando, awaitItem())
                    runCurrent()
                    expectNoEvents()

                    val conteudo = assertIs<EstadoTela.Sucesso<ConteudoListas>>(awaitItem()).conteudo
                    assertEquals(lista, conteudo.listas.single().lista)
                }
            }
        }

    @Test
    fun `mostra estado vazio depois de carregar sem listas`() =
        runTest {
            comViewModel({ ListasViewModel(RepositorioComCargaVirtual()) }) {
                estado.test {
                    assertEquals(EstadoTela.Carregando, awaitItem())
                    val conteudo = assertIs<EstadoTela.Vazio<ConteudoListas>>(awaitItem()).conteudo
                    assertTrue(conteudo.listas.isEmpty())
                }
            }
        }

    @Test
    fun `mostra erro de conexao ao carregar`() =
        runTest {
            verificarFalhaDeCarga(MotivoFalha.SEM_CONEXAO, "Sem conexão. Confira a rede e tente de novo.")
        }

    @Test
    fun `mostra erro de resposta invalida ao carregar`() =
        runTest {
            verificarFalhaDeCarga(MotivoFalha.RESPOSTA_INVALIDA, "O servidor retornou uma resposta inválida.")
        }

    @Test
    fun `mostra erro de servidor indisponivel ao carregar`() =
        runTest {
            verificarFalhaDeCarga(
                MotivoFalha.SERVIDOR_INDISPONIVEL,
                "O servidor está indisponível. Tente de novo mais tarde.",
            )
        }

    @Test
    fun `volta ao carregamento e mostra as listas quando a nova tentativa funciona`() =
        runTest {
            val repositorio = RepositorioComCargaVirtual(DadosListas(listas = listOf(lista)), MotivoFalha.SEM_CONEXAO)
            comViewModel({ ListasViewModel(repositorio) }) {
                estado.test {
                    assertEquals(EstadoTela.Carregando, awaitItem())
                    assertIs<EstadoTela.Erro>(awaitItem())

                    repositorio.falha = null
                    tentarDeNovo()

                    assertEquals(EstadoTela.Carregando, awaitItem())
                    val conteudo = assertIs<EstadoTela.Sucesso<ConteudoListas>>(awaitItem()).conteudo
                    assertEquals(lista, conteudo.listas.single().lista)
                }
            }
        }

    @Test
    fun `remover o ultimo item esvazia a lista e emite um unico evento para desfazer`() =
        runTest {
            val repositorio = RepositorioComCargaVirtual(DadosListas(listas = listOf(lista), itens = listOf(leite)))
            comViewModel({ ListaDetalheViewModel(lista.id, repositorio) }) {
                estado.test {
                    assertEquals(EstadoTela.Carregando, awaitItem())
                    val antes = assertIs<EstadoTela.Sucesso<ConteudoDetalhe>>(awaitItem()).conteudo
                    assertEquals(listOf(leite), antes.itens)

                    itensRemovidos.test {
                        expectNoEvents()
                        removerItem(leite)
                        assertEquals(leite, awaitItem())
                        runCurrent()
                        expectNoEvents()
                    }

                    val depois = assertIs<EstadoTela.Vazio<ConteudoDetalhe>>(awaitItem()).conteudo
                    assertTrue(depois.itens.isEmpty())
                    itensRemovidos.test { expectNoEvents() }
                }
            }
        }

    @Test
    fun `total muda ao salvar o preco encontrado e volta a zero ao desmarcar`() =
        runTest {
            val arroz = ItemLista(id = 2, listaId = lista.id, nome = "Arroz", quantidade = 3.0)
            val dados = DadosListas(listas = listOf(lista), itens = listOf(leite, arroz))
            val repositorio = RepositorioComCargaVirtual(dados)
            comViewModel({ MercadoViewModel(lista.id, repositorio) }) {
                val total = estado.mapNotNull { (it as? EstadoTela.Sucesso)?.conteudo?.totalCentavos }
                total.distinctUntilChanged().test {
                    assertEquals(0L, awaitItem())

                    iniciarEdicao(leite)
                    alterarPreco("6,29")
                    alterarQuantidade("2")
                    salvarRegistro()
                    assertEquals(1_258L, awaitItem())

                    desmarcar(leite)
                    assertEquals(0L, awaitItem())
                }
            }
        }

    private suspend fun TestScope.verificarFalhaDeCarga(
        motivo: MotivoFalha,
        mensagem: String,
    ) = comViewModel({ ListasViewModel(RepositorioComCargaVirtual(falha = motivo)) }) {
        estado.test {
            assertEquals(EstadoTela.Carregando, awaitItem())
            assertEquals(EstadoTela.Erro(mensagem), awaitItem())
        }
    }

    private suspend fun <T : ViewModel> TestScope.comViewModel(
        criar: () -> T,
        verificar: suspend T.() -> Unit,
    ) {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val viewModel = criar()
            try {
                viewModel.verificar()
            } finally {
                viewModel.viewModelScope.cancel()
            }
        } finally {
            Dispatchers.resetMain()
        }
    }
}

private class RepositorioComCargaVirtual(
    private val resposta: DadosListas = DadosListas(),
    var falha: MotivoFalha? = null,
    private val memoria: RepositorioListasEmMemoria = RepositorioListasEmMemoria(),
) : RepositorioListas by memoria {
    override suspend fun carregar() {
        delay(1.seconds)
        falha?.let { throw FalhaRepositorio(it) }
        memoria.substituir(resposta)
    }
}
