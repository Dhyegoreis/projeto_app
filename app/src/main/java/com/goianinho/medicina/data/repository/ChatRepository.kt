package com.goianinho.medicina.data.repository

import com.goianinho.medicina.data.COL_MENSAGENS
import com.goianinho.medicina.data.model.Mensagem
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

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
