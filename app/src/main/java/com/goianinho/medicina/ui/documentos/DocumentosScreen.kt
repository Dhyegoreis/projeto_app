package com.goianinho.medicina.ui.documentos

import com.goianinho.medicina.ui.comum.visual.BotaoSair
import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.data.model.StatusDocumento
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.nomeDoMedico
import com.goianinho.medicina.ui.theme.AlertaFundo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdeEscuro
import com.goianinho.medicina.ui.theme.VerdePrincipal
import com.goianinho.medicina.ui.theme.VerdeResumo

@Composable
fun DocumentosScreen(onAbrirChat: () -> Unit, onSair: () -> Unit) {
    val viewModel: DocumentosViewModel = viewModel(factory = DocumentosViewModel.Factory)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // D-09: mensagem de sucesso aparece num Snackbar e é limpa depois
    LaunchedEffect(state.mensagem) {
        state.mensagem?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.limparMensagem()
        }
    }

    val escolherArquivo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val nome = nomeDoArquivo(context, uri)
            val tipo = if (
                context.contentResolver.getType(uri) == "application/pdf"
            ) "pdf" else "imagem"

            viewModel.registrarDocumento(nome = nome, tipo = tipo)
        }
    }

    val tirarFoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            // D-04: reduz para 1280 px e recusa acima de 700 KB
            viewModel.registrarFoto(
                nome = "Foto do documento",
                tipo = "imagem",
                bitmap = bitmap
            )
        }
    }

    val podeAgir = state.bloqueio == null && !state.salvando   // D-02

    // D-10: um Box e um único LazyColumn (sem Scaffold interno)
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Meus documentos",
                        style = MaterialTheme.typography.headlineMedium
                    )

                    state.bloqueio?.let { bloqueio ->
                        Spacer(Modifier.height(8.dp))
                        AvisoErro(bloqueio)

                        if (state.podeTentarDeNovo) {
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = viewModel::tentarDeNovo) {
                                Text("Tentar de novo")
                            }
                        }
                    }

                    state.erro?.let { erro ->
                        Spacer(Modifier.height(8.dp))
                        AvisoErro(erro, onSumir = { viewModel.limparErro() })
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        "Selecione um exame para registrar e acompanhar a revisão médica.",
                        color = CinzaTexto
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            escolherArquivo.launch(arrayOf("application/pdf", "image/*"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = podeAgir
                    ) {
                        Text("Enviar arquivo PDF ou imagem")
                    }

                    OutlinedButton(
                        onClick = {
                            // D-03: aparelho sem app de câmera não fecha o app
                            try {
                                tirarFoto.launch(null)
                            } catch (e: ActivityNotFoundException) {
                                viewModel.avisar("Não encontramos a câmera neste aparelho.")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = podeAgir
                    ) {
                        Text("Tirar foto")
                    }

                    if (state.salvando) {
                        Spacer(Modifier.height(8.dp))
                        CircularProgressIndicator()
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Documentos anteriores",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            if (state.carregando) {
                item { CircularProgressIndicator() }
            } else if (state.documentos.isEmpty()) {
                item { Text("Você ainda não enviou documentos") }
            } else {
                itemsIndexed(items = state.documentos, key = { _, doc -> doc.id }) { indice, documento ->
                    DocumentoCard(documento, state.nomeMedico, destaque = indice == 0)
                }
            }
        }

        Box(Modifier.align(Alignment.TopEnd)) { BotaoSair(onSair) }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
internal fun EtiquetaStatus(texto: String, fundo: Color, corTexto: Color) {
    Text(
        text = texto,
        color = corTexto,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .background(fundo, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

@Composable
private fun DocumentoCard(documento: Documento, nomeMedico: String, destaque: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Branco),
        border = BorderStroke(
            width = if (destaque) 2.dp else 1.dp,
            color = if (destaque) VerdePrincipal else CinzaBorda
        )
    ) {
        Column(modifier = Modifier.padding(if (destaque) 20.dp else 16.dp)) {
            Text(
                text = documento.nome,
                style = if (destaque) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.titleMedium
                }
            )

            Spacer(Modifier.height(4.dp))
            Text(dadosDoDocumento(documento, comNome = false), color = CinzaTexto)

            Spacer(Modifier.height(8.dp))
            when (documento.status) {
                StatusDocumento.AGUARDANDO_MEDICO ->
                    EtiquetaStatus(rotuloDoStatus(documento.status), AlertaFundo, AlertaTexto)
                StatusDocumento.CONFIRMADO, StatusDocumento.CORRIGIDO ->
                    EtiquetaStatus(rotuloDoStatus(documento.status), VerdeClaro, VerdeEscuro)
                else ->
                    EtiquetaStatus(rotuloDoStatus(documento.status), VerdeResumo, CinzaTexto)
            }

            Spacer(Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VerdeResumo, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(
                    "Resumo do Goianinho",
                    style = MaterialTheme.typography.titleSmall
                )

                // RN-05: o resumo só vale para o paciente depois da confirmação do médico
                val liberado = documento.status == StatusDocumento.CONFIRMADO ||
                        documento.status == StatusDocumento.CORRIGIDO

                if (!liberado) {
                    Text(
                        when (documento.status) {
                            StatusDocumento.ARQUIVADO -> "Este documento foi arquivado."
                            // D-07: texto da v1.6 com o nome do médico
                            else -> if (nomeMedico.isBlank()) {
                                "Aguardando revisão do seu médico"
                            } else {
                                "Aguardando revisão do ${nomeDoMedico(nomeMedico)}"
                            }
                        }
                    )
                } else {
                    val temObservacao = documento.observacao.isNotBlank()
                    if (documento.status == StatusDocumento.CORRIGIDO) {
                        Text(
                            if (temObservacao) "O médico corrigiu este resumo. Leia a observação."
                            else "O médico corrigiu este resumo.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (documento.resumo.isEmpty()) {
                        Text("Resumo ainda não disponível.")
                    } else {
                        documento.resumo.forEach { ponto ->
                            Spacer(Modifier.height(8.dp))
                            Text("• ${ponto.texto}")
                            Text(
                                "Fonte: ${ponto.fonte}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CinzaTexto
                            )
                        }
                    }

                    if (temObservacao) {
                        Spacer(Modifier.height(8.dp))
                        Text("Observação do médico: ${documento.observacao}")
                    }
                }
            }
        }
    }
}

private fun nomeDoArquivo(context: Context, uri: Uri): String {
    return context.contentResolver.query(
        uri, null, null, null, null
    )?.use { cursor ->
        val coluna = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (cursor.moveToFirst() && coluna >= 0) {
            cursor.getString(coluna)
        } else {
            null
        }
    } ?: "documento"
}

private fun rotuloDoStatus(status: String): String = when (status) {
    StatusDocumento.AGUARDANDO_MEDICO -> "Aguardando médico"
    StatusDocumento.CONFIRMADO -> "Confirmado pelo médico"
    StatusDocumento.CORRIGIDO -> "Corrigido pelo médico"
    StatusDocumento.ARQUIVADO -> "Arquivado"
    else -> status.replace('_', ' ')
}