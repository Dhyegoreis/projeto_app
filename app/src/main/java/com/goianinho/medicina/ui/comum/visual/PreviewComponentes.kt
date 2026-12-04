package com.goianinho.medicina.ui.comum.visual

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.comum.AvisoErro
import com.goianinho.medicina.ui.theme.AlertaFundo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.TextoSobreVerde
import com.goianinho.medicina.ui.theme.VerdeClaro
import com.goianinho.medicina.ui.theme.VerdeEscuro

/** Todos os componentes compartilhados numa tela só, para conferência visual. */
@OptIn(ExperimentalLayoutApi::class)
@Preview(showBackground = true, heightDp = 2200)
@Composable
internal fun PreviewComponentes() {
    GoianinhoMedicinaTheme {
        Column(
            Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CabecalhoTela("Documentos", onSair = {}, subtitulo = "O Goianinho lê, resume e leva para o seu médico revisar.", linhaAcima = "Quinta, 24 de setembro")
            RotuloSecao("Acompanhamento", "Ver todas", {})
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Etiqueta("Aguardando médico", TipoEtiqueta.Alerta)
                Etiqueta("Confirmado", TipoEtiqueta.Ok)
                Etiqueta("Corrigido", TipoEtiqueta.Corrigido)
                Etiqueta("Arquivado", TipoEtiqueta.Neutro)
            }
            LinhaLista("Hemograma completo", "Enviado hoje · PDF", onClick = {},
                inicio = { CaixaIcone(R.drawable.ic_documento, AlertaFundo, AlertaTexto) },
                fim = { Etiqueta("Aguardando médico", TipoEtiqueta.Alerta) })
            LinhaLista("Raio-X", "12/09 · IMAGEM",
                inicio = { CaixaIcone(R.drawable.ic_imagem, VerdeClaro, VerdeEscuro) })
            CardBase { Text("CardBase com conteúdo") }
            CardDestaque(Destaque.Verde) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AvatarGoianinho(estilo = EstiloAvatar.SobreVerde)
                    Text("Em que posso ajudar hoje?", color = Branco)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipSobreVerde("Meus exames", {})
                    ChipSobreVerde("Próxima consulta", {})
                }
                BotaoSobreDestaque("Entrar na chamada", {}, solido = true, modifier = Modifier.fillMaxWidth(), icone = R.drawable.ic_video)
            }
            CardDestaque(Destaque.Escuro) {
                Text("PRÓXIMA · 09:30", color = TextoSobreVerde)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotaoSobreDestaque("Ver briefing", {}, solido = false, modifier = Modifier.weight(1f))
                    BotaoSobreDestaque("Iniciar", {}, solido = true, modifier = Modifier.weight(1f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AvatarGoianinho(estilo = EstiloAvatar.Claro)
                AvatarGoianinho(estilo = EstiloAvatar.Escuro)
                ChipSugestao("Como estão meus exames?", {})
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BotaoPrimario("Enviar arquivo", {}, Modifier.weight(1f), icone = R.drawable.ic_upload)
                BotaoContorno("Tirar foto", {}, Modifier.weight(1f), icone = R.drawable.ic_camera)
            }
            BotaoEscuro("Escolha um horário", {}, Modifier.fillMaxWidth(), enabled = false)
            BotaoPrimario("Desabilitado", {}, Modifier.fillMaxWidth(), enabled = false)
            CampoComRotulo("E-mail", "", {}, "voce@email.com")
            CampoComRotulo("Senha", "segredo", {}, "••••••••", senha = true, erro = "Senha incorreta")
            CaixaDeTexto("", {}, "Observação para o paciente")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Contador(3, "para revisar", alerta = true, modifier = Modifier.weight(1f))
                Contador(5, "consultas", modifier = Modifier.weight(1f))
                Contador(2, "compacto", compacto = true, modifier = Modifier.weight(1f))
            }
            AvisoErro("Não foi possível carregar.", onTentarDeNovo = {})
        }
    }
}
