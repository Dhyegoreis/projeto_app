package com.goianinho.medicina.ui.documentos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.R
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.data.model.PontoResumo
import com.goianinho.medicina.data.model.StatusDocumento
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.comum.visual.AbaPaciente
import com.goianinho.medicina.ui.comum.visual.BotaoContorno
import com.goianinho.medicina.ui.comum.visual.BotaoPrimario
import com.goianinho.medicina.ui.comum.visual.CabecalhoTela
import com.goianinho.medicina.ui.comum.visual.CaixaDeTexto
import com.goianinho.medicina.ui.comum.visual.CaixaIcone
import com.goianinho.medicina.ui.comum.visual.CardBase
import com.goianinho.medicina.ui.comum.visual.Etiqueta
import com.goianinho.medicina.ui.comum.visual.LinhaLista
import com.goianinho.medicina.ui.comum.visual.LinkDoDocumento
import com.goianinho.medicina.ui.comum.visual.PontoDoResumo
import com.goianinho.medicina.ui.comum.visual.RotuloSecao
import com.goianinho.medicina.ui.comum.visual.SnackbarGoianinho
import com.goianinho.medicina.ui.comum.visual.TextoApoio
import com.goianinho.medicina.ui.comum.visual.etiquetaDoDocumento
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdePrincipal
import com.google.firebase.Timestamp
import java.util.Date

@Composable
fun RevisaoScreen(onSair: () -> Unit) {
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

    RevisaoConteudo(
        state = state,
        snackbarHostState = snackbarHostState,
        onSelecionarAba = viewModel::selecionarAba,
        onObservacao = viewModel::atualizarObservacao,
        onConfirmar = viewModel::confirmar,
        onCorrigir = viewModel::corrigir,
        onTentarDeNovo = viewModel::tentarDeNovo,
        onLimparErro = viewModel::limparErro,
        onSair = onSair
    )
}

