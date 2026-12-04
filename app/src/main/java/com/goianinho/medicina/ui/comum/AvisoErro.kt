package com.goianinho.medicina.ui.comum

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.goianinho.medicina.ui.theme.AlertaBorda
import com.goianinho.medicina.ui.theme.AlertaFundo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.VerdePrincipal
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val TEMPO_AVISO_MS = 5_000L

/**
 * Aviso de erro visível, de largura total, para o topo das telas.
 * Explica o motivo da falha (texto vindo do ViewModel). Sem ícone: o projeto não tem
 * ícone de alerta em res/drawable.
 *
 * Sem [onSumir], o aviso fica fixo na tela (bloqueio: problema que continua valendo, como
 * sessão expirada, médico não vinculado ou erro de leitura de uma lista). Com [onSumir], some
 * sozinho após 5 s (erro de ação do usuário): ele é chamado e o ViewModel deve limpar o erro
 * para a tela parar de exibir o aviso. Um novo texto reinicia a contagem.
 */
@Composable
fun AvisoErro(
    texto: String,
    modifier: Modifier = Modifier,
    onSumir: () -> Unit = {},
    onTentarDeNovo: (() -> Unit)? = null
) {
    val aoSumir by rememberUpdatedState(onSumir)
    LaunchedEffect(texto) {
        delay(TEMPO_AVISO_MS)
        aoSumir()
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AlertaFundo)
            .border(1.dp, AlertaBorda, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(text = texto, style = MaterialTheme.typography.bodyMedium, color = AlertaTexto)
        if (onTentarDeNovo != null) {
            Text(
                text = "Tentar de novo",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = VerdePrincipal,
                modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onTentarDeNovo).wrapContentHeight(Alignment.CenterVertically)
            )
        }
    }
}
