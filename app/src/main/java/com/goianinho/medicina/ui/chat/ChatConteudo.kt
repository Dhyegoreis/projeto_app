package com.goianinho.medicina.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.R
import com.goianinho.medicina.data.model.Mensagem
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdeEscuro
import com.goianinho.medicina.ui.theme.VerdePrincipal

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

    Column(modifier.fillMaxSize().imePadding()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(mensagens, key = { i, m -> m.id.ifEmpty { "local-$i" } }) { _, msg ->
                BolhaMensagem(msg, onFonteClick)
            }
            if (digitando) {
                item(key = "digitando") {
                    Text("Goianinho está digitando…", color = CinzaTexto, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(chips) { chip ->
                SuggestionChip(
                    onClick = {
                        if (onChip(chip)) texto = ""
                    },
                    enabled = enabled,
                    label = { Text(chip, fontWeight = FontWeight.Bold) },
                    shape = RoundedCornerShape(20.dp),
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = Branco,
                        labelColor = VerdeEscuro
                    ),
                    border = SuggestionChipDefaults.suggestionChipBorder(
                        enabled = true,
                        borderColor = CinzaBorda
                    )
                )
            }
        }

        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                placeholder = { Text(placeholder) },
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onVoz, modifier = Modifier.size(48.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_mic),
                    contentDescription = "Falar com o Goianinho",
                    tint = corEnviar
                )
            }
            FilledIconButton(
                onClick = {
                    if (texto.isNotBlank()) {
                        onEnviar(texto)
                        texto = ""
                    }
                },
                enabled = enabled && texto.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = corEnviar)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_send),
                    contentDescription = "Enviar mensagem"
                )
            }
        }
    }
}
