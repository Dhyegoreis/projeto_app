package com.goianinho.medicina.data

import com.goianinho.medicina.data.repository.RespostasSimuladas
import com.goianinho.medicina.data.repository.RespostasSimuladas.gerarResposta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RespostasSimuladasTest {
    private val fora = RespostasSimuladas.Contexto(disponivel = false)
    private val INDISP = "Não consegui carregar seus dados agora. Tente de novo em instantes."

    @Test fun medico_pendencias_semContexto() = assertEquals(INDISP, gerarResposta("Pendências do dia", "medico", fora).texto)
    @Test fun medico_proximo_semContexto() = assertEquals(INDISP, gerarResposta("Próximo paciente", "medico", fora).texto)
    @Test fun paciente_exame_semContexto() = assertEquals(INDISP, gerarResposta("meu exame", "paciente", fora).texto)
    @Test fun paciente_consulta_semContexto() = assertEquals(INDISP, gerarResposta("Marcar consulta", "paciente", fora).texto)
    @Test fun paciente_horario_semContexto_respondeNormal() = assertNotEquals(INDISP, gerarResposta("horário", "paciente", fora).texto)
    @Test fun medico_pendencias_zero_comContexto() = assertEquals(
        "Nada pendente: nenhum resumo aguardando sua confirmação.",
        gerarResposta("pendências", "medico", RespostasSimuladas.Contexto()).texto
    )
}
