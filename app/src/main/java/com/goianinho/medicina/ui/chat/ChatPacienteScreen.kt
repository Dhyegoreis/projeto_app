package com.goianinho.medicina.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.Timestamp
import com.goianinho.medicina.data.model.Mensagem
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.TelaCarregando
import com.goianinho.medicina.ui.comum.TelaErro
import com.goianinho.medicina.ui.comum.nomeDoMedico
import com.goianinho.medicina.ui.comum.visual.SnackbarGoianinho
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.VerdePrincipal
import java.util.Calendar

@Composable
fun ChatPacienteScreen(onSair: () -> Unit) {
    val viewModel: ChatViewModel = viewModel(factory = ChatViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()   // L-12

    val snackbarHostState = remember { SnackbarHostState() }
    // Aviso de voz (C-09): aparece num Snackbar e e limpo depois
    LaunchedEffect(state.aviso) {
        state.aviso?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limparAviso()
        }
    }

    ChatPacienteConteudo(
        state = state,
        snackbarHostState = snackbarHostState,
        onSair = onSair,
        onTentarDeNovo = viewModel::tentarDeNovo,
        onTentarContextoDeNovo = viewModel::tentarContextoDeNovo,
        onLimparErro = viewModel::limparErro,
        onChip = { viewModel.enviar(it, devolverSeRecusado = false) },
        onEnviar = { viewModel.enviar(it) },
        onVoz = viewModel::onVozClick,
        onTextoDevolvidoUsado = viewModel::textoDevolvidoUsado
    )
}

/** Chat do paciente sem ViewModel (usado também pelo @Preview e pelas capturas). */
@Composable
internal fun ChatPacienteConteudo(
    state: ChatUiState,
    snackbarHostState: SnackbarHostState,
    onSair: () -> Unit,
    onTentarDeNovo: () -> Unit,
    onTentarContextoDeNovo: () -> Unit,
    onLimparErro: () -> Unit,
    onChip: (String) -> Boolean,
    onEnviar: (String) -> Unit,
    onVoz: () -> Unit,
    onTextoDevolvidoUsado: () -> Unit
) {
    // Com o histórico vazio, uma bolha local de boas-vindas (não é gravada)
    val mensagens = if (state.mensagens.isEmpty() && state.nomeUsuario.isNotBlank()) {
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

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(FundoApp)) {
            // O cabeçalho (com Sair) fica fora dos estados Carregando/Erro
            CabecalhoChatPaciente(
                subtitulo = if (state.nomeMedico.isNotBlank()) "Assistente do ${nomeDoMedico(state.nomeMedico)}" else "Goianinho · seu assistente",
                onSair = onSair
            )
            if (state.carregando) {
                TelaCarregando()
            } else if (state.erroFatal != null) {
                TelaErro(state.erroFatal, onTentarDeNovo = onTentarDeNovo)
            } else {
                state.avisoContexto?.let {
                    AvisoErro(it, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), onTentarDeNovo = onTentarContextoDeNovo)
                }
                state.erro?.let {
                    AvisoErro(
                        it,
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        onSumir = onLimparErro
                    )
                }
                ChatConteudo(
                    mensagens = mensagens,
                    digitando = state.digitando,
                    chips = listOf("Marcar consulta", "Enviar outro exame", "Tirar dúvida"),
                    onChip = onChip,
                    onEnviar = onEnviar,
                    onVoz = onVoz,
                    textoDevolvido = state.textoDevolvido,
                    onTextoDevolvidoUsado = onTextoDevolvidoUsado,
                    onFonteClick = null,
                    placeholder = "Fale com o Goianinho…",
                    corEnviar = VerdePrincipal,
                    larguraIa = 0.84f,
                    enabled = state.podeEnviar
                )
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).imePadding(),
            snackbar = { SnackbarGoianinho(it) }
        )
    }
}

// Mensagens de Chat.dc.html (horários só para a pré-visualização)
private fun hora(h: Int, m: Int) = Timestamp(Calendar.getInstance().apply { set(2026, Calendar.SEPTEMBER, 23, h, m, 0) }.time)

private fun estadoDePrototipo() = ChatUiState(
    perfil = "paciente", nomeUsuario = "Ana Souza", nomeMedico = "Carlos Lima",
    carregando = false, contextoPronto = true,
    mensagens = listOf(
        Mensagem(id = "1", autor = "goianinho", criadaEm = hora(9, 12),
            texto = "Olá, Ana Souza. Sou o Goianinho, assistente do Dr. Carlos Lima. Posso marcar consultas, organizar seus exames e levar tudo pronto para ele."),
        Mensagem(id = "2", autor = "usuario", criadaEm = hora(9, 13),
            texto = "Goianinho, mandei meu exame de sangue. Pode apresentar pro médico e ver um horário essa semana?"),
        Mensagem(id = "3", autor = "goianinho", criadaEm = hora(9, 13),
            texto = "Recebi o hemograma. Organizei os pontos principais num resumo e enviei para o Dr. Carlos Lima revisar — só ele confirma o resultado.",
            fonte = "Hemograma_set2026.pdf · pág. 1, linhas 8–14"),
        Mensagem(id = "4", autor = "goianinho", criadaEm = hora(9, 14),
            texto = "Ele tem teleconsulta na quinta (24/09) às 09:30 ou 14:00. Quer que eu reserve algum?")
    )
)

@Composable
private fun PreviewChatPaciente(state: ChatUiState) {
    GoianinhoMedicinaTheme {
        ChatPacienteConteudo(
            state = state, snackbarHostState = remember { SnackbarHostState() }, onSair = {},
            onTentarDeNovo = {}, onTentarContextoDeNovo = {}, onLimparErro = {},
            onChip = { false }, onEnviar = {}, onVoz = {}, onTextoDevolvidoUsado = {}
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun ChatPacientePreview() = PreviewChatPaciente(estadoDePrototipo())

@Preview(widthDp = 390, heightDp = 844, showBackground = true, fontScale = 1.3f)
@Composable
internal fun ChatPacienteFonte13Preview() = PreviewChatPaciente(estadoDePrototipo())

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun ChatPacienteCarregandoPreview() = PreviewChatPaciente(ChatUiState(carregando = true))
