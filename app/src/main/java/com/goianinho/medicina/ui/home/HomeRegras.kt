package com.goianinho.medicina.ui.home

import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.ui.comum.Carga
import com.goianinho.medicina.ui.comum.consultaDoMomento
import com.goianinho.medicina.ui.comum.rotuloDaConsulta
import com.google.firebase.Timestamp
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Date
import java.util.Locale

// Mensagem da primeira lista que falhou, ou null se nenhuma falhou.
internal fun avisoDasListas(vararg cargas: Carga<*>): String? =
    cargas.firstNotNullOfOrNull { (it as? Carga.Erro)?.mensagem }

// PH-03: lista que falhou mostra "–", nunca "0" (não afirmar "sem pendência" quando a busca falhou).
internal fun textoDoContador(valor: Int, falhou: Boolean): String = if (falhou) "–" else valor.toString()

// O painel só sai de "carregando" quando todas as listas do perfil chegaram (H-02).
internal fun algumaCarregando(vararg cargas: Carga<*>): Boolean = cargas.any { it is Carga.Carregando }

// "Quinta, 23/10"
internal fun dataDeHoje(hoje: LocalDate = LocalDate.now()): String {
    val locale = Locale("pt", "BR")
    val dia = hoje.dayOfWeek
        .getDisplayName(TextStyle.FULL, locale)
        .substringBefore("-")
        .replaceFirstChar { it.titlecase(locale) }
    return "$dia, ${hoje.format(DateTimeFormatter.ofPattern("dd/MM", locale))}"
}

// Consulta atual/próxima do dia (ignora cancelada) e o rótulo "AGORA"/"PRÓXIMA".
internal fun consultaDoDia(consultas: List<Consulta>, agora: Date): Pair<Consulta?, String> {
    val consulta = consultaDoMomento(consultas, agora)
    return consulta to (consulta?.let { rotuloDaConsulta(it, agora) } ?: "PRÓXIMA")
}

// [início, fim) do dia, no fuso do aparelho
internal fun intervaloDoDia(dia: LocalDate): Pair<Timestamp, Timestamp> {
    val zona = ZoneId.systemDefault()
    fun instante(d: LocalDate) = Timestamp(Date.from(d.atStartOfDay(zona).toInstant()))
    return instante(dia) to instante(dia.plusDays(1))
}
