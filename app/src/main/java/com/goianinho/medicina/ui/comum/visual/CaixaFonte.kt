package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.theme.FonteTexto
import com.goianinho.medicina.ui.theme.VerdeEscuro
import com.goianinho.medicina.ui.theme.VerdePrincipal
import com.goianinho.medicina.ui.theme.VerdeResumo

/**
 * Caixa da fonte dentro da bolha da IA: [VerdeResumo], raio 10, ícone de documento e texto 12.
 * Sem [onClick] é só informação (12 [FonteTexto]); com [onClick] é o link "ver trecho" (12/600 [VerdeEscuro]).
 */
@Composable
fun CaixaFonte(texto: String, onClick: (() -> Unit)? = null) {
    val forma = RoundedCornerShape(10.dp)
    var m = Modifier.clip(forma).background(VerdeResumo)
    if (onClick != null) m = m.clickable(role = Role.Button, onClick = onClick)
    Row(
        modifier = m.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(painterResource(R.drawable.ic_documento), contentDescription = null, tint = VerdePrincipal, modifier = Modifier.size(16.dp))
        Text(
            texto,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                fontWeight = if (onClick != null) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (onClick != null) VerdeEscuro else FonteTexto
        )
    }
}
