package com.goianinho.medicina.ui.comum

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

// Estado de uma lista ouvida: uma falha vira valor e não encerra o fluxo de fora.
sealed interface Carga<out T> {
    data object Carregando : Carga<Nothing>
    data class Erro(val mensagem: String) : Carga<Nothing>
    data class Pronto<T>(val valor: T) : Carga<T>
}

fun <T> Flow<T>.comoCarga(oQueFalhou: String): Flow<Carga<T>> =
    map<T, Carga<T>> { Carga.Pronto(it) }
        .onStart { emit(Carga.Carregando) }
        .catch { e ->
            Log.e("Goianinho", "$oQueFalhou falhou", e)
            emit(Carga.Erro(mensagemDeErro(e)))
        }
