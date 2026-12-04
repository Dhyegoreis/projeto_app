package com.goianinho.medicina.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.ui.comum.visual.AvatarGoianinho
import com.goianinho.medicina.ui.comum.visual.BotaoSair
import com.goianinho.medicina.ui.comum.visual.Etiqueta
import com.goianinho.medicina.ui.comum.visual.EstiloAvatar
import com.goianinho.medicina.ui.comum.visual.TipoEtiqueta
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.BordaCard
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.TextoSobreVerde

/** Cabeçalho branco do chat do paciente: avatar, nome, "Assistente do …", "Online" e Sair (§4.3). */
@Composable
fun CabecalhoChatPaciente(subtitulo: String, onSair: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Branco)) {
        LinhaCabecalho(subtitulo, Branco, AzulNoite, CinzaTexto, EstiloAvatar.Claro, onSair, comOnline = true)
        HorizontalDivider(color = BordaCard)
    }
}

/** Cabeçalho [AzulNoite] do chat do médico, com Sair em branco (§4.7). */
@Composable
fun CabecalhoChatMedico(subtitulo: String, onSair: () -> Unit) {
    LinhaCabecalho(subtitulo, AzulNoite, Branco, TextoSobreVerde, EstiloAvatar.Escuro, onSair, comOnline = false)
}

@Composable
private fun LinhaCabecalho(
    subtitulo: String,
    fundo: Color,
    corTitulo: Color,
    corSubtitulo: Color,
    estilo: EstiloAvatar,
    onSair: () -> Unit,
    comOnline: Boolean
) {
    Box(Modifier.fillMaxWidth().background(fundo), contentAlignment = Alignment.TopCenter) {
    Row(
        modifier = Modifier
            .widthIn(max = 600.dp)   // RNF-04
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AvatarGoianinho(44.dp, estilo)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Goianinho", style = MaterialTheme.typography.titleMedium, color = corTitulo)
            Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = corSubtitulo)
        }
        if (comOnline) Etiqueta("Online", TipoEtiqueta.Online)
        BotaoSair(onSair, tint = if (comOnline) CinzaTexto else Branco)
    }
    }
}
