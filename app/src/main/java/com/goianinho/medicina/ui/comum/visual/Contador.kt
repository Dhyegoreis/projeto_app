package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goianinho.medicina.ui.theme.AlertaBorda
import com.goianinho.medicina.ui.theme.AlertaFundo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.BordaCard
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto

/**
 * Número 22/700 (20/700 se [compacto], sem fundo nem borda) e rótulo 12.
 * [alerta] usa [AlertaFundo] + borda [AlertaBorda] (na versão compacta, só o número em [AlertaTexto]).
 */
@Composable
fun Contador(
    numero: Int,
    rotulo: String,
    alerta: Boolean = false,
    compacto: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) = Contador(numero.toString(), rotulo, alerta, compacto, onClick, modifier)

/** Mesma coisa com o valor já em texto (ex.: "–" quando a lista falhou). */
@Composable
fun Contador(
    valor: String,
    rotulo: String,
    alerta: Boolean = false,
    compacto: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val forma = RoundedCornerShape(14.dp)
    var m = modifier
    if (!compacto) {
        m = m.clip(forma)
            .background(if (alerta) AlertaFundo else Branco)
            .border(BorderStroke(1.dp, if (alerta) AlertaBorda else BordaCard), forma)
    }
    if (onClick != null) m = m.clickable(onClick = onClick)
    // compacto: centrado e sem padding (a faixa do chat do médico já tem o dela)
    Column(
        m.padding(if (compacto) 0.dp else 12.dp),
        verticalArrangement = Arrangement.spacedBy(if (compacto) 2.dp else 0.dp),
        horizontalAlignment = if (compacto) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            valor,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = if (compacto) 20.sp else 22.sp, fontWeight = FontWeight.Bold),
            color = if (alerta) AlertaTexto else AzulNoite
        )
        Text(rotulo, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = CinzaTexto)
    }
}
