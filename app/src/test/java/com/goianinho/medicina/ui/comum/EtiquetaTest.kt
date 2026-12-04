package com.goianinho.medicina.ui.comum

import com.goianinho.medicina.data.model.StatusDocumento
import com.goianinho.medicina.ui.comum.visual.TipoEtiqueta
import com.goianinho.medicina.ui.comum.visual.etiquetaDoDocumento
import org.junit.Test
import org.junit.Assert.assertEquals

class EtiquetaTest {
    @Test fun aguardandoPaciente() = assertEquals("Aguardando médico" to TipoEtiqueta.Alerta, etiquetaDoDocumento(StatusDocumento.AGUARDANDO_MEDICO, visaoMedico = false))
    @Test fun aguardandoMedico() = assertEquals("Aguardando você" to TipoEtiqueta.Alerta, etiquetaDoDocumento(StatusDocumento.AGUARDANDO_MEDICO, visaoMedico = true))
    @Test fun confirmado() = assertEquals("Confirmado" to TipoEtiqueta.Ok, etiquetaDoDocumento(StatusDocumento.CONFIRMADO, false))
    @Test fun corrigidoPaciente() = assertEquals("Corrigido" to TipoEtiqueta.Corrigido, etiquetaDoDocumento(StatusDocumento.CORRIGIDO, false))
    @Test fun corrigidoMedico() = assertEquals("Corrigido por você" to TipoEtiqueta.Corrigido, etiquetaDoDocumento(StatusDocumento.CORRIGIDO, true))
    @Test fun arquivado() = assertEquals("Arquivado" to TipoEtiqueta.Neutro, etiquetaDoDocumento(StatusDocumento.ARQUIVADO, false))
    @Test fun desconhecido() = assertEquals("Aguardando médico" to TipoEtiqueta.Alerta, etiquetaDoDocumento("xyz", false))
}
