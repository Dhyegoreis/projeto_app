package com.goianinho.medicina.ui.chat

import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.repository.resultadoComTimeout
import com.goianinho.medicina.ui.comum.consultaDoMomento
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar
import java.util.Date

class ChatRegrasTest {
    @Test fun paciente_gravaDonoEPacienteEMedico() {
        val m = mensagemDoUsuario("paciente", "p1", "m1", "  olá  ")!!
        assertEquals(listOf("p1", "p1", "m1", "usuario", "olá"), listOf(m.donoId, m.pacienteId, m.medicoId, m.autor, m.texto))
    }

    @Test fun medico_gravaPacienteVazio() {
        val m = mensagemDoUsuario("medico", "m1", "", "oi")!!
        assertEquals(listOf("m1", "", "m1"), listOf(m.donoId, m.pacienteId, m.medicoId))
    }

    @Test fun pacienteSemMedico_naoMonta() = assertNull(mensagemDoUsuario("paciente", "p1", "", "oi"))
    @Test fun textoEmBranco_naoMonta() = assertNull(mensagemDoUsuario("medico", "m1", "", "   "))
    @Test fun perfilInvalido_naoMonta() = assertNull(mensagemDoUsuario("", "x", "m1", "oi"))

    private fun data(ano: Int, mes: Int, dia: Int, h: Int = 0, min: Int = 0, seg: Int = 0): Date =
        Calendar.getInstance().apply { clear(); set(ano, mes - 1, dia, h, min, seg) }.time

    @Test fun inicioDoDia_zeraHora() =
        assertEquals(data(2026, 12, 3), inicioDoDia(data(2026, 12, 3, 23, 59, 30), 0))

    @Test fun inicioDoDia_amanha() =
        assertEquals(data(2026, 12, 4), inicioDoDia(data(2026, 12, 3, 23, 59), 1))

    @Test fun inicioDoDia_viradaDeAno() =
        assertEquals(data(2027, 1, 1), inicioDoDia(data(2026, 12, 31, 10, 0), 1))

    @Test fun consultaTerminada_naoEAProxima() {
        val nove = Consulta(id = "a", dataHora = Timestamp(data(2026, 12, 3, 9, 0)))
        val dez = Consulta(id = "b", dataHora = Timestamp(data(2026, 12, 3, 10, 0)))
        assertEquals("b", consultaDoMomento(listOf(nove, dez), data(2026, 12, 3, 9, 31))?.id)
    }

    @Test fun timeout_ficaNaFila() = assertEquals(
        FalhaEnvio.NA_FILA,
        classificarFalha(runBlocking { resultadoComTimeout(ms = 10) { delay(100) } }.exceptionOrNull()!!)
    )

    @Test fun permissaoNegada_recusada() = assertEquals(
        FalhaEnvio.RECUSADA,
        classificarFalha(FirebaseFirestoreException("x", FirebaseFirestoreException.Code.PERMISSION_DENIED))
    )

    @Test fun devolvido_campoVazio() = assertEquals("olá", juntarTextoDevolvido("", "olá"))
    @Test fun devolvido_campoEmBranco() = assertEquals("olá", juntarTextoDevolvido("   ", "olá"))
    @Test fun devolvido_naoApagaONovo() = assertEquals("olá tudo bem?", juntarTextoDevolvido("tudo bem?", "olá"))

    @Test fun nome_semTitulo() = assertEquals("Dr. Fulano", nomeDoMedicoChat("Fulano"))
    @Test fun nome_comDr() = assertEquals("Dr. Fulano", nomeDoMedicoChat(" Dr. Fulano "))
    @Test fun nome_comDra() = assertEquals("Dra. Ana", nomeDoMedicoChat("Dra. Ana"))
    @Test fun nome_vazio() = assertEquals("Doutor(a)", nomeDoMedicoChat(""))
    @Test fun hora_nula() = assertEquals("agora", horaDaBolha(null))
    @Test fun nome_minusculo() = assertEquals("dra. ana", nomeDoMedicoChat(" dra. ana "))
    @Test fun nome_drSemPonto() = assertEquals("Dr Fulano", nomeDoMedicoChat("Dr Fulano"))
    @Test fun nome_draSemPonto() = assertEquals("Dra Ana", nomeDoMedicoChat("Dra Ana"))
    @Test fun nome_maiusculo() = assertEquals("DR. X", nomeDoMedicoChat("DR. X"))
    @Test fun nome_soEspacos() = assertEquals("Doutor(a)", nomeDoMedicoChat("   "))
    @Test fun nome_soTitulo() = assertEquals(listOf("Doutor(a)", "Doutor(a)", "Doutor(a)", "Doutor(a)"),
        listOf("Dr.", "Dra.", "Dr", "dra").map(::nomeDoMedicoChat))
    @Test fun hora_naoNula() = assertEquals(true, Regex("\\d{2}:\\d{2}").matches(horaDaBolha(Timestamp(Date()))))
}
