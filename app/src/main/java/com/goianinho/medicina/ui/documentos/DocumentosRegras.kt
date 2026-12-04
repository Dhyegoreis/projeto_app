package com.goianinho.medicina.ui.documentos

import com.goianinho.medicina.data.model.Documento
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
