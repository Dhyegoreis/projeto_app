package com.goianinho.medicina.ui.chat

import com.goianinho.medicina.ui.comum.visual.BotaoSair
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.TelaCarregando
import com.goianinho.medicina.ui.comum.TelaErro
import com.goianinho.medicina.ui.comum.nomeDoMedico
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.foundation.layout.Box
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.data.model.Mensagem
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.VerdePrincipal

@Composable
fun ChatPacienteScreen(onSair: () -> Unit) {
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
    val mensagens = if (state.mensagens.isEmpty() &&
        state.nomeUsuario.isNotBlank()) {
        listOf(
            Mensagem(
                id = "boas-vindas",
                autor = "goianinho",
                texto = "Olá, ${state.nomeUsuario}. Sou o Goianinho, ${if (state.nomeMedico.isNotBlank()) "assistente do ${nomeDoMedico(state.nomeMedico)}" else "seu assistente"}. " +
                    "Posso marcar consultas, organizar seus exames e levar tudo pronto para a consulta."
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
                    .background(Branco)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    "Goianinho",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = AzulNoite
                )
                Text(
                    if (state.nomeMedico.isNotBlank()) "Assistente do ${nomeDoMedico(state.nomeMedico)}" else "Goianinho · seu assistente",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinzaTexto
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
            ChatConteudo(
                mensagens = mensagens,
                digitando = state.digitando,
                chips = listOf("Marcar consulta", "Enviar outro exame", "Tirar dúvida"),
                onChip = { viewModel.enviar(it, devolverSeRecusado = false) },
                onEnviar = { viewModel.enviar(it) },
                onVoz = viewModel::onVozClick,
                textoDevolvido = state.textoDevolvido,
                onTextoDevolvidoUsado = viewModel::textoDevolvidoUsado,
                onFonteClick = null,
                placeholder = "Fale com o Goianinho…",
                corEnviar = VerdePrincipal,
                enabled = state.podeEnviar
            )
        }
        Box(Modifier.align(Alignment.TopEnd)) { BotaoSair(onSair) }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).imePadding()
        )
    }
}