/** Conteúdo da Revisão sem ViewModel (usado também pelo @Preview e pelas capturas). */
@Composable
internal fun RevisaoConteudo(
    state: RevisaoUiState,
    snackbarHostState: SnackbarHostState,
    onSelecionarAba: (String) -> Unit,
    onObservacao: (String, String) -> Unit,
    onConfirmar: (Documento, String) -> Unit,
    onCorrigir: (Documento, String) -> Unit,
    onTentarDeNovo: () -> Unit,
    onLimparErro: () -> Unit,
    onSair: () -> Unit
) {
    var aberto by remember { mutableStateOf<Documento?>(null) }   // documento no visualizador

    // D-10: um Box e um único LazyColumn (sem Scaffold interno)
    Box(modifier = Modifier.fillMaxSize().background(FundoApp)) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 600.dp)                      // RNF-04
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(start = 20.dp, top = 24.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                CabecalhoTela(
                    titulo = "Revisões",
                    subtitulo = "O Goianinho organiza. Você confirma ou corrige.",
                    onSair = onSair
                )
            }

            state.bloqueio?.let { bloqueio ->
                item {
                    AvisoErro(bloqueio, onTentarDeNovo = if (state.podeTentarDeNovo) onTentarDeNovo else null)
                }
            }

            state.erro?.let { erro ->
                item { AvisoErro(erro, onSumir = onLimparErro) }
            }

            when {
                state.carregando -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = VerdePrincipal)
                    }
                }

                state.bloqueio != null -> Unit

                state.documentos.isEmpty() -> item {
                    CardBase(Modifier.fillMaxWidth()) {
                        Text("Nenhum resumo aguardando você", style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)
                    }
                }

                else -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.abas, key = { it.pacienteId }) { aba ->
                                AbaPaciente(
                                    rotulo = aba.rotulo,
                                    selecionada = aba.pacienteId == state.abaSelecionada,
                                    onClick = { onSelecionarAba(aba.pacienteId) }
                                )
                            }
                        }
                    }
                    val daAba = state.documentos.filter { it.pacienteId == state.abaSelecionada }
                    items(items = daAba, key = { it.id }) { documento ->
                        val observacao = state.observacoes[documento.id].orEmpty()
                        RevisaoCard(
                            documento = documento,
                            pacienteNome = state.nomesPacientes[documento.pacienteId].orEmpty(),
                            observacao = observacao,
                            salvando = state.salvando,
                            onObservacaoChange = { onObservacao(documento.id, it) },
                            onConfirmar = { onConfirmar(documento, observacao) },
                            onCorrigir = { onCorrigir(documento, observacao) },
                            onAbrirDocumento = { aberto = documento }
                        )
                    }
                }
            }

            // Histórico: só depois de carregar a lista de pendentes
            if (!state.carregando && state.bloqueio == null) {
                item { RotuloSecao("Já revisados") }
                when {
                    state.historicoFalhou -> item { AvisoErro("Não foi possível carregar os documentos revisados.") }
                    state.historico.isEmpty() -> item {
                        Text("Nenhum documento revisado ainda", style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)
                    }
                    else -> items(items = state.historico, key = { "h-${it.id}" }) { documento ->
                        LinhaRevisado(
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

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
            snackbar = { SnackbarGoianinho(it) }
        )
    }
}

private const val AVISO_CFM = "Ao confirmar, fica registrado no prontuário que o resumo teve apoio de IA (Res. CFM 2.454/2026)."

@Composable
private fun RevisaoCard(
    documento: Documento,
    pacienteNome: String,
    observacao: String,
    salvando: Boolean,
    onObservacaoChange: (String) -> Unit,
    onConfirmar: () -> Unit,
    onCorrigir: () -> Unit,
    onAbrirDocumento: () -> Unit
) {
    val (textoEtiqueta, tipoEtiqueta) = etiquetaDoDocumento(documento.status, visaoMedico = true)
    val quando = quandoEnviado(documento.enviadoEm?.toDate(), Date())
    CardBase(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(documento.nome, style = MaterialTheme.typography.titleSmall, color = AzulNoite)
                    Text(
                        listOfNotNull(
                            pacienteNome.ifEmpty { "…" },
                            quando.takeIf { it.isNotEmpty() }?.let { "enviado $it" }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = CinzaTexto
                    )
                }
                Etiqueta(textoEtiqueta, tipoEtiqueta)
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                documento.resumo.forEach { ponto ->
                    PontoDoResumo(ponto.texto, ponto.fonte, "Ver no documento", onAbrirDocumento)   // D-06 / RF-23
                }
                // Sem pontos no resumo, o documento ainda precisa ser alcançável (RF-23)
                if (documento.resumo.isEmpty()) LinkDoDocumento("Ver no documento", onAbrirDocumento)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Sua observação (opcional)", style = MaterialTheme.typography.labelMedium, color = CinzaTexto)
                CaixaDeTexto(
                    valor = observacao,
                    onValor = onObservacaoChange,
                    placeholder = "Corrija ou complemente o resumo…",
                    modifier = Modifier.semantics { contentDescription = "Sua observação" }
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoContorno(
                    "Corrigir", onCorrigir, Modifier.weight(1f),
                    enabled = !salvando && observacao.isNotBlank(),             // D-01 / RN-13
                    altura = 48.dp
                )
                BotaoPrimario(
                    "Confirmar", onConfirmar, Modifier.weight(1f),
                    enabled = !salvando,                                        // D-02
                    altura = 48.dp,
                    carregando = salvando
                )
            }

            TextoApoio(AVISO_CFM)
        }
    }
}

