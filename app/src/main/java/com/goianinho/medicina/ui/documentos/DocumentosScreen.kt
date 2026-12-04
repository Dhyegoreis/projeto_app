package com.goianinho.medicina.ui.documentos

import android.content.ActivityNotFoundException
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.R
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.data.model.PontoResumo
import com.goianinho.medicina.data.model.StatusDocumento
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.nomeDoMedico
import com.goianinho.medicina.ui.comum.visual.BotaoContorno
import com.goianinho.medicina.ui.comum.visual.BotaoPrimario
import com.goianinho.medicina.ui.comum.visual.CabecalhoTela
import com.goianinho.medicina.ui.comum.visual.CaixaIcone
import com.goianinho.medicina.ui.comum.visual.CaixaResumo
import com.goianinho.medicina.ui.comum.visual.CardBase
import com.goianinho.medicina.ui.comum.visual.Etiqueta
import com.goianinho.medicina.ui.comum.visual.LinhaLista
import com.goianinho.medicina.ui.comum.visual.RotuloSecao
import com.goianinho.medicina.ui.comum.visual.SnackbarGoianinho
import com.goianinho.medicina.ui.comum.visual.TextoApoio
import com.goianinho.medicina.ui.comum.visual.TextoLink
import com.goianinho.medicina.ui.comum.visual.etiquetaDoDocumento
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.CorrigidoTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdePrincipal
import com.google.firebase.Timestamp
import java.util.Date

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

    DocumentosConteudo(
        state = state,
        snackbarHostState = snackbarHostState,
        onEnviarArquivo = { escolherArquivo.launch(arrayOf("application/pdf", "image/*")) },
        onTirarFoto = {
            // D-03: aparelho sem app de câmera não fecha o app
            try {
                tirarFoto.launch(null)
            } catch (e: ActivityNotFoundException) {
                viewModel.avisar("Não encontramos a câmera neste aparelho.")
            }
        },
        onAbrirChat = onAbrirChat,
        onTentarDeNovo = viewModel::tentarDeNovo,
        onLimparErro = viewModel::limparErro,
        onSair = onSair
    )
}

/** Conteúdo de Documentos sem ViewModel (usado também pelo @Preview e pelas capturas). */
@Composable
internal fun DocumentosConteudo(
    state: DocumentosUiState,
    snackbarHostState: SnackbarHostState,
    onEnviarArquivo: () -> Unit,
    onTirarFoto: () -> Unit,
    onAbrirChat: () -> Unit,
    onTentarDeNovo: () -> Unit,
    onLimparErro: () -> Unit,
    onSair: () -> Unit
) {
    val podeAgir = state.bloqueio == null && !state.salvando   // D-02

    // D-10: um Box e um único LazyColumn (sem Scaffold interno)
    Box(modifier = Modifier.fillMaxSize().background(FundoApp)) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 600.dp)                      // RNF-04
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                CabecalhoTela(
                    titulo = "Documentos",
                    subtitulo = "O Goianinho lê, resume e leva para o seu médico revisar.",
                    onSair = onSair
                )
            }

            state.bloqueio?.let { bloqueio ->
                item {
                    AvisoErro(
                        bloqueio,
                        onTentarDeNovo = if (state.podeTentarDeNovo) onTentarDeNovo else null
                    )
                }
            }

            state.erro?.let { erro ->
                item { AvisoErro(erro, onSumir = onLimparErro) }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BotaoPrimario(
                        texto = "Enviar arquivo",
                        onClick = onEnviarArquivo,
                        modifier = Modifier.weight(1f),
                        enabled = podeAgir,
                        icone = R.drawable.ic_upload,
                        carregando = state.salvando
                    )
                    BotaoContorno(
                        texto = "Tirar foto",
                        onClick = onTirarFoto,
                        modifier = Modifier.weight(1f),
                        enabled = podeAgir,
                        icone = R.drawable.ic_camera
                    )
                }
            }

            if (state.carregando) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = VerdePrincipal)
                    }
                }
            } else if (state.documentos.isEmpty()) {
                item { Text("Você ainda não enviou documentos", style = MaterialTheme.typography.bodyMedium, color = CinzaTexto) }
            } else {
                val recente = state.documentos.first()
                item(key = recente.id) {
                    DocumentoAberto(recente, state.nomeMedico, onAbrirChat)
                }
                val anteriores = state.documentos.drop(1)
                if (anteriores.isNotEmpty()) {
                    item { RotuloSecao("Anteriores") }
                    items(items = anteriores, key = { it.id }) { documento ->
                        DocumentoAnterior(documento, state.nomeMedico, onAbrirChat)
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
            snackbar = { SnackbarGoianinho(it) }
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

/** Linha compacta de um documento anterior; tocar abre o card no lugar (e tocar no card fecha). */
@Composable
private fun DocumentoAnterior(documento: Documento, nomeMedico: String, onAbrirChat: () -> Unit) {
    var aberto by rememberSaveable(documento.id) { mutableStateOf(false) }
    if (aberto) {
        DocumentoAberto(documento, nomeMedico, onAbrirChat, onAlternar = { aberto = false })
    } else {
        val (texto, tipo) = etiquetaDoDocumento(documento.status, visaoMedico = false)
        LinhaLista(
            titulo = documento.nome,
            subtitulo = subtituloDocumento(documento.tipo, documento.enviadoEm?.toDate(), Date(), linhaAnterior = true),
            onClick = { aberto = true },
            inicio = {
                CaixaIcone(
                    if (documento.tipo == "pdf") R.drawable.ic_documento else R.drawable.ic_imagem,
                    VerdeClaro, VerdePrincipal
                )
            },
            fim = { Etiqueta(texto, tipo) }
        )
    }
}

@Composable
private fun DocumentoAberto(
    documento: Documento,
    nomeMedico: String,
    onAbrirChat: () -> Unit,
    onAlternar: (() -> Unit)? = null
) {
    val (rotulo, tipoEtiqueta) = etiquetaDoDocumento(documento.status, visaoMedico = false)
    CardBase(modifier = Modifier.fillMaxWidth(), onClick = onAlternar) {
        Column {   // sem espaçamento antes do link: o alvo de 48 dp já dá ~14 dp de ar (protótipo: 12)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(documento.nome, style = MaterialTheme.typography.titleSmall, color = AzulNoite)
                    Text(
                        subtituloDocumento(documento.tipo, documento.enviadoEm?.toDate(), Date()),
                        style = MaterialTheme.typography.bodySmall,
                        color = CinzaTexto
                    )
                }
                Etiqueta(rotulo, tipoEtiqueta)
            }

            Spacer(Modifier.height(12.dp))
            ResumoDoDocumento(documento, nomeMedico)

            TextoLink(
                "Perguntar ao Goianinho sobre este exame",
                onClick = onAbrirChat
            )
        }
    }
}

@Composable
private fun ResumoDoDocumento(documento: Documento, nomeMedico: String) {
    // RN-05: o resumo só vale para o paciente depois da confirmação do médico
    val liberado = documento.status == StatusDocumento.CONFIRMADO ||
            documento.status == StatusDocumento.CORRIGIDO
    CaixaResumo {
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
                },
                style = MaterialTheme.typography.bodyMedium,
                color = AzulNoite
            )
            if (documento.status != StatusDocumento.ARQUIVADO) TextoApoio(AVISO_IA)
        } else {
            val temObservacao = documento.observacao.isNotBlank()
            if (documento.status == StatusDocumento.CORRIGIDO) {
                Text(
                    if (temObservacao) "O médico corrigiu este resumo. Leia a observação."
                    else "O médico corrigiu este resumo.",
                    style = MaterialTheme.typography.labelMedium,
                    color = CorrigidoTexto
                )
            }

            if (documento.resumo.isEmpty()) {
                Text("Resumo ainda não disponível.", style = MaterialTheme.typography.bodyMedium, color = AzulNoite)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    documento.resumo.forEach { ponto ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(ponto.texto, style = MaterialTheme.typography.bodyMedium, color = AzulNoite)
                            TextoApoio("Fonte: ${ponto.fonte}")
                        }
                    }
                }
            }

            if (temObservacao) {
                Text(
                    "Observação do médico: ${documento.observacao}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AzulNoite
                )
            }
            TextoApoio(AVISO_IA)
        }
    }
}

