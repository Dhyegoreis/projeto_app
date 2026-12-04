package com.goianinho.medicina.ui.agenda

import com.goianinho.medicina.ui.comum.visual.BotaoSair
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.TelaCarregando
import com.goianinho.medicina.ui.comum.TelaErro
import com.goianinho.medicina.ui.theme.AlertaFundo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdeEscuro
import com.goianinho.medicina.ui.theme.VerdePrincipal

// Módulo 4. Tela real: ver doc.md desta pasta. Protótipo: "4 · Agenda do dia (médico)".
// Mantenha os parâmetros: é por eles que a navegação liga esta tela às outras.
@Composable
fun AgendaMedicoScreen(
    onVerResumo: () -> Unit,
    onIniciarChamada: () -> Unit,
    onSair: () -> Unit,
    viewModel: AgendaViewModel = viewModel(factory = AgendaViewModel.Factory)
) {
    val uiState by viewModel.uiStateMedico.collectAsStateWithLifecycle()

    when (val estado = uiState) {
        AgendaMedicoUiState.Carregando -> TelaCarregando()
        is AgendaMedicoUiState.Erro -> TelaErro(estado.mensagem, onTentarDeNovo = viewModel::recarregarMedico)
        is AgendaMedicoUiState.Sucesso -> AgendaMedicoConteudo(
            estado = estado,
            onVerResumo = onVerResumo,
            onIniciarChamada = onIniciarChamada,
            onSair = onSair,
            onTentarDeNovo = viewModel::recarregarMedico,
            onDiaClick = viewModel::selecionarDiaMedico,
            onVoltarParaHoje = viewModel::voltarParaHoje
        )
    }
}

@Composable
private fun AgendaMedicoConteudo(
    estado: AgendaMedicoUiState.Sucesso,
    onVerResumo: () -> Unit,
    onIniciarChamada: () -> Unit,
    onSair: () -> Unit,
    onTentarDeNovo: () -> Unit,
    onDiaClick: (String) -> Unit,
    onVoltarParaHoje: () -> Unit
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.align(Alignment.TopEnd).zIndex(1f)) { BotaoSair(onSair) }
        LazyColumn(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "cabecalho") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        "Agenda",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = AzulNoite
                    )
                    Text(
                        estado.mesAno,
                        modifier = Modifier.padding(start = 12.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CinzaTexto
                    )
                }
            }

            estado.aviso?.let { aviso ->
                item(key = "aviso") { AvisoComRetentativa(aviso, onTentarDeNovo) }
            }
            estado.erroConsultas?.let { erro ->
                item(key = "erroConsultas") { AvisoComRetentativa(erro, onTentarDeNovo) }
            }

            item(key = "faixa") {
                FaixaDeDias(
                    dias = estado.dias,
                    consultasPorDia = estado.consultasPorDia,
                    diaSelecionado = estado.diaSelecionado,
                    onDiaClick = onDiaClick
                )
            }

            item(key = "resumo") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        estado.resumo,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AzulNoite
                    )
                    if (!estado.eHoje) {
                        TextButton(onClick = onVoltarParaHoje) { Text("Hoje", fontWeight = FontWeight.Bold) }
                    }
                }
                HorizontalDivider(color = CinzaBorda)
            }

            estado.horariosErro?.let { erro ->
                item(key = "erroHorarios") { AvisoComRetentativa(erro, onTentarDeNovo) }
            }

            if (estado.horariosCarregando) {
                item(key = "carregandoHorarios") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.padding(8.dp))
                    }
                }
            }

            if (estado.itens.isEmpty() && !estado.horariosCarregando) {
                item(key = "vazio") {
                    EstadoVazio(
                        semHorarios = estado.horariosErro == null && estado.vagasLivres == 0
                    )
                }
            }

            // Duas consultas na mesma hora são possíveis: o índice evita chave repetida (que derrubaria a lista)
            itemsIndexed(estado.itens, key = { i, it -> "${estado.diaSelecionado}-$i-${it.hora}" }) { _, item ->
                LinhaDoTempo(hora = item.hora) {
                    when (item) {
                        is ItemConsulta ->
                            if (item.isAgora) CardAgora(item, onVerResumo, onIniciarChamada)
                            else CardConsulta(item)
                        is ItemVagaLivre -> LinhaVaga("Vaga livre")
                        is ItemOcupado -> LinhaVaga("Horário ocupado")
                    }
                }
            }
        }
    }
}

@Composable
private fun AvisoComRetentativa(mensagem: String, onTentarDeNovo: () -> Unit) {
    Column {
        AvisoErro(mensagem)
        TextButton(onClick = onTentarDeNovo) { Text("Tentar de novo") }
    }
}

