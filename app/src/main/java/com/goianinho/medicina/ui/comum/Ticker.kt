package com.goianinho.medicina.ui.comum

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

// Emite agora e a cada minuto: refaz o que depende da hora (dia que vira, AGORA/PRÓXIMA).
fun tickerDeUmMinuto(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(60_000)
    }
}
