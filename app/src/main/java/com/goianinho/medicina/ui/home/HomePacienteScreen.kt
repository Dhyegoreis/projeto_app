package com.goianinho.medicina.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.R
import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.data.model.StatusDocumento
import com.goianinho.medicina.ui.comum.AVISO_VOZ
import com.goianinho.medicina.ui.comum.ERRO_SEM_MEDICO
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.TelaCarregando
import com.goianinho.medicina.ui.comum.nomeDoMedico
import com.goianinho.medicina.ui.comum.visual.AvatarGoianinho
import com.goianinho.medicina.ui.comum.visual.CabecalhoTela
import com.goianinho.medicina.ui.comum.visual.CaixaData
import com.goianinho.medicina.ui.comum.visual.CaixaIcone
import com.goianinho.medicina.ui.comum.visual.CardBase
import com.goianinho.medicina.ui.comum.visual.CardDestaque
import com.goianinho.medicina.ui.comum.visual.ChipSobreVerde
import com.goianinho.medicina.ui.comum.visual.Destaque
import com.goianinho.medicina.ui.comum.visual.EstiloAvatar
import com.goianinho.medicina.ui.comum.visual.LinhaLista
import com.goianinho.medicina.ui.comum.visual.RotuloSecao
import com.goianinho.medicina.ui.comum.visual.SnackbarGoianinho
import com.goianinho.medicina.ui.theme.AlertaFundo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.NeutroFundo
import com.goianinho.medicina.ui.theme.TextoSobreVerde
import com.goianinho.medicina.ui.theme.VerdeEscuro
import com.goianinho.medicina.ui.theme.VerdeHalo
import com.goianinho.medicina.ui.theme.VerdePrincipal
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HomePacienteScreen(
    onAbrirChat: () -> Unit,
    onAbrirAgenda: () -> Unit,
    onAbrirDocumentos: () -> Unit,
    onSair: () -> Unit
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()   // L-12
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // PH-01: o estado é selado. Erro de perfil/sessão ocupa a tela (PH-03); o outro perfil é só uma troca em andamento
    val s = when (val st = state) {
        is HomeUiState.Paciente -> st
        is HomeUiState.Erro -> {
            ErroDoInicio(
                mensagem = st.mensagem,
                onTentarDeNovo = viewModel::recarregar,
                onSair = onSair
            )
            return
        }
        else -> {
            TelaCarregando()
            return
        }
    }

    HomePacienteConteudo(
        s = s,
        snackbar = snackbar,
        onAbrirChat = onAbrirChat,
        onAbrirAgenda = onAbrirAgenda,
        onAbrirDocumentos = onAbrirDocumentos,
        onVoz = { scope.launch { snackbar.showSnackbar(AVISO_VOZ) } },   // RNF-01
        onTentarDeNovo = viewModel::recarregar,
        onSair = onSair
    )
}

