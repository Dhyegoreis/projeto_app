package com.goianinho.medicina.ui.agenda

import com.goianinho.medicina.data.model.Usuario
import com.goianinho.medicina.ui.comum.ERRO_SEM_MEDICO
import com.goianinho.medicina.ui.comum.ERRO_SESSAO_EXPIRADA
import com.goianinho.medicina.ui.comum.mensagemDeErro

// Quem está logado e com qual médico: a Agenda do paciente só ouve as listas com `Pronto`.
internal sealed interface PerfilAgenda {
    data class Pronto(val pacienteId: String, val medicoId: String) : PerfilAgenda
    data class Erro(val mensagem: String) : PerfilAgenda
}

// `usuario` é nulo quando não há uid (sessão expirada).
internal fun avaliarPerfilPaciente(uid: String?, usuario: Result<Usuario>?): PerfilAgenda {
    if (uid == null || usuario == null) return PerfilAgenda.Erro(ERRO_SESSAO_EXPIRADA)
    val perfil = usuario.getOrElse { return PerfilAgenda.Erro(mensagemDeErro(it)) }
    if (perfil.medicoId.isBlank()) return PerfilAgenda.Erro(ERRO_SEM_MEDICO)
    return PerfilAgenda.Pronto(pacienteId = uid, medicoId = perfil.medicoId)
}
