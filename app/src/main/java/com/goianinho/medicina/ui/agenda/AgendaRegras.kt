package com.goianinho.medicina.ui.agenda

import android.util.Log
import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Horario
import com.goianinho.medicina.data.model.Usuario
import com.goianinho.medicina.ui.comum.ERRO_SEM_MEDICO
import com.goianinho.medicina.ui.comum.ERRO_SESSAO_EXPIRADA
import com.goianinho.medicina.ui.comum.consultaDoMomento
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


// Dia exibido na agenda do médico: a escolha só vale se ainda está na janela (hoje + próximos dias); senão, hoje.
internal fun diaEfetivo(dias: List<DiaAgenda>, manual: String?): String =
    manual?.takeIf { d -> dias.any { it.data == d } } ?: dias.first().data

internal fun ehHoje(diaSelecionado: String, hoje: String): Boolean = diaSelecionado == hoje

// ---------- Linha do tempo do médico ----------

private val FORMATO_HORA_CONSULTA = SimpleDateFormat("HH:mm", Locale.getDefault())

private val NOMES_MES = listOf(
    "janeiro", "fevereiro", "março", "abril", "maio", "junho",
    "julho", "agosto", "setembro", "outubro", "novembro", "dezembro"
)

// "2026-12-04" vira "dezembro 2026"
internal fun mesEAno(diaKey: String): String =
    runCatching { FORMATO_DATA.parse(diaKey) }.getOrNull()?.let { data ->
        val cal = Calendar.getInstance().apply { time = data }
        "${NOMES_MES[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.YEAR)}"
    }.orEmpty()

// Janela única do listener de consultas: do início do primeiro dia ao fim do último
internal fun intervaloDoPeriodo(dias: List<DiaAgenda>): Pair<Timestamp, Timestamp> =
    intervaloDoDia(dias.first().data).first to intervaloDoDia(dias.last().data).second

private fun diaDaConsulta(c: Consulta): String? = c.dataHora?.toDate()?.let(FORMATO_DATA::format)

internal fun horaDaConsulta(c: Consulta): String = c.dataHora?.toDate()?.let(FORMATO_HORA_CONSULTA::format).orEmpty()

// Quantas consultas há em cada dia ("yyyy-MM-dd")
internal fun contagemPorDia(consultas: List<Consulta>): Map<String, Int> =
    consultas.mapNotNull(::diaDaConsulta).groupingBy { it }.eachCount()

internal fun consultasDoDia(consultas: List<Consulta>, diaKey: String): List<Consulta> =
    consultas.filter { diaDaConsulta(it) == diaKey }

// Bolinhas sob o dia no seletor: uma por consulta, no máximo 3
internal fun pontosDoDia(quantidade: Int): Int = quantidade.coerceIn(0, 3)

internal fun rotuloDeVagas(quantidade: Int): String =
    if (quantidade == 1) "1 vaga livre" else "$quantidade vagas livres"

// `vagas` é nulo enquanto os horários carregam ou falharam: não afirma "0 vagas livres"
internal fun resumoDoDia(consultas: Int, vagas: Int?): String =
    if (vagas == null) rotuloDeConsultas(consultas) else "${rotuloDeConsultas(consultas)} · ${rotuloDeVagas(vagas)}"

// Junta consultas e horários do dia numa lista só, em ordem de hora.
// Horário que já tem consulta aparece só como a consulta; horário ocupado sem consulta vira "ocupado".
internal fun montarLinhaDoTempo(
    consultas: List<Consulta>,
    horarios: List<Horario>,
    nomes: Map<String, String>,
    comPendencia: Set<String>?,
    diaKey: String,
    hojeKey: String,
    agora: Date = Date()
): List<ItemAgenda> {
    val ordenadas = consultas.sortedBy { it.dataHora?.seconds ?: Long.MAX_VALUE }
    // Só hoje tem "AGORA"
    val atual = if (diaKey == hojeKey) consultaDoMomento(ordenadas, agora) else null
    val itensConsulta = ordenadas.map { c ->
        val resumo = statusDoResumo(c.pacienteId, comPendencia)
        ItemConsulta(
            hora = horaDaConsulta(c),
            pacienteNome = nomes[c.pacienteId]?.takeIf { it.isNotBlank() } ?: "Paciente",
            motivo = c.motivo,
            resumoPendente = resumo,
            briefing = briefingDaConsulta(resumo),
            isAgora = c === atual
        )
    }
    val horasComConsulta = itensConsulta.map { it.hora }.toSet()
    val itensHorario = horarios
        .filter { it.hora !in horasComConsulta }
        .mapNotNull { h ->
            val ui = horarioUiValido(h) ?: return@mapNotNull null
            when {
                !h.livre -> ItemOcupado(h.hora)
                horarioAindaValeAPena(ui, diaKey, agora) -> ItemVagaLivre(h.hora)
                else -> null
            }
        }
        .distinct()
    return (itensConsulta + itensHorario).sortedBy { it.hora }
}

internal fun vagasLivres(itens: List<ItemAgenda>): Int = itens.count { it is ItemVagaLivre }
