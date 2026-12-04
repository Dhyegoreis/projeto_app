package com.goianinho.medicina.ui.documentos

import com.goianinho.medicina.ui.comum.visual.BotaoSair
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.goianinho.medicina.R
import com.goianinho.medicina.data.model.StatusDocumento
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdeEscuro
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.theme.AlertaFundo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdePrincipal
import com.goianinho.medicina.ui.theme.VerdeResumo
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun RevisaoScreen(onSair: () -> Unit) {
    val viewModel: RevisaoViewModel = viewModel(factory = RevisaoViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var aberto by remember { mutableStateOf<Documento?>(null) }   // documento no visualizador

    // D-09: "Resumo confirmado." aparece num Snackbar e some sozinho
    LaunchedEffect(state.mensagem) {
        state.mensagem?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limparMensagem()
        }
    }

    // D-10: um Box e um único LazyColumn (sem Scaffold interno)
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Revisão de resumos",
                        style = MaterialTheme.typography.headlineMedium
                    )

                    state.bloqueio?.let {
                        Spacer(Modifier.height(8.dp))
                        AvisoErro(it)

                        if (state.podeTentarDeNovo) {
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = viewModel::tentarDeNovo) {
                                Text("Tentar de novo")
                            }
                        }
                    }

                    state.erro?.let {
                        Spacer(Modifier.height(8.dp))
                        AvisoErro(it, onSumir = { viewModel.limparErro() })
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Confira os resumos pendentes antes de confirmar.",
                        color = CinzaTexto
                    )
                }
            }

            when {
                state.carregando -> item { CircularProgressIndicator() }

                state.documentos.isEmpty() -> item {
                    Text("Nenhum resumo aguardando revisão")
                }

                else -> itemsIndexed(items = state.documentos, key = { _, doc -> doc.id }) { indice, documento ->
                    val observacao = state.observacoes[documento.id].orEmpty()
                    RevisaoCard(
                        documento = documento,
                        pacienteNome = state.nomesPacientes[documento.pacienteId].orEmpty(),
                        observacao = observacao,
                        salvando = state.salvando,
                        destaque = indice == 0,
                        onObservacaoChange = { viewModel.atualizarObservacao(documento.id, it) },
                        onConfirmar = { viewModel.confirmar(documento, observacao) },
                        onCorrigir = { viewModel.corrigir(documento, observacao) },
                        onAbrirDocumento = { aberto = documento }
                    )
                }
            }

            // Histórico: só depois de carregar a lista de pendentes
            if (!state.carregando && state.bloqueio == null) {
                item {
                    Text("Já revisados", style = MaterialTheme.typography.titleLarge)
                }
                when {
                    state.historicoFalhou -> item { Text("–") }
                    state.historico.isEmpty() -> item { Text("Nenhum documento revisado ainda") }
                    else -> items(items = state.historico, key = { "h-${it.id}" }) { documento ->
                        HistoricoCard(
                            documento = documento,
                            pacienteNome = state.nomesPacientes[documento.pacienteId].orEmpty(),
                            onAbrir = { aberto = documento }
                        )
                    }
                }
            }
        }

        aberto?.let { doc ->
            VisualizadorDocumento(
                documento = doc,
                pacienteNome = state.nomesPacientes[doc.pacienteId].orEmpty(),
                onFechar = { aberto = null }
            )
        }

        Box(Modifier.align(Alignment.TopEnd)) { BotaoSair(onSair) }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun RevisaoCard(
    documento: Documento,
    pacienteNome: String,
    observacao: String,
    salvando: Boolean,
    destaque: Boolean,
    onObservacaoChange: (String) -> Unit,
    onConfirmar: () -> Unit,
    onCorrigir: () -> Unit,
    onAbrirDocumento: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Branco),
        border = BorderStroke(
            width = if (destaque) 2.dp else 1.dp,
            color = if (destaque) VerdePrincipal else CinzaBorda
        )
    ) {
        Column(
            modifier = Modifier.padding(if (destaque) 20.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                documento.nome,
                style = if (destaque) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.titleMedium
                }
            )

            Text("Paciente: ${pacienteNome.ifEmpty { "…" }}")
            documento.enviadoEm?.toDate()?.let { data ->
                Text(
                    "Enviado em ${SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR")).format(data)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CinzaTexto
                )
            }

            EtiquetaStatus("Aguardando médico", AlertaFundo, AlertaTexto)

            // D-06 / RF-23: o médico vê a foto (ou os dados, se não houver foto)
            MiniaturaDoDocumento(documento, onAbrir = onAbrirDocumento)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VerdeResumo, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Resumo do Goianinho",
                    style = MaterialTheme.typography.titleSmall
                )

                documento.resumo.forEach { ponto ->
                    Text("• ${ponto.texto}")
                    Text(
                        "Fonte: ${ponto.fonte}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinzaTexto
                    )
                }
            }

            OutlinedTextField(
                value = observacao,
                onValueChange = onObservacaoChange,
                label = { Text("Observação (obrigatória para corrigir)") },   // D-01
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Button(
                onClick = onConfirmar,
                enabled = !salvando,                                          // D-02
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Confirmar resumo")
            }

            OutlinedButton(
                onClick = onCorrigir,
                enabled = !salvando && observacao.isNotBlank(),               // D-01 / RN-13
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Corrigir resumo")
            }

            if (salvando) {
                CircularProgressIndicator()
            }

            Text(
                "A decisão será registrada no Firestore.",
                style = MaterialTheme.typography.bodySmall,
                color = CinzaTexto
            )
        }
    }
}

