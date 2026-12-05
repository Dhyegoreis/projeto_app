package com.goianinho.medicina.ui.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.TelaCarregando
import com.goianinho.medicina.ui.comum.TelaErro
import com.goianinho.medicina.ui.comum.visual.BotaoEscuro
import com.goianinho.medicina.ui.comum.visual.BotaoSobreDestaque
import com.goianinho.medicina.ui.comum.visual.CabecalhoTela
import com.goianinho.medicina.ui.comum.visual.CardBase
import com.goianinho.medicina.ui.comum.visual.CardDestaque
import com.goianinho.medicina.ui.comum.visual.Destaque
import com.goianinho.medicina.ui.comum.visual.FaixaDeDias
import com.goianinho.medicina.ui.comum.visual.SnackbarGoianinho
import com.goianinho.medicina.ui.comum.visual.TituloBloco
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.TextoSobreVerde
import com.goianinho.medicina.ui.theme.TextoSobreVerdeForte
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdeEscuro
import com.goianinho.medicina.ui.theme.VerdePrincipal
import java.util.Date

// Módulo 4. Tela real: ver doc.md desta pasta. Protótipo: Agenda.dc.html.
// Mantenha os parâmetros: é por eles que a navegação liga esta tela às outras.
@Composable
fun AgendaPacienteScreen(
    onEntrarNaChamada: () -> Unit,
    onSair: () -> Unit,
    viewModel: AgendaViewModel = viewModel(factory = AgendaViewModel.Factory)
) {
    val uiState by viewModel.uiStatePaciente.collectAsStateWithLifecycle()

    when (val estado = uiState) {
        AgendaPacienteUiState.Carregando -> MoldaDaAgenda(onSair, Modifier.background(FundoApp)) { TelaCarregando() }
        is AgendaPacienteUiState.Erro -> MoldaDaAgenda(onSair, Modifier.background(FundoApp)) {
            TelaErro(estado.mensagem, onTentarDeNovo = viewModel::tentarDeNovoPerfil)
        }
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
            Scaffold(
                containerColor = FundoApp,
                snackbarHost = { SnackbarHost(snackbarHostState, snackbar = { SnackbarGoianinho(it) }) }
            ) { padding ->
                AgendaPacienteConteudo(
                    estado = estado,
                    modifier = Modifier.padding(padding),
                    onEntrarNaChamada = onEntrarNaChamada,
                    onSair = onSair,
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

/** Conteúdo da Agenda do paciente sem ViewModel (usado também pelos @Preview e pelas capturas). */
@Composable
internal fun AgendaPacienteConteudo(
    estado: AgendaPacienteUiState.Sucesso,
    modifier: Modifier = Modifier,
    onEntrarNaChamada: () -> Unit,
    onSair: () -> Unit,
    onDiaClick: (String) -> Unit,
    onHorarioClick: (HorarioUi) -> Unit,
    onConfirmar: () -> Unit,
    onTentarDeNovoHorarios: () -> Unit,
    onTentarDeNovoProxima: () -> Unit
) {
    MoldaDaAgenda(onSair, modifier) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Vermelho 4: nunca mostra consulta de mentira — só o card quando existe uma de verdade
            when {
                estado.proximaCarregando -> CircularProgressIndicator(modifier = Modifier.padding(8.dp), color = VerdePrincipal)
                estado.erroProxima != null -> AvisoErro(estado.erroProxima, onTentarDeNovo = onTentarDeNovoProxima)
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

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TituloBloco("Marcar nova consulta")
                FaixaDeDias(
                    dias = estado.dias,
                    selecionado = estado.diaSelecionado,
                    onSelecionar = onDiaClick,
                    corSelecionado = VerdePrincipal
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Horários disponíveis", style = MaterialTheme.typography.labelMedium, color = CinzaTexto)
                when {
                    estado.horariosCarregando -> CircularProgressIndicator(modifier = Modifier.padding(8.dp), color = VerdePrincipal)
                    estado.horariosErro != null -> AvisoErro(estado.horariosErro, onTentarDeNovo = onTentarDeNovoHorarios)
                    estado.horarios.isEmpty() -> CardBase(Modifier.fillMaxWidth()) {
                        Text(
                            "Sem horários livres neste dia. Escolha outro dia.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CinzaTexto
                        )
                    }
                    else -> GradeDeHorarios(
                        horarios = estado.horarios,
                        horarioSelecionadoId = estado.horarioSelecionadoId,
                        reservando = estado.reservando,
                        onHorarioClick = onHorarioClick
                    )
                }
            }

            val horario = estado.horarioSelecionado
            BotaoEscuro(
                texto = if (horario != null) "Confirmar ${estado.diaSelecionadoRotulo} às ${horario.hora}" else "Escolha um horário",
                onClick = onConfirmar,
                enabled = horario != null,
                carregando = estado.reservando,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "Prefere falar? Diga ao Goianinho “marca pra mim na sexta à tarde” na aba Assistente.",
                style = MaterialTheme.typography.bodySmall,
                color = CinzaTexto
            )
        }
    }
}

/** Fundo, limite de 600 dp e cabeçalho "Agenda" com Sair, para todos os estados da tela. */
@Composable
private fun MoldaDaAgenda(onSair: () -> Unit, modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 600.dp).fillMaxWidth().fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            CabecalhoTela(titulo = "Agenda", onSair = onSair)
            Box(Modifier.weight(1f).fillMaxWidth()) { conteudo() }
        }
    }
}

