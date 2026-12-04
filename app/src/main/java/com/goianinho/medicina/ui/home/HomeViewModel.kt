package com.goianinho.medicina.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goianinho.medicina.GoianinhoApp
import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.data.model.Usuario
import com.goianinho.medicina.data.repository.AgendaRepository
import com.goianinho.medicina.data.repository.AuthRepository
import com.goianinho.medicina.data.repository.DocumentoRepository
import com.goianinho.medicina.data.repository.RespostasSimuladas
import com.goianinho.medicina.ui.comum.Carga
import com.goianinho.medicina.ui.comum.ERRO_PERFIL_INVALIDO
import com.goianinho.medicina.ui.comum.ERRO_SESSAO_EXPIRADA
import com.goianinho.medicina.ui.comum.comoCarga
import com.goianinho.medicina.ui.comum.consultaDoMomento
import com.goianinho.medicina.ui.comum.mensagemDeErro
import com.goianinho.medicina.ui.comum.tickerDeUmMinuto
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Date

// Estado das duas telas de Início (paciente e médico). O Início só lê (RN-10).
sealed interface HomeUiState {
    data object Carregando : HomeUiState

    // PH-03: erro de sessão/perfil (sem nome nem dados): a tela mostra TelaErro no lugar do painel,
    // em vez do painel vazio com "Olá, ". Falha de uma lista NÃO vem para cá: vira `aviso` do painel.
    data class Erro(val mensagem: String) : HomeUiState

    // `aviso`: falha de UMA lista (o resto do painel continua útil)
    data class Paciente(
        val nome: String,
        val dataHoje: String,               // "Quinta, 23/10"
        val nomeMedico: String,
        val temMedico: Boolean,
        val proximaConsulta: Consulta?,
        val documentos: List<Documento>,
        val proximaFalhou: Boolean,         // PH-03: lista que falhou não pode parecer vazia
        val documentosFalhou: Boolean,
        val aviso: String?
    ) : HomeUiState

    data class Medico(
        val nome: String,
        val dataHoje: String,
        val consultasHoje: List<Consulta>,
        val proximaDoDia: Consulta?,
        val rotuloProximaDoDia: String,     // "AGORA" | "PRÓXIMA"
        val pendentes: List<Documento>,
        val semResposta: Int,
        val nomesPacientes: Map<String, String>,
        val consultasFalhou: Boolean,       // PH-03: lista que falhou não pode parecer vazia
        val pendentesFalhou: Boolean,
        val aviso: String?
    ) : HomeUiState
}

