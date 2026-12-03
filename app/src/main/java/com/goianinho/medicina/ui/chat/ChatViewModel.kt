package com.goianinho.medicina.ui.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goianinho.medicina.GoianinhoApp
import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.data.model.Mensagem
import com.goianinho.medicina.data.model.Usuario
import com.goianinho.medicina.data.repository.AgendaRepository
import com.goianinho.medicina.data.repository.AuthRepository
import com.goianinho.medicina.data.repository.ChatRepository
import com.goianinho.medicina.data.repository.DocumentoRepository
import com.goianinho.medicina.data.repository.RespostasSimuladas
import com.goianinho.medicina.ui.comum.consultaDoMomento
import com.goianinho.medicina.ui.comum.mensagemDeErro
import com.google.firebase.Timestamp
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val ERRO_SEM_MEDICO = "Você ainda não tem um médico vinculado. Peça para a clínica vincular sua conta."

// Estado das duas telas do Chat (paciente e médico)
data class ChatUiState(
    val perfil: String = "", val nomeUsuario: String = "", val nomeMedico: String = "",
    val mensagens: List<Mensagem> = emptyList(),
    val carregando: Boolean = true, val erroFatal: String? = null, val avisoContexto: String? = null,
    val enviando: Boolean = false, val digitando: Boolean = false,
    val textoDevolvido: String? = null, val erro: String? = null, val aviso: String? = null,
    val consultasHoje: Int? = null, val paraRevisar: Int? = null,
    val semResposta: Int = RespostasSimuladas.PACIENTES_SEM_RESPOSTA
) {
    val podeEnviar: Boolean get() = !carregando && erroFatal == null && !enviando
}

