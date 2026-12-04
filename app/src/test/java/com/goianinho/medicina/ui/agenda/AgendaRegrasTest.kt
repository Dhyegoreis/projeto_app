package com.goianinho.medicina.ui.agenda

import com.goianinho.medicina.data.model.Usuario
import com.goianinho.medicina.ui.comum.ERRO_SEM_MEDICO
import com.goianinho.medicina.ui.comum.ERRO_SESSAO_EXPIRADA
import com.goianinho.medicina.data.model.Horario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class AgendaRegrasTest {
    @Test fun semSessao() = assertEquals(PerfilAgenda.Erro(ERRO_SESSAO_EXPIRADA), avaliarPerfilPaciente(null, null))

    @Test fun semMedico() = assertEquals(
        PerfilAgenda.Erro(ERRO_SEM_MEDICO),
        avaliarPerfilPaciente("p1", Result.success(Usuario(uid = "p1", perfil = "paciente", medicoId = " ")))
    )

    @Test fun medicoVazio() = assertEquals(
        PerfilAgenda.Erro(ERRO_SEM_MEDICO),
        avaliarPerfilPaciente("p1", Result.success(Usuario(uid = "p1", perfil = "paciente", medicoId = "")))
    )

    @Test fun falhaNoPerfil() = assertEquals(
        PerfilAgenda.Erro("Algo deu errado. Tente de novo."),
        avaliarPerfilPaciente("p1", Result.failure(IllegalStateException()))
    )

    @Test fun ok() = assertEquals(
        PerfilAgenda.Pronto("p1", "m1"),
        avaliarPerfilPaciente("p1", Result.success(Usuario(uid = "p1", perfil = "paciente", medicoId = "m1")))
    )

    @Test fun briefing() = assertEquals(
        listOf(
            "Resumo do paciente aguardando sua revisão.",
            "Nenhum resumo pendente para esta consulta.",
            "Status do resumo indisponível."
        ),
        listOf(true, false, null).map(::briefingDaConsulta)
    )

    @Test fun dica() = assertEquals(
        "Confira o resumo e os documentos do paciente antes da consulta.",
        DICA_ENGAJAMENTO
    )

    @Test fun statusResumo() = assertEquals(listOf(true, false, null),
        listOf(setOf("p1"), setOf("p2"), null).map { statusDoResumo("p1", it) })

    private fun em(ano: Int, mes: Int, dia: Int, hora: Int = 0, min: Int = 0): Date =
        Calendar.getInstance().apply { clear(); set(ano, mes - 1, dia, hora, min, 0) }.time

    @Test fun horaInvalidaDevolveNull() =
        assertNull(horarioUiValido(Horario(id = "h1", data = "2026-12-04", hora = "25:99")))

    @Test fun horarioValidoMontaOInstante() {
        val ui = horarioUiValido(Horario(id = "h1", data = "2026-12-04", hora = "09:30"))
        assertNotNull(ui)
        assertEquals(em(2026, 12, 4, 9, 30), ui!!.instante)
        assertEquals("09:30", ui.hora)
    }

    private fun horarioUi(dia: String, hora: String) =
        horarioUiValido(Horario(id = "h", data = dia, hora = hora))!!

    @Test fun horarioDeHojeQueJaPassouEFiltrado() {
        val agora = em(2026, 12, 4, 10, 0)
        assertFalse(horarioAindaValeAPena(horarioUi("2026-12-04", "09:30"), "2026-12-04", agora))
        assertTrue(horarioAindaValeAPena(horarioUi("2026-12-04", "10:30"), "2026-12-04", agora))
    }

    @Test fun horarioDeAmanhaNaoEFiltrado() {
        val agora = em(2026, 12, 4, 23, 0)
        assertTrue(horarioAindaValeAPena(horarioUi("2026-12-05", "08:00"), "2026-12-05", agora))
    }

    @Test fun proximosDiasComecaEmAgoraEAbreviaODiaDaSemana() {
        val dias = proximosDias(14, em(2026, 12, 4, 15, 0))
        assertEquals(14, dias.size)
        assertEquals("2026-12-04", dias.first().data)
        assertEquals("Sex", dias.first().diaSemana)
        assertEquals("04", dias.first().diaMes)
        assertEquals("2026-12-17", dias.last().data)
    }

    @Test fun intervaloDoDiaVaiDeMeiaNoiteAMeiaNoite() {
        val (inicio, fim) = intervaloDoDia("2026-12-04")
        assertEquals(em(2026, 12, 4), inicio.toDate())
        assertEquals(em(2026, 12, 5), fim.toDate())
    }

    @Test fun rotuloDeConsultasUsaOPluralCerto() {
        assertEquals("1 consulta", rotuloDeConsultas(1))
        assertEquals("3 consultas", rotuloDeConsultas(3))
    }
}
