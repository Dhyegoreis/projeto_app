package com.goianinho.medicina.ui.documentos

import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.ui.comum.DURACAO_CONSULTA_MIN
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// O lado maior manda; foto pequena não é ampliada.
internal fun escalaDaFoto(largura: Int, altura: Int): Float =
    minOf(1f, LADO_MAX.toFloat() / maxOf(largura, altura))

internal fun cabeNoLimite(tamanhoEmBytes: Int): Boolean = tamanhoEmBytes <= LIMITE_BYTES

// "Exame.pdf · PDF · 24/10 às 09:30" — a data some enquanto o servidor não confirmou o envio
internal fun dadosDoDocumento(nome: String, tipo: String, enviadoEm: Date?, comNome: Boolean = true): String {
    val partes = mutableListOf<String>()
    if (comNome) partes += nome
    partes += tipo.uppercase()
    enviadoEm?.let {
        partes += SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR")).format(it)
    }
    return partes.joinToString(" · ")
}

internal fun dadosDoDocumento(doc: Documento, comNome: Boolean = true): String =
    dadosDoDocumento(doc.nome, doc.tipo, doc.enviadoEm?.toDate(), comNome)

// Nome de arquivo seguro para Downloads: tira caracteres proibidos, apara e garante um único ".jpg" no fim.
internal fun nomeDeArquivoSeguro(nome: String): String {
    val limpo = nome
        .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "")
        .trim()
        .trimEnd('.')
        .trim()
    val base = limpo.replace(Regex("(\\.jpe?g)+$", RegexOption.IGNORE_CASE), "").trim().trimEnd('.')
    return "${base.ifEmpty { "documento" }}.jpg"
}

/** Aba da Revisão: um paciente com resumo pendente. [rotulo] = "Nome · hh:mm" ou só "Nome". */
data class AbaRevisao(val pacienteId: String, val rotulo: String)

private const val MILIS_POR_MINUTO = 60_000L

/**
 * Abas por paciente (§4.8): primeiro quem tem consulta hoje que ainda não terminou (mesma regra de
 * `consultaDoMomento`), por hora; depois os outros, pelo documento mais antigo.
 */
internal fun abasDaRevisao(
    pendentes: List<Documento>,
    nomes: Map<String, String>,
    consultasHoje: List<Consulta>,
    agora: Date
): List<AbaRevisao> {
    val horaDe = SimpleDateFormat("HH:mm", Locale("pt", "BR"))
    val proximaPorPaciente: Map<String, Date> = consultasHoje
        .filter { it.status != "cancelada" && it.dataHora != null }
        .mapNotNull { c -> c.dataHora?.toDate()?.let { c.pacienteId to it } }
        .filter { (_, inicio) -> inicio.time + DURACAO_CONSULTA_MIN * MILIS_POR_MINUTO >= agora.time }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, datas) -> datas.minBy { it.time } }
    val maisAntigo: Map<String, Long> = pendentes
        .groupBy { it.pacienteId }
        .mapValues { (_, docs) -> docs.minOf { it.enviadoEm?.seconds ?: Long.MAX_VALUE } }

    return maisAntigo.keys
        .sortedWith(
            compareBy<String> { proximaPorPaciente[it] == null }
                .thenBy { proximaPorPaciente[it]?.time ?: 0L }
                .thenBy { maisAntigo.getValue(it) }
        )
        .map { id ->
            val nome = nomes[id].orEmpty().ifBlank { "Paciente" }
            val hora = proximaPorPaciente[id]?.let(horaDe::format)
            AbaRevisao(id, if (hora != null) "$nome · $hora" else nome)
        }
}

/** A aba selecionada continua se ainda existe; senão vai para a primeira; sem abas, nenhuma. */
internal fun abaValida(selecionada: String?, abas: List<AbaRevisao>): String? =
    if (abas.any { it.pacienteId == selecionada }) selecionada else abas.firstOrNull()?.pacienteId

/** "hoje, 07:42" / "ontem, 07:42" / "24/10, 07:42"; sem data (servidor ainda não confirmou) fica vazio. */
internal fun quandoEnviado(enviadoEm: Date?, agora: Date): String {
    if (enviadoEm == null) return ""
    val loc = Locale("pt", "BR")
    val hora = SimpleDateFormat("HH:mm", loc).format(enviadoEm)
    val dia = SimpleDateFormat("yyyyMMdd", loc)
    val ontem = Date(agora.time - 24 * 60 * MILIS_POR_MINUTO)
    return when (dia.format(enviadoEm)) {
        dia.format(agora) -> "hoje, $hora"
        dia.format(ontem) -> "ontem, $hora"
        else -> "${SimpleDateFormat("dd/MM", loc).format(enviadoEm)}, $hora"
    }
}
