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

internal const val DICA_ENGAJAMENTO = "Confira o resumo e os documentos do paciente antes da consulta."

// `resumoPendente` é nulo quando não deu para saber se há resumo a revisar.
internal fun briefingDaConsulta(resumoPendente: Boolean?): String = when (resumoPendente) {
    true -> "Resumo do paciente aguardando sua revisão."
    false -> "Nenhum resumo pendente para esta consulta."
    null -> "Status do resumo indisponível."
}

// `comPendencia` é nulo quando a fila de pendentes não carregou: o status vira desconhecido, não "sem pendência".
internal fun statusDoResumo(pacienteId: String, comPendencia: Set<String>?): Boolean? =
    comPendencia?.contains(pacienteId)
