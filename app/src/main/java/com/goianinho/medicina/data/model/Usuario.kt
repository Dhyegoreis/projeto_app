package com.goianinho.medicina.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.ServerTimestamp

// Coleção "usuarios" — id do documento = uid do Firebase Auth. Dono: Módulo 1.
data class Usuario(
    val uid: String = "",
    val nome: String = "",
    val email: String = "",
    val perfil: String = "paciente",   // "paciente" ou "medico"
    val medicoId: String = "",         // só para paciente: o médico vinculado
    val canalPreferido: String = "",   // "whatsapp", "app", "ligacao"
    @ServerTimestamp val criadoEm: Timestamp? = null   // L-02: o Firebase preenche ao gravar
)