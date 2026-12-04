package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.theme.AvatarAnel
import com.goianinho.medicina.ui.theme.AvatarBrilho
import com.goianinho.medicina.ui.theme.AvatarFundo
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CardEscuroInterno
import com.goianinho.medicina.ui.theme.VerdeBrilho
import com.goianinho.medicina.ui.theme.VerdeHalo
import com.goianinho.medicina.ui.theme.VerdePrincipal

/** Onde o avatar aparece: sobre o card verde, no cabeçalho claro (chat do paciente) ou no escuro (chat do médico). */
enum class EstiloAvatar { SobreVerde, Claro, Escuro }

/** Círculo com o ícone do Goianinho, anel de 4 dp por fora (sem ocupar layout) e brilho difuso. */
@Composable
fun AvatarGoianinho(tamanho: Dp = 44.dp, estilo: EstiloAvatar) {
    val (fundo, anel, brilho) = when (estilo) {
        EstiloAvatar.SobreVerde -> Triple(AvatarFundo, AvatarAnel, AvatarBrilho)
        EstiloAvatar.Claro -> Triple(VerdePrincipal, VerdeHalo, AvatarBrilho)
        EstiloAvatar.Escuro -> Triple(VerdePrincipal, CardEscuroInterno, VerdeBrilho)
    }
    Box(
        modifier = Modifier
            .size(tamanho)
            .drawBehind { drawCircle(anel, radius = size.minDimension / 2 + 4.dp.toPx()) }
            .shadow(8.dp, CircleShape, spotColor = brilho, ambientColor = brilho)
            .background(fundo, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(R.drawable.ic_goianinho), contentDescription = null, tint = Branco, modifier = Modifier.size(tamanho / 2))
    }
}
