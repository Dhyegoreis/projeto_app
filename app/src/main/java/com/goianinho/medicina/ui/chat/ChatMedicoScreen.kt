package com.goianinho.medicina.ui.chat

import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.TelaCarregando
import com.goianinho.medicina.ui.comum.TelaErro
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.VerdeClaro
import androidx.compose.foundation.layout.RowScope

@Composable
fun ChatMedicoScreen(
    onAbrirRevisao: () -> Unit
) {
    val viewModel: ChatViewModel = viewModel(factory = ChatViewModel.Factory)
    val state by viewModel.uiState.collectAsState()

    if (state.carregando) {
        TelaCarregando()
        return
    }
    state.erroFatal?.let {
        TelaErro(it, onTentarDeNovo = viewModel::tentarDeNovo)
        return
    }

    Column(Modifier.fillMaxSize().background(FundoApp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(AzulNoite)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                "Goianinho",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Branco
            )
            Text(
                "Seu assistente · Dr. ${state.nomeUsuario}",
                style = MaterialTheme.typography.bodyMedium,
                color = VerdeClaro
            )
        }
        state.avisoContexto?.let {
            AvisoErro(it, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            TextButton(onClick = viewModel::tentarContextoDeNovo, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text("Tentar de novo")
            }
        }
        state.erro?.let {
            AvisoErro(
                it,
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                onSumir = { viewModel.limparErro() }
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(Branco)
                .padding(vertical = 8.dp)
        ) {
            state.consultasHoje?.let { Contador(it, "consultas hoje", AzulNoite) }
            state.paraRevisar?.let { Contador(it, "para revisar", AlertaTexto) }
            Contador(state.semResposta, "sem resposta", AzulNoite)
        }
        ChatConteudo(
            mensagens = state.mensagens,
            digitando = state.digitando,
            chips = listOf("Próximo paciente", "Pendências do dia", "Abrir revisões"),
            onChip = { chip ->
                if (chip == "Abrir revisões") {
                    onAbrirRevisao()
                    false
                } else {
                    viewModel.enviar(chip)
                    true
                }
            },
            onEnviar = { viewModel.enviar(it) },
            onVoz = { },
            textoDevolvido = state.textoDevolvido,
            onTextoDevolvidoUsado = viewModel::textoDevolvidoUsado,
            onFonteClick = { onAbrirRevisao() },
            placeholder = "Peça algo ao Goianinho…",
            corEnviar = AzulNoite,
            enabled = state.podeEnviar
        )
    }
}

@Composable
private fun RowScope.Contador(valor: Int, rotulo: String, cor: androidx.compose.ui.graphics.Color) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            valor.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = cor
        )
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = CinzaTexto)
    }
}
