package com.goianinho.medicina.ui.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.theme.BordaCard
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.VerdePrincipal

// Barra inferior de 4 abas (RF-36), no desenho do protótipo (spec §3.3). Dono: Módulo 1.
data class Aba(val rota: String, val titulo: String, @DrawableRes val icone: Int)

@Composable
fun BarraInferior(abas: List<Aba>, rotaAtual: String?, onAbaClick: (Aba) -> Unit) {
    Column(Modifier.fillMaxWidth().background(Branco)) {
        HorizontalDivider(thickness = 1.dp, color = BordaCard)
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 16.dp)
        ) {
            abas.forEach { aba ->
                val ativa = rotaAtual == aba.rota
                val cor = if (ativa) VerdePrincipal else CinzaTexto
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .selectable(selected = ativa, role = Role.Tab, onClick = { onAbaClick(aba) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                ) {
                    Icon(painterResource(aba.icone), contentDescription = null, tint = cor, modifier = Modifier.size(22.dp))
                    Text(
                        aba.titulo,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (ativa) FontWeight.Bold else FontWeight.SemiBold,
                        color = cor
                    )
                }
            }
        }
    }
}

private val abasPaciente = listOf(
    Aba("a", "Início", R.drawable.ic_home),
    Aba("b", "Assistente", R.drawable.ic_chat),
    Aba("c", "Documentos", R.drawable.ic_documento),
    Aba("d", "Agenda", R.drawable.ic_agenda)
)
private val abasMedico = listOf(
    Aba("a", "Início", R.drawable.ic_home),
    Aba("b", "Goianinho", R.drawable.ic_chat),
    Aba("c", "Revisões", R.drawable.ic_revisao),
    Aba("d", "Agenda", R.drawable.ic_agenda)
)

@Preview(widthDp = 390, showBackground = true)
@Composable
internal fun BarraInferiorPreview() {
    GoianinhoMedicinaTheme {
        Column {
            BarraInferior(abasPaciente, "a") {}
            BarraInferior(abasMedico, "a") {}
        }
    }
}
