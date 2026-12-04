package com.goianinho.medicina.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.SegmentoFundo
import com.goianinho.medicina.ui.theme.VerdePrincipal

/** Seletor de 2 segmentos do protótipo: fundo [SegmentoFundo], padding 5, raio 14; ativo branco, raio 10. */
@Composable
internal fun SeletorPerfil(
    selecionado: String,
    onSelecionar: (String) -> Unit,
    enabled: Boolean = true
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(SegmentoFundo, RoundedCornerShape(14.dp))
            .padding(5.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf("paciente" to "Paciente", "medico" to "Médico").forEach { (valor, rotulo) ->
            val ativo = valor == selecionado
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .background(if (ativo) Branco else Color.Transparent, RoundedCornerShape(10.dp))
                    .selectable(selected = ativo, enabled = enabled, role = Role.RadioButton) { onSelecionar(valor) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    rotulo,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (ativo) VerdePrincipal else CinzaTexto
                )
            }
        }
    }
}
