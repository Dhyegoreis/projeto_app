package com.goianinho.medicina.ui.chat

import com.goianinho.medicina.data.model.Mensagem

// Monta a mensagem do usuario conforme as regras de gravacao (firestore.rules v1.6).
// Null: perfil invalido, texto em branco ou paciente sem medico vinculado.
fun mensagemDoUsuario(perfil: String, uid: String, medicoId: String, texto: String): Mensagem? {
    val limpo = texto.trim()
    if (limpo.isEmpty()) return null
    return when (perfil) {
        "paciente" ->
            if (medicoId.isBlank()) null
            else Mensagem(donoId = uid, pacienteId = uid, medicoId = medicoId, autor = "usuario", texto = limpo)
        "medico" ->
            Mensagem(donoId = uid, pacienteId = "", medicoId = uid, autor = "usuario", texto = limpo)
        else -> null
    }
}