// Faixa horizontal com os próximos dias; rola sozinha até o dia escolhido
@Composable
private fun FaixaDeDias(
    dias: List<DiaAgenda>,
    consultasPorDia: Map<String, Int>,
    diaSelecionado: String,
    onDiaClick: (String) -> Unit
) {
    val estadoLista = rememberLazyListState()
    LaunchedEffect(diaSelecionado) {
        val indice = dias.indexOfFirst { it.data == diaSelecionado }
        if (indice >= 0) estadoLista.animateScrollToItem(indice)
    }
    LazyRow(
        state = estadoLista,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(dias, key = { it.data }) { dia ->
            PilulaDia(
                dia = dia,
                pontos = pontosDoDia(consultasPorDia[dia.data] ?: 0),
                totalConsultas = consultasPorDia[dia.data] ?: 0,
                selecionado = dia.data == diaSelecionado,
                hoje = dia.data == dias.first().data,
                onClick = { onDiaClick(dia.data) }
            )
        }
    }
}

@Composable
private fun PilulaDia(
    dia: DiaAgenda,
    pontos: Int,
    totalConsultas: Int,
    selecionado: Boolean,
    hoje: Boolean,
    onClick: () -> Unit
) {
    val forma = RoundedCornerShape(16.dp)
    val corTexto = if (selecionado) Branco else AzulNoite
    val descricao = "${dia.diaSemana}, dia ${dia.diaMes}, ${rotuloDeConsultas(totalConsultas)}" +
        if (hoje) ", hoje" else ""
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = descricao },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Column(
            modifier = Modifier
                .width(52.dp)
                .heightIn(min = 64.dp)
                .clip(forma)
                .background(if (selecionado) AzulNoite else Branco)
                .then(
                    if (hoje && !selecionado) Modifier.border(1.5.dp, VerdePrincipal, forma)
                    else if (!selecionado) Modifier.border(1.dp, CinzaBorda, forma)
                    else Modifier
                )
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                dia.diaSemana,
                style = MaterialTheme.typography.labelMedium,
                color = if (selecionado) Branco.copy(alpha = 0.8f) else CinzaTexto
            )
            Text(
                dia.diaMes,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = corTexto
            )
        }
        // Espaço reservado para as bolinhas: a faixa não pula quando o dia não tem consulta
        Row(
            modifier = Modifier.height(6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            repeat(pontos) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(VerdePrincipal))
            }
        }
    }
}

// Coluna da hora + linha vertical + o conteúdo da linha
@Composable
private fun LinhaDoTempo(hora: String, conteudo: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            hora,
            modifier = Modifier.width(56.dp).padding(top = 14.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = AzulNoite
        )
        Box(
            Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(CinzaBorda, RoundedCornerShape(1.dp))
        )
        Box(Modifier.weight(1f)) { conteudo() }
    }
}

@Composable
private fun CardConsulta(consulta: ItemConsulta) {
    val (corAcento, corFundo, corTexto, rotulo) = when (consulta.resumoPendente) {
        true -> Quadruple(AlertaTexto, AlertaFundo, AlertaTexto, "\u26A0 Resumo aguardando você")
        false -> Quadruple(VerdePrincipal, VerdeClaro, VerdeEscuro, "\u2713 Resumo em dia")
        null -> Quadruple(CinzaBorda, FundoApp, CinzaTexto, "–")
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Branco),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(4.dp).fillMaxHeight().background(corAcento))
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    consulta.pacienteNome,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AzulNoite
                )
                Text(
                    rotulo,
                    modifier = Modifier
                        .background(corFundo, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = corTexto
                )
                if (consulta.motivo.isNotBlank()) {
                    Text(
                        consulta.motivo,
                        style = MaterialTheme.typography.bodySmall,
                        color = CinzaTexto
                    )
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun CardAgora(
    consulta: ItemConsulta,
    onVerResumo: () -> Unit,
    onIniciarChamada: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AzulNoite)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    consulta.pacienteNome,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Branco
                )
                Row(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .background(VerdePrincipal, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "AGORA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = Branco
                    )
                    Box(Modifier.size(6.dp).clip(CircleShape).background(Branco))
                }
            }
            if (consulta.motivo.isNotBlank()) {
                Text(
                    consulta.motivo,
                    style = MaterialTheme.typography.bodySmall,
                    color = Branco.copy(alpha = 0.75f)
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VerdeEscuro, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Briefing do Goianinho",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Branco
                )
                Text(
                    consulta.briefing,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Branco.copy(alpha = 0.9f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onVerResumo,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Branco.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Branco)
                ) {
                    Text("Ver resumo", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onIniciarChamada,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Branco, contentColor = AzulNoite)
                ) {
                    Text("Iniciar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// Vaga livre / horário ocupado: linha leve, de borda tracejada
@Composable
private fun LinhaVaga(texto: String) {
    val corBorda = CinzaBorda
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .drawBehind {
                drawRoundRect(
                    color = corBorda,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                    )
                )
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)
    }
}

@Composable
private fun EstadoVazio(semHorarios: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = VerdeClaro)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Nenhuma consulta neste dia",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = AzulNoite,
                textAlign = TextAlign.Center
            )
            if (semHorarios) {
                Text(
                    "Sem horários cadastrados para este dia",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CinzaTexto,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