class ChatViewModel(
    private val auth: AuthRepository,
    private val chat: ChatRepository,
    private val documentos: DocumentoRepository,
    private val agenda: AgendaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var uid = ""
    private var medicoIdDoPaciente = ""
    private var trabalho: Job? = null

    // Dados para o contexto da resposta simulada (RespostasSimuladas.Contexto)
    private var ultimoExame: Documento? = null
    private var proximaConsulta: Consulta? = null
    private var pendentes: List<Documento> = emptyList()
    private var consultasHoje: List<Consulta> = emptyList()
    private val nomesPacientes = mutableMapOf<String, String>()
    private val nomesEmBusca = mutableSetOf<String>()

    init {
        carregar()
    }

    fun tentarDeNovo() = carregar()

    private fun carregar() {
        trabalho?.cancel()
        uid = ""
        medicoIdDoPaciente = ""
        ultimoExame = null
        proximaConsulta = null
        pendentes = emptyList()
        consultasHoje = emptyList()
        nomesPacientes.clear()
        nomesEmBusca.clear()
        _uiState.value = ChatUiState()
        trabalho = viewModelScope.launch {
            val logado = auth.usuarioLogadoUid
            if (logado.isNullOrBlank()) {
                _uiState.update { it.copy(carregando = false, erroFatal = "Sessão expirada. Entre novamente.") }
                return@launch
            }
            val usuario = buscarPerfil(logado).getOrElse { e ->
                Log.e("Goianinho", "buscar perfil falhou", e)
                _uiState.update { it.copy(carregando = false, erroFatal = mensagemDeErro(e)) }
                return@launch
            }
            uid = logado
            _uiState.update { it.copy(perfil = usuario.perfil, nomeUsuario = usuario.nome) }
            when (usuario.perfil) {
                "medico" -> iniciarContextoDoMedico(logado)
                "paciente" -> {
                    if (usuario.medicoId.isBlank()) {
                        _uiState.update { it.copy(carregando = false, erroFatal = ERRO_SEM_MEDICO) }
                        return@launch
                    }
                    medicoIdDoPaciente = usuario.medicoId
                    iniciarContextoDoPaciente(logado, usuario.medicoId)
                }
                else -> {
                    _uiState.update { it.copy(carregando = false, erroFatal = "Perfil de usuário inválido.") }
                    return@launch
                }
            }
            chat.ouvirConversa(logado)
                .catch { e ->
                    Log.e("Goianinho", "ouvir conversa falhou", e)
                    _uiState.update { it.copy(carregando = false, erroFatal = mensagemDeErro(e)) }
                }
                .collect { lista -> _uiState.update { it.copy(mensagens = lista, carregando = false) } }
        }
    }

    // Módulo 1: quando buscarUsuario devolver Result, vira auth.buscarUsuario(uid)
    private suspend fun buscarPerfil(uid: String): Result<Usuario> =
        try {
            Result.success(auth.buscarUsuario(uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    // Mantém o registro da ponte ativo enquanto o trabalho vive e o remove ao cancelar
    private fun CoroutineScope.ouvirPonte(registrar: () -> ListenerRegistration) {
        launch {
            val registro = registrar()
            try {
                awaitCancellation()
            } finally {
                registro.remove()
            }
        }
    }

    private fun CoroutineScope.iniciarContextoDoPaciente(uid: String, medicoId: String) {
        ouvirPonte { documentos.ouvirDoPaciente(uid, 1, onErro = ::mostrarAvisoContexto) { lista -> ultimoExame = lista.firstOrNull() } }
        ouvirPonte { agenda.ouvirProximaConsulta(uid, onErro = ::mostrarAvisoContexto) { consulta -> proximaConsulta = consulta } }
        launch {
            buscarPerfil(medicoId)
                .onSuccess { medico -> _uiState.update { it.copy(nomeMedico = medico.nome) } }
                .onFailure { e ->
                    // O chat continua funcionando; a tela usa um nome genérico
                    Log.e("Goianinho", "buscar nome do medico falhou", e)
                }
        }
    }

    private fun CoroutineScope.iniciarContextoDoMedico(uid: String) {
        ouvirPonte {
            documentos.ouvirPendentes(uid, onErro = ::mostrarAvisoContexto) { lista ->
                pendentes = lista
                _uiState.update { it.copy(paraRevisar = lista.size) }
            }
        }
        val inicio = inicioDoDia(0)
        val fim = inicioDoDia(1)
        ouvirPonte {
            agenda.ouvirConsultasDoDia(uid, inicio, fim, onErro = ::mostrarAvisoContexto) { lista ->
                consultasHoje = lista
                _uiState.update { it.copy(consultasHoje = lista.count { c -> c.status != "cancelada" }) }
                buscarNomesDosPacientes(lista)
            }
        }
    }

    // Guarda o nome dos pacientes das consultas do dia para a resposta "próximo paciente" (não bloqueia nada)
    private fun buscarNomesDosPacientes(lista: List<Consulta>) {
        lista.filter { it.status != "cancelada" }
            .map { it.pacienteId }
            .filter { it.isNotBlank() && !nomesPacientes.containsKey(it) && nomesEmBusca.add(it) }
            .distinct()
            .forEach { pacienteId ->
                viewModelScope.launch {
                    buscarPerfil(pacienteId)
                        .onSuccess { nomesPacientes[pacienteId] = it.nome }
                        .onFailure { e ->
                            // A resposta usa "um paciente" quando o nome não está disponível
                            Log.e("Goianinho", "buscar nome do paciente falhou", e)
                        }
                    nomesEmBusca.remove(pacienteId)
                }
            }
    }

// Monta os dados que a resposta simulada usa, no momento do envio
    private fun montarContexto(perfil: String): RespostasSimuladas.Contexto {
        if (perfil == "medico") {
            val proxima = consultaDoMomento(consultasHoje)
            val pacienteId = proxima?.pacienteId.orEmpty()
            val hora = proxima?.dataHora?.toDate()?.let { SimpleDateFormat("HH:mm", PT_BR).format(it) }.orEmpty()
            return RespostasSimuladas.Contexto(
                pendentes = pendentes.size,
                documentoPendente = pendentes.firstOrNull()?.nome.orEmpty(),
                proximoPacienteNome = nomesPacientes[pacienteId].orEmpty(),
                proximoPacienteHora = hora,
                proximoPacienteDocumento = pendentes.firstOrNull { it.pacienteId == pacienteId }?.nome.orEmpty()
            )
        }
        return RespostasSimuladas.Contexto(
            nomeMedico = _uiState.value.nomeMedico,
            ultimoExameNome = ultimoExame?.nome.orEmpty(),
            ultimoExameStatus = ultimoExame?.status.orEmpty(),
            proximaConsulta = proximaConsulta?.dataHora?.toDate()?.let(::formatarConsulta).orEmpty()
        )
    }

    // "Qui, 24/10 às 09:30"
    private fun formatarConsulta(data: Date): String {
        val dia = SimpleDateFormat("EEE", PT_BR).format(data).trimEnd('.')
            .replaceFirstChar { it.uppercase() }
        return "$dia, ${SimpleDateFormat("dd/MM", PT_BR).format(data)} às ${SimpleDateFormat("HH:mm", PT_BR).format(data)}"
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

    // Erro de listener do contexto: aviso fixo, mas o chat continua liberado
    private fun mostrarAvisoContexto(mensagem: String) {
        _uiState.update { it.copy(avisoContexto = mensagem) }
    }

    fun enviar(texto: String) {
        val estado = _uiState.value
        if (!estado.podeEnviar) return
        val minha = mensagemDoUsuario(estado.perfil, uid, medicoIdDoPaciente, texto) ?: return
        val contexto = montarContexto(estado.perfil)
        viewModelScope.launch {
            chat.gravar(minha)
                .onFailure { e ->
                    Log.e("Goianinho", "enviar mensagem falhou", e)
                    _uiState.update { it.copy(erro = mensagemDeErro(e)) }
                    return@launch
                }
            val r = RespostasSimuladas.gerarResposta(minha.texto, estado.perfil, contexto)
            chat.gravar(minha.copy(autor = "goianinho", texto = r.texto, fonte = r.fonte))
                .onFailure { e ->
                    Log.e("Goianinho", "gravar resposta falhou", e)
                    _uiState.update { it.copy(erro = mensagemDeErro(e)) }
                }
        }
    }

    fun limparErro() {
        _uiState.update { it.copy(erro = null) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GoianinhoApp
                ChatViewModel(
                    app.container.authRepository,
                    app.container.chatRepository,
                    app.container.documentoRepository,
                    app.container.agendaRepository
                )
            }
        }
    }
}

private val PT_BR = Locale("pt", "BR")
