package com.goianinho.medicina.ui.login

import android.util.Log
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goianinho.medicina.GoianinhoApp
import com.goianinho.medicina.data.repository.AuthRepository
import com.goianinho.medicina.data.repository.PerfilNaoEncontradoException
import com.goianinho.medicina.ui.comum.mensagemDeErro
import com.google.firebase.FirebaseNetworkException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val perfilSelecionado: String = "paciente",
    val email: String = "",
    val senha: String = "",
    val erroEmail: String? = null,
    val erroSenha: String? = null,
    val erroGeral: String? = null,
    val erroSessao: String? = null,      // L-04
    val mensagem: String? = null,
    val carregando: Boolean = false,
    val verificandoSessao: Boolean = true,
    val perfilLogado: String? = null
)

class LoginViewModel(private val repo: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        verificarSessao()
    }

    // L-10: a tela chama isto toda vez que aparece (LaunchedEffect(Unit))
    fun conferirContaCriada() {
        val e = ContaRecemCriada.email ?: return
        ContaRecemCriada.email = null
        _uiState.update {
            it.copy(email = e, mensagem = "Conta criada! Entre com seu e-mail e senha.")
        }
    }

    // RF-07 + L-04
    private fun verificarSessao() {
        val uid = repo.usuarioLogadoUid
        if (uid == null) {
            _uiState.update { it.copy(verificandoSessao = false) }
            return
        }
        _uiState.update { it.copy(verificandoSessao = true, erroSessao = null) }
        viewModelScope.launch {
            repo.buscarUsuario(uid).fold(
                onSuccess = { u ->
                    _uiState.update { it.copy(verificandoSessao = false, perfilLogado = u.perfil) }
                },
                onFailure = { e ->
                    Log.e("Goianinho", "verificar sessão falhou", e)   // RNF-07
                    if (e is PerfilNaoEncontradoException) {
                        // perfil não existe: derruba a sessão
                        repo.sair()
                        _uiState.update { it.copy(verificandoSessao = false) }
                    } else {
                        _uiState.update {
                            it.copy(verificandoSessao = false, erroSessao = mensagemDeErro(e))
                        }
                    }
                }
            )
        }
    }

    fun tentarDeNovo() = verificarSessao()

    fun continuarSemSessao() {
        repo.sair()
        _uiState.update { it.copy(erroSessao = null) }
    }

    fun onPerfilChange(v: String) = _uiState.update { it.copy(perfilSelecionado = v) }
    fun onEmailChange(v: String) =
        _uiState.update { it.copy(email = v, erroEmail = null, erroGeral = null) }
    fun onSenhaChange(v: String) =
        _uiState.update { it.copy(senha = v, erroSenha = null, erroGeral = null) }

    // RF-01, RN-01, L-05, L-08
    fun entrar() {
        val s = _uiState.value
        if (s.carregando) return
        val erroEmail = if (!Patterns.EMAIL_ADDRESS.matcher(s.email.trim()).matches())
            "Digite um e-mail válido." else null
        val erroSenha = erroSenha(s.senha)
        if (erroEmail != null || erroSenha != null) {
            _uiState.update { it.copy(erroEmail = erroEmail, erroSenha = erroSenha) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(carregando = true, erroGeral = null, mensagem = null) }
            repo.entrar(s.email.trim(), s.senha).fold(
                onSuccess = { u ->
                    val erroPerfil = erroPerfilErrado(u.perfil, s.perfilSelecionado)
                    if (erroPerfil != null) {
                        // L-05: conta de outro perfil não entra; derruba a sessão
                        repo.sair()
                        _uiState.update { it.copy(carregando = false, erroGeral = erroPerfil) }
                    } else {
                        // PL-01: carregando continua true até navegar; a tela sai do back stack
                        // (popUpTo inclusive) e a ViewModel nova volta com carregando = false
                        _uiState.update { it.copy(perfilLogado = u.perfil) }
                    }
                },
                onFailure = { e ->
                    Log.e("Goianinho", "entrar falhou", e)   // RNF-07 (sem e-mail nem senha)
                    _uiState.update { it.copy(carregando = false, erroGeral = mensagemDeErro(e)) }
                }
            )
        }
    }

    // RF-05 + L-07: mensagem neutra, exceto quando está sem conexão
    fun esqueciSenha() {
        val s = _uiState.value
        if (s.carregando) return
        if (!Patterns.EMAIL_ADDRESS.matcher(s.email.trim()).matches()) {
            _uiState.update { it.copy(erroEmail = "Digite seu e-mail para receber o link.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(carregando = true, erroGeral = null, mensagem = null) }
            val erro = repo.recuperarSenha(s.email.trim()).exceptionOrNull()
            erro?.let { Log.e("Goianinho", "recuperar senha falhou", it) }   // RNF-07
            val semRede = erro is FirebaseNetworkException || erro is TimeoutCancellationException
            _uiState.update {
                if (semRede && erro != null)
                    it.copy(carregando = false, erroGeral = mensagemDeErro(erro))
                else
                    it.copy(
                        carregando = false,
                        mensagem = "Se o e-mail estiver cadastrado, enviamos um link."
                    )
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GoianinhoApp
                LoginViewModel(app.container.authRepository)
            }
        }
    }
}