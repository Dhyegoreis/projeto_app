package com.goianinho.medicina.ui.documentos

import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Documento
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.Date

class AbasRevisaoTest {
    private fun hoje(hhmm: String): Date {
        val (h, m) = hhmm.split(":").map { it.toInt() }
        return Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 4, h, m, 0); set(Calendar.MILLISECOND, 0)
        }.time
    }

    private fun agora(hhmm: String) = hoje(hhmm)
    private fun doc(pac: String, segundos: Long) = Documento(id = "d$pac$segundos", pacienteId = pac, enviadoEm = Timestamp(segundos, 0))
    private fun consulta(pac: String, hhmm: String, status: String = "agendada") =
        Consulta(pacienteId = pac, dataHora = Timestamp(hoje(hhmm)), status = status)

    @Test fun rotuloComHora() = assertEquals(listOf(AbaRevisao("a", "Ana · 09:30")), abasDaRevisao(listOf(doc("a", 1)), mapOf("a" to "Ana"), listOf(consulta("a", "09:30")), agora("08:00")))
    @Test fun semConsultaSoNome() = assertEquals("Bia", abasDaRevisao(listOf(doc("b", 1)), mapOf("b" to "Bia"), emptyList(), agora("08:00")).single().rotulo)
    @Test fun consultaTerminadaSoNome() = assertEquals("Ana", abasDaRevisao(listOf(doc("a", 1)), mapOf("a" to "Ana"), listOf(consulta("a", "07:00")), agora("08:00")).single().rotulo)
    @Test fun noMinutoFinalAindaVale() = assertEquals("Ana · 07:30", abasDaRevisao(listOf(doc("a", 1)), mapOf("a" to "Ana"), listOf(consulta("a", "07:30")), agora("08:00")).single().rotulo)
    @Test fun canceladaNaoConta() = assertEquals("Ana", abasDaRevisao(listOf(doc("a", 1)), mapOf("a" to "Ana"), listOf(consulta("a", "09:30", status = "cancelada")), agora("08:00")).single().rotulo)
    @Test fun duasConsultasPegaAMaisCedoQueNaoTerminou() = assertEquals("Ana · 10:00", abasDaRevisao(listOf(doc("a", 1)), mapOf("a" to "Ana"), listOf(consulta("a", "14:00"), consulta("a", "10:00")), agora("08:00")).single().rotulo)
    @Test fun umaAbaPorPaciente() = assertEquals(1, abasDaRevisao(listOf(doc("a", 1), doc("a", 2)), mapOf("a" to "Ana"), emptyList(), agora("08:00")).size)
    @Test fun ordemHoraDepoisDocMaisAntigo() = assertEquals(listOf("c", "a", "b", "d"), abasDaRevisao(listOf(doc("b", 5), doc("d", 9), doc("a", 1), doc("c", 7)), mapOf(), listOf(consulta("a", "14:00"), consulta("c", "09:30")), agora("08:00")).map { it.pacienteId })
    @Test fun semNomeUsaPaciente() = assertEquals("Paciente", abasDaRevisao(listOf(doc("x", 1)), emptyMap(), emptyList(), agora("08:00")).single().rotulo)
    @Test fun selecaoQueSumiuVaiParaPrimeira() = assertEquals("b", abaValida("a", listOf(AbaRevisao("b", "B"), AbaRevisao("c", "C"))))
    @Test fun selecaoQueExisteFica() = assertEquals("c", abaValida("c", listOf(AbaRevisao("b", "B"), AbaRevisao("c", "C"))))
    @Test fun semAbasNulo() = assertNull(abaValida("a", emptyList()))

    private fun em(dia: Int, hhmm: String) = Calendar.getInstance().apply {
        val (h, m) = hhmm.split(":").map { it.toInt() }
        set(2026, Calendar.DECEMBER, dia, h, m, 0)
    }.time

    @Test fun enviadoHoje() = assertEquals("hoje, 07:42", quandoEnviado(em(4, "07:42"), em(4, "20:00")))
    @Test fun enviadoOntemMesmoPassadoDe24h() = assertEquals("ontem, 07:42", quandoEnviado(em(3, "07:42"), em(4, "07:00")))
    @Test fun enviadoAntes() = assertEquals("01/12, 07:42", quandoEnviado(em(1, "07:42"), em(4, "07:00")))
    @Test fun enviadoSemData() = assertEquals("", quandoEnviado(null, em(4, "07:00")))
}
