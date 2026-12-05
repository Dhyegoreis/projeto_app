package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goianinho.medicina.ui.agenda.DiaAgenda
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.VerdePrincipal

/**
 * Faixa rolável de dias: chips de no mínimo 64 dp (raio 14), 4 por tela
 * (largura = (disponível − 3 × 8 dp) / 4). Dia da semana 12/600 e número 18/700 (fora da escala).
 * [diasComMarca] ganham uma bolinha de 6 dp [VerdePrincipal] embaixo.
 */
@Composable
fun FaixaDeDias(
    dias: List<DiaAgenda>,
    selecionado: String,
    onSelecionar: (String) -> Unit,
    corSelecionado: Color,
    diasComMarca: Set<String> = emptySet()
) {
    val estado = rememberLazyListState()
    LaunchedEffect(selecionado, dias.size) {
        val indice = dias.indexOfFirst { it.data == selecionado }
        if (indice >= 0) estado.animateScrollToItem(indice)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val largura = with(LocalDensity.current) { ((constraints.maxWidth - 3 * 8.dp.roundToPx()) / 4).toDp() }
        LazyRow(state = estado, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(dias, key = { it.data }) { dia ->
                val ativo = dia.data == selecionado
                val forma = RoundedCornerShape(14.dp)
                val corTexto = if (ativo) Branco else AzulNoite
                Surface(
                    onClick = { onSelecionar(dia.data) },
                    modifier = Modifier.width(largura).heightIn(min = 64.dp).semantics { this.selected = ativo },
                    shape = forma,
                    color = if (ativo) corSelecionado else Branco,
                    border = BorderStroke(1.dp, if (ativo) corSelecionado else CinzaBorda)
                ) {
                    Column(
                        Modifier.heightIn(min = 64.dp).padding(vertical = 8.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            dia.diaSemana,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = corTexto
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            dia.diaMes,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                            color = corTexto
                        )
                        // Espaço de 6 dp sempre reservado: a marca não encosta no número nem muda a altura
                        Spacer(Modifier.height(2.dp))
                        Box(
                            Modifier.size(6.dp).then(
                                if (dia.data in diasComMarca) Modifier.background(if (ativo) Branco else VerdePrincipal, CircleShape) else Modifier
                            )
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(widthDp = 390, heightDp = 200, showBackground = true, fontScale = 1.3f)
@Composable
internal fun FaixaDeDiasMarcasPreview() {
    com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme {
        Box(Modifier.padding(20.dp)) {
            FaixaDeDias(
                dias = listOf(
                    DiaAgenda("a", "Qui", "24"), DiaAgenda("b", "Sex", "25"),
                    DiaAgenda("c", "Seg", "28"), DiaAgenda("d", "Ter", "29")
                ),
                selecionado = "a", onSelecionar = {}, corSelecionado = AzulNoite, diasComMarca = setOf("a", "c")
            )
        }
    }
}
