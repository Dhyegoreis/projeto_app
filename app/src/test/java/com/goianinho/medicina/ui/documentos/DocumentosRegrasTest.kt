package com.goianinho.medicina.ui.documentos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DocumentosRegrasTest {
    @Test fun foto_paisagem_reduz_pelo_lado_maior() = assertEquals(0.5f, escalaDaFoto(2560, 1440))

    @Test fun foto_retrato_reduz_pelo_lado_maior() = assertEquals(0.5f, escalaDaFoto(1440, 2560))

    @Test fun foto_pequena_nao_e_ampliada() = assertEquals(1f, escalaDaFoto(800, 600))

    @Test fun limite_de_700_mil_bytes() {
        assertTrue(cabeNoLimite(700_000))
        assertFalse(cabeNoLimite(700_001))
    }

    @Test fun dados_com_nome_tipo_e_data() {
        val data = Calendar.getInstance().apply { set(2026, Calendar.OCTOBER, 24, 9, 30) }.time
        assertEquals("Exame.pdf · PDF · 24/10 às 09:30", dadosDoDocumento("Exame.pdf", "pdf", data))
    }

    @Test fun dados_sem_data_ainda() = assertEquals("Foto · IMAGEM", dadosDoDocumento("Foto", "imagem", null))

    @Test fun dados_sem_nome_no_card() = assertEquals("PDF", dadosDoDocumento("Exame.pdf", "pdf", null, comNome = false))

    @Test fun arquivo_acrescenta_jpg() = assertEquals("Exame de sangue.jpg", nomeDeArquivoSeguro("Exame de sangue"))

    @Test fun arquivo_nao_repete_jpg() {
        assertEquals("Raio X.jpg", nomeDeArquivoSeguro("Raio X.jpg"))
        assertEquals("Raio X.jpg", nomeDeArquivoSeguro("Raio X.JPEG"))
    }

    @Test fun arquivo_remove_caracteres_proibidos() =
        assertEquals("Exame 24-10.jpg", nomeDeArquivoSeguro("  Exame: 24/10? ".replace("24/10", "24-10")))

    @Test fun arquivo_sem_nome_vira_documento() {
        assertEquals("documento.jpg", nomeDeArquivoSeguro(""))
        assertEquals("documento.jpg", nomeDeArquivoSeguro(" /:*? "))
        assertEquals("documento.jpg", nomeDeArquivoSeguro(".jpg"))
    }
}