@Composable
private fun CardProximaConsulta(
    medicoNome: String,
    tipoEData: String,
    onEntrarNaChamada: () -> Unit
) {
    CardDestaque(Destaque.Verde) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("PRÓXIMA CONSULTA", style = MaterialTheme.typography.labelSmall, color = TextoSobreVerde)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(medicoNome, style = MaterialTheme.typography.titleLarge, color = Branco)
                Text(tipoEData, style = MaterialTheme.typography.bodyMedium, color = TextoSobreVerdeForte)
            }
            BotaoSobreDestaque(
                texto = "Entrar na chamada",
                onClick = onEntrarNaChamada,
                solido = true,
                icone = R.drawable.ic_video,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "O Goianinho te lembra 1 hora antes pelo WhatsApp.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSobreVerdeForte
            )
        }
    }
}

// Grade de 3 colunas (44 dp no protótipo; alvo de toque mínimo de 48 dp)
@Composable
private fun GradeDeHorarios(
    horarios: List<HorarioUi>,
    horarioSelecionadoId: String?,
    reservando: Boolean,
    onHorarioClick: (HorarioUi) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        horarios.chunked(3).forEach { linha ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                linha.forEach { horario ->
                    val selecionado = horario.id == horarioSelecionadoId
                    val forma = RoundedCornerShape(12.dp)
                    Surface(
                        onClick = { onHorarioClick(horario) },
                        enabled = !reservando,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { this.selected = selecionado },
                        shape = forma,
                        color = if (selecionado) VerdeClaro else Branco,
                        border = BorderStroke(1.dp, if (selecionado) VerdePrincipal else CinzaBorda)
                    ) {
                        Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                            Text(
                                horario.hora,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selecionado) VerdeEscuro else AzulNoite,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                repeat(3 - linha.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// ---------- Previews (dados do protótipo) ----------

private val DIAS = listOf(
    DiaAgenda("2026-09-24", "Qui", "24"), DiaAgenda("2026-09-25", "Sex", "25"),
    DiaAgenda("2026-09-28", "Seg", "28"), DiaAgenda("2026-09-29", "Ter", "29"),
    DiaAgenda("2026-09-30", "Qua", "30")
)

private fun horario(hora: String) = HorarioUi("2026-09-24 $hora", hora, "2026-09-24", Date(0))

private val HORARIOS = listOf("08:00", "09:30", "11:00", "14:00", "15:30", "17:00").map(::horario)

private fun estadoDePrototipo(
    medico: String = "Dr. Carlos Lima",
    horarios: List<HorarioUi> = HORARIOS,
    selecionado: String? = null
) = AgendaPacienteUiState.Sucesso(
    medicoNome = medico,
    proximaConsulta = ProximaConsultaUi("Qui, 24/09", "09:30"),
    dias = DIAS,
    diaSelecionado = DIAS.first().data,
    horariosCarregando = false,
    horariosErro = null,
    horarios = horarios,
    horarioSelecionadoId = selecionado,
    reservando = false,
    aviso = null,
    erroReserva = null,
    proximaCarregando = false,
    erroProxima = null
)

@Composable
private fun PreviewAgenda(estado: AgendaPacienteUiState.Sucesso) {
    GoianinhoMedicinaTheme {
        Box(Modifier.fillMaxSize().background(FundoApp)) {
            AgendaPacienteConteudo(
                estado = estado, onEntrarNaChamada = {}, onSair = {}, onDiaClick = {},
                onHorarioClick = {}, onConfirmar = {}, onTentarDeNovoHorarios = {}, onTentarDeNovoProxima = {}
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun AgendaPacienteSelecionadoPreview() =
    PreviewAgenda(estadoDePrototipo(selecionado = HORARIOS[1].id))

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun AgendaPacienteSemHorariosPreview() = PreviewAgenda(estadoDePrototipo(horarios = emptyList()))

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun AgendaPacienteNomeLongoPreview() = PreviewAgenda(
    estadoDePrototipo(medico = "Dr. Carlos Eduardo Albuquerque de Vasconcelos Lima Filho", selecionado = HORARIOS[1].id)
)

@Preview(widthDp = 390, heightDp = 844, showBackground = true, fontScale = 1.3f)
@Composable
internal fun AgendaPacienteFonte13Preview() = PreviewAgenda(estadoDePrototipo(selecionado = HORARIOS[1].id))