private const val AVISO_IA = "Resumo organizado pela IA. O resultado só vale após confirmação do médico."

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

@Composable
private fun PreviewDocumentos(state: DocumentosUiState) {
    GoianinhoMedicinaTheme {
        DocumentosConteudo(
            state = state, snackbarHostState = remember { SnackbarHostState() },
            onEnviarArquivo = {}, onTirarFoto = {}, onAbrirChat = {},
            onTentarDeNovo = {}, onLimparErro = {}, onSair = {}
        )
    }
}

private val PONTOS = listOf(
    PontoResumo("Hemoglobina dentro do esperado.", "pág. 1, linha 9"),
    PontoResumo("Colesterol total levemente elevado.", "pág. 1, linha 12"),
    PontoResumo("Glicemia em jejum normal.", "pág. 2, linha 3")
)

private fun anteriores() = listOf(
    Documento(id = "a1", nome = "Ultrassom abdominal", tipo = "pdf", status = StatusDocumento.CONFIRMADO,
        enviadoEm = Timestamp(Date(1757678400000))),
    Documento(id = "a2", nome = "Receita (foto)", tipo = "imagem", status = StatusDocumento.ARQUIVADO,
        enviadoEm = Timestamp(Date(1756814400000))),
    Documento(id = "a3", nome = "Resultado de ressonância magnética do joelho direito com contraste",
        tipo = "pdf", status = StatusDocumento.AGUARDANDO_MEDICO, enviadoEm = Timestamp(Date(1756000000000)))
)

private fun estadoDePrototipo(recente: Documento) = DocumentosUiState(
    documentos = listOf(recente) + anteriores(), carregando = false, nomeMedico = "Carlos Lima"
)

private fun recente(status: String, resumo: List<PontoResumo> = PONTOS, observacao: String = "") = Documento(
    id = "r", nome = "Hemograma completo", tipo = "pdf", status = status,
    enviadoEm = Timestamp(Date(1759320000000)), resumo = resumo, observacao = observacao
)

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun DocumentosAguardandoPreview() =
    PreviewDocumentos(estadoDePrototipo(recente(StatusDocumento.AGUARDANDO_MEDICO)))

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun DocumentosConfirmadoPreview() =
    PreviewDocumentos(estadoDePrototipo(recente(StatusDocumento.CONFIRMADO)))

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun DocumentosCorrigidoPreview() = PreviewDocumentos(
    estadoDePrototipo(recente(StatusDocumento.CORRIGIDO, observacao = "Colesterol: repetir o exame em 30 dias."))
)

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun DocumentosVazioPreview() =
    PreviewDocumentos(DocumentosUiState(carregando = false, nomeMedico = "Carlos Lima"))

@Preview(widthDp = 390, heightDp = 844, showBackground = true, fontScale = 1.3f)
@Composable
internal fun DocumentosFonte13Preview() =
    PreviewDocumentos(estadoDePrototipo(recente(StatusDocumento.CONFIRMADO)))
