package com.goianinho.medicina.ui.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatRegrasTest {
    @Test fun paciente_gravaDonoEPacienteEMedico() {
        val m = mensagemDoUsuario("paciente", "p1", "m1", "  olá  ")!!
        assertEquals(listOf("p1", "p1", "m1", "usuario", "olá"), listOf(m.donoId, m.pacienteId, m.medicoId, m.autor, m.texto))
    }

    @Test fun medico_gravaPacienteVazio() {
        val m = mensagemDoUsuario("medico", "m1", "", "oi")!!
        assertEquals(listOf("m1", "", "m1"), listOf(m.donoId, m.pacienteId, m.medicoId))
    }

    @Test fun pacienteSemMedico_naoMonta() = assertNull(mensagemDoUsuario("paciente", "p1", "", "oi"))
    @Test fun textoEmBranco_naoMonta() = assertNull(mensagemDoUsuario("medico", "m1", "", "   "))
    @Test fun perfilInvalido_naoMonta() = assertNull(mensagemDoUsuario("", "x", "m1", "oi"))
}
