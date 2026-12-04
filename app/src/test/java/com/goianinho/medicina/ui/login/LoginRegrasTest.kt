package com.goianinho.medicina.ui.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LoginRegrasTest {
    @Test fun senhaCurtaDaMensagem() =
        assertEquals("A senha precisa ter pelo menos 6 caracteres.", erroSenha("12345"))

    @Test fun senhaComSeisCaracteresPassa() = assertNull(erroSenha("123456"))

    @Test fun nomeEmBrancoDaMensagem() = assertEquals("Digite seu nome.", erroNome("  "))

    @Test fun nomePreenchidoPassa() = assertNull(erroNome("Ana"))

    @Test fun perfilIgualPassa() = assertNull(erroPerfilErrado("medico", "medico"))

    @Test fun contaMedicoComPacienteEscolhidoPedeMedico() {
        val msg = erroPerfilErrado("medico", "paciente")
        assertEquals("Esta conta não é de paciente. Para entrar, escolha \"Médico\".", msg)
    }

    @Test fun contaPacienteComMedicoEscolhidoPedePaciente() {
        val msg = erroPerfilErrado("paciente", "medico")
        assertEquals("Esta conta não é de médico. Para entrar, escolha \"Paciente\".", msg)
    }
}
