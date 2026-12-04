package com.goianinho.medicina.ui.chat

import com.goianinho.medicina.ui.comum.visual.BotaoSair
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.TelaCarregando
import com.goianinho.medicina.ui.comum.TelaErro
import com.goianinho.medicina.ui.comum.nomeDoMedico
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.foundation.layout.Box
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.data.model.Mensagem
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.VerdeClaro
import androidx.compose.foundation.layout.RowScope

@Composable
fun ChatMedicoScreen(
    onAbrirRevisao: () -> Unit,
    onSair: () -> Unit
) {
    val viewModel: ChatViewModel = viewModel(factory = ChatViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()   // L-12

    if (state.carregando) {
        TelaCarregando()
        return
    }
    state.erroFatal?.let {
        TelaErro(it, onTentarDeNovo = viewModel::tentarDeNovo)
        return
    }

    // Com o histórico vazio, uma bolha local de boas-vindas (não é gravada)
    val mensagens = if (state.mensagens.isEmpty()) {
        listOf(
            Mensagem(
                id = "boas-vindas",
                autor = "goianinho",
                texto = "Olá, ${nomeDoMedico(state.nomeUsuario)}. Sou o Goianinho. " +
                    "Posso mostrar o próximo paciente ou as pendências do dia."
            )
        )
    } else {
        state.mensagens
    }

    val snackbarHostState = remember { SnackbarHostState() }
    // Aviso de voz (C-09): aparece num Snackbar e e limpo depois
    LaunchedEffect(state.aviso) {
        state.aviso?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limparAviso()
        }
    }

    Box(Modifier.fillMaxSize()) {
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
                    "Seu assistente · ${nomeDoMedico(state.nomeUsuario)}",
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
                Contador(state.consultasHoje, "consultas hoje", AzulNoite)
                Contador(state.paraRevisar, "para revisar", AlertaTexto)
                Contador(state.semResposta, "sem resposta", AzulNoite)
            }
            ChatConteudo(
                mensagens = mensagens,
                digitando = state.digitando,
                chips = listOf("Próximo paciente", "Pendências do dia", "Abrir revisões"),
                onChip = { chip ->
                    if (chip == "Abrir revisões") {
                        onAbrirRevisao()
                        false
                    } else {
                        viewModel.enviar(chip, devolverSeRecusado = false)
                    }
                },
                onEnviar = { viewModel.enviar(it) },
                onVoz = viewModel::onVozClick,
                textoDevolvido = state.textoDevolvido,
                onTextoDevolvidoUsado = viewModel::textoDevolvidoUsado,
                onFonteClick = { onAbrirRevisao() },
                placeholder = "Peça algo ao Goianinho…",
                corEnviar = AzulNoite,
                enabled = state.podeEnviar
            )
        }
        Box(Modifier.align(Alignment.TopEnd)) { BotaoSair(onSair, Branco) }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).imePadding()
        )
    }
}

@Composable
private fun RowScope.Contador(valor: Int?, rotulo: String, cor: androidx.compose.ui.graphics.Color) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            valor?.toString() ?: "–",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = cor
        )
        Text(rotulo, style = MaterialTheme.typography.bodySmall, color = CinzaTexto)
    }
}
