package com.goianinho.medicina.data

import com.goianinho.medicina.data.repository.RespostasSimuladas
import com.goianinho.medicina.data.repository.RespostasSimuladas.gerarResposta
import com.goianinho.medicina.data.model.StatusDocumento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    private val ctx = RespostasSimuladas.Contexto(nomeMedico = "Fulano")
    @Test fun oi_paciente_apresenta() = assertTrue(gerarResposta("oi", "paciente", ctx).texto.contains("assistente do Dr. Fulano"))
    @Test fun ola_comAcento() = assertTrue(gerarResposta("Olá!", "paciente", ctx).texto.contains("assistente"))
    @Test fun foi_naoECumprimento() = assertFalse(gerarResposta("já foi", "paciente", ctx).texto.contains("assistente do"))
    @Test fun dois_naoECumprimento() = assertFalse(gerarResposta("dois exames", "paciente", ctx).texto.startsWith("Oi"))
    @Test fun boi_naoECumprimento() = assertFalse(gerarResposta("boi", "paciente", ctx).texto.contains("assistente do"))
    @Test fun olaExclamacao_eCumprimento() = assertTrue(gerarResposta("Olá!", "paciente", ctx).texto.contains("assistente do Dr. Fulano"))
    @Test fun olaMaiusculo_eCumprimento() = assertTrue(gerarResposta("OLÁ, tudo bem", "paciente", ctx).texto.contains("assistente do Dr. Fulano"))
    @Test fun adoro_naoEDor() = assertFalse(gerarResposta("adoro o app", "paciente", ctx).texto.contains("urgência"))
    @Test fun isadora_naoEDor() = assertFalse(gerarResposta("sou a Isadora", "paciente", ctx).texto.contains("urgência"))
    @Test fun dores_eDor() = assertTrue(gerarResposta("estou com dores", "paciente", ctx).texto.contains("urgência"))
    @Test fun oiComDor_caiEmDor() = assertTrue(gerarResposta("oi, estou com dor", "paciente", ctx).texto.contains("urgência"))
    @Test fun dor_naoDiagnostica() = with(gerarResposta("dor de cabeça", "paciente", ctx).texto) { assertTrue(contains("médico")); assertFalse(contains("você tem")) }
    @Test fun oi_medico() = with(gerarResposta("olá", "medico", RespostasSimuladas.Contexto()).texto) { assertTrue(contains("próximo paciente")); assertTrue(contains("assistente")) }
    @Test fun exame_semExame_lembraMedico() = with(gerarResposta("exame", "paciente", ctx).texto) { assertTrue(contains("médico")); assertTrue(contains("confirma")) }
    @Test fun saoDois_naoECumprimento() = assertFalse(gerarResposta("são dois", "paciente", ctx).texto.contains("assistente do"))
    @Test fun exame_pendente_lembraMedico() = assertTrue(gerarResposta("exame", "paciente", ctx.copy(ultimoExameNome = "Hemograma", ultimoExameStatus = StatusDocumento.AGUARDANDO_MEDICO)).texto.contains("confirma"))
    @Test fun exame_confirmado_lembraMedico() = assertTrue(gerarResposta("exame", "paciente", ctx.copy(ultimoExameNome = "Hemograma", ultimoExameStatus = StatusDocumento.CONFIRMADO)).texto.contains("confirm"))
}
