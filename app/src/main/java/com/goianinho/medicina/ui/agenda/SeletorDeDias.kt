package com.goianinho.medicina.ui.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.VerdePrincipal

// Usado nas agendas do paciente e do médico
// Laranja 2: lista rolável com todos os dias (antes só mostrava os 4 primeiros)
@Composable
internal fun SeletorDeDias(
    dias: List<DiaAgenda>,
    diaSelecionado: String,
    onDiaClick: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(dias, key = { it.data }) { dia ->
            val selecionado = dia.data == diaSelecionado
            Column(
                modifier = Modifier
                    .width(64.dp)
                    .heightIn(min = 64.dp)
                    .background(
                        color = if (selecionado) VerdePrincipal else Branco,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = if (selecionado) VerdePrincipal else CinzaBorda,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onDiaClick(dia.data) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    dia.diaSemana,
                    color = if (selecionado) Branco else AzulNoite,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    dia.diaMes,
                    color = if (selecionado) Branco else AzulNoite,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
