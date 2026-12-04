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
import com.goianinho.medicina.data.repository.AgendaRepository
import com.goianinho.medicina.data.repository.AuthRepository
import com.goianinho.medicina.data.repository.DocumentoRepository
import com.goianinho.medicina.data.repository.RespostasSimuladas
import com.goianinho.medicina.ui.comum.consultaDoMomento
import com.goianinho.medicina.ui.comum.ERRO_PERFIL_INVALIDO
import com.goianinho.medicina.ui.comum.ERRO_SESSAO_EXPIRADA
import com.goianinho.medicina.ui.comum.mensagemDeErro
import com.goianinho.medicina.ui.comum.rotuloDaConsulta
import com.google.firebase.Timestamp
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Estado das duas telas de Início (paciente e médico). O Início só lê (RN-10).
data class HomeUiState(
    val carregando: Boolean = true,     // H-02: só mostra "vazio" depois que a lista chegou
    val perfil: String = "",            // "paciente" | "medico"
    val nome: String = "",
    val dataHoje: String = "",          // "Quinta, 23/10"
    val nomeMedico: String = "",        // paciente: médico vinculado
    val temMedico: Boolean = true,
    val proximaConsulta: Consulta? = null,
    val documentos: List<Documento> = emptyList(),
    val consultasHoje: List<Consulta> = emptyList(),
    val pendentes: List<Documento> = emptyList(),
    val semResposta: Int = RespostasSimuladas.PACIENTES_SEM_RESPOSTA,
    val proximaDoDia: Consulta? = null,
    val rotuloProximaDoDia: String = "PRÓXIMA",   // "AGORA" | "PRÓXIMA"
    val nomesPacientes: Map<String, String> = emptyMap(),
    val bloqueio: String? = null        // erro: sessão, perfil ou listener (H-03: tem "Tentar de novo")
)

