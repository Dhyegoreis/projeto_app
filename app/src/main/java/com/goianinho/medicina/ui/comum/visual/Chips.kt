package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.BordaChip
import com.goianinho.medicina.ui.theme.VerdeBrilho
import com.goianinho.medicina.ui.theme.VerdePrincipal

@Composable
private fun ChipBase(texto: String, onClick: () -> Unit, altura: Dp, fundo: Color, borda: Color, cor: Color, enabled: Boolean) {
    // O visual tem 36/34 dp; o alvo de toque cresce para 48 dp (minimumInteractiveComponentSize).
    Box(Modifier.minimumInteractiveComponentSize().alpha(if (enabled) 1f else 0.4f), contentAlignment = Alignment.Center) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier,
            shape = RoundedCornerShape(50),
            color = fundo,
            border = BorderStroke(1.dp, borda)
        ) {
            Box(Modifier.heightIn(min = altura).padding(horizontal = 14.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
                Text(texto, style = MaterialTheme.typography.labelMedium, color = cor, maxLines = 1)
            }
        }
    }
}

/** Sugestão do chat: 36 dp, borda [BordaChip], texto [VerdePrincipal] 13/600. */
@Composable
fun ChipSugestao(texto: String, onClick: () -> Unit, enabled: Boolean = true) =
    ChipBase(texto, onClick, 36.dp, Branco, BordaChip, VerdePrincipal, enabled)

/** Sugestão dentro do card verde: 34 dp, borda [VerdeBrilho], texto branco. */
@Composable
fun ChipSobreVerde(texto: String, onClick: () -> Unit, enabled: Boolean = true) =
    ChipBase(texto, onClick, 34.dp, Color.Transparent, VerdeBrilho, Branco, enabled)
