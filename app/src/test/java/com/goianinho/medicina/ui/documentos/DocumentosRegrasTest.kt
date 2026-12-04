package com.goianinho.medicina.ui.documentos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentosRegrasTest {
    @Test fun foto_paisagem_reduz_pelo_lado_maior() = assertEquals(0.5f, escalaDaFoto(2560, 1440))

    @Test fun foto_retrato_reduz_pelo_lado_maior() = assertEquals(0.5f, escalaDaFoto(1440, 2560))

    @Test fun foto_pequena_nao_e_ampliada() = assertEquals(1f, escalaDaFoto(800, 600))

    @Test fun limite_de_700_mil_bytes() {
        assertTrue(cabeNoLimite(700_000))
        assertFalse(cabeNoLimite(700_001))
    }
}
