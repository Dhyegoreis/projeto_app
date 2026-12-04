package com.goianinho.medicina.ui.agenda

import com.goianinho.medicina.data.model.Usuario
import com.goianinho.medicina.ui.comum.ERRO_SEM_MEDICO
import com.goianinho.medicina.ui.comum.ERRO_SESSAO_EXPIRADA
import org.junit.Assert.assertEquals
import org.junit.Test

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
}
