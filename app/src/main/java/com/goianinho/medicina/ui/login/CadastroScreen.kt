package com.goianinho.medicina.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.goianinho.medicina.ui.comum.visual.BotaoPrimario
import com.goianinho.medicina.ui.comum.visual.CampoComRotulo
import com.goianinho.medicina.ui.comum.visual.LogoGoianinho
import com.goianinho.medicina.ui.comum.visual.RodapeLink
import com.goianinho.medicina.ui.comum.visual.TituloESubtitulo
import com.goianinho.medicina.ui.theme.AlertaTexto
import com.goianinho.medicina.ui.theme.CinzaTexto
import com.goianinho.medicina.ui.theme.FundoApp
import com.goianinho.medicina.ui.theme.GoianinhoMedicinaTheme

@Composable
fun CadastroScreen(
    onContaCriada: () -> Unit,
    onVoltar: () -> Unit,
    viewModel: CadastroViewModel = viewModel(factory = CadastroViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()   // L-12

    LaunchedEffect(state.contaCriada) {
        if (state.contaCriada) onContaCriada()
    }

    CadastroConteudo(
        state = state,
        onPerfil = viewModel::onPerfilChange,
        onNome = viewModel::onNomeChange,
        onEmail = viewModel::onEmailChange,
        onSenha = viewModel::onSenhaChange,
        onCriarConta = viewModel::criarConta,
        onVoltar = onVoltar
    )
}

/** Conteúdo do Cadastro sem ViewModel (usado também pelo @Preview e pelas capturas). */
@Composable
internal fun CadastroConteudo(
    state: CadastroUiState,
    onPerfil: (String) -> Unit,
    onNome: (String) -> Unit,
    onEmail: (String) -> Unit,
    onSenha: (String) -> Unit,
    onCriarConta: () -> Unit,
    onVoltar: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier.fillMaxSize().background(FundoApp),
        contentAlignment = Alignment.TopCenter
    ) {
        val altura = maxHeight
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)                          // L-09
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = altura)
                    .padding(start = 28.dp, end = 28.dp, top = 56.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    LogoGoianinho()
                    TituloESubtitulo("Crie sua conta")
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Eu sou", style = MaterialTheme.typography.labelMedium, color = CinzaTexto)
                    SeletorPerfil(state.perfil, onPerfil, enabled = !state.carregando)
                }

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    CampoComRotulo(
                        rotulo = "Nome", valor = state.nome, onValor = onNome,
                        placeholder = "Seu nome", erro = state.erroNome, enabled = !state.carregando
                    )
                    CampoComRotulo(
                        rotulo = "E-mail", valor = state.email, onValor = onEmail,
                        placeholder = "voce@email.com", erro = state.erroEmail, enabled = !state.carregando,
                        teclado = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    CampoComRotulo(
                        rotulo = "Senha (mínimo 6 caracteres)", valor = state.senha, onValor = onSenha,
                        placeholder = "••••••••", senha = true, erro = state.erroSenha, enabled = !state.carregando,
                        teclado = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.erroGeral?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = AlertaTexto) }
                    BotaoPrimario(
                        texto = "Criar conta",
                        carregando = state.carregando,
                        onClick = onCriarConta,
                        enabled = !state.carregando,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.weight(1f))
                RodapeLink("Já tem conta? ", "Entrar", !state.carregando, onVoltar)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true)
@Composable
internal fun CadastroPreview() {
    GoianinhoMedicinaTheme {
        CadastroConteudo(
            state = CadastroUiState(),
            onPerfil = {}, onNome = {}, onEmail = {}, onSenha = {}, onCriarConta = {}, onVoltar = {}
        )
    }
}
