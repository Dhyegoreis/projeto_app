package com.goianinho.medicina.ui.comum

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class CargaTest {
    @Test fun sucesso() = runBlocking {
        assertEquals(listOf(Carga.Carregando, Carga.Pronto(1)), flowOf(1).comoCarga("x").toList())
    }

    @Test fun falha_viraErroENaoLanca() = runBlocking {
        val r = flow<Int> { throw IllegalStateException() }.comoCarga("x").toList()
        assertEquals(listOf(Carga.Carregando, Carga.Erro("Algo deu errado. Tente de novo.")), r)
    }
}
