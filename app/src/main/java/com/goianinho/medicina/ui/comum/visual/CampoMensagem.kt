package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdePrincipal

/**
 * Linha de envio do chat: campo 48 dp (raio 24), enviar (círculo cheio 48 dp em [corEnviar]) e
 * microfone (círculo branco 48 dp com borda), nessa ordem. Sem [podeEnviar], o botão enviar fica
 * na própria cor com 40% de opacidade.
 */
@Composable
fun CampoMensagem(
    texto: String,
    onTexto: (String) -> Unit,
    placeholder: String,
    podeEnviar: Boolean,
    onEnviar: () -> Unit,
    onVoz: () -> Unit,
    corEnviar: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BasicTextField(
            value = texto,
            onValueChange = onTexto,
            maxLines = 4,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = AzulNoite),
            cursorBrush = SolidColor(VerdePrincipal),
            modifier = Modifier.weight(1f).semantics { contentDescription = "Mensagem" },
            decorationBox = { campo ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .background(Branco, RoundedCornerShape(24.dp))
                        .border(BorderStroke(1.dp, CinzaBorda), RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (texto.isEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = CinzaTexto.copy(alpha = 0.6f))
                    }
                    campo()
                }
            }
        )
        // clip antes de clickable: a ondulação respeita o círculo
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (podeEnviar) corEnviar else corEnviar.copy(alpha = 0.4f))
                .clickable(enabled = podeEnviar, role = Role.Button, onClick = onEnviar),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_send), contentDescription = "Enviar mensagem", tint = Branco, modifier = Modifier.size(20.dp))
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Branco)
                .border(BorderStroke(1.dp, CinzaBorda), CircleShape)
                .clickable(role = Role.Button, onClick = onVoz),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.ic_mic), contentDescription = "Falar com o Goianinho", tint = VerdePrincipal, modifier = Modifier.size(20.dp))
        }
    }
}
