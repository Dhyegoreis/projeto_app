package com.goianinho.medicina.data.repository

import com.goianinho.medicina.data.COL_CONSULTAS
import com.goianinho.medicina.data.COL_HORARIOS
import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Horario
import com.goianinho.medicina.ui.comum.HorarioOcupadoException
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Único arquivo do Módulo 4 que fala com o Firebase.
 * Coleções "horarios" e "consultas" — ver doc.md desta pasta e seção 11 da documentação.
 */
class AgendaRepository(private val db: FirebaseFirestore) {

    // RF-24: horários livres do médico, num dia específico
    fun ouvirHorariosLivres(medicoId: String, data: String): Flow<List<Horario>> = callbackFlow {
        val registro = db.collection(COL_HORARIOS)
            .whereEqualTo("medicoId", medicoId)
            .whereEqualTo("data", data)
            .whereEqualTo("livre", true)
            .addSnapshotListener { snap, erro ->
                if (erro != null) { close(erro); return@addSnapshotListener }
                trySend(snap?.toObjects(Horario::class.java).orEmpty().sortedBy { it.hora })
            }
        awaitClose { registro.remove() }
    }

    // RF-25 e RN-08: reserva com transação — conflito lança HorarioOcupadoException
    suspend fun reservar(horario: Horario, pacienteId: String, dataHora: Timestamp): Result<Unit> =
        resultadoComTimeout(10_000) {
            val refHorario = db.collection(COL_HORARIOS).document(horario.id)
            val refConsulta = db.collection(COL_CONSULTAS).document()
            db.runTransaction { tx ->
                if (tx.get(refHorario).getBoolean("livre") != true) throw HorarioOcupadoException()
                tx.update(refHorario, "livre", false)
                tx.set(
                    refConsulta,
                    Consulta(pacienteId = pacienteId, medicoId = horario.medicoId, dataHora = dataHora)
                )
            }.await()
        }.map { }

    // RF-27: consultas do médico num intervalo (ex.: o dia de hoje). Status "cancelada"
    // é filtrado por quem consome (ViewModel), não aqui.
    fun ouvirConsultasDoDia(medicoId: String, inicio: Timestamp, fim: Timestamp): Flow<List<Consulta>> =
        callbackFlow {
            val registro = db.collection(COL_CONSULTAS)
                .whereEqualTo("medicoId", medicoId)
                .whereGreaterThanOrEqualTo("dataHora", inicio)
                .whereLessThan("dataHora", fim)
                .orderBy("dataHora")
                .addSnapshotListener { snap, erro ->
                    if (erro != null) { close(erro); return@addSnapshotListener }
                    trySend(snap?.toObjects(Consulta::class.java).orEmpty())
                }
            awaitClose { registro.remove() }
        }

    // Consultas do médico numa janela de vários dias (um só listener; o filtro por dia é do cliente)
    fun ouvirConsultasDoPeriodo(medicoId: String, inicio: Timestamp, fim: Timestamp): Flow<List<Consulta>> =
        ouvirConsultasDoDia(medicoId, inicio, fim)

    // Todos os horários do médico no dia, livres ou não (a agenda do médico mostra a grade inteira).
    // Só igualdades: sem índice composto, por isso a ordenação é no cliente.
    fun ouvirHorariosDoDia(medicoId: String, data: String): Flow<List<Horario>> = callbackFlow {
        val registro = db.collection(COL_HORARIOS)
            .whereEqualTo("medicoId", medicoId)
            .whereEqualTo("data", data)
            .addSnapshotListener { snap, erro ->
                if (erro != null) { close(erro); return@addSnapshotListener }
                trySend(snap?.toObjects(Horario::class.java).orEmpty().sortedBy { it.hora })
            }
        awaitClose { registro.remove() }
    }

    // RF-26: todas as consultas do paciente, em ordem — também usada pelo Início (Módulo 1).
    // Amarelo 2: devolve a lista crua; quem decide "qual é a atual" é quem consome
    // (a ViewModel, com consultaDoMomento de ui/comum) — o repositório não conhece essa regra.
    fun ouvirProximaConsulta(pacienteId: String): Flow<List<Consulta>> = callbackFlow {
        val registro = db.collection(COL_CONSULTAS)
            .whereEqualTo("pacienteId", pacienteId)
            .orderBy("dataHora")
            .addSnapshotListener { snap, erro ->
                if (erro != null) { close(erro); return@addSnapshotListener }
                trySend(snap?.toObjects(Consulta::class.java).orEmpty())
            }
        awaitClose { registro.remove() }
    }
}
