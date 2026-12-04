package com.goianinho.medicina.ui.login

internal fun erroSenha(senha: String): String? =
    if (senha.length < 6) "A senha precisa ter pelo menos 6 caracteres." else null

internal fun erroNome(nome: String): String? =
    if (nome.isBlank()) "Digite seu nome." else null
