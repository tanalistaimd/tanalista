package br.ufrn.tanalista.domain.validation

import br.ufrn.tanalista.domain.model.ListaCompra
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListaCompraValidatorTest {
    @Test
    fun `normaliza caracteres decompostos e espacos Unicode como o servidor`() {
        assertEquals("cafe do mes", ListaCompraValidator.normalizarNome(" CAFe\u0301\u00a0DO  MÊS "))
    }

    @Test
    fun `colapsa espacos Unicode sem depender de flag de regex`() {
        assertEquals(
            "leite condensado",
            ListaCompraValidator.normalizarNome("Leite\u0085\u3000condensado\u202F "),
        )
        assertEquals(
            "arroz integral",
            ListaCompraValidator.normalizarNome("\u00a0ARROZ\u2009INTEGRAL\u00a0"),
        )
    }

    @Test
    fun `deve normalizar nome removendo acentos maiusculas e espacos extras`() {
        val resultado =
            ListaCompraValidator.normalizarNome(
                "  COMPRAS   DO   MÊS  ",
            )

        assertEquals(
            "compras do mes",
            resultado,
        )
    }

    @Test
    fun `nome vazio deve ser invalido`() {
        assertFalse(
            ListaCompraValidator.nomeEhValido("   "),
        )
    }

    @Test
    fun `nome preenchido deve ser valido`() {
        assertTrue(
            ListaCompraValidator.nomeEhValido("Compras"),
        )
    }

    @Test
    fun `nome pode ter exatamente 60 caracteres apos remover espacos externos`() {
        assertTrue(ListaCompraValidator.nomeEhValido(" ${"a".repeat(60)} "))
    }

    @Test
    fun `nome com mais de 60 caracteres deve ser invalido`() {
        assertFalse(ListaCompraValidator.nomeEhValido("a".repeat(61)))
    }

    @Test
    fun `deve identificar lista duplicada pelo nome normalizado`() {
        val listasExistentes =
            listOf(
                ListaCompra(
                    id = 1,
                    nome = "Compras do Mês",
                ),
            )

        val resultado =
            ListaCompraValidator.nomeJaExiste(
                nome = "  COMPRAS   DO MES ",
                listasExistentes = listasExistentes,
            )

        assertTrue(resultado)
    }

    @Test
    fun `deve permitir nome que ainda nao existe`() {
        val listasExistentes =
            listOf(
                ListaCompra(
                    id = 1,
                    nome = "Compras do Mês",
                ),
            )

        val resultado =
            ListaCompraValidator.nomeJaExiste(
                nome = "Material Escolar",
                listasExistentes = listasExistentes,
            )

        assertFalse(resultado)
    }
}
