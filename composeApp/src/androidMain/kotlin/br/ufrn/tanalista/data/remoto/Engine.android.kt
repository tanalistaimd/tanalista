package br.ufrn.tanalista.data.remoto

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp

internal actual fun criarEngine(): HttpClientEngine = OkHttp.create()
