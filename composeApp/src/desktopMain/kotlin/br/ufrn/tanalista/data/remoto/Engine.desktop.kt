package br.ufrn.tanalista.data.remoto

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.cio.CIO

internal actual fun criarEngine(): HttpClientEngine = CIO.create()
