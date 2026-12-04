package com.goianinho.medicina.ui.documentos

import android.os.Build
import android.util.Base64
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.VerdePrincipal
import com.goianinho.medicina.ui.theme.VerdeResumo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LADO_MINIATURA = 320   // px
private const val LADO_TELA_CHEIA = 2048 // px
private const val ZOOM_MAX = 5f
private const val ZOOM_DUPLO_TOQUE = 2.5f

// Decodifica o base64 fora da thread principal. null = ainda carregando; failure = foto inválida.
@Composable
internal fun rememberBytesDaFoto(documento: Documento): State<Result<ByteArray>?> =
    produceState<Result<ByteArray>?>(initialValue = null, documento.id, documento.imagemBase64) {
        value = withContext(Dispatchers.Default) {
            runCatching { Base64.decode(documento.imagemBase64, Base64.DEFAULT) }
        }
    }

// Miniatura e tela cheia usam o mesmo código; muda só o tamanho pedido ao Coil.
@Composable
internal fun ImagemDoDocumento(
    documento: Documento,
    bytes: ByteArray,
    miniatura: Boolean,
    contentScale: ContentScale,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lado = if (miniatura) LADO_MINIATURA else LADO_TELA_CHEIA
    val pedido = remember(documento.id, bytes, miniatura) {
        ImageRequest.Builder(context)
            .data(bytes)
            .memoryCacheKey("doc-${documento.id}-${if (miniatura) "thumb" else "full"}")
            .size(Size(lado, lado))
            .diskCachePolicy(CachePolicy.DISABLED)   // os bytes já vêm do cache do Firestore
            .build()
    }
    var falhou by remember(documento.id, bytes) { mutableStateOf(false) }
    if (falhou) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                "Não foi possível carregar a foto",
                color = if (miniatura) MaterialTheme.colorScheme.onSurface else Color.White,
                style = MaterialTheme.typography.bodySmall
            )
        }
        return
    }
    AsyncImage(
        model = pedido,
        contentDescription = "Foto do documento ${documento.nome}",
        placeholder = ColorPainter(VerdeResumo),
        onError = { falhou = true },
        contentScale = contentScale,
        modifier = modifier
    )
}

// Tela cheia: fundo preto, zoom por pinça, arrastar e toque duplo.
@Composable
internal fun VisualizadorDocumento(documento: Documento, pacienteNome: String, onFechar: () -> Unit) {
    val context = LocalContext.current
    val escopo = rememberCoroutineScope()
    val temFoto = documento.imagemBase64.isNotBlank()
    val resultado by rememberBytesDaFoto(documento)
    val bytes = resultado?.getOrNull()

    var salvando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }

    fun concluir(r: Result<Unit>, sucesso: String) {
        salvando = false
        aviso = if (r.isSuccess) sucesso else {
            Log.e("Goianinho", "Visualizador: salvar a foto falhou", r.exceptionOrNull())
            "Não foi possível salvar a foto."
        }
    }

    // API 26–28: o usuário escolhe onde salvar (sem permissão de armazenamento)
    val escolherArquivo = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        if (uri == null || bytes == null) {
            salvando = false
            return@rememberLauncherForActivityResult
        }
        escopo.launch { concluir(salvarEmUri(context, uri, bytes), "Foto salva.") }
    }

    fun baixar() {
        if (salvando || bytes == null) return        // ignora o segundo toque
        salvando = true
        aviso = null
        if (Build.VERSION.SDK_INT >= 29) {
            escopo.launch {
                concluir(
                    salvarEmDownloads(context, bytes, documento.nome),
                    "Foto salva em Downloads/Goianinho"
                )
            }
        } else {
            escolherArquivo.launch(nomeDeArquivoSeguro(documento.nome))
        }
    }

    Dialog(
        onDismissRequest = onFechar,   // botão Voltar
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(documento.nome, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(
                            pacienteNome.takeIf { it.isNotEmpty() }?.let { "Paciente: $it" },
                            dadosDoDocumento(documento, comNome = false)
                        ).joinToString(" · "),
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = onFechar, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar", tint = Color.White)
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                when {
                    !temFoto -> TextoSemArquivo()
                    resultado == null -> CircularProgressIndicator(color = Color.White)
                    bytes == null -> Text(
                        "Não foi possível abrir a foto.",
                        color = Color.White,
                        modifier = Modifier.padding(24.dp)
                    )
                    else -> ImagemComZoom(documento, bytes)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                aviso?.let {
                    Text(it, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                }
                if (bytes != null) {
                    Button(
                        onClick = ::baixar,
                        enabled = !salvando,
                        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp)
                    ) {
                        Text(if (salvando) "Salvando…" else "Baixar")
                    }
                    Text(
                        "Salve só em um aparelho que só você usa.",
                        color = CinzaBorda,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
private fun TextoSemArquivo() {
    Text(
        "Este documento não tem arquivo salvo no app (só os dados). Peça ao paciente para enviar uma foto.",
        color = Color.White,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(24.dp)
    )
}

@Composable
private fun ImagemComZoom(documento: Documento, bytes: ByteArray) {
    var escala by remember { mutableFloatStateOf(1f) }
    var deslocamento by remember { mutableStateOf(Offset.Zero) }
    var tamanho by remember { mutableStateOf(IntSize.Zero) }

    // Não deixa a imagem sair da tela; com zoom 1x volta ao centro
    fun limitar(o: Offset, e: Float): Offset {
        if (e <= 1f) return Offset.Zero
        val maxX = tamanho.width * (e - 1f) / 2f
        val maxY = tamanho.height * (e - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    ImagemDoDocumento(
        documento = documento,
        bytes = bytes,
        miniatura = false,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { tamanho = it }   // atualiza ao girar a tela
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    escala = if (escala > 1f) 1f else ZOOM_DUPLO_TOQUE
                    deslocamento = limitar(deslocamento, escala)
                })
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    escala = (escala * zoom).coerceIn(1f, ZOOM_MAX)
                    deslocamento = limitar(deslocamento + pan, escala)   // acompanha o dedo
                }
            }
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
                translationX = deslocamento.x
                translationY = deslocamento.y
            }
    )
}
