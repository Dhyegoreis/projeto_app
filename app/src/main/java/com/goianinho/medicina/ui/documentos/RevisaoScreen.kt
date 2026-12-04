package com.goianinho.medicina.ui.documentos

import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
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
fun RevisaoScreen() {
    val viewModel: RevisaoViewModel = viewModel(factory = RevisaoViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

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
                        onCorrigir = { viewModel.corrigir(documento, observacao) }
                    )
                }
            }
        }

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
    onCorrigir: () -> Unit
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
            FotoDoDocumento(documento)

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

@Composable
fun FotoDoDocumento(documento: Documento) {
    if (documento.imagemBase64.isBlank()) {
        // Sem foto: mostra os dados do documento
        Text("${documento.nome} · ${documento.tipo.uppercase()}")
        return
    }
    val bytes = remember(documento.id) {
        runCatching { Base64.decode(documento.imagemBase64, Base64.DEFAULT) }.getOrNull()
    }
    if (bytes == null) {
        Text("Não foi possível abrir a foto. ${documento.nome} · ${documento.tipo.uppercase()}")
        return
    }
    var falhou by remember(documento.id) { mutableStateOf(false) }
    if (falhou) {
        Text("Não foi possível carregar a foto")
        return
    }
    AsyncImage(
        model = bytes,                                  // Coil aceita ByteArray
        contentDescription = "Foto do documento ${documento.nome}",
        placeholder = ColorPainter(VerdeResumo),
        onError = { falhou = true },
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 480.dp)
    )
}