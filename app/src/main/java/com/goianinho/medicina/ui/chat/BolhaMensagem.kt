package com.goianinho.medicina.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goianinho.medicina.data.model.Mensagem
import com.goianinho.medicina.ui.comum.visual.CaixaFonte
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.BordaCard
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.TextoSobreVerde

private val FormaUsuario = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 4.dp, bottomStart = 18.dp)
private val FormaIa = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomEnd = 18.dp, bottomStart = 4.dp)

// Uma bolha do chat. O card de fonte aparece só quando a mensagem cita um documento.
// corUsuario: VerdePrincipal (paciente) ou AzulNoite (médico). larguraIa: 84% (paciente) ou 86% (médico).
@Composable
fun BolhaMensagem(
    msg: Mensagem,
    onFonteClick: ((String) -> Unit)?,
    corUsuario: Color,
    larguraIa: Float = 0.84f
) {
    val doUsuario = msg.autor == "usuario"
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (doUsuario) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            color = if (doUsuario) corUsuario else Branco,
            contentColor = if (doUsuario) Branco else AzulNoite,
            shape = if (doUsuario) FormaUsuario else FormaIa,
            border = if (doUsuario) null else BorderStroke(1.dp, BordaCard),
            modifier = Modifier.widthIn(max = maxWidth * if (doUsuario) 0.78f else larguraIa)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(msg.texto, style = MaterialTheme.typography.bodyLarge)
                if (msg.fonte.isNotEmpty()) {
                    if (onFonteClick != null) {
                        CaixaFonte("${msg.fonte} · ver trecho", onClick = { onFonteClick(msg.fonte) })
                    } else {
                        CaixaFonte("Fonte: ${msg.fonte}")
                    }
                }
                if (msg.id != "boas-vindas") {
                    // 11 sp: exceção prevista no plano (§5.3), fora da escala tipográfica
                    Text(
                        horaDaBolha(msg.criadaEm),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = if (doUsuario) TextoSobreVerde else CinzaTexto,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}