// Miniatura clicável (160 dp, cortada). Sem foto: mostra os dados e avisa que não há arquivo.
@Composable
private fun MiniaturaDoDocumento(documento: Documento, onAbrir: () -> Unit) {
    val bytes = if (documento.imagemBase64.isBlank()) null else rememberBytesDaFoto(documento).value
    val forma = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(forma)
            .clickable(onClickLabel = "Ampliar documento", onClick = onAbrir),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val foto = bytes?.getOrNull()
        if (foto != null) {
            ImagemDoDocumento(
                documento = documento,
                bytes = foto,
                miniatura = true,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(forma)
            )
            Text("Toque para ampliar", style = MaterialTheme.typography.bodySmall, color = CinzaTexto)
        } else {
            // D-06 / RF-23: sem foto, o médico vê os dados do documento
            Text(dadosDoDocumento(documento))
            Text(
                if (documento.imagemBase64.isBlank()) "Arquivo não disponível no app" else "Não foi possível abrir a foto",
                style = MaterialTheme.typography.bodySmall,
                color = CinzaTexto
            )
        }
    }
}

@Composable
private fun HistoricoCard(documento: Documento, pacienteNome: String, onAbrir: () -> Unit) {
    val (rotulo, fundo, texto) = when (documento.status) {
        StatusDocumento.CONFIRMADO -> Triple("Confirmado", VerdeClaro, VerdeEscuro)
        StatusDocumento.CORRIGIDO -> Triple("Corrigido", AlertaFundo, AlertaTexto)
        else -> Triple("Arquivado", FundoApp, CinzaTexto)
    }
    Card(
        onClick = onAbrir,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Branco),
        border = BorderStroke(1.dp, CinzaBorda)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val bytes = if (documento.imagemBase64.isBlank()) null else rememberBytesDaFoto(documento).value
            val foto = bytes?.getOrNull()
            val quadrado = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp))
            if (foto != null) {
                ImagemDoDocumento(documento, foto, miniatura = true, contentScale = ContentScale.Crop, modifier = quadrado)
            } else {
                Box(quadrado.background(VerdeResumo), contentAlignment = Alignment.Center) {
                    Icon(
                        painterResource(R.drawable.ic_documento),
                        contentDescription = "Documento sem foto",
                        tint = VerdePrincipal
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(documento.nome, style = MaterialTheme.typography.titleSmall)
                Text("Paciente: ${pacienteNome.ifEmpty { "…" }}", style = MaterialTheme.typography.bodySmall)
                Text(
                    dadosDoDocumento(documento, comNome = false),
                    style = MaterialTheme.typography.bodySmall,
                    color = CinzaTexto
                )
                EtiquetaStatus(rotulo, fundo, texto)
                if (documento.observacao.isNotBlank()) {
                    Text(
                        "Observação: ${documento.observacao}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CinzaTexto
                    )
                }
            }
        }
    }
}
