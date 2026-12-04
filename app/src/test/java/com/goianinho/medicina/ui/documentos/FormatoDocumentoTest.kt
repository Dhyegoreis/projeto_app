package com.goianinho.medicina.ui.documentos

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Date

class FormatoDocumentoTest {
    private fun data(d: Int, m: Int, h: Int = 10) =
        Calendar.getInstance().apply { set(2026, m, d, h, 0, 0) }.time

    private val agora: Date = data(24, Calendar.OCTOBER, 15)

    @Test fun card_hoje() =
        assertEquals("Enviado hoje · PDF", subtituloDocumento("pdf", data(24, Calendar.OCTOBER, 8), agora))

    @Test fun card_ontem() =
        assertEquals("Enviado ontem · IMAGEM", subtituloDocumento("imagem", data(23, Calendar.OCTOBER, 23), agora))

    @Test fun card_antigo() =
        assertEquals("Enviado em 12/09 · PDF", subtituloDocumento("pdf", data(12, Calendar.SEPTEMBER), agora))

    @Test fun ontem_na_virada_do_mes() {
        val hoje = data(1, Calendar.NOVEMBER, 9)
        assertEquals("Enviado ontem · PDF", subtituloDocumento("pdf", data(31, Calendar.OCTOBER), hoje))
    }

    @Test fun card_sem_data_ainda() = assertEquals("PDF", subtituloDocumento("pdf", null, agora))

    @Test fun linha_anterior() =
        assertEquals("12/09 · PDF", subtituloDocumento("pdf", data(12, Calendar.SEPTEMBER), agora, linhaAnterior = true))

    @Test fun linha_anterior_sem_data() =
        assertEquals("IMAGEM", subtituloDocumento("imagem", null, agora, linhaAnterior = true))
}
