package com.goianinho.medicina.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.TelaCarregando
import com.goianinho.medicina.ui.comum.nomeDoMedico
import com.goianinho.medicina.ui.comum.saudacaoDoMomento
import com.goianinho.medicina.ui.theme.AlertaFundo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.VerdePrincipal
import java.text.SimpleDateFormat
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
    val hora = SimpleDateFormat("HH:mm", Locale("pt", "BR"))

    // PH-01: o estado é selado. Erro de perfil/sessão ocupa a tela (PH-03); o outro perfil é só uma troca em andamento
    val s = when (val st = state) {
        is HomeUiState.Medico -> st
        is HomeUiState.Erro -> {
            ErroDoInicio(
                mensagem = st.mensagem,
                onTentarDeNovo = viewModel::recarregar,
                onSair = {
                    viewModel.sair()
                    onSair()
                }
            )
            return
        }
        else -> {
            TelaCarregando()
            return
        }
    }

    Box(
        Modifier.fillMaxSize().background(FundoApp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            Modifier
                .widthIn(max = 600.dp)                      // RNF-04
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(s.dataHoje, style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)
                    Text(
                        "${saudacaoDoMomento()}, ${nomeDoMedico(s.nome)}",   // H-04
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = AzulNoite
                    )
                }
                TextButton(onClick = {
                    viewModel.sair()
                    onSair()
                }) { Text("Sair", color = VerdePrincipal) }
            }

            // PH-03: falha de UMA lista; "Tentar de novo" refaz tudo e o resto do painel continua visível
            s.aviso?.let {
                AvisoErro(it)
                TextButton(onClick = viewModel::recarregar) { Text("Tentar de novo") }
            }

            // Contadores
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // RF-35: cada contador leva à aba correspondente
                Contador(textoDoContador(s.consultasHoje.size, s.consultasFalhou), "consultas hoje", Branco, AzulNoite, Modifier.weight(1f), onAbrirAgenda)
                Contador(textoDoContador(s.pendentes.size, s.pendentesFalhou), "para revisar", AlertaFundo, AlertaTexto, Modifier.weight(1f), onAbrirRevisoes)
                Contador(s.semResposta.toString(), "sem resposta", Branco, AzulNoite, Modifier.weight(1f), onAbrirChat)
            }

            // Próxima consulta (RF-35: o card abre a Agenda do dia)
            Card(
                onClick = onAbrirAgenda,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = AzulNoite),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val proxima = s.proximaDoDia
                    val data = proxima?.dataHora?.toDate()
                    if (proxima == null || data == null) {
                        Text(
                            // PH-03: lista que falhou não vira "Nenhuma consulta marcada"
                            if (s.consultasFalhou) "–"
                            else if (s.consultasHoje.isNotEmpty()) "Nenhuma consulta restante hoje." else "Nenhuma consulta marcada",
                            color = Branco,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        val paciente = s.nomesPacientes[proxima.pacienteId].orEmpty().ifEmpty { "Paciente" }
                        // H-08: só habilita "Ver briefing" se este paciente tem resumo pendente
                        val temPendencia = s.pendentes.any { it.pacienteId == proxima.pacienteId }
                        Text(
                            "${s.rotuloProximaDoDia} · ${hora.format(data)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Branco
                        )
                        Text(
                            "$paciente · teleconsulta",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Branco
                        )
                        Text(
                            "Briefing pronto. A avaliação clínica é sua.",
                            color = Branco
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = onAbrirRevisoes,
                                enabled = temPendencia,
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(
                                    1.dp,
                                    if (temPendencia) Branco else Branco.copy(alpha = 0.4f)
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Branco,
                                    disabledContentColor = Branco.copy(alpha = 0.5f)
                                )
                            ) { Text("Ver briefing") }
                            Button(
                                onClick = onIniciarChamada,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Branco,
                                    contentColor = AzulNoite
                                )
                            ) { Text("Iniciar") }
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "PRECISA DE VOCÊ",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = CinzaTexto
                )
                TextButton(onClick = onAbrirRevisoes) {
                    Text("Ver todas", color = VerdePrincipal, fontWeight = FontWeight.Bold)
                }
            }
            if (s.pendentesFalhou) {
                Text("–", color = CinzaTexto)   // PH-03: falhou, não afirma "nada pendente"
            } else if (s.pendentes.isEmpty()) {
                Text("Nada precisa de você agora", color = CinzaTexto)   // RNF-05
            } else {
                s.pendentes.take(3).forEach { doc ->
                    val paciente = s.nomesPacientes[doc.pacienteId].orEmpty().ifEmpty { "Paciente" }
                    ItemPendente("Revisar ${doc.nome} · $paciente", "Aguardando sua confirmação", AlertaTexto, onAbrirRevisoes)
                }
            }

            // Campo de pergunta ao Goianinho
            Surface(
                onClick = onAbrirChat,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = Branco,
                border = BorderStroke(1.dp, CinzaBorda)
            ) {
                Row(
                    Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pergunte ao Goianinho…", modifier = Modifier.weight(1f), color = CinzaTexto)
                    Box(
                        Modifier.size(36.dp).background(AzulNoite, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_chat),
                            contentDescription = "Abrir o chat",
                            tint = Branco
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Contador(
    valor: String,
    rotulo: String,
    fundo: Color,
    texto: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.outlinedCardColors(containerColor = fundo),
        border = BorderStroke(1.dp, CinzaBorda),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                valor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = texto
            )
            Text(rotulo, style = MaterialTheme.typography.bodySmall, color = texto)
        }
    }
}

@Composable
private fun ItemPendente(titulo: String, apoio: String, ponto: Color, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = Branco),
        border = BorderStroke(1.dp, CinzaBorda),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(10.dp).background(ponto, CircleShape))
            Column {
                Text(
                    titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AzulNoite
                )
                Text(apoio, color = CinzaTexto)
            }
        }
    }
}