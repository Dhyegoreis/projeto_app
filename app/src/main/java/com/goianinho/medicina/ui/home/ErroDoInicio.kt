package com.goianinho.medicina.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.comum.TelaErro
import com.goianinho.medicina.ui.theme.VerdePrincipal

// PH-03: erro de perfil/sessão no lugar do painel, com "Tentar de novo" e "Sair" ainda acessíveis
@Composable
internal fun ErroDoInicio(mensagem: String, onTentarDeNovo: () -> Unit, onSair: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onSair) { Text("Sair", color = VerdePrincipal) }
        }
        TelaErro(mensagem = mensagem, onTentarDeNovo = onTentarDeNovo, modifier = Modifier.weight(1f))
    }
}
