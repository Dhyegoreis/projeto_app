package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdePrincipal
import com.goianinho.medicina.ui.theme.VerdeResumo

/**
 * Aba de paciente da Revisão: pílula de 34 dp (alvo de toque de 48), 13 sp.
 * Selecionada: [AzulNoite] com texto branco 13/700; as outras: branca com borda [CinzaBorda] 13/600.
 * Nome longo corta com reticências (a fileira rola na horizontal).
 */
@Composable
fun AbaPaciente(rotulo: String, selecionada: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.minimumInteractiveComponentSize().semantics { selected = selecionada },
        shape = RoundedCornerShape(50),
        color = if (selecionada) AzulNoite else Branco,
        border = if (selecionada) null else BorderStroke(1.dp, CinzaBorda)
    ) {
        Box(Modifier.widthIn(max = 260.dp).heightIn(min = 34.dp).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            // "Nome · hh:mm": só o nome é cortado; a hora nunca
            val corte = rotulo.lastIndexOf(" · ")
            val nome = if (corte >= 0) rotulo.substring(0, corte) else rotulo
            val hora = if (corte >= 0) rotulo.substring(corte) else ""
            val estilo = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selecionada) FontWeight.Bold else FontWeight.SemiBold
            )
            val cor = if (selecionada) Branco else AzulNoite
            Row {
                Text(nome, style = estilo, color = cor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (hora.isNotEmpty()) Text(hora, style = estilo, color = cor, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** Ponto do resumo na Revisão: caixa [VerdeResumo] raio 12, texto 14, fonte 12 e o link 12/700 à direita. */
@Composable
fun PontoDoResumo(texto: String, fonte: String, acao: String, onAcao: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VerdeResumo, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, top = 12.dp, end = 12.dp),   // embaixo vale a altura de 48 dp do link
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        Text(texto, style = MaterialTheme.typography.bodyMedium, color = AzulNoite)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(fonte, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal), color = CinzaTexto, modifier = Modifier.weight(1f))
            LinkDoDocumento(acao, onAcao)
        }
    }
}

/** Link 12/700 [VerdePrincipal] com alvo de toque de 48 dp. */
@Composable
fun LinkDoDocumento(texto: String, onClick: () -> Unit) {
    Text(
        texto,
        style = MaterialTheme.typography.labelSmall,
        color = VerdePrincipal,
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .minimumInteractiveComponentSize()
    )
}
