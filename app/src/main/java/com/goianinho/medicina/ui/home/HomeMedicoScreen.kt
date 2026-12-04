package com.goianinho.medicina.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.R
import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.nomeDoMedico
import com.goianinho.medicina.ui.comum.saudacaoDoMomento
import com.goianinho.medicina.ui.comum.visual.BotaoSobreDestaque
import com.goianinho.medicina.ui.comum.visual.CabecalhoTela
import com.goianinho.medicina.ui.comum.visual.CardBase
import com.goianinho.medicina.ui.comum.visual.CardDestaque
import com.goianinho.medicina.ui.comum.visual.Contador
import com.goianinho.medicina.ui.comum.visual.Destaque
import com.goianinho.medicina.ui.comum.visual.LinhaLista
import com.goianinho.medicina.ui.comum.visual.RotuloSecao
import com.goianinho.medicina.ui.theme.AlertaPonto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.TextoSobreVerde
import com.goianinho.medicina.ui.theme.TextoSobreVerdeForte
import com.goianinho.medicina.ui.theme.VerdeBrilho
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeMedicoScreen(
    onAbrirChat: () -> Unit,
    onAbrirRevisoes: () -> Unit,
    onAbrirAgenda: () -> Unit,
    onSair: () -> Unit,
    onIniciarChamada: () -> Unit
) {
    val viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()   // L-12

    // PH-01: o estado é selado. Erro de perfil/sessão ocupa a tela (PH-03); o outro perfil é só uma troca em andamento
    val s = when (val st = state) {
        is HomeUiState.Medico -> st
        is HomeUiState.Erro -> {
            ErroDoInicio(
                mensagem = st.mensagem,
                onTentarDeNovo = viewModel::recarregar,
                onSair = onSair
            )
            return
        }
        else -> {
            CarregandoDoInicio(onSair)
            return
        }
    }

    HomeMedicoConteudo(
        s = s,
        onAbrirChat = onAbrirChat,
        onAbrirRevisoes = onAbrirRevisoes,
        onAbrirAgenda = onAbrirAgenda,
        onIniciarChamada = onIniciarChamada,
        onTentarDeNovo = viewModel::recarregar,
        onSair = onSair
    )
}