@Composable
private fun LinhaRevisado(documento: Documento, pacienteNome: String, onAbrir: () -> Unit) {
    val (texto, tipo) = etiquetaDoDocumento(documento.status, visaoMedico = true)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    LinhaLista(
        titulo = documento.nome,
        subtitulo = "${pacienteNome.ifEmpty { "…" }} · " +
            subtituloDocumento(documento.tipo, documento.enviadoEm?.toDate(), Date(), linhaAnterior = true),
        onClick = onAbrir,
        inicio = {
            CaixaIcone(
                if (documento.tipo == "pdf") R.drawable.ic_documento else R.drawable.ic_imagem,
                VerdeClaro, VerdePrincipal
            )
        },
        fim = { Etiqueta(texto, tipo) }
    )
    if (documento.observacao.isNotBlank()) {
        TextoApoio("Observação: ${documento.observacao}", Modifier.padding(horizontal = 16.dp))
    }
    }
}

// ---------- Previews (dados do protótipo) ----------

@Composable
private fun PreviewRevisao(state: RevisaoUiState) {
    GoianinhoMedicinaTheme {
        RevisaoConteudo(
            state = state, snackbarHostState = remember { SnackbarHostState() },
            onSelecionarAba = {}, onObservacao = { _, _ -> }, onConfirmar = { _, _ -> }, onCorrigir = { _, _ -> },
            onTentarDeNovo = {}, onLimparErro = {}, onSair = {}
        )
    }
}

private val PONTOS = listOf(
    PontoResumo("Hemoglobina dentro do esperado.", "pág. 1, linha 9"),
    PontoResumo("Colesterol total levemente elevado, fora da referência do laboratório.", "pág. 1, linha 12"),
    PontoResumo("Glicemia em jejum normal.", "pág. 2, linha 3")
)

private fun pendente(id: String, paciente: String, nome: String = "Hemograma completo") = Documento(
    id = id, pacienteId = paciente, nome = nome, tipo = "pdf", status = StatusDocumento.AGUARDANDO_MEDICO,
    enviadoEm = Timestamp(Date()), resumo = PONTOS
)

private fun revisados() = listOf(
    Documento(id = "h1", pacienteId = "p2", nome = "Ultrassom abdominal", tipo = "pdf", status = StatusDocumento.CONFIRMADO,
        enviadoEm = Timestamp(Date(1757678400000))),
    Documento(id = "h2", pacienteId = "p3", nome = "Receita (foto)", tipo = "imagem", status = StatusDocumento.CORRIGIDO,
        enviadoEm = Timestamp(Date(1756814400000)), observacao = "Repetir o exame em 30 dias.")
)

private val NOMES = mapOf("p1" to "Ana Souza", "p2" to "Carlos Lima", "p3" to "Marina Alves")

private fun estadoDePrototipo(
    nomes: Map<String, String> = NOMES,
    abas: List<AbaRevisao> = listOf(
        AbaRevisao("p1", "Ana Souza · 09:30"), AbaRevisao("p2", "Carlos Lima · 14:00"), AbaRevisao("p3", "Marina Alves · 16:30")
    )
) = RevisaoUiState(
    documentos = listOf(pendente("d1", "p1"), pendente("d2", "p2"), pendente("d3", "p3")),
    historico = revisados(),
    nomesPacientes = nomes,
    abas = abas,
    abaSelecionada = "p1",
    carregando = false
)

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun RevisaoPreview() = PreviewRevisao(estadoDePrototipo())

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun RevisaoVazioPreview() = PreviewRevisao(RevisaoUiState(historico = revisados(), nomesPacientes = NOMES, carregando = false))

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun RevisaoNomeLongoPreview() = PreviewRevisao(
    estadoDePrototipo(
        nomes = mapOf("p1" to "Maria Aparecida dos Santos Albuquerque de Oliveira Pereira", "p2" to "Carlos Lima", "p3" to "Marina Alves"),
        abas = listOf(
            AbaRevisao("p1", "Maria Aparecida dos Santos Albuquerque de Oliveira Pereira · 09:30"),
            AbaRevisao("p2", "Carlos Lima · 14:00"), AbaRevisao("p3", "Marina Alves")
        )
    )
)

@Preview(widthDp = 390, heightDp = 844, showBackground = true, fontScale = 1.3f)
@Composable
internal fun RevisaoFonte13Preview() = PreviewRevisao(estadoDePrototipo())
