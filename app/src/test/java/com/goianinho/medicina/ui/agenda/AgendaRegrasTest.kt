package com.goianinho.medicina.ui.agenda

import com.goianinho.medicina.data.model.Usuario
import com.goianinho.medicina.ui.comum.ERRO_SEM_MEDICO
import com.goianinho.medicina.ui.comum.ERRO_SESSAO_EXPIRADA
import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Horario
import com.google.firebase.Timestamp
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

    @Test fun diaEfetivoUsaAEscolhaValidaOuHoje() {
        val dias = proximosDias(14, em(2026, 12, 4, 15, 0))
        assertEquals("2026-12-10", diaEfetivo(dias, "2026-12-10"))
        assertEquals("2026-12-04", diaEfetivo(dias, null))
        assertEquals("2026-12-04", diaEfetivo(dias, "2026-12-03"))
        assertEquals("2026-12-04", diaEfetivo(dias, "2026-12-18"))
    }

    @Test fun ehHojeComparaAChaveDoDia() {
        assertTrue(ehHoje("2026-12-04", "2026-12-04"))
        assertFalse(ehHoje("2026-12-05", "2026-12-04"))
    }

    // ---------- Linha do tempo do médico ----------

    private fun consulta(pac: String, dia: Int, hora: Int, status: String = "agendada") =
        Consulta(id = "c$pac$hora", pacienteId = pac, dataHora = Timestamp(em(2026, 12, dia, hora)), status = status)

    private fun horario(hora: String, livre: Boolean, dia: String = "2026-12-04") =
        Horario(id = "h$hora", data = dia, hora = hora, livre = livre)

    @Test fun linhaDoTempoMesclaEOrdenaPorHora() {
        val itens = montarLinhaDoTempo(
            consultas = listOf(consulta("p2", 5, 10), consulta("p1", 5, 8)),
            horarios = listOf(horario("11:00", true, "2026-12-05"), horario("09:00", true, "2026-12-05")),
            nomes = mapOf("p1" to "Maria"), comPendencia = setOf("p1"),
            diaKey = "2026-12-05", hojeKey = "2026-12-04", agora = em(2026, 12, 4, 7)
        )
        assertEquals(listOf("08:00", "09:00", "10:00", "11:00"), itens.map { it.hora })
        assertEquals("Maria", (itens[0] as ItemConsulta).pacienteNome)
        assertEquals(true, (itens[0] as ItemConsulta).resumoPendente)
        assertEquals("Paciente", (itens[2] as ItemConsulta).pacienteNome)
        assertTrue(itens[1] is ItemVagaLivre)
        assertFalse(itens.any { it is ItemConsulta && it.isAgora })
    }

    @Test fun horarioReservadoApareceSoComoConsulta() {
        val itens = montarLinhaDoTempo(
            consultas = listOf(consulta("p1", 5, 9)),
            horarios = listOf(horario("09:00", false, "2026-12-05"), horario("10:00", false, "2026-12-05")),
            nomes = emptyMap(), comPendencia = null,
            diaKey = "2026-12-05", hojeKey = "2026-12-04", agora = em(2026, 12, 4, 7)
        )
        assertEquals(2, itens.size)
        assertTrue(itens[0] is ItemConsulta)
        assertEquals(ItemOcupado("10:00"), itens[1])
    }

    @Test fun vagaPassadaDeHojeFicaOculta() {
        val itens = montarLinhaDoTempo(
            consultas = emptyList(),
            horarios = listOf(horario("09:00", true), horario("11:00", true)),
            nomes = emptyMap(), comPendencia = null,
            diaKey = "2026-12-04", hojeKey = "2026-12-04", agora = em(2026, 12, 4, 10)
        )
        assertEquals(listOf(ItemVagaLivre("11:00")), itens)
    }

    @Test fun soHojeTemConsultaAgora() {
        val agora = em(2026, 12, 4, 10, 10)
        val c = listOf(consulta("p1", 4, 10))
        val hoje = montarLinhaDoTempo(c, emptyList(), emptyMap(), null, "2026-12-04", "2026-12-04", agora)
        assertTrue((hoje[0] as ItemConsulta).isAgora)
        val outro = montarLinhaDoTempo(c, emptyList(), emptyMap(), null, "2026-12-04", "2026-12-03", agora)
        assertFalse((outro[0] as ItemConsulta).isAgora)
    }

    @Test fun resumoDoDiaComPlural() {
        assertEquals("1 consulta · 1 vaga livre", resumoDoDia(1, 1))
        assertEquals("3 consultas · 2 vagas livres", resumoDoDia(3, 2))
        assertEquals("0 consultas · 0 vagas livres", resumoDoDia(0, 0))
        assertEquals("2 consultas", resumoDoDia(2, null))
    }

    @Test fun pontosDoDiaTemTeto() {
        assertEquals(listOf(0, 1, 3, 3), listOf(0, 1, 3, 7).map(::pontosDoDia))
    }

    @Test fun contagemEFiltroPorDia() {
        val lista = listOf(consulta("p1", 4, 9), consulta("p2", 5, 9), consulta("p3", 5, 10))
        assertEquals(mapOf("2026-12-04" to 1, "2026-12-05" to 2), contagemPorDia(lista))
        assertEquals(2, consultasDoDia(lista, "2026-12-05").size)
    }

    @Test fun mesEAnoEmPortugues() = assertEquals("dezembro 2026", mesEAno("2026-12-04"))
}