class HomeViewModel(
    private val auth: AuthRepository,
    private val documentoRepo: DocumentoRepository,
    private val agendaRepo: AgendaRepository
) : ViewModel() {

    // H-03: "Tentar de novo" soma 1 e refaz o perfil e as listas
    private val recarregar = MutableStateFlow(0)

    // H-05: a data só muda quando o dia vira
    private val chaveDoDia: Flow<LocalDate> = tickerDeUmMinuto()
        .map { LocalDate.now() }
        .distinctUntilChanged()

    private val nomesPacientes = MutableStateFlow<Map<String, String>>(emptyMap())
    private val nomesEmBusca = mutableSetOf<String>()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HomeUiState> = recarregar
        .flatMapLatest {
            // PH-01: o catch fica DENTRO do flatMapLatest; assim o fluxo externo nunca termina e "Tentar de novo" sempre refaz
            carregarPerfil().catch { e ->
                Log.e("Goianinho", "Início falhou", e)
                emit(HomeUiState.Erro(mensagemDeErro(e)))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Carregando)

    fun recarregar() { recarregar.update { it + 1 } }

    fun sair() { auth.sair() }

    // PH-03: falha do perfil/sessão vira Erro (tela própria); falha de uma lista vira `aviso` dentro do painel
    private fun carregarPerfil(): Flow<HomeUiState> = flow {
        emit(HomeUiState.Carregando)
        val uid = auth.usuarioLogadoUid
        if (uid.isNullOrBlank()) {
            emit(HomeUiState.Erro(ERRO_SESSAO_EXPIRADA))
            return@flow
        }
        val usuario = auth.buscarUsuario(uid).getOrElse { e ->
            Log.e("Goianinho", "Início: falha ao buscar o perfil", e)
            emit(HomeUiState.Erro(mensagemDeErro(e)))
            return@flow
        }
        when (usuario.perfil) {
            "paciente" -> emitAll(painelDoPaciente(uid, usuario))
            "medico" -> emitAll(painelDoMedico(uid, usuario))
            else -> emit(HomeUiState.Erro(ERRO_PERFIL_INVALIDO))
        }
    }

    private fun nomeDoMedicoVinculado(medicoId: String): Flow<String> = flow {
        emit(
            if (medicoId.isBlank()) "" else auth.buscarUsuario(medicoId).map { it.nome }.getOrElse { e ->
                Log.e("Goianinho", "Início: falha ao buscar o nome do médico", e)
                ""
            }
        )
    }

    private fun painelDoPaciente(uid: String, usuario: Usuario): Flow<HomeUiState> = combine(
        documentoRepo.ouvirDoPaciente(uid, 5).comoCarga("ouvirDoPaciente"),
        combine(agendaRepo.ouvirProximaConsulta(uid), tickerDeUmMinuto()) { lista, _ -> consultaDoMomento(lista) }
            .comoCarga("ouvirProximaConsulta"),
        chaveDoDia,
        nomeDoMedicoVinculado(usuario.medicoId)
    ) { documentos, proxima, dia, nomeMedico ->
        if (algumaCarregando(documentos, proxima)) {
            HomeUiState.Carregando
        } else {
            HomeUiState.Paciente(
                nome = usuario.nome,
                dataHoje = dataDeHoje(dia),
                nomeMedico = nomeMedico,
                temMedico = usuario.medicoId.isNotBlank(),
                proximaConsulta = (proxima as? Carga.Pronto)?.valor,
                documentos = (documentos as? Carga.Pronto)?.valor.orEmpty(),
                proximaFalhou = proxima is Carga.Erro,
                documentosFalhou = documentos is Carga.Erro,
                aviso = avisoDasListas(documentos, proxima)
            )
        } as HomeUiState
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun painelDoMedico(uid: String, usuario: Usuario): Flow<HomeUiState> = combine(
        documentoRepo.ouvirPendentes(uid)
            .onEach { lista -> lista.forEach { buscarNomePaciente(it.pacienteId) } }
            .comoCarga("ouvirPendentes"),
        chaveDoDia.flatMapLatest { dia ->
            val (inicio, fim) = intervaloDoDia(dia)
            agendaRepo.ouvirConsultasDoDia(uid, inicio, fim)
                .onEach { lista -> lista.forEach { buscarNomePaciente(it.pacienteId) } }
                .comoCarga("ouvirConsultasDoDia")
        },
        chaveDoDia,
        tickerDeUmMinuto(),
        nomesPacientes
    ) { pendentes, consultas, dia, _, nomes ->
        if (algumaCarregando(pendentes, consultas)) {
            HomeUiState.Carregando
        } else {
            val hoje = (consultas as? Carga.Pronto)?.valor.orEmpty().filter { it.status != "cancelada" }
            val (proxima, rotulo) = consultaDoDia(hoje, Date())   // AGORA/PRÓXIMA a cada tick
            HomeUiState.Medico(
                nome = usuario.nome,
                dataHoje = dataDeHoje(dia),
                consultasHoje = hoje,
                proximaDoDia = proxima,
                rotuloProximaDoDia = rotulo,
                pendentes = (pendentes as? Carga.Pronto)?.valor.orEmpty(),
                semResposta = RespostasSimuladas.PACIENTES_SEM_RESPOSTA,
                nomesPacientes = nomes,
                consultasFalhou = consultas is Carga.Erro,
                pendentesFalhou = pendentes is Carga.Erro,
                aviso = avisoDasListas(pendentes, consultas)
            )
        } as HomeUiState
    }

    // Cache de nomes com guarda de busca em andamento
    private fun buscarNomePaciente(id: String) {
        if (id.isBlank() || nomesPacientes.value.containsKey(id) || !nomesEmBusca.add(id)) return
        viewModelScope.launch {
            auth.buscarUsuario(id).map { it.nome }
                .onSuccess { nome -> nomesPacientes.update { it + (id to nome) } }
                .onFailure { e -> Log.e("Goianinho", "Início: falha ao buscar o nome do paciente", e) }
            nomesEmBusca.remove(id)
        }
    }



    companion object {
        val Factory = viewModelFactory {
            initializer {
                val c = (this[APPLICATION_KEY] as GoianinhoApp).container
                HomeViewModel(c.authRepository, c.documentoRepository, c.agendaRepository)
            }
        }
    }
}
