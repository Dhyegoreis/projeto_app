package com.goianinho.medicina.ui.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.ui.comum.TelaCarregando
import com.goianinho.medicina.ui.comum.TelaErro
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdePrincipal

// Módulo 4. Tela real: ver doc.md desta pasta. Protótipo: "4 · Agenda (paciente)".
// Mantenha os parâmetros: é por eles que a navegação liga esta tela às outras.
@Composable
fun AgendaPacienteScreen(
    onEntrarNaChamada: () -> Unit,
    viewModel: AgendaViewModel = viewModel(factory = AgendaViewModel.Factory)
) {
    val uiState by viewModel.uiStatePaciente.collectAsStateWithLifecycle()

    when (val estado = uiState) {
        AgendaPacienteUiState.Carregando -> TelaCarregando()
        is AgendaPacienteUiState.Erro -> TelaErro(estado.mensagem, onTentarDeNovo = viewModel::tentarDeNovoHorarios)
        is AgendaPacienteUiState.Sucesso -> {
            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(estado.aviso) {
                estado.aviso?.let {
                    snackbarHostState.showSnackbar(it)
                    viewModel.limparAviso()
                }
            }
            LaunchedEffect(estado.erroReserva) {
                estado.erroReserva?.let {
                    snackbarHostState.showSnackbar(it)
                    viewModel.limparErroReserva()
                }
            }
            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                AgendaPacienteConteudo(
                    estado = estado,
                    modifier = Modifier.padding(padding),
                    onEntrarNaChamada = onEntrarNaChamada,
                    onDiaClick = viewModel::selecionarDia,
                    onHorarioClick = viewModel::selecionarHorario,
                    onConfirmar = viewModel::confirmarReserva,
                    onTentarDeNovoHorarios = viewModel::tentarDeNovoHorarios,
                    onTentarDeNovoProxima = viewModel::tentarDeNovoProxima
                )
            }
        }
    }
}

@Composable
private fun AgendaPacienteConteudo(
    estado: AgendaPacienteUiState.Sucesso,
    modifier: Modifier = Modifier,
    onEntrarNaChamada: () -> Unit,
    onDiaClick: (String) -> Unit,
    onHorarioClick: (HorarioUi) -> Unit,
    onConfirmar: () -> Unit,
    onTentarDeNovoHorarios: () -> Unit,
    onTentarDeNovoProxima: () -> Unit
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                "Agenda",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = AzulNoite
            )

            // Vermelho 4: nunca mostra consulta de mentira — só o card quando existe uma de verdade
            when {
                estado.proximaCarregando -> CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                estado.erroProxima != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(estado.erroProxima, color = MaterialTheme.colorScheme.error)
                    Button(onClick = onTentarDeNovoProxima) { Text("Tentar de novo") }
                }
                estado.proximaConsulta != null -> CardProximaConsulta(
                    medicoNome = estado.medicoNome,
                    tipoEData = "Teleconsulta · ${estado.proximaConsulta.data} · ${estado.proximaConsulta.hora}",
                    onEntrarNaChamada = onEntrarNaChamada
                )
                else -> Text(
                    "Você não tem consultas marcadas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinzaTexto
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Marcar nova consulta",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AzulNoite
                )
                SeletorDeDias(
                    dias = estado.dias,
                    diaSelecionado = estado.diaSelecionado,
                    onDiaClick = onDiaClick
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Horários disponíveis",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AzulNoite
                )
                when {
                    estado.horariosCarregando -> CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                    estado.horariosErro != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(estado.horariosErro, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onTentarDeNovoHorarios) { Text("Tentar de novo") }
                    }
                    estado.horarios.isEmpty() -> Text(
                        "Sem horários livres neste dia. Escolha outro dia.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinzaTexto
                    )
                    else -> GradeDeHorarios(
                        horarios = estado.horarios,
                        horarioSelecionadoId = estado.horarioSelecionadoId,
                        reservando = estado.reservando,
                        onHorarioClick = onHorarioClick
                    )
                }
            }

            val horario = estado.horarioSelecionado
            Button(
                onClick = onConfirmar,
                enabled = horario != null && !estado.reservando,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AzulNoite, contentColor = Branco)
            ) {
                Text(
                    when {
                        estado.reservando -> "Reservando..."
                        horario != null -> "Confirmar ${estado.diaSelecionadoRotulo} às ${horario.hora}"
                        else -> "Escolha um horário"
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                "Prefere falar? Diga ao Goianinho “marca pra mim na sexta à tarde” na aba Assistente.",
                style = MaterialTheme.typography.bodyMedium,
                color = CinzaTexto
            )
        }
    }
}

@Composable
private fun CardProximaConsulta(
    medicoNome: String,
    tipoEData: String,
    onEntrarNaChamada: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = VerdePrincipal)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "PRÓXIMA CONSULTA",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = Branco.copy(alpha = 0.85f)
            )
            Text(
                nomeDoMedicoExibicao(medicoNome),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Branco
            )
            Text(tipoEData, style = MaterialTheme.typography.bodyMedium, color = Branco.copy(alpha = 0.9f))

            Button(
                onClick = onEntrarNaChamada,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Branco, contentColor = VerdePrincipal)
            ) {
                Text("🎥  Entrar na chamada", fontWeight = FontWeight.Bold)
            }

            Text(
                "O Goianinho te lembra 1 hora antes pelo WhatsApp.",
                style = MaterialTheme.typography.bodySmall,
                color = Branco.copy(alpha = 0.85f)
            )
        }
    }
}

// Laranja 2: lista rolável com todos os dias (antes só mostrava os 4 primeiros)
@Composable
private fun SeletorDeDias(
    dias: List<DiaAgenda>,
    diaSelecionado: String,
    onDiaClick: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(dias, key = { it.data }) { dia ->
            val selecionado = dia.data == diaSelecionado
            Column(
                modifier = Modifier
                    .width(64.dp)
                    .heightIn(min = 64.dp)
                    .background(
                        color = if (selecionado) VerdePrincipal else Branco,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = if (selecionado) VerdePrincipal else CinzaBorda,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onDiaClick(dia.data) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    dia.diaSemana,
                    color = if (selecionado) Branco else AzulNoite,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    dia.diaMes,
                    color = if (selecionado) Branco else AzulNoite,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GradeDeHorarios(
    horarios: List<HorarioUi>,
    horarioSelecionadoId: String?,
    reservando: Boolean,
    onHorarioClick: (HorarioUi) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        horarios.forEach { horario ->
            val selecionado = horario.id == horarioSelecionadoId
            Column(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .background(
                        color = if (selecionado) VerdeClaro else Branco,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = if (selecionado) VerdePrincipal else CinzaBorda,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(enabled = !reservando) { onHorarioClick(horario) }
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    horario.hora,
                    color = AzulNoite,
                    fontWeight = if (selecionado) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}
