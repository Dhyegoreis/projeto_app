package com.goianinho.medicina.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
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
import com.goianinho.medicina.ui.comum.visual.Contador
import com.goianinho.medicina.ui.comum.visual.SnackbarGoianinho
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.BordaCard
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import java.util.Calendar

@Composable
fun ChatMedicoScreen(
    onAbrirRevisao: () -> Unit,
    onSair: () -> Unit
) {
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

    ChatMedicoConteudo(
        state = state,
        snackbarHostState = snackbarHostState,
        onAbrirRevisao = onAbrirRevisao,
        onSair = onSair,
        onTentarDeNovo = viewModel::tentarDeNovo,
        onTentarContextoDeNovo = viewModel::tentarContextoDeNovo,
        onLimparErro = viewModel::limparErro,
        onEnviarChip = { viewModel.enviar(it, devolverSeRecusado = false) },
        onEnviar = { viewModel.enviar(it) },
        onVoz = viewModel::onVozClick,
        onTextoDevolvidoUsado = viewModel::textoDevolvidoUsado
    )
}

/** Chat do médico sem ViewModel (usado também pelo @Preview e pelas capturas). */
@Composable
internal fun ChatMedicoConteudo(
    state: ChatUiState,
    snackbarHostState: SnackbarHostState,
    onAbrirRevisao: () -> Unit,
    onSair: () -> Unit,
    onTentarDeNovo: () -> Unit,
    onTentarContextoDeNovo: () -> Unit,
    onLimparErro: () -> Unit,
    onEnviarChip: (String) -> Boolean,
    onEnviar: (String) -> Unit,
    onVoz: () -> Unit,
    onTextoDevolvidoUsado: () -> Unit
) {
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

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(FundoApp)) {
            // O cabeçalho (com Sair) fica fora dos estados Carregando/Erro
            CabecalhoChatMedico(
                subtitulo = if (state.nomeUsuario.isNotBlank()) "Seu assistente · ${nomeDoMedico(state.nomeUsuario)}" else "Seu assistente",
                onSair = onSair
            )
            if (state.carregando) {
                TelaCarregando()
            } else if (state.erroFatal != null) {
                TelaErro(state.erroFatal, onTentarDeNovo = onTentarDeNovo)
            } else {
                Column(Modifier.fillMaxWidth().background(Branco)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Row(
                        Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),   // RNF-04
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Contador(state.consultasHoje?.toString() ?: "–", "consultas hoje", compacto = true, modifier = Modifier.weight(1f))
                        Contador(state.paraRevisar?.toString() ?: "–", "para revisar", alerta = true, compacto = true, modifier = Modifier.weight(1f))
                        Contador(state.semResposta.toString(), "sem resposta", compacto = true, modifier = Modifier.weight(1f))
                    }
                    }
                    HorizontalDivider(color = BordaCard)
                }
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
                    chips = listOf("Próximo paciente", "Pendências do dia", "Abrir revisões"),
                    onChip = { chip ->
                        if (chip == "Abrir revisões") {
                            onAbrirRevisao()
                            false
                        } else {
                            onEnviarChip(chip)
                        }
                    },
                    onEnviar = onEnviar,
                    onVoz = onVoz,
                    textoDevolvido = state.textoDevolvido,
                    onTextoDevolvidoUsado = onTextoDevolvidoUsado,
                    onFonteClick = { onAbrirRevisao() },
                    placeholder = "Peça algo ao Goianinho…",
                    corEnviar = AzulNoite,
                    larguraIa = 0.86f,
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

// Mensagens de MedicoChat.dc.html (horários só para a pré-visualização)
private fun hora(h: Int, m: Int) = Timestamp(Calendar.getInstance().apply { set(2026, Calendar.SEPTEMBER, 23, h, m, 0) }.time)

private fun estadoDePrototipo() = ChatUiState(
    perfil = "medico", nomeUsuario = "Carlos Lima",
    carregando = false, contextoPronto = true,
    consultasHoje = 6, paraRevisar = 3, semResposta = 1,
    mensagens = listOf(
        Mensagem(id = "1", autor = "goianinho", criadaEm = hora(8, 0),
            texto = "Bom dia, Dr. Carlos Lima. Hoje são 6 consultas. Deixei 3 resumos de exame esperando sua confirmação — o primeiro é da Ana Souza, às 09:30."),
        Mensagem(id = "2", autor = "usuario", criadaEm = hora(8, 1),
            texto = "Goianinho, o que tem de relevante no hemograma da Ana Souza?"),
        Mensagem(id = "3", autor = "goianinho", criadaEm = hora(8, 1),
            texto = "Separei 3 pontos. O ponto 2 aparece fora da faixa de referência informada pelo próprio laboratório. A avaliação é sua.",
            fonte = "Hemograma_set2026.pdf · pág. 1, linha 12"),
        Mensagem(id = "4", autor = "usuario", criadaEm = hora(8, 2),
            texto = "Confirmo. Sugere retorno em 30 dias e manda as orientações pra ela."),
        Mensagem(id = "5", autor = "goianinho", criadaEm = hora(8, 2),
            texto = "Feito. Retorno sugerido para 23/10, aguardando aceite da paciente. Orientações enviadas pelo WhatsApp, que é o canal que ela mais responde. Registrei no prontuário que o resumo teve apoio de IA.")
    )
)

@Composable
private fun PreviewChatMedico(state: ChatUiState) {
    GoianinhoMedicinaTheme {
        ChatMedicoConteudo(
            state = state, snackbarHostState = remember { SnackbarHostState() }, onAbrirRevisao = {}, onSair = {},
            onTentarDeNovo = {}, onTentarContextoDeNovo = {}, onLimparErro = {},
            onEnviarChip = { false }, onEnviar = {}, onVoz = {}, onTextoDevolvidoUsado = {}
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun ChatMedicoPreview() = PreviewChatMedico(estadoDePrototipo())

@Preview(widthDp = 390, heightDp = 844, showBackground = true, fontScale = 1.3f)
@Composable
internal fun ChatMedicoFonte13Preview() = PreviewChatMedico(estadoDePrototipo())

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun ChatMedicoErroPreview() = PreviewChatMedico(ChatUiState(carregando = false, erroFatal = "Não foi possível carregar o chat."))
