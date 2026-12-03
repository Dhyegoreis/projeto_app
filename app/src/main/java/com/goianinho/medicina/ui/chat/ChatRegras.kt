package com.goianinho.medicina.ui.chat

import com.goianinho.medicina.data.model.Mensagem
import com.google.firebase.Timestamp
import kotlinx.coroutines.TimeoutCancellationException
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

// Meia-noite do dia de `agora`, somado `diasAFrente` dias (o Calendar cuida de virada de mês e ano)
fun inicioDoDia(agora: Date, diasAFrente: Int): Date =
    Calendar.getInstance().apply {
        time = agora
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, diasAFrente)
    }.time

// Timeout = a escrita esta na fila local do Firestore (sem internet); qualquer outra falha = o servidor recusou
enum class FalhaEnvio { NA_FILA, RECUSADA }

fun classificarFalha(e: Throwable): FalhaEnvio =
    if (e is TimeoutCancellationException) FalhaEnvio.NA_FILA else FalhaEnvio.RECUSADA

// Texto devolvido vai na frente do que o usuario ja comecou a digitar; nada e apagado
fun juntarTextoDevolvido(atual: String, devolvido: String): String =
    if (atual.isBlank()) devolvido else "$devolvido $atual"

// Trocar por ui/comum/nomeDoMedico quando o Módulo 1 entrar
fun nomeDoMedicoChat(nome: String): String {
    val limpo = nome.trim()
    // So o titulo, sem nome: tratado como vazio
    if (limpo.isEmpty() || listOf("dr", "dr.", "dra", "dra.").any { limpo.equals(it, ignoreCase = true) }) return "Doutor(a)"
    val temTitulo = listOf("Dr.", "Dra.", "Dr ", "Dra ").any { limpo.startsWith(it, ignoreCase = true) }
    return if (temTitulo) limpo else "Dr. $limpo"
}

// Hora da bolha; criadaEm e null enquanto o servidor ainda nao confirmou a gravacao
fun horaDaBolha(criadaEm: Timestamp?): String =
    if (criadaEm == null) "agora" else SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(criadaEm.toDate())
