package com.goianinho.medicina.data

import com.goianinho.medicina.data.model.Mensagem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ConstantesTest {
    @Test
    fun colecoes() {
        assertEquals("usuarios", COL_USUARIOS)
        assertEquals("mensagens", COL_MENSAGENS)
        assertEquals("documentos", COL_DOCUMENTOS)
        assertEquals("horarios", COL_HORARIOS)
        assertEquals("consultas", COL_CONSULTAS)
    }

    @Test
    fun mensagemSemDonoId_temPadraoVazio() {
        assertEquals("", Mensagem().donoId)
    }

    // RN-12: o texto provisório não pode voltar — paciente novo seria vinculado a um médico que não existe
    @Test
    fun medicoTesteIdEhUmUidReal() {
        assertFalse(MEDICO_TESTE_ID.isBlank())
        assertFalse(MEDICO_TESTE_ID.contains("COLOQUE_AQUI"))
    }
}
