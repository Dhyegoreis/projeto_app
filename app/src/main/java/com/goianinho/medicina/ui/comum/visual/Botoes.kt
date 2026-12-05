package com.goianinho.medicina.ui.comum.visual

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdeBrilho
import com.goianinho.medicina.ui.theme.VerdePrincipal

/**
 * Base dos botões: o estado desabilitado é a própria cor com 40% de opacidade
 * (nunca o cinza do Material).
 */
@Composable
private fun BotaoBase(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    @DrawableRes icone: Int?,
    altura: Dp,
    fundo: Color,
    corTexto: Color,
    borda: BorderStroke?,
    peso: FontWeight,
    carregando: Boolean = false
) {
    Surface(
        onClick = onClick,
        enabled = enabled && !carregando,
        modifier = modifier.heightIn(min = altura).alpha(if (enabled) 1f else 0.4f),
        shape = RoundedCornerShape(14.dp),
        color = fundo,
        contentColor = corTexto,
        border = borda
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = altura).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (carregando) {
                CircularProgressIndicator(Modifier.size(18.dp).semantics { contentDescription = "Carregando" }, color = Branco, strokeWidth = 2.dp)
            } else if (icone != null) {
                Icon(painterResource(icone), contentDescription = null, modifier = Modifier.size(18.dp))
            }
            if (!carregando) Text(texto, style = MaterialTheme.typography.labelLarge.copy(fontWeight = peso), maxLines = 2)
        }
    }
}

/** Ação principal: [VerdePrincipal], 52 dp, raio 14, texto 15/700. */
@Composable
fun BotaoPrimario(
    texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    @DrawableRes icone: Int? = null, altura: Dp = 52.dp, carregando: Boolean = false
) = BotaoBase(texto, onClick, modifier, enabled, icone, altura, VerdePrincipal, Branco, null, FontWeight.Bold, carregando)

/** Ação principal da visão do médico / confirmação: [AzulNoite]. */
@Composable
fun BotaoEscuro(
    texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    @DrawableRes icone: Int? = null, altura: Dp = 52.dp, carregando: Boolean = false
) = BotaoBase(texto, onClick, modifier, enabled, icone, altura, AzulNoite, Branco, null, FontWeight.Bold, carregando)

/** Ação secundária: branco, borda [CinzaBorda], texto [AzulNoite] 15/600. */
@Composable
fun BotaoContorno(
    texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    @DrawableRes icone: Int? = null, altura: Dp = 52.dp
) = BotaoBase(texto, onClick, modifier, enabled, icone, altura, Branco, AzulNoite, BorderStroke(1.dp, CinzaBorda), FontWeight.SemiBold)

/** Botão dentro de card de destaque: [solido] = branco com texto verde ([textoEscuro]: [AzulNoite], para o card escuro); senão contorno [VerdeBrilho] com texto branco. */
@Composable
fun BotaoSobreDestaque(
    texto: String, onClick: () -> Unit, solido: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true,
    @DrawableRes icone: Int? = null, altura: Dp = 48.dp, textoEscuro: Boolean = false
) = if (solido) {
    BotaoBase(texto, onClick, modifier, enabled, icone, altura, Branco, if (textoEscuro) AzulNoite else VerdePrincipal, null, FontWeight.Bold)
} else {
    BotaoBase(texto, onClick, modifier, enabled, icone, altura, Color.Transparent, Branco, BorderStroke(1.dp, VerdeBrilho), FontWeight.SemiBold)
}

/** Ícone Sair: 22 dp num alvo de 48 dp. */
@Composable
fun BotaoSair(onSair: () -> Unit, tint: Color = CinzaTexto) {
    IconButton(onClick = onSair, modifier = Modifier.size(48.dp)) {
        Icon(painterResource(R.drawable.ic_sair), contentDescription = "Sair", tint = tint, modifier = Modifier.size(22.dp))
    }
}
