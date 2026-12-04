package com.goianinho.medicina.ui.login

internal fun erroSenha(senha: String): String? =
    if (senha.length < 6) "A senha precisa ter pelo menos 6 caracteres." else null

internal fun erroNome(nome: String): String? =
    if (nome.isBlank()) "Digite seu nome." else null

// Perfil da conta diferente do escolhido na tela: nao entra
internal fun erroPerfilErrado(perfilDaConta: String, perfilEscolhido: String): String? =
    if (perfilDaConta == perfilEscolhido) null
    else if (perfilEscolhido == "medico")
        "Esta conta não é de médico. Para entrar, escolha \"Paciente\"."
    else
        "Esta conta não é de paciente. Para entrar, escolha \"Médico\"."
