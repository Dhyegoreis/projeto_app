package com.goianinho.medicina.ui.comum

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.VerdePrincipal

/** Indicador de carregamento centralizado. */
@Composable
fun TelaCarregando(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = VerdePrincipal)
    }
}

/** Mensagem de erro com botão "Tentar de novo". */
@Composable
fun TelaErro(
    mensagem: String,
    onTentarDeNovo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AvisoErro(texto = mensagem, onTentarDeNovo = onTentarDeNovo)
    }
}

/** Texto explicativo centralizado para listas sem itens. */
@Composable
fun EstadoVazio(texto: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.bodyLarge,
            color = CinzaTexto,
            textAlign = TextAlign.Center
        )
    }
}

@Preview(showBackground = true)
@Composable
internal fun TelaCarregandoPreview() {
    GoianinhoMedicinaTheme { TelaCarregando() }
}

@Preview(showBackground = true)
@Composable
internal fun TelaErroPreview() {
    GoianinhoMedicinaTheme {
        TelaErro(mensagem = "Não foi possível carregar. Verifique a conexão.", onTentarDeNovo = {})
    }
}

@Preview(showBackground = true)
@Composable
internal fun EstadoVazioPreview() {
    GoianinhoMedicinaTheme { EstadoVazio(texto = "Nenhum item por aqui ainda.") }
}
