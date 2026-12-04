package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.data.model.StatusDocumento
import com.goianinho.medicina.ui.theme.AlertaFundo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.CorrigidoFundo
import com.goianinho.medicina.ui.theme.CorrigidoTexto
import com.goianinho.medicina.ui.theme.NeutroFundo
import com.goianinho.medicina.ui.theme.VerdeHalo
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdeEscuro
import com.goianinho.medicina.ui.theme.VerdePrincipal

enum class TipoEtiqueta { Alerta, Ok, Corrigido, Neutro, Online }

/** Texto e tipo da etiqueta de um documento (RF-19). Status desconhecido cai em "Aguardando". */
fun etiquetaDoDocumento(status: String, visaoMedico: Boolean): Pair<String, TipoEtiqueta> = when (status) {
    StatusDocumento.CONFIRMADO -> "Confirmado" to TipoEtiqueta.Ok
    StatusDocumento.CORRIGIDO ->
        (if (visaoMedico) "Corrigido por você" else "Corrigido") to TipoEtiqueta.Corrigido
    StatusDocumento.ARQUIVADO -> "Arquivado" to TipoEtiqueta.Neutro
    else -> (if (visaoMedico) "Aguardando você" else "Aguardando médico") to TipoEtiqueta.Alerta
}

/** Pílula 12/700. [compacta] = padding 4x8 (agenda do médico); senão 6x10. */
@Composable
fun Etiqueta(texto: String, tipo: TipoEtiqueta, compacta: Boolean = false) {
    val (fundo, cor) = when (tipo) {
        TipoEtiqueta.Alerta -> AlertaFundo to AlertaTexto
        TipoEtiqueta.Ok -> VerdeHalo to VerdeEscuro
        TipoEtiqueta.Corrigido -> CorrigidoFundo to CorrigidoTexto
        TipoEtiqueta.Neutro -> NeutroFundo to CinzaTexto
        TipoEtiqueta.Online -> VerdeClaro to VerdePrincipal
    }
    Text(
        text = texto,
        style = if (tipo == TipoEtiqueta.Online) {
            MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)   // 12/600 do "Online"
        } else {
            MaterialTheme.typography.labelSmall
        },
        color = cor,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .background(fundo, RoundedCornerShape(50))
            .padding(horizontal = if (compacta) 8.dp else 10.dp, vertical = if (compacta) 4.dp else 6.dp)
    )
}
