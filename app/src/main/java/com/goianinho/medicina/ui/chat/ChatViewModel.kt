package com.goianinho.medicina.ui.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goianinho.medicina.GoianinhoApp
import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Mensagem
import com.goianinho.medicina.data.model.Usuario
import com.goianinho.medicina.data.repository.AgendaRepository
import com.goianinho.medicina.data.repository.AuthRepository
import com.goianinho.medicina.data.repository.ChatRepository
import com.goianinho.medicina.data.repository.DocumentoRepository
import com.goianinho.medicina.data.repository.RespostasSimuladas
import com.goianinho.medicina.ui.comum.AVISO_NA_FILA
import com.goianinho.medicina.ui.comum.AVISO_VOZ
import com.goianinho.medicina.ui.comum.consultaDoMomento
import com.goianinho.medicina.ui.comum.mensagemDeErro
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ERRO_SEM_MEDICO = "Você ainda não tem um médico vinculado. Peça para a clínica vincular sua conta."

// Estado das duas telas do Chat (paciente e médico)
data class ChatUiState(
    val perfil: String = "", val nomeUsuario: String = "", val nomeMedico: String = "",
    val mensagens: List<Mensagem> = emptyList(),
    val carregando: Boolean = true, val erroFatal: String? = null, val avisoContexto: String? = null,
    val enviando: Boolean = false, val digitando: Boolean = false, val contextoPronto: Boolean = false,
    val textoDevolvido: String? = null, val erro: String? = null, val aviso: String? = null,
    val consultasHoje: Int? = null, val paraRevisar: Int? = null,
    val semResposta: Int = RespostasSimuladas.PACIENTES_SEM_RESPOSTA
) {
    val podeEnviar: Boolean get() = !carregando && contextoPronto && erroFatal == null && !enviando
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

    private var trabalhoContexto: Job? = null
    private var conversaChegou = false

    // Contexto da resposta simulada: null enquanto carrega; disponivel=false se falhou (C-05)
    private val contexto = MutableStateFlow<RespostasSimuladas.Contexto?>(null)
    private var proximoPacienteId = ""
    private val nomesPacientes = mutableMapOf<String, String>()
    private val nomesEmBusca = mutableSetOf<String>()

    init {
        carregar()
    }

    fun tentarDeNovo() = carregar()

    // Reinicia só a coleta do contexto; a conversa segue como está
    fun tentarContextoDeNovo() {
        if (uid.isBlank() || _uiState.value.erroFatal != null) return
        iniciarContexto(uid, _uiState.value.perfil)
    }

    private fun carregar() {
        trabalho?.cancel()
        trabalhoContexto?.cancel()
        uid = ""
        medicoIdDoPaciente = ""
        conversaChegou = false
        contexto.value = null
        limparCaches()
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
                "medico" -> Unit
                "paciente" -> {
                    if (usuario.medicoId.isBlank()) {
                        _uiState.update { it.copy(carregando = false, erroFatal = ERRO_SEM_MEDICO) }
                        return@launch
                    }
                    medicoIdDoPaciente = usuario.medicoId
                }
                else -> {
                    _uiState.update { it.copy(carregando = false, erroFatal = "Perfil de usuário inválido.") }
                    return@launch
                }
            }
            iniciarContexto(logado, usuario.perfil)
            chat.ouvirConversa(logado)
                .catch { e ->
                    Log.e("Goianinho", "ouvir conversa falhou", e)
                    trabalhoContexto?.cancel() // sem listeners vivos atrás da TelaErro
                    _uiState.update { it.copy(carregando = false, erroFatal = mensagemDeErro(e)) }
                }
                .collect { lista ->
                    conversaChegou = true
                    _uiState.update { it.copy(mensagens = lista) }
                    liberarSePronto()
                }
        }
    }

    private fun limparCaches() {
        proximoPacienteId = ""
        nomesPacientes.clear()
        nomesEmBusca.clear()
    }

    // carregando só cai quando a conversa E o contexto já chegaram (ou falharam)
    private fun liberarSePronto() {
        val pronto = contexto.value != null
        _uiState.update {
            it.copy(contextoPronto = pronto, carregando = if (conversaChegou && pronto) false else it.carregando)
        }
    }

    private fun iniciarContexto(uid: String, perfil: String) {
        trabalhoContexto?.cancel()
        contexto.value = null
        limparCaches()
        _uiState.update { it.copy(avisoContexto = null, contextoPronto = false) }
        trabalhoContexto = viewModelScope.launch {
            if (perfil == "medico") coletarContextoDoMedico(uid) else coletarContextoDoPaciente(uid)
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

    private suspend fun coletarContextoDoPaciente(uid: String) = coroutineScope {
        launch {
            buscarPerfil(medicoIdDoPaciente)
                .onSuccess { medico -> _uiState.update { it.copy(nomeMedico = medico.nome) } }
                .onFailure { e ->
                    // O chat continua funcionando; a tela usa um nome genérico
                    Log.e("Goianinho", "buscar nome do medico falhou", e)
                }
        }
        combine(
            documentos.ouvirDoPaciente(uid, 1),
            agenda.ouvirProximaConsulta(uid),
            tickerDeUmMinuto()
        ) { docs, consultas, _ ->
            val exame = docs.firstOrNull()
            RespostasSimuladas.Contexto(
                ultimoExameNome = exame?.nome.orEmpty(),
                ultimoExameStatus = exame?.status.orEmpty(),
                proximaConsulta = consultaDoMomento(consultas)?.dataHora?.toDate()?.let(::formatarConsulta).orEmpty()
            )
        }
            .catch { e -> contextoFalhou(e) }
            .collect { novo ->
                contexto.value = novo
                liberarSePronto()
            }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun coletarContextoDoMedico(uid: String) = coroutineScope {
        // Só emite na virada do dia; o "próximo paciente" é recalculado pelo ticker
        val diaAtual: Flow<Date> = tickerDeUmMinuto().map { inicioDoDia(Date(), 0) }.distinctUntilChanged()
        val consultasDoDia = diaAtual.flatMapLatest { ini ->
            agenda.ouvirConsultasDoDia(uid, Timestamp(ini), Timestamp(inicioDoDia(ini, 1)))
        }.onEach { lista ->
            _uiState.update { it.copy(consultasHoje = lista.count { c -> c.status != "cancelada" }) }
            buscarNomesDosPacientes(lista)
        }
        val pendentes = documentos.ouvirPendentes(uid)
            .onEach { lista -> _uiState.update { it.copy(paraRevisar = lista.size) } }
        combine(consultasDoDia, pendentes, tickerDeUmMinuto()) { lista, pend, _ ->
            val proxima = consultaDoMomento(lista, Date())
            val pacienteId = proxima?.pacienteId.orEmpty()
            proximoPacienteId = pacienteId
            val hora = proxima?.dataHora?.toDate()?.let { SimpleDateFormat("HH:mm", PT_BR).format(it) }.orEmpty()
            RespostasSimuladas.Contexto(
                pendentes = pend.size,
                documentoPendente = pend.firstOrNull()?.nome.orEmpty(),
                proximoPacienteNome = nomesPacientes[pacienteId].orEmpty(),
                proximoPacienteHora = hora,
                proximoPacienteDocumento = pend.firstOrNull { it.pacienteId == pacienteId }?.nome.orEmpty()
            )
        }
            .catch { e -> contextoFalhou(e) }
            .collect { novo ->
                contexto.value = novo
                liberarSePronto()
            }
    }

    // Erro no contexto: o chat segue liberado, mas as respostas dizem que faltam dados
    private fun contextoFalhou(e: Throwable) {
        Log.e("Goianinho", "carregar contexto falhou", e)
        contexto.value = RespostasSimuladas.Contexto(disponivel = false)
        _uiState.update { it.copy(avisoContexto = mensagemDeErro(e), consultasHoje = null, paraRevisar = null) }
        liberarSePronto()
    }

    // Guarda o nome dos pacientes das consultas do dia para a resposta "próximo paciente" (não bloqueia nada).
    // Roda sob o job do contexto: tentarContextoDeNovo cancela e nenhuma coroutine velha mexe no cache novo.
    private fun CoroutineScope.buscarNomesDosPacientes(lista: List<Consulta>) {
        lista.filter { it.status != "cancelada" }
            .map { it.pacienteId }
            .filter { it.isNotBlank() && !nomesPacientes.containsKey(it) && nomesEmBusca.add(it) }
            .distinct()
            .forEach { pacienteId ->
                launch {
                    try {
                        buscarPerfil(pacienteId)
                            .onSuccess { nomesPacientes[pacienteId] = it.nome }
                            .onFailure { e ->
                                // A resposta usa "um paciente" quando o nome não está disponível
                                Log.e("Goianinho", "buscar nome do paciente falhou", e)
                            }
                    } finally {
                        nomesEmBusca.remove(pacienteId)
                    }
                }
            }
    }

    // Monta os dados que a resposta simulada usa, no momento do envio.
    // O nome do médico e o do próximo paciente chegam por buscas separadas e podem vir depois do contexto.
    private fun montarContexto(perfil: String, base: RespostasSimuladas.Contexto): RespostasSimuladas.Contexto =
        if (perfil == "medico") base.copy(proximoPacienteNome = nomesPacientes[proximoPacienteId].orEmpty())
        else base.copy(nomeMedico = _uiState.value.nomeMedico)

    // "Qui, 24/10 às 09:30"
    private fun formatarConsulta(data: Date): String {
        val dia = SimpleDateFormat("EEE", PT_BR).format(data).trimEnd('.')
            .replaceFirstChar { it.uppercase() }
        return "$dia, ${SimpleDateFormat("dd/MM", PT_BR).format(data)} às ${SimpleDateFormat("HH:mm", PT_BR).format(data)}"
    }

    // Devolve true se o envio foi aceito. Com devolverSeRecusado (botao Enviar, que ja limpou o campo),
    // uma recusa devolve o texto ao campo; chips nao mexem no rascunho.
    fun enviar(texto: String, devolverSeRecusado: Boolean = true): Boolean {
        val estado = _uiState.value
        val limpo = texto.trim()
        if (limpo.isEmpty()) return false
        val recusar = {
            if (devolverSeRecusado) _uiState.update { it.copy(textoDevolvido = limpo) }
            false
        }
        if (!estado.podeEnviar) return recusar()
        val minha = mensagemDoUsuario(estado.perfil, uid, medicoIdDoPaciente, texto) ?: return recusar()
        val base = contexto.value ?: return recusar()
        val contexto = montarContexto(estado.perfil, base)
        _uiState.update { it.copy(enviando = true, erro = null) }
        viewModelScope.launch {
            try {
                val falha = chat.gravar(minha).exceptionOrNull()
                if (falha != null && classificarFalha(falha) == FalhaEnvio.RECUSADA) {
                    Log.e("Goianinho", "enviar mensagem falhou", falha)
                    _uiState.update { it.copy(textoDevolvido = if (devolverSeRecusado) minha.texto else it.textoDevolvido, erro = mensagemDeErro(falha)) }
                    return@launch
                }
                val naFila = falha != null
                if (naFila) _uiState.update { it.copy(erro = AVISO_NA_FILA) }
                _uiState.update { it.copy(digitando = true) }
                delay(1_000)
                val r = RespostasSimuladas.gerarResposta(minha.texto, estado.perfil, contexto)
                val resposta = minha.copy(autor = "goianinho", texto = r.texto, fonte = r.fonte)
                if (naFila) {
                    // Sem internet a gravacao nao termina: a resposta entra na fila e o envio acaba aqui
                    viewModelScope.launch { gravarResposta(resposta, ignorarTimeout = true) }
                } else {
                    gravarResposta(resposta, ignorarTimeout = false)
                }
            } finally {
                _uiState.update { it.copy(enviando = false, digitando = false) }
            }
        }
        return true
    }

    // Falha da resposta do Goianinho aparece para o usuario (C-02); a mensagem dele fica
    private suspend fun gravarResposta(resposta: Mensagem, ignorarTimeout: Boolean) {
        chat.gravar(resposta).onFailure { e ->
            if (ignorarTimeout && classificarFalha(e) == FalhaEnvio.NA_FILA) return
            Log.e("Goianinho", "gravar resposta falhou", e)
            _uiState.update { it.copy(erro = mensagemDeErro(e)) }
        }
    }

    fun textoDevolvidoUsado() {
        _uiState.update { it.copy(textoDevolvido = null) }
    }

    fun onVozClick() {
        _uiState.update { it.copy(aviso = AVISO_VOZ) }
    }

    fun limparAviso() {
        _uiState.update { it.copy(aviso = null) }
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

private fun tickerDeUmMinuto(): Flow<Unit> = flow {
    while (true) {
        emit(Unit)
        delay(60_000)
    }
}
