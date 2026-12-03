package com.goianinho.medicina.data.repository

import com.goianinho.medicina.data.COL_MENSAGENS
import com.goianinho.medicina.data.model.Mensagem
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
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

class ChatRepository(private val db: FirebaseFirestore) {

    private val col = db.collection(COL_MENSAGENS)

    fun ouvirConversa(donoId: String): Flow<List<Mensagem>> = callbackFlow {
        val registro = col
            .whereEqualTo("donoId", donoId)
            .orderBy("criadaEm")
            .addSnapshotListener { snapshot, erro ->
                if (erro != null) {
                    close(erro)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObjects(Mensagem::class.java).orEmpty())
            }
        awaitClose { registro.remove() }
    }

    suspend fun gravar(mensagem: Mensagem): Result<Unit> =
        resultadoComTimeout { col.add(mensagem.copy(id = "", criadaEm = null)).await() }.map { }
}
