package com.goianinho.medicina.ui.comum.visual

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.BordaCard
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdeEscuro
import com.goianinho.medicina.ui.theme.VerdePrincipal

/** Card branco com borda 1 dp [BordaCard]. Raio 18 (conteúdo) ou 16 (linha de lista). */
@Composable
fun CardBase(
    modifier: Modifier = Modifier,
    raio: Dp = 18.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val forma = RoundedCornerShape(raio)
    val conteudo: @Composable () -> Unit = { Column(Modifier.padding(padding), content = content) }
    if (onClick != null) {
        Surface(
            onClick = onClick, modifier = modifier, shape = forma, color = Branco,
            border = BorderStroke(1.dp, BordaCard), content = conteudo
        )
    } else {
        Surface(modifier = modifier, shape = forma, color = Branco, border = BorderStroke(1.dp, BordaCard), content = conteudo)
    }
}

enum class Destaque { Verde, Escuro }

/** Card de destaque: [VerdePrincipal] ou [AzulNoite], raio 20, padding 18. [onClick] vale para o card todo (a ondulação respeita os cantos). */
@Composable
fun CardDestaque(
    destaque: Destaque,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .background(if (destaque == Destaque.Verde) VerdePrincipal else AzulNoite)
            .padding(18.dp),
        content = content
    )
}

/** Caixa de ícone 40 dp, raio 12. */
@Composable
fun CaixaIcone(@DrawableRes icone: Int, fundo: Color, tint: Color) {
    Box(
        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(fundo),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icone), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** Linha de lista: [inicio] (normalmente [CaixaIcone]), título 15/600, subtítulo 13 e [fim]. */
@Composable
fun LinhaLista(
    titulo: String,
    subtitulo: String,
    onClick: (() -> Unit)? = null,
    inicio: @Composable () -> Unit,
    fim: (@Composable () -> Unit)? = null
) {
    CardBase(
        modifier = Modifier.fillMaxWidth(),
        raio = 16.dp,
        padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        // Layout próprio: o [fim] é medido primeiro, mas limitado para sobrar ao menos 96 dp ao título
        Layout(
            modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp),
            content = {
                Box { inicio() }
                Column {
                    Text(titulo, style = MaterialTheme.typography.labelLarge, color = AzulNoite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = CinzaTexto)
                }
                Box { fim?.invoke() }
            }
        ) { medidas, constraints ->
            val espaco = 12.dp.roundToPx()
            val tituloMin = 96.dp.roundToPx()
            val solto = constraints.copy(minWidth = 0, minHeight = 0)
            val ini = medidas[0].measure(solto)
            val temFim = fim != null
            val limitado = constraints.hasBoundedWidth
            val maxFim = if (limitado) (constraints.maxWidth - ini.width - 2 * espaco - tituloMin).coerceAtLeast(0) else Constraints.Infinity
            val fimP = medidas[2].measure(solto.copy(maxWidth = if (temFim) maxFim else 0))
            val usadoFim = if (temFim) fimP.width + espaco else 0
            // sem limite de largura (rolagem horizontal, IntrinsicSize): título com largura finita de reserva
            val larguraTitulo = if (limitado) (constraints.maxWidth - ini.width - espaco - usadoFim).coerceAtLeast(0) else 240.dp.roundToPx()
            val tit = medidas[1].measure(solto.copy(maxWidth = larguraTitulo))
            val altura = maxOf(ini.height, tit.height, fimP.height, constraints.minHeight)
            val larguraTotal = if (limitado) constraints.maxWidth else ini.width + espaco + tit.width + usadoFim
            layout(larguraTotal, altura) {
                ini.placeRelative(0, (altura - ini.height) / 2)
                tit.placeRelative(ini.width + espaco, (altura - tit.height) / 2)
                fimP.placeRelative(larguraTotal - fimP.width, (altura - fimP.height) / 2)
            }
        }
    }
}

/** Rótulo de seção: 13/700 maiúsculas [CinzaTexto] + link opcional à direita. */
@Composable
fun RotuloSecao(texto: String, acao: String? = null, onAcao: (() -> Unit)? = null) {
    val estilo = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(texto.uppercase(), style = estilo, color = CinzaTexto, modifier = Modifier.weight(1f))
        if (acao != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .let { if (onAcao != null) it.clickable(onClick = onAcao) else it }
                    .padding(start = 12.dp),
                contentAlignment = Alignment.CenterEnd
            ) { Text(acao, style = estilo, color = VerdePrincipal) }
        }
    }
}

/** Caixa de data da próxima consulta: 52 dp de largura, dia da semana 12/600 e número 20/700, [VerdeClaro]/[VerdeEscuro]. */
@Composable
fun CaixaData(diaSemana: String, dia: String) {
    Column(
        modifier = Modifier
            .width(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(VerdeClaro)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(diaSemana, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = VerdeEscuro)
        Text(dia, style = MaterialTheme.typography.titleLarge, color = VerdeEscuro)
    }
}

/** Link de texto 14/700 [VerdePrincipal]; clicável com alvo de toque de 48 dp. */
@Composable
fun TextoLink(texto: String, onClick: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val base = if (onClick != null) modifier.heightIn(min = 48.dp).clickable(onClick = onClick) else modifier
    Box(base, contentAlignment = Alignment.CenterStart) {
        Text(texto, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = VerdePrincipal)
    }
}

/** Título de bloco dentro de uma tela: 15/700 [AzulNoite]. */
@Composable
fun TituloBloco(texto: String, modifier: Modifier = Modifier) {
    Text(texto, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = AzulNoite, modifier = modifier)
}
