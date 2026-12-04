package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.CinzaTexto

/** Cabeçalho das telas: [linhaAcima] 13, título 24/700, [subtitulo] 14, [acao] opcional e Sair à direita. */
@Composable
fun CabecalhoTela(
    titulo: String,
    onSair: () -> Unit,
    subtitulo: String? = null,
    linhaAcima: String? = null,
    acao: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Column(Modifier.weight(1f)) {
            if (linhaAcima != null) {
                Text(linhaAcima, style = MaterialTheme.typography.bodySmall, color = CinzaTexto)
            }
            Text(titulo, style = MaterialTheme.typography.headlineSmall, color = AzulNoite)
            if (subtitulo != null) {
                Text(subtitulo, style = MaterialTheme.typography.bodyMedium, color = CinzaTexto)
            }
        }
        acao?.invoke()
        BotaoSair(onSair)
    }
}
