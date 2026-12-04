package com.goianinho.medicina.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.data.model.Mensagem
import com.goianinho.medicina.ui.comum.visual.CampoMensagem
import com.goianinho.medicina.ui.comum.visual.ChipSugestao
import com.goianinho.medicina.ui.theme.CinzaTexto

@OptIn(ExperimentalLayoutApi::class)
// Lista + chips + campo de texto, usados pelas duas telas do Chat
@Composable
fun ChatConteudo(
    mensagens: List<Mensagem>,
    digitando: Boolean,
    chips: List<String>,
    // true quando o chip enviou uma mensagem (o campo e limpo); false se so navegou (o rascunho fica)
    onChip: (String) -> Boolean,
    onEnviar: (String) -> Unit,
    onVoz: () -> Unit,
    textoDevolvido: String?,
    onTextoDevolvidoUsado: () -> Unit,
    onFonteClick: ((String) -> Unit)?,
    placeholder: String,
    corEnviar: Color,
    larguraIa: Float,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var texto by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Servidor recusou a mensagem: o texto volta na frente do que o usuario ja digitou
    LaunchedEffect(textoDevolvido) {
        textoDevolvido?.let {
            texto = juntarTextoDevolvido(texto, it)
            onTextoDevolvidoUsado()
        }
    }

    // Rola para o fim quando chega mensagem ou aparece o "digitando"
    LaunchedEffect(mensagens.size, digitando) {
        val total = mensagens.size + if (digitando) 1 else 0
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    // Teclado abriu: mantem a ultima mensagem visivel
    val tecladoVisivel = WindowInsets.isImeVisible
    LaunchedEffect(tecladoVisivel) {
        val total = mensagens.size + if (digitando) 1 else 0
        if (tecladoVisivel && total > 0) listState.scrollToItem(total - 1)
    }

    Box(modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
    Column(Modifier.widthIn(max = 600.dp).fillMaxSize()) {   // RNF-04
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(mensagens, key = { i, m -> m.id.ifEmpty { "local-$i" } }) { _, msg ->
                BolhaMensagem(msg, onFonteClick, corUsuario = corEnviar, larguraIa = larguraIa)
            }
            if (digitando) {
                item(key = "digitando") {
                    Text("Goianinho está digitando…", color = CinzaTexto, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(chips) { chip ->
                ChipSugestao(
                    texto = chip,
                    onClick = { if (onChip(chip)) texto = "" },
                    enabled = enabled
                )
            }
        }

        CampoMensagem(
            texto = texto,
            onTexto = { texto = it },
            placeholder = placeholder,
            podeEnviar = enabled && texto.isNotBlank(),
            onEnviar = {
                if (texto.isNotBlank()) {
                    onEnviar(texto)
                    texto = ""
                }
            },
            onVoz = onVoz,
            corEnviar = corEnviar,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp)
        )
    }
    }
}
