package com.goianinho.medicina.ui.comum

import com.goianinho.medicina.data.repository.resultadoComTimeout
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FalhaEnvioTest {
    @Test fun timeout_ficaNaFila() = assertEquals(
        FalhaEnvio.NA_FILA,
        classificarFalha(runBlocking { resultadoComTimeout(ms = 10) { delay(100) } }.exceptionOrNull()!!)
    )

    @Test fun permissaoNegada_recusada() = assertEquals(
        FalhaEnvio.RECUSADA,
        classificarFalha(FirebaseFirestoreException("x", FirebaseFirestoreException.Code.PERMISSION_DENIED))
    )
}
