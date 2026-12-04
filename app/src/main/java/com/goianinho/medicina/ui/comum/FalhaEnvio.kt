package com.goianinho.medicina.ui.comum

import kotlinx.coroutines.TimeoutCancellationException

// Timeout = a escrita esta na fila local do Firestore (sem internet); qualquer outra falha = o servidor recusou
enum class FalhaEnvio { NA_FILA, RECUSADA }

fun classificarFalha(e: Throwable): FalhaEnvio =
    if (e is TimeoutCancellationException) FalhaEnvio.NA_FILA else FalhaEnvio.RECUSADA
