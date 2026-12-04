package com.goianinho.medicina.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.R
import com.goianinho.medicina.ui.comum.AVISO_GOOGLE
import com.goianinho.medicina.ui.comum.TelaErro
import com.goianinho.medicina.ui.comum.visual.BotaoContorno
import com.goianinho.medicina.ui.comum.visual.BotaoPrimario
import com.goianinho.medicina.ui.comum.visual.CampoComRotulo
import com.goianinho.medicina.ui.comum.visual.SnackbarGoianinho
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.AzulNoite
import com.goianinho.medicina.ui.theme.Branco
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme
import com.goianinho.medicina.ui.theme.VerdeHalo
import com.goianinho.medicina.ui.theme.VerdePrincipal
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onEntrouComoPaciente: () -> Unit,
    onEntrouComoMedico: () -> Unit,
    onCriarConta: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()   // L-12
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // L-10: confere toda vez que a tela de Login aparece
    LaunchedEffect(Unit) { viewModel.conferirContaCriada() }

    // RF-03: troca de tela quando o login (ou a sessão) define o perfil
    LaunchedEffect(state.perfilLogado) {
        val perfil = state.perfilLogado ?: return@LaunchedEffect
        if (perfil == "medico") onEntrouComoMedico() else onEntrouComoPaciente()
    }

    if (state.verificandoSessao) {
        Box(Modifier.fillMaxSize().background(FundoApp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = VerdePrincipal)
        }
        return
    }

    // L-04: erro ao reabrir o app (sem internet etc.)
    state.erroSessao?.let { mensagem ->
        Column(
            Modifier.fillMaxSize().background(FundoApp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            TelaErro(mensagem = mensagem, onTentarDeNovo = viewModel::tentarDeNovo)
            TextButton(onClick = viewModel::continuarSemSessao) {
                Text("Entrar com outra conta", style = MaterialTheme.typography.labelLarge, color = VerdePrincipal)
            }
        }
        return
    }

    Scaffold(
        containerColor = FundoApp,
        snackbarHost = { SnackbarHost(snackbar) { SnackbarGoianinho(it) } }
    ) { padding ->
        LoginConteudo(
            state = state,
            onPerfil = viewModel::onPerfilChange,
            onEmail = viewModel::onEmailChange,
            onSenha = viewModel::onSenhaChange,
            onEntrar = viewModel::entrar,
            onEsqueciSenha = viewModel::esqueciSenha,
            onGoogle = { scope.launch { snackbar.showSnackbar(AVISO_GOOGLE) } },
            onCriarConta = onCriarConta,
            modifier = Modifier.padding(padding)
        )
    }
}

/** Conteúdo do Login sem ViewModel (usado também pelo @Preview e pelas capturas). */
@Composable
internal fun LoginConteudo(
    state: LoginUiState,
    onPerfil: (String) -> Unit,
    onEmail: (String) -> Unit,
    onSenha: (String) -> Unit,
    onEntrar: () -> Unit,
    onEsqueciSenha: () -> Unit,
    onGoogle: () -> Unit,
    onCriarConta: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier.fillMaxSize().background(FundoApp),
        contentAlignment = Alignment.TopCenter
    ) {
        val altura = maxHeight
        val paisagem = maxWidth > maxHeight && maxWidth >= 560.dp
        if (paisagem) {
            Row(
                modifier = Modifier.widthIn(max = 900.dp).fillMaxSize().imePadding(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    CabecalhoLogin()
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    FormularioLogin(state, onPerfil, onEmail, onSenha, onEntrar, onEsqueciSenha, onGoogle)
                    RodapeLink("Ainda não tem conta? ", "Criar conta", !state.carregando, onCriarConta)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)                 // L-09
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
            ) {
                // heightIn(min) deixa o weight(1f) empurrar o rodapé para o fim da tela
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = altura)
                        .padding(start = 28.dp, end = 28.dp, top = 56.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    CabecalhoLogin()
                    FormularioLogin(state, onPerfil, onEmail, onSenha, onEntrar, onEsqueciSenha, onGoogle)
                    Spacer(Modifier.weight(1f))
                    RodapeLink("Ainda não tem conta? ", "Criar conta", !state.carregando, onCriarConta)
                }
            }
        }
    }
}

