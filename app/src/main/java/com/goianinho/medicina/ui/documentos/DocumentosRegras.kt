package com.goianinho.medicina.ui.documentos

// O lado maior manda; foto pequena não é ampliada.
internal fun escalaDaFoto(largura: Int, altura: Int): Float =
    minOf(1f, LADO_MAX.toFloat() / maxOf(largura, altura))

internal fun cabeNoLimite(tamanhoEmBytes: Int): Boolean = tamanhoEmBytes <= LIMITE_BYTES
