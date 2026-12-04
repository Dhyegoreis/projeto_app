package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaBorda
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.VerdePrincipal

@Composable
private fun CampoBase(
    valor: String,
    onValor: (String) -> Unit,
    placeholder: String,
    minAltura: Dp,
    singleLine: Boolean,
    transformacao: VisualTransformation,
    teclado: KeyboardOptions,
    temErro: Boolean,
    alinhamento: Alignment,
    enabled: Boolean = true,
    acoes: KeyboardActions = KeyboardActions.Default,
    modifier: Modifier = Modifier
) {
    var comFoco by remember { mutableStateOf(false) }
    val corBorda = when {
        temErro -> AlertaTexto
        comFoco -> VerdePrincipal
        else -> CinzaBorda
    }
    BasicTextField(
        value = valor,
        onValueChange = onValor,
        singleLine = singleLine,
        visualTransformation = transformacao,
        keyboardOptions = teclado,
        keyboardActions = acoes,
        enabled = enabled,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = AzulNoite),
        cursorBrush = SolidColor(VerdePrincipal),
        modifier = modifier.fillMaxWidth().onFocusChanged { comFoco = it.isFocused },
        decorationBox = { campo ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minAltura)
                    .background(Branco, RoundedCornerShape(12.dp))
                    .border(BorderStroke(1.dp, corBorda), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = if (singleLine) 0.dp else 12.dp),
                contentAlignment = alinhamento
            ) {
                if (valor.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = CinzaTexto.copy(alpha = 0.6f))
                }
                campo()
            }
        }
    )
}

/** Campo com rótulo 13/600 acima; altura 50 dp, raio 12. Erro: borda [AlertaTexto] e texto 12 embaixo. */
@Composable
fun CampoComRotulo(
    rotulo: String,
    valor: String,
    onValor: (String) -> Unit,
    placeholder: String,
    senha: Boolean = false,
    erro: String? = null,
    teclado: KeyboardOptions = KeyboardOptions.Default,
    enabled: Boolean = true,
    acoes: KeyboardActions = KeyboardActions.Default
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(rotulo, style = MaterialTheme.typography.labelMedium, color = CinzaTexto)
        CampoBase(
            valor, onValor, placeholder,
            minAltura = 50.dp,
            singleLine = true,
            transformacao = if (senha) PasswordVisualTransformation() else VisualTransformation.None,
            teclado = teclado,
            temErro = erro != null,
            alinhamento = Alignment.CenterStart,
            enabled = enabled,
            acoes = acoes
        )
        if (erro != null) {
            Text(erro, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = AlertaTexto)
        }
    }
}

/** Caixa de texto de várias linhas (observação da Revisão), mesmo estilo do campo. */
@Composable
fun CaixaDeTexto(valor: String, onValor: (String) -> Unit, placeholder: String, minAltura: Dp = 72.dp, modifier: Modifier = Modifier) {
    CampoBase(
        valor, onValor, placeholder,
        minAltura = minAltura,
        singleLine = false,
        transformacao = VisualTransformation.None,
        teclado = KeyboardOptions.Default,
        temErro = false,
        alinhamento = Alignment.TopStart,
        modifier = modifier
    )
}
