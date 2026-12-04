package com.goianinho.medicina.ui.agenda

import android.util.Log
import com.goianinho.medicina.data.model.Horario
import com.goianinho.medicina.data.model.Usuario
import com.goianinho.medicina.ui.comum.ERRO_SEM_MEDICO
import com.goianinho.medicina.ui.comum.ERRO_SESSAO_EXPIRADA
import com.goianinho.medicina.ui.comum.mensagemDeErro
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

internal val NOMES_DIA_SEMANA = mapOf(
    Calendar.SUNDAY to "Dom", Calendar.MONDAY to "Seg", Calendar.TUESDAY to "Ter",
    Calendar.WEDNESDAY to "Qua", Calendar.THURSDAY to "Qui", Calendar.FRIDAY to "Sex",
    Calendar.SATURDAY to "Sáb"
)

internal val FORMATO_DATA = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
private val FORMATO_DIA_MES = SimpleDateFormat("dd", Locale.getDefault())
// Não-leniente: "25:99" tem que ser rejeitado, não virar o dia seguinte.
private val FORMATO_DATA_HORA = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).apply { isLenient = false }

internal fun proximosDias(quantidade: Int, agora: Date = Date()): List<DiaAgenda> {
    val calendario = Calendar.getInstance()
    return (0 until quantidade).map { offset ->
        calendario.time = agora
        calendario.add(Calendar.DAY_OF_YEAR, offset)
        val data = calendario.time
        DiaAgenda(
            data = FORMATO_DATA.format(data),
            diaSemana = NOMES_DIA_SEMANA[calendario.get(Calendar.DAY_OF_WEEK)].orEmpty(),
            diaMes = FORMATO_DIA_MES.format(data)
        )
    }
}

internal fun intervaloDoDia(diaKey: String): Pair<Timestamp, Timestamp> {
    val base = runCatching { FORMATO_DATA.parse(diaKey) }.getOrNull() ?: Date()
    val inicio = Calendar.getInstance().apply {
        time = base
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val fim = (inicio.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
    return Timestamp(inicio.time) to Timestamp(fim.time)
}

// A-02: hora cadastrada à mão com formato inválido não derruba o app — só é ignorada
internal fun horarioUiValido(h: Horario): HorarioUi? {
    val instante = runCatching { FORMATO_DATA_HORA.parse("${h.data} ${h.hora}") }.getOrNull()
    if (instante == null) {
        Log.e("Goianinho", "Horario com data/hora inválida ignorado: ${h.data} ${h.hora}")
        return null
    }
    return HorarioUi(id = h.id, hora = h.hora, data = h.data, instante = instante)
}

// RN-14: horário de hoje que já passou não aparece na grade
internal fun horarioAindaValeAPena(h: HorarioUi, diaConsultado: String, agora: Date = Date()): Boolean {
    if (diaConsultado != FORMATO_DATA.format(agora)) return true
    return h.instante.after(agora)
}

// A-10: plural correto
fun rotuloDeConsultas(quantidade: Int): String =
    if (quantidade == 1) "1 consulta" else "$quantidade consultas"
