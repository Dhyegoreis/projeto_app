package com.goianinho.medicina.data

import com.goianinho.medicina.data.repository.TIMEOUT_GRAVAR_MS
import com.goianinho.medicina.data.repository.resultadoComTimeout
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatRepositoryTest {
    @Test fun timeout_viraFalha() = runBlocking {
        val r = resultadoComTimeout(ms = 50) { delay(1_000); 1 }
        assertTrue(r.exceptionOrNull() is TimeoutCancellationException)
    }

    @Test fun sucesso_viraSucesso() = runBlocking { assertEquals(7, resultadoComTimeout { 7 }.getOrNull()) }

    @Test fun timeoutDoChat_eTresSegundos() = assertEquals(3_000L, TIMEOUT_GRAVAR_MS)

    @Test fun erroComum_viraFalha() = runBlocking {
        assertTrue(resultadoComTimeout<Int> { error("x") }.isFailure)
    }

    @Test(expected = CancellationException::class)
    fun cancelamentoDeVerdade_eRelancado(): Unit = runBlocking {
        resultadoComTimeout<Int> { throw CancellationException("fechou") }
    }
}
