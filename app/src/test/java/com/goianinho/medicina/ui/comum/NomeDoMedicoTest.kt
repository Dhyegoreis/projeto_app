package com.goianinho.medicina.ui.comum

import org.junit.Assert.assertEquals
import org.junit.Test

class NomeDoMedicoTest {
    @Test fun semTitulo() = assertEquals("Dr. Fulano", nomeDoMedico("Fulano"))
    @Test fun comDr() = assertEquals("Dr. Fulano", nomeDoMedico(" Dr. Fulano "))
    @Test fun comDra() = assertEquals("Dra. Ana", nomeDoMedico("Dra. Ana"))
    @Test fun minusculo() = assertEquals("dra. ana", nomeDoMedico(" dra. ana "))
    @Test fun drSemPonto() = assertEquals("Dr Fulano", nomeDoMedico("Dr Fulano"))
    @Test fun maiusculo() = assertEquals("DR. X", nomeDoMedico("DR. X"))
    @Test fun vazioEEspacos() = assertEquals(listOf("Doutor(a)", "Doutor(a)"), listOf("", "   ").map(::nomeDoMedico))
    @Test fun soTitulo() = assertEquals(
        List(6) { "Doutor(a)" },
        listOf("Dr.", "Dra.", "Dr", "dra", " DR. ", " dra ").map(::nomeDoMedico)
    )
}