/** Conteúdo do Início do médico sem ViewModel (usado também pelo @Preview e pelas capturas). */
@Composable
internal fun HomeMedicoConteudo(
    s: HomeUiState.Medico,
    onAbrirChat: () -> Unit,
    onAbrirRevisoes: () -> Unit,
    onAbrirAgenda: () -> Unit,
    onIniciarChamada: () -> Unit,
    onTentarDeNovo: () -> Unit,
    onSair: () -> Unit
) {
    val hora = SimpleDateFormat("HH:mm", Locale("pt", "BR"))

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CabecalhoTela(
                titulo = "${saudacaoDoMomento()}, ${nomeDoMedico(s.nome)}",   // H-04
                linhaAcima = s.dataHoje,
                onSair = onSair
            )

            // PH-03: falha de UMA lista; "Tentar de novo" refaz tudo e o resto do painel continua visível
            s.aviso?.let { AvisoErro(it, onTentarDeNovo = onTentarDeNovo) }

            // RF-35: cada contador leva à aba correspondente
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Contador(textoDoContador(s.consultasHoje.size, s.consultasFalhou), "consultas hoje", onClick = onAbrirAgenda, modifier = Modifier.weight(1f).fillMaxHeight())
                Contador(textoDoContador(s.pendentes.size, s.pendentesFalhou), "para revisar", alerta = true, onClick = onAbrirRevisoes, modifier = Modifier.weight(1f).fillMaxHeight())
                Contador(s.semResposta.toString(), "sem resposta", onClick = onAbrirChat, modifier = Modifier.weight(1f).fillMaxHeight())
            }

            // Próxima consulta (RF-35: o card abre a Agenda do dia)
            CardDestaque(Destaque.Escuro, onClick = onAbrirAgenda) {
                val proxima = s.proximaDoDia
                val data = proxima?.dataHora?.toDate()
                Column(
                    Modifier.heightIn(min = ALTURA_MINIMA_CARD),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (proxima == null || data == null) {
                        Text("HOJE", style = MaterialTheme.typography.labelSmall, color = TextoSobreVerde)
                        Text(
                            // PH-03: lista que falhou não vira "Nenhuma consulta marcada"
                            if (s.consultasFalhou) "–"
                            else if (s.consultasHoje.isNotEmpty()) "Nenhuma consulta restante hoje." else "Nenhuma consulta marcada",
                            style = MaterialTheme.typography.titleLarge,
                            color = Branco
                        )
                        if (!s.consultasFalhou && s.consultasHoje.isEmpty()) {
                            Text(
                                "Quando um paciente marcar, o briefing aparece aqui.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSobreVerdeForte
                            )
                        }
                    } else {
                        val paciente = s.nomesPacientes[proxima.pacienteId].orEmpty().ifEmpty { "Paciente" }
                        // H-08: só habilita "Ver briefing" se este paciente tem resumo pendente
                        val temPendencia = s.pendentes.any { it.pacienteId == proxima.pacienteId }
                        Text(
                            "${s.rotuloProximaDoDia} · ${hora.format(data)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextoSobreVerde
                        )
                        Text(
                            "$paciente · teleconsulta",
                            style = MaterialTheme.typography.titleLarge,
                            color = Branco
                        )
                        Text(
                            "Briefing pronto. A avaliação clínica é sua.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSobreVerdeForte
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BotaoSobreDestaque(
                                "Ver briefing", onAbrirRevisoes, solido = false,
                                modifier = Modifier.weight(1f), enabled = temPendencia, altura = 44.dp
                            )
                            BotaoSobreDestaque(
                                "Iniciar", onIniciarChamada, solido = true,
                                modifier = Modifier.weight(1f), altura = 44.dp, textoEscuro = true
                            )
                        }
                    }
                }
            }

            RotuloSecao("Precisa de você", "Ver todas", onAbrirRevisoes)
            if (s.pendentesFalhou) {
                Text("–", style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)   // PH-03: falhou, não afirma "nada pendente"
            } else if (s.pendentes.isEmpty()) {
                CardBase(Modifier.fillMaxWidth()) {
                    Text("Nada precisa de você agora", style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)   // RNF-05
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    s.pendentes.take(3).forEach { doc ->
                        val paciente = s.nomesPacientes[doc.pacienteId].orEmpty().ifEmpty { "Paciente" }
                        LinhaLista(
                            titulo = "Revisar ${doc.nome} · $paciente",
                            subtitulo = "Aguardando sua confirmação",
                            onClick = onAbrirRevisoes,
                            inicio = { Box(Modifier.size(10.dp).background(AlertaPonto, CircleShape)) }
                        )
                    }
                }
            }

            // Campo de pergunta ao Goianinho
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(Branco, RoundedCornerShape(24.dp))
                    .border(1.dp, CinzaBorda, RoundedCornerShape(24.dp))
                    .clickable(onClick = onAbrirChat)
                    .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Pergunte ao Goianinho…",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = CinzaTexto,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    Modifier
                        .size(36.dp)
                        .shadow(8.dp, CircleShape, spotColor = VerdeBrilho, ambientColor = VerdeBrilho)
                        .background(AzulNoite, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painterResource(R.drawable.ic_goianinho),
                        contentDescription = "Abrir o chat",
                        tint = Branco,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/** O card escuro tem o mesmo tamanho com e sem consulta (spec §4.6). */
private val ALTURA_MINIMA_CARD = 150.dp

private fun estadoDePrototipo(
    medico: String = "Carlos Lima",
    paciente: String = "Ana Souza",
    comConsulta: Boolean = true
): HomeUiState.Medico {
    val consulta = Consulta(
        pacienteId = "p1",
        dataHora = Timestamp(Calendar.getInstance().apply { set(2026, Calendar.SEPTEMBER, 24, 9, 30, 0) }.time)
    )
    return HomeUiState.Medico(
        nome = medico,
        dataHoje = "Quinta, 24/09",
        consultasHoje = if (comConsulta) List(6) { consulta } else emptyList(),
        proximaDoDia = if (comConsulta) consulta else null,
        rotuloProximaDoDia = "PRÓXIMA",
        pendentes = listOf(
            Documento(pacienteId = "p1", nome = "hemograma"),
            Documento(pacienteId = "p2", nome = "exame")
        ),
        semResposta = 1,
        nomesPacientes = mapOf("p1" to paciente, "p2" to "Bruno Alves"),
        consultasFalhou = false,
        pendentesFalhou = false,
        aviso = null
    )
}

@Composable
private fun PreviewHomeMedico(s: HomeUiState.Medico) {
    GoianinhoMedicinaTheme {
        HomeMedicoConteudo(
            s = s, onAbrirChat = {}, onAbrirRevisoes = {}, onAbrirAgenda = {},
            onIniciarChamada = {}, onTentarDeNovo = {}, onSair = {}
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun HomeMedicoPreview() = PreviewHomeMedico(estadoDePrototipo())

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun HomeMedicoSemConsultaPreview() = PreviewHomeMedico(estadoDePrototipo(comConsulta = false))

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun HomeMedicoNomeLongoPreview() =
    PreviewHomeMedico(estadoDePrototipo(medico = "Carlos Eduardo Albuquerque de Figueiredo Lima", paciente = "Maria Aparecida dos Santos Figueiredo"))

@Preview(widthDp = 390, heightDp = 844, showBackground = true, fontScale = 1.3f)
@Composable
internal fun HomeMedicoFonte13Preview() = PreviewHomeMedico(estadoDePrototipo())