/** Conteúdo do Início do paciente sem ViewModel (usado também pelo @Preview e pelas capturas). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HomePacienteConteudo(
    s: HomeUiState.Paciente,
    snackbar: SnackbarHostState,
    onAbrirChat: () -> Unit,
    onAbrirAgenda: () -> Unit,
    onAbrirDocumentos: () -> Unit,
    onVoz: () -> Unit,
    onTentarDeNovo: () -> Unit,
    onSair: () -> Unit
) {
    val medico = s.nomeMedico
    val textoAssistente = if (medico.isNotEmpty()) "Goianinho · assistente de ${nomeDoMedico(medico)}"   // H-04
    else "Goianinho · seu assistente"

    Box(
        Modifier.fillMaxSize().background(FundoApp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            Modifier
                .widthIn(max = 600.dp)                      // RNF-04
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            CabecalhoTela(titulo = "Olá, ${s.nome}", linhaAcima = s.dataHoje, onSair = onSair)

            // PH-03: falha de UMA lista; "Tentar de novo" refaz tudo e o resto do painel continua visível
            s.aviso?.let { AvisoErro(it, onTentarDeNovo = onTentarDeNovo) }

            // Card do Goianinho
            CardDestaque(Destaque.Verde) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(Modifier.padding(4.dp)) { AvatarGoianinho(44.dp, EstiloAvatar.SobreVerde) }
                    Column(Modifier.weight(1f)) {
                        Text("Em que posso ajudar hoje?", style = MaterialTheme.typography.titleSmall, color = Branco)
                        Text(textoAssistente, style = MaterialTheme.typography.bodySmall, color = TextoSobreVerde)
                    }
                }
                Box(
                    Modifier
                        .padding(top = 14.dp)
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .background(Branco, RoundedCornerShape(24.dp))
                        .clickable(onClick = onAbrirChat)
                        .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Fale ou escreva para o Goianinho…",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            color = CinzaTexto,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        // RNF-01: botão de voz mostra o aviso "em breve"; alvo de toque de 48 dp, visual de 36
                        Box(
                            Modifier.size(48.dp).clickable(onClick = onVoz),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier.size(36.dp).background(VerdePrincipal, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_mic),
                                    contentDescription = "Falar com o Goianinho",
                                    tint = Branco,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                // H-06: FlowRow quebra linha com fonte grande
                FlowRow(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    ChipSobreVerde("Marcar consulta", onAbrirAgenda)
                    ChipSobreVerde("Enviar exame", onAbrirDocumentos)
                    ChipSobreVerde("Tirar dúvida", onAbrirChat)
                }
            }

            if (!s.temMedico) {
                Text(ERRO_SEM_MEDICO, style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)
            }
            CardProximaConsulta(s.proximaConsulta, s.proximaFalhou, medico, onAbrirAgenda)

            RotuloSecao("Acompanhamento")
            if (s.documentosFalhou) {
                Text("–", color = CinzaTexto)   // PH-03: falhou, não afirma "nenhum documento"
            } else if (s.documentos.isEmpty()) {
                Text("Você ainda não enviou documentos", style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)   // RNF-05
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    s.documentos.forEach { doc -> ItemDocumento(doc, onAbrirDocumentos) }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            snackbar = { SnackbarGoianinho(it) }
        )
    }
}

@Composable
private fun CardProximaConsulta(consulta: Consulta?, falhou: Boolean, medico: String, onClick: () -> Unit) {
    val data = consulta?.dataHora?.toDate()
    if (consulta == null || data == null) {
        // RNF-05: texto da doc, com atalho para a Agenda
        CardBase(Modifier.fillMaxWidth(), onClick = onClick) {
            // PH-03: falhou, não afirma "sem consultas"
            Text(if (falhou) "–" else "Você não tem consultas marcadas", style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)
            Text(
                "Marcar consulta",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = VerdePrincipal,
                modifier = Modifier.heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically)
            )
        }
    } else {
        val locale = Locale("pt", "BR")
        val diaSemana = SimpleDateFormat("EEE", locale).format(data)
            .trimEnd('.').replaceFirstChar { it.titlecase(locale) }
        CardBase(Modifier.fillMaxWidth(), onClick = onClick) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CaixaData(diaSemana, SimpleDateFormat("dd", locale).format(data))
                Column(Modifier.weight(1f)) {
                    Text("PRÓXIMA CONSULTA", style = MaterialTheme.typography.labelSmall, color = CinzaTexto)
                    Text(
                        if (medico.isNotEmpty()) nomeDoMedico(medico) else "Seu médico",   // H-04
                        style = MaterialTheme.typography.titleSmall,
                        color = AzulNoite
                    )
                    Text(
                        "Teleconsulta · ${SimpleDateFormat("HH:mm", locale).format(data)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinzaTexto
                    )
                }
                Text(
                    "Ver",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = VerdePrincipal
                )
            }
        }
    }
}

@Composable
private fun ItemDocumento(doc: Documento, onClick: () -> Unit) {
    val (fundo, icone, cor) = when (doc.status) {
        StatusDocumento.AGUARDANDO_MEDICO -> Triple(AlertaFundo, R.drawable.ic_documento, AlertaTexto)
        StatusDocumento.CONFIRMADO, StatusDocumento.CORRIGIDO -> Triple(VerdeHalo, R.drawable.ic_check, VerdeEscuro)
        else -> Triple(NeutroFundo, R.drawable.ic_documento, CinzaTexto)
    }
    LinhaLista(
        titulo = doc.nome,
        subtitulo = rotuloDoStatus(doc.status),
        onClick = onClick,
        inicio = { CaixaIcone(icone, fundo, cor) }
    )
}

private fun rotuloDoStatus(status: String): String = when (status) {
    StatusDocumento.AGUARDANDO_MEDICO -> "Aguardando revisão do médico"
    StatusDocumento.CONFIRMADO -> "Confirmado pelo médico"
    StatusDocumento.CORRIGIDO -> "Corrigido pelo médico"
    StatusDocumento.ARQUIVADO -> "Arquivado"
    else -> status
}

private fun estadoDePrototipo(nome: String, medico: String) = HomeUiState.Paciente(
    nome = nome,
    dataHoje = "Quarta, 23/09",
    nomeMedico = medico,
    temMedico = true,
    proximaConsulta = Consulta(
        dataHora = Timestamp(Calendar.getInstance().apply { set(2026, Calendar.SEPTEMBER, 24, 9, 30, 0) }.time)
    ),
    documentos = listOf(
        Documento(nome = "Hemograma completo", status = StatusDocumento.AGUARDANDO_MEDICO),
        Documento(nome = "Ultrassom abdominal", status = StatusDocumento.CONFIRMADO)
    ),
    proximaFalhou = false,
    documentosFalhou = false,
    aviso = null
)

@Composable
private fun PreviewHome(s: HomeUiState.Paciente) {
    GoianinhoMedicinaTheme {
        HomePacienteConteudo(
            s = s, snackbar = remember { SnackbarHostState() },
            onAbrirChat = {}, onAbrirAgenda = {}, onAbrirDocumentos = {},
            onVoz = {}, onTentarDeNovo = {}, onSair = {}
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun HomePacientePreview() = PreviewHome(estadoDePrototipo("Ana Souza", "Carlos Lima"))

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun HomePacienteNomeLongoPreview() =
    PreviewHome(estadoDePrototipo("Maria Aparecida dos Santos Figueiredo", "Carlos Lima"))

@Preview(widthDp = 390, heightDp = 844, showBackground = true, fontScale = 1.3f)
@Composable
internal fun HomePacienteFonte13Preview() = PreviewHome(estadoDePrototipo("Ana Souza", "Carlos Lima"))
