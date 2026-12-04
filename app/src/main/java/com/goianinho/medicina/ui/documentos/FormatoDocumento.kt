package com.goianinho.medicina.ui.documentos

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun mesmoDia(a: Calendar, b: Calendar) =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

/** "hoje" ou "ontem" (por dia de calendário) quando [data] cai num deles; senão null. */
internal fun hojeOuOntem(data: Date, agora: Date): String? {
    val dia = Calendar.getInstance().apply { time = data }
    val hoje = Calendar.getInstance().apply { time = agora }
    val ontem = Calendar.getInstance().apply { time = agora; add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        mesmoDia(dia, hoje) -> "hoje"
        mesmoDia(dia, ontem) -> "ontem"
        else -> null
    }
}

/**
 * Subtítulo do documento (§4.4): card aberto "Enviado hoje · PDF" / "Enviado ontem · PDF" /
 * "Enviado em 12/09 · PDF"; linha de ANTERIORES ([linhaAnterior]) "12/09 · PDF".
 * Sem data (servidor ainda não confirmou o envio) fica só o tipo.
 */
internal fun subtituloDocumento(tipo: String, enviadoEm: Date?, agora: Date, linhaAnterior: Boolean = false): String {
    val tipoMaiusculo = tipo.uppercase()
    if (enviadoEm == null) return tipoMaiusculo
    val diaMes = SimpleDateFormat("dd/MM", Locale("pt", "BR")).format(enviadoEm)
    if (linhaAnterior) return "$diaMes · $tipoMaiusculo"

    val quando = hojeOuOntem(enviadoEm, agora) ?: "em $diaMes"
    return "Enviado $quando · $tipoMaiusculo"
}