/** Logo do protótipo: 56 dp, raio 18, anel externo de 6 dp [VerdeHalo], ícone 28 dp. */
@Composable
internal fun LogoGoianinho() {
    Box(
        Modifier
            .size(56.dp)
            .drawBehind {                                    // anel de 6 dp por fora (box-shadow do protótipo)
                val anel = 6.dp.toPx()
                drawRoundRect(
                    VerdeHalo,
                    topLeft = Offset(-anel, -anel),
                    size = Size(size.width + 2 * anel, size.height + 2 * anel),
                    cornerRadius = CornerRadius(18.dp.toPx() + anel)
                )
            }
            .background(VerdePrincipal, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(R.drawable.ic_goianinho), contentDescription = null, tint = Branco, modifier = Modifier.size(28.dp))
    }
}

@Composable
internal fun TituloEsubtitulo(titulo: String, subtitulo: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(titulo, style = MaterialTheme.typography.displaySmall, color = AzulNoite)
        Text(subtitulo, style = MaterialTheme.typography.bodyLarge, color = CinzaTexto)
    }
}

@Composable
private fun CabecalhoLogin() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LogoGoianinho()
        TituloEsubtitulo(
            "Seu cuidado, organizado por quem conversa com você.",
            "Entre para falar com seu assistente e seu médico."
        )
    }
}

@Composable
private fun FormularioLogin(
    state: LoginUiState,
    onPerfil: (String) -> Unit,
    onEmail: (String) -> Unit,
    onSenha: (String) -> Unit,
    onEntrar: () -> Unit,
    onEsqueciSenha: () -> Unit,
    onGoogle: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(28.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Entrar como", style = MaterialTheme.typography.labelMedium, color = CinzaTexto)
            SeletorPerfil(state.perfilSelecionado, onPerfil, enabled = !state.carregando)
        }

        Column {
            CampoComRotulo(
                rotulo = "E-mail", valor = state.email, onValor = onEmail,
                placeholder = "voce@email.com", erro = state.erroEmail,
                enabled = !state.carregando,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
            )
            Spacer(Modifier.height(16.dp))
            CampoComRotulo(
                rotulo = "Senha", valor = state.senha, onValor = onSenha,
                placeholder = "••••••••", senha = true, erro = state.erroSenha,
                enabled = !state.carregando,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                acoes = KeyboardActions(onDone = { onEntrar() })
            )
            Text(
                "Esqueci minha senha",
                style = MaterialTheme.typography.labelMedium,
                color = VerdePrincipal,
                modifier = Modifier
                    .align(Alignment.End)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = !state.carregando, role = Role.Button, onClick = onEsqueciSenha)
                    .padding(vertical = 14.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.erroGeral?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = AlertaTexto) }
            state.mensagem?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = VerdePrincipal) }
            BotaoPrimario(
                texto = if (state.carregando) "Entrando…" else "Entrar",
                onClick = onEntrar,
                enabled = !state.carregando,
                modifier = Modifier.fillMaxWidth()
            )
            // L-06 / RNF-01
            BotaoContorno(
                texto = "Continuar com Google",
                onClick = onGoogle,
                enabled = !state.carregando,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Rodapé "Pergunta **Ação**" centralizado (14, ação em negrito verde), alvo de toque ≥ 48 dp. */
@Composable
internal fun RodapeLink(pergunta: String, acao: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(pergunta, style = MaterialTheme.typography.bodyMedium, color = CinzaTexto, textAlign = TextAlign.Center)
        Text(acao, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = VerdePrincipal)
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun LoginPreview() {
    GoianinhoMedicinaTheme {
        LoginConteudo(
            state = LoginUiState(verificandoSessao = false),
            onPerfil = {}, onEmail = {}, onSenha = {}, onEntrar = {},
            onEsqueciSenha = {}, onGoogle = {}, onCriarConta = {}
        )
    }
}
