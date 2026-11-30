package br.ufrn.tanalista

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavUri
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import br.ufrn.tanalista.data.local.ArmazenamentoLocal
import br.ufrn.tanalista.data.remoto.criarCliente
import br.ufrn.tanalista.presentation.conexao.ConexaoAplicacao
import br.ufrn.tanalista.presentation.conexao.ConexaoScreen
import br.ufrn.tanalista.presentation.item.ListaDetalheDestino
import br.ufrn.tanalista.presentation.lista.ListasDestino
import br.ufrn.tanalista.presentation.mercado.MercadoDestino
import br.ufrn.tanalista.presentation.navigation.BASE_DEEP_LINK_LISTA
import br.ufrn.tanalista.presentation.navigation.ExternalUriHandler
import br.ufrn.tanalista.presentation.navigation.ListaDetalheRota
import br.ufrn.tanalista.presentation.navigation.ListasRota
import br.ufrn.tanalista.presentation.navigation.MercadoRota
import br.ufrn.tanalista.presentation.tema.TaNaListaTema
import io.ktor.client.HttpClient
import kotlinx.coroutines.cancel
import org.koin.compose.KoinContext
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication

@Composable
fun App(
    armazenamento: ArmazenamentoLocal,
    urlApiFixa: String? = null,
) {
    val cliente = remember { criarCliente() }
    AplicacaoComCliente(armazenamento, cliente, urlApiFixa)
}

@Composable
internal fun AplicacaoComCliente(
    armazenamento: ArmazenamentoLocal,
    cliente: HttpClient,
    urlApiFixa: String? = null,
) {
    val conexao = remember { ConexaoAplicacao(armazenamento, cliente, urlApiFixa) }
    val estado by conexao.estado.collectAsStateWithLifecycle()
    var configurando by remember(estado.revisao) {
        mutableStateOf(urlApiFixa != null && estado.conta.url.isNotBlank() && estado.conta.usuarioId.isBlank())
    }
    DisposableEffect(conexao) {
        onDispose {
            conexao.viewModelScope.cancel()
            cliente.close()
        }
    }
    TaNaListaTema {
        Scaffold { espacoSistema ->
            Column(Modifier.padding(espacoSistema)) {
                if (configurando) {
                    ConexaoScreen(
                        estado,
                        conexao::entrar,
                        conexao::usarLocal,
                        { configurando = false },
                        urlApiFixa,
                    )
                } else {
                    key(estado.revisao, estado.conta) {
                        val repositorio = remember { conexao.repositorio() }
                        val koin =
                            remember {
                                koinApplication {
                                    modules(moduloComRepositorio { repositorio })
                                }.koin
                            }
                        val owner =
                            remember {
                                object : ViewModelStoreOwner {
                                    override val viewModelStore = ViewModelStore()
                                }
                            }
                        DisposableEffect(koin, owner) {
                            onDispose {
                                owner.viewModelStore.clear()
                                koin.close()
                            }
                        }
                        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                            KoinContext(koin) {
                                Row {
                                    TextButton(onClick = { configurando = true }) { Text("API e conta") }
                                    Text(if (estado.conta.url.isEmpty()) "Modo local" else estado.conta.email)
                                }
                                NavegacaoApp()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavegacaoApp(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    DisposableEffect(navController) {
        ExternalUriHandler.ouvinte = { uri -> navController.navigate(NavUri(uri)) }
        onDispose { ExternalUriHandler.ouvinte = null }
    }

    NavHost(
        navController = navController,
        startDestination = ListasRota,
        modifier = modifier,
    ) {
        composable<ListasRota> {
            ListasDestino(
                viewModel = koinViewModel(),
                onAbrirLista = { lista -> navController.navigate(ListaDetalheRota(lista.id)) },
                onAbrirMercado = { lista -> navController.navigate(MercadoRota(lista.id)) },
            )
        }
        composable<ListaDetalheRota>(
            deepLinks = listOf(navDeepLink<ListaDetalheRota>(basePath = BASE_DEEP_LINK_LISTA)),
        ) { entrada ->
            val rota = entrada.toRoute<ListaDetalheRota>()
            ListaDetalheDestino(
                viewModel = koinViewModel(parameters = { parametersOf(rota.listaId) }),
                onVoltar = { navController.popBackStack() },
            )
        }
        composable<MercadoRota> { entrada ->
            val rota = entrada.toRoute<MercadoRota>()
            MercadoDestino(
                viewModel = koinViewModel(parameters = { parametersOf(rota.listaId) }),
                onVoltar = { navController.popBackStack() },
            )
        }
    }
}