class HomeViewModel(
    private val auth: AuthRepository,
    private val documentoRepo: DocumentoRepository,
    private val agendaRepo: AgendaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(dataHoje = dataDeHoje()))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var listenerDocumentos: ListenerRegistration? = null
    private var listenerConsulta: ListenerRegistration? = null
    private var listenerPendentes: ListenerRegistration? = null
    private var listenerConsultasDia: ListenerRegistration? = null

    private var relogio: Job? = null                       // H-05
    private var diaAtual: LocalDate = LocalDate.now()      // H-05

    private var consultasRecebidas: List<Consulta> = emptyList()

    private val nomesPacientes = mutableMapOf<String, String>()
    private val nomesEmBusca = mutableSetOf<String>()

    // H-02: o painel só sai de "carregando" quando todas as listas do perfil chegaram
    private val fontesQueChegaram = mutableSetOf<String>()

    init {
        carregar()
    }

    // H-03: o que antes ficava no init agora pode ser repetido
    private fun carregar() {
        val logado = auth.usuarioLogadoUid
        if (logado.isNullOrBlank()) {
            _uiState.update {
                it.copy(carregando = false, bloqueio = ERRO_SESSAO_EXPIRADA)
            }
            return
        }
        viewModelScope.launch {
            auth.buscarUsuario(logado).fold(
                onSuccess = { usuario ->
                    _uiState.update {
                        it.copy(perfil = usuario.perfil, nome = usuario.nome, bloqueio = null)
                    }
                    when (usuario.perfil) {
                        "medico" -> iniciarComoMedico(logado)
                        "paciente" -> iniciarComoPaciente(logado, usuario.medicoId)
                        else -> _uiState.update {
                            it.copy(carregando = false, bloqueio = ERRO_PERFIL_INVALIDO)
                        }
                    }
                },
                onFailure = { e ->
                    Log.e("Goianinho", "Início: falha ao buscar o perfil", e)
                    _uiState.update { it.copy(carregando = false, bloqueio = mensagemDeErro(e)) }
                }
            )
        }
    }

    // H-03: botão "Tentar de novo"
    fun recarregar() {
        pararTudo()
        consultasRecebidas = emptyList()
        fontesQueChegaram.clear()
        _uiState.update { it.copy(carregando = true, bloqueio = null) }
        carregar()
    }

    private fun iniciarComoPaciente(uid: String, medicoId: String) {
        _uiState.update { it.copy(temMedico = medicoId.isNotBlank()) }
        listenerDocumentos?.remove()
        listenerDocumentos = documentoRepo.ouvirDoPaciente(uid, 5, onErro = ::mostrarErro) { lista ->
            _uiState.update { it.copy(documentos = lista) }
            fonteChegou("documentos", 2)
        }
        listenerConsulta?.remove()
        listenerConsulta = agendaRepo.ouvirProximaConsulta(uid, onErro = ::mostrarErro) { consulta ->
            _uiState.update { it.copy(proximaConsulta = consulta) }
            fonteChegou("consulta", 2)
        }
        if (medicoId.isNotBlank()) {
            viewModelScope.launch {
                auth.buscarUsuario(medicoId).fold(
                    onSuccess = { u -> _uiState.update { it.copy(nomeMedico = u.nome) } },
                    onFailure = { e ->
                        Log.e("Goianinho", "Início: falha ao buscar o nome do médico", e)
                    }
                )
            }
        }
        iniciarRelogio(uid, ehMedico = false)
    }

    private fun iniciarComoMedico(uid: String) {
        listenerPendentes?.remove()
        listenerPendentes = documentoRepo.ouvirPendentes(uid, onErro = ::mostrarErro) { lista ->
            _uiState.update { it.copy(pendentes = lista) }
            lista.forEach { buscarNomePaciente(it.pacienteId) }
            fonteChegou("pendentes", 2)
        }
        ouvirConsultasDoDia(uid)
        iniciarRelogio(uid, ehMedico = true)
    }

    private fun ouvirConsultasDoDia(uid: String) {
        listenerConsultasDia?.remove()
        listenerConsultasDia = agendaRepo.ouvirConsultasDoDia(
            uid, inicioDoDia(0), inicioDoDia(1), onErro = ::mostrarErro
        ) { todas ->
            consultasRecebidas = todas
            recalcularConsultaDoDia()
            todas.filter { it.status != "cancelada" }.forEach { buscarNomePaciente(it.pacienteId) }
            fonteChegou("consultasDia", 2)
        }
    }

    // H-05: roda a cada minuto. Se o dia mudou, atualiza a data e pede de novo as consultas do dia
    private fun iniciarRelogio(uid: String, ehMedico: Boolean) {
        relogio?.cancel()
        relogio = viewModelScope.launch {
            while (isActive) {
                delay(60_000L)
                val hoje = LocalDate.now()
                if (hoje != diaAtual) {
                    diaAtual = hoje
                    _uiState.update { it.copy(dataHoje = dataDeHoje()) }
                    if (ehMedico) ouvirConsultasDoDia(uid)
                }
                // Reavalia AGORA/PRÓXIMA com o passar do tempo, sem nova leitura
                if (ehMedico) recalcularConsultaDoDia()
            }
        }
    }

    private fun recalcularConsultaDoDia() {
        val lista = consultasRecebidas.filter { it.status != "cancelada" }
        val agora = Date()
        val proxima = consultaDoMomento(lista, agora)
        _uiState.update {
            it.copy(
                consultasHoje = lista,
                proximaDoDia = proxima,
                rotuloProximaDoDia = proxima?.let { c -> rotuloDaConsulta(c, agora) } ?: "PRÓXIMA"
            )
        }
    }

    // H-02: marca qual lista já chegou; quando todas chegaram, sai do "carregando"
    private fun fonteChegou(nome: String, total: Int) {
        fontesQueChegaram += nome
        if (fontesQueChegaram.size >= total) {
            _uiState.update { it.copy(carregando = false) }
        }
    }

    // Cache de nomes com guarda de busca em andamento
    private fun buscarNomePaciente(id: String) {
        if (id.isBlank() || nomesPacientes.containsKey(id) || id in nomesEmBusca) return
        nomesEmBusca += id
        viewModelScope.launch {
            auth.buscarUsuario(id).fold(
                onSuccess = { u ->
                    nomesPacientes[id] = u.nome
                    _uiState.update { it.copy(nomesPacientes = nomesPacientes.toMap()) }
                },
                onFailure = { e ->
                    Log.e("Goianinho", "Início: falha ao buscar o nome do paciente", e)
                }
            )
            nomesEmBusca.remove(id)
        }
    }

    private fun mostrarErro(mensagem: String) {
        _uiState.update { it.copy(carregando = false, bloqueio = mensagem) }
    }

    private fun inicioDoDia(diasAFrente: Int): Timestamp {
        val c = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, diasAFrente)
        }
        return Timestamp(c.time)
    }

    private fun pararTudo() {
        relogio?.cancel()
        listenerDocumentos?.remove()
        listenerConsulta?.remove()
        listenerPendentes?.remove()
        listenerConsultasDia?.remove()
    }

    fun sair() {
        pararTudo()
        auth.sair()
    }

    override fun onCleared() {
        pararTudo()
        super.onCleared()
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

// "Quinta, 23/10"
private fun dataDeHoje(): String {
    val locale = Locale("pt", "BR")
    val hoje = LocalDate.now()
    val dia = hoje.dayOfWeek
        .getDisplayName(java.time.format.TextStyle.FULL, locale)
        .substringBefore("-")
        .replaceFirstChar { it.titlecase(locale) }
    return "$dia, ${hoje.format(DateTimeFormatter.ofPattern("dd/MM", locale))}"
}