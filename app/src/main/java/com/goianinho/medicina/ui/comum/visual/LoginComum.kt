package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdeHalo
import com.goianinho.medicina.ui.theme.VerdePrincipal

/** Logo do protótipo: 56 dp, raio 18, anel externo de 6 dp [VerdeHalo], ícone 28 dp. */
@Composable
fun LogoGoianinho() {
    Box(
        Modifier
            .size(56.dp)
            .drawBehind {                                    // anel de 6 dp por fora (box-shadow do protótipo)
                val anel = 6.dp.toPx()
                drawRoundRect(
                    VerdeHalo,
                    topLeft = Offset(-anel, -anel),
                    size = Size(size.width + 2 * anel, size.height + 2 * anel),
                    cornerRadius = CornerRadius(18.dp.toPx() + anel)
                )
            }
            .background(VerdePrincipal, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(R.drawable.ic_goianinho), contentDescription = null, tint = Branco, modifier = Modifier.size(28.dp))
    }
}

@Composable
fun TituloESubtitulo(titulo: String, subtitulo: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, style = MaterialTheme.typography.displaySmall, color = AzulNoite)
        if (subtitulo != null) Text(subtitulo, style = MaterialTheme.typography.bodyLarge, color = CinzaTexto)
    }
}


/** Rodapé "Pergunta **Ação**" centralizado (14, ação em negrito verde), alvo de toque ≥ 48 dp. */
@Composable
fun RodapeLink(pergunta: String, acao: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(pergunta, style = MaterialTheme.typography.bodyMedium, color = CinzaTexto, textAlign = TextAlign.Center)
        Text(acao, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = VerdePrincipal)
    }
}

