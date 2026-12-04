package com.goianinho.medicina.ui.home

import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.ui.comum.Carga
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Date

class HomeRegrasTest {
    @Test fun contador_listaQueFalhouMostraTraco() = assertEquals("–", textoDoContador(0, true))

    @Test fun contador_listaOkMostraNumero() = assertEquals("0", textoDoContador(0, false))

    @Test fun aviso_primeiroErro() = assertEquals("b",
        avisoDasListas(Carga.Pronto(1), Carga.Erro("b"), Carga.Erro("c")))
    @Test fun aviso_semErro() = assertNull(avisoDasListas(Carga.Pronto(1), Carga.Carregando))
    @Test fun carregando() = assertTrue(algumaCarregando(Carga.Pronto(1), Carga.Carregando))
    @Test fun data() = assertEquals("Quinta, 23/10", dataDeHoje(LocalDate.of(2025, 10, 23)))

    private val agora = Date(1_800_000_000_000)
    private fun emMinutos(min: Long) = Timestamp(Date(agora.time + min * 60_000))

    @Test fun consultaDoDia_ignoraCancelada() {
        val cancelada = Consulta(id = "c", status = "cancelada", dataHora = emMinutos(10))
        val agendada = Consulta(id = "a", dataHora = emMinutos(120))
        assertEquals("a" to "PRÓXIMA", consultaDoDia(listOf(cancelada, agendada), agora).let { it.first?.id to it.second })
    }

    @Test fun consultaDoDia_jaComecou_ehAgora() {
        val emAndamento = Consulta(id = "x", dataHora = emMinutos(-10))
        assertEquals("x" to "AGORA", consultaDoDia(listOf(emAndamento), agora).let { it.first?.id to it.second })
    }

    @Test fun consultaDoDia_vazia() = assertEquals(null to "PRÓXIMA", consultaDoDia(emptyList(), agora))
}
