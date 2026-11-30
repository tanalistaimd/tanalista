package br.ufrn.tanalista.domain.validation

import java.text.Normalizer
import java.util.Locale

internal actual fun normalizarNomeUnicode(nome: String): String =
    Normalizer
        .normalize(nome, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace(Regex("(?U)\\s+"), " ")
        .trim()
        .lowercase(Locale.ROOT)
