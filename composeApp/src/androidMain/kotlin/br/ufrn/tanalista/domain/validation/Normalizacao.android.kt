package br.ufrn.tanalista.domain.validation

import java.text.Normalizer
import java.util.Locale

// Android's regex engine rejects the (?U) flag, so Unicode spaces are listed
// explicitly. The class keeps desktop and Android collapsing the same set.
private val MARCAS_COMBINANTES = Regex("\\p{M}+")
private val ESPACOS = Regex("[\\s\\u0085\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000]+")

internal actual fun normalizarNomeUnicode(nome: String): String =
    Normalizer
        .normalize(nome, Normalizer.Form.NFD)
        .replace(MARCAS_COMBINANTES, "")
        .replace(ESPACOS, " ")
        .trim()
        .lowercase(Locale.ROOT)
