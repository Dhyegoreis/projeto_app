package com.goianinho.medicina.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

// No chat, estourar o tempo significa "mensagem na fila" (offline), nao falha definitiva
internal const val TIMEOUT_GRAVAR_MS = 3_000L

// TimeoutCancellationException e subclasse de CancellationException: precisa ser tratada antes
internal suspend fun <T> resultadoComTimeout(
    ms: Long = TIMEOUT_GRAVAR_MS,
    bloco: suspend () -> T
): Result<T> = try {
    Result.success(withTimeout(ms) { bloco() })
} catch (e: TimeoutCancellationException) {
    Result.failure(e)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
