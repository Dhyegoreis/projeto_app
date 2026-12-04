package com.goianinho.medicina.ui.agenda

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.goianinho.medicina.GoianinhoApp
import com.goianinho.medicina.data.model.Consulta
import com.goianinho.medicina.data.model.Documento
import com.goianinho.medicina.data.model.Horario
import com.goianinho.medicina.data.repository.AgendaRepository
import com.goianinho.medicina.data.repository.AuthRepository
import com.goianinho.medicina.data.repository.DocumentoRepository
import com.goianinho.medicina.ui.comum.Carga
import com.goianinho.medicina.ui.comum.ERRO_HORARIO_PASSOU
import com.goianinho.medicina.ui.comum.ERRO_SESSAO_EXPIRADA
import com.goianinho.medicina.ui.comum.comoCarga
import com.goianinho.medicina.ui.comum.nomeDoMedico
import com.goianinho.medicina.ui.comum.consultaDoMomento
import com.goianinho.medicina.ui.comum.mensagemDeErro
import com.goianinho.medicina.ui.comum.tickerDeUmMinuto
import com.google.firebase.Timestamp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// ---------- Modelos de UI ----------

data class DiaAgenda(val data: String, val diaSemana: String, val diaMes: String)

// A-01: o horário carrega a própria data/instante — a reserva nunca usa o estado "atual" da tela
data class HorarioUi(val id: String, val hora: String, val data: String, val instante: Date)

data class ProximaConsultaUi(val data: String, val hora: String)

// Linha do tempo do médico: cada item é uma consulta, uma vaga livre ou um horário ocupado
sealed interface ItemAgenda { val hora: String }

data class ItemConsulta(
    override val hora: String,
    val pacienteNome: String,
    val motivo: String,
    val resumoPendente: Boolean?,
    val briefing: String,
    val isAgora: Boolean
) : ItemAgenda

data class ItemVagaLivre(override val hora: String) : ItemAgenda

data class ItemOcupado(override val hora: String) : ItemAgenda

// ---------- Estado da Agenda do paciente ----------

sealed interface AgendaPacienteUiState {
    data object Carregando : AgendaPacienteUiState
    data class Erro(val mensagem: String) : AgendaPacienteUiState
    data class Sucesso(
        val medicoNome: String,
        val proximaConsulta: ProximaConsultaUi?,
        val dias: List<DiaAgenda>,
        val diaSelecionado: String,
        val horariosCarregando: Boolean,
        val horariosErro: String?,
        val horarios: List<HorarioUi>,
        val horarioSelecionadoId: String?,
        val reservando: Boolean,
        val aviso: String?,
        val erroReserva: String?,
        val proximaCarregando: Boolean,
        val erroProxima: String?
    ) : AgendaPacienteUiState {
        val horarioSelecionado: HorarioUi?
            get() = horarios.firstOrNull { it.id == horarioSelecionadoId }
        val diaSelecionadoRotulo: String
            get() = dias.firstOrNull { it.data == diaSelecionado }
                ?.let { "${it.diaSemana}, ${it.diaMes}" }.orEmpty()
    }
}

// ---------- Estado da Agenda do dia (médico) ----------

sealed interface AgendaMedicoUiState {
    data object Carregando : AgendaMedicoUiState
    data class Erro(val mensagem: String) : AgendaMedicoUiState
    data class Sucesso(
        val mesAno: String,
        val dias: List<DiaAgenda>,
        val consultasPorDia: Map<String, Int>,
        val diaSelecionado: String,
        val eHoje: Boolean,
        val itens: List<ItemAgenda>,
        val totalConsultas: Int,
        // Nulo enquanto os horários carregam ou falharam
        val vagasLivres: Int?,
        val horariosCarregando: Boolean,
        val horariosErro: String?,
        // Falha do listener de consultas depois da primeira carga
        val erroConsultas: String?,
        val aviso: String?
    ) : AgendaMedicoUiState {
        val resumo: String get() = resumoDoDia(totalConsultas, vagasLivres)
    }
}

class AgendaViewModel(
    private val repo: AgendaRepository,
    private val documentoRepo: DocumentoRepository,
    private val auth: AuthRepository
) : ViewModel() {

    private val diaSelecionadoManual = MutableStateFlow<String?>(null)
    // Agenda do médico tem seleção própria: não compartilha o estado da agenda do paciente
    private val diaMedicoManual = MutableStateFlow<String?>(null)
    private val horarioSelecionadoId = MutableStateFlow<String?>(null)
    private val estadoReserva = MutableStateFlow(EstadoReserva())
    private val retryHorarios = MutableStateFlow(0)
    private val retryPerfil = MutableStateFlow(0)
    private val retryMedico = MutableStateFlow(0)
    private val retryProxima = MutableStateFlow(0)

    private data class EstadoReserva(
        val reservando: Boolean = false,
        val aviso: String? = null,
        val erro: String? = null
    )

    // A-11: recalcula sempre que o dia virar — não trava no "hoje" de quando o app abriu
    private val chaveDoDiaFlow: Flow<String> = tickerDeUmMinuto()
        .map { FORMATO_DATA.format(Date()) }
        .distinctUntilChanged()

    private val diasFlow: Flow<List<DiaAgenda>> = chaveDoDiaFlow.map { proximosDias(QTD_DIAS_SELETOR) }

    private val diaSelecionadoFlow: Flow<String> =
        combine(diasFlow, diaSelecionadoManual) { dias, manual ->
            manual?.takeIf { d -> dias.any { it.data == d } } ?: dias.first().data
        }.distinctUntilChanged()

    private val diaMedicoFlow: Flow<String> =
        combine(diasFlow, diaMedicoManual) { dias, manual -> diaEfetivo(dias, manual) }.distinctUntilChanged()

    // PA-01: uid logado + medicoId do perfil. Uma falha vira valor (Erro), então o "Tentar de novo" funciona.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val perfilPaciente: StateFlow<PerfilAgenda?> = retryPerfil
        .flatMapLatest {
            flow {
                emit(null)
                val uid = auth.usuarioLogadoUid
                val usuario = uid?.let {
                    auth.buscarUsuario(it)
                        .onFailure { e -> Log.e("Goianinho", "buscar perfil da agenda falhou", e) }
                }
                emit(avaliarPerfilPaciente(uid, usuario))
            }.catch { e ->
                Log.e("Goianinho", "carregar perfil da agenda falhou", e)
                emit(PerfilAgenda.Erro(mensagemDeErro(e)))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun horariosFlow(medicoId: String): Flow<ResultadoHorarios> =
        combine(diaSelecionadoFlow, retryHorarios) { dia, _ -> dia }
            .flatMapLatest { dia ->
                // RN-14: o filtro de "já passou" é reaplicado a cada minuto, não só quando chega snapshot
                combine(
                    repo.ouvirHorariosLivres(medicoId, dia).map { lista -> lista.mapNotNull(::horarioUiValido) },
                    tickerDeUmMinuto()
                ) { validos, _ -> validos.filter { horarioAindaValeAPena(it, dia) } }
                    .distinctUntilChanged()
                    .map<List<HorarioUi>, ResultadoHorarios> { ResultadoHorarios.Sucesso(it) }
                    .onStart { emit(ResultadoHorarios.Carregando) }
                    .catch { e ->
                        Log.e("Goianinho", "ouvirHorariosLivres falhou", e)
                        emit(ResultadoHorarios.Erro(mensagemDeErro(e)))
                    }
            }

    // Amarelo 2: a ViewModel decide "qual é a atual" (consultaDoMomento), o repositório só entrega a lista
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun proximaConsultaFlow(pacienteId: String): Flow<ResultadoProxima> = retryProxima.flatMapLatest {
        combine(repo.ouvirProximaConsulta(pacienteId), tickerDeUmMinuto()) { lista, _ ->
            consultaDoMomento(lista)?.dataHora?.toDate()
                ?.let { ProximaConsultaUi(formatarDiaSemanaEData(it), formatarHora(it)) }
        }
            .map<ProximaConsultaUi?, ResultadoProxima> { ResultadoProxima.Sucesso(it) }
            .onStart { emit(ResultadoProxima.Carregando) }
            .catch { e ->
                Log.e("Goianinho", "ouvirProximaConsulta falhou", e)
                emit(ResultadoProxima.Erro(mensagemDeErro(e)))
            }
    }

    private data class EstadoBasePaciente(
        val proximaResultado: ResultadoProxima,
        val dias: List<DiaAgenda>,
        val diaSelecionado: String,
        val horariosResultado: ResultadoHorarios
    )

    // PA-04: nome cru do médico do perfil; se falhar, "" (a tela mostra "Doutor(a)")
    private fun nomeMedicoFlow(medicoId: String): Flow<String> = flow {
        emit(
            auth.buscarUsuario(medicoId).map { it.nome }.getOrElse { e ->
                Log.e("Goianinho", "buscar o nome do médico falhou", e)
                ""
            }
        )
    }

    private fun estadoBasePacienteFlow(perfil: PerfilAgenda.Pronto): Flow<EstadoBasePaciente> = combine(
        proximaConsultaFlow(perfil.pacienteId), diasFlow, diaSelecionadoFlow, horariosFlow(perfil.medicoId)
    ) { proximaResultado, dias, diaSel, horariosResultado ->
        EstadoBasePaciente(proximaResultado, dias, diaSel, horariosResultado)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiStatePaciente: StateFlow<AgendaPacienteUiState> = perfilPaciente
        .flatMapLatest { perfil ->
            // PA-05: o catch fica DENTRO do flatMapLatest; o fluxo externo nunca termina e "Tentar de novo" sempre refaz
            val interno: Flow<AgendaPacienteUiState> = when (perfil) {
                null -> flowOf(AgendaPacienteUiState.Carregando)
                is PerfilAgenda.Erro -> flowOf(AgendaPacienteUiState.Erro(perfil.mensagem))
                is PerfilAgenda.Pronto -> combine(
                    estadoBasePacienteFlow(perfil), horarioSelecionadoId, estadoReserva,
                    nomeMedicoFlow(perfil.medicoId)
                ) { base, horarioSelId, reserva, nomeMedico ->
                    AgendaPacienteUiState.Sucesso(
                        medicoNome = nomeDoMedico(nomeMedico),
                        proximaConsulta = (base.proximaResultado as? ResultadoProxima.Sucesso)?.consulta,
                        dias = base.dias,
                        diaSelecionado = base.diaSelecionado,
                        horariosCarregando = base.horariosResultado is ResultadoHorarios.Carregando,
                        horariosErro = (base.horariosResultado as? ResultadoHorarios.Erro)?.mensagem,
                        horarios = (base.horariosResultado as? ResultadoHorarios.Sucesso)?.horarios.orEmpty(),
                        horarioSelecionadoId = horarioSelId,
                        reservando = reserva.reservando,
                        aviso = reserva.aviso,
                        erroReserva = reserva.erro,
                        proximaCarregando = base.proximaResultado is ResultadoProxima.Carregando,
                        erroProxima = (base.proximaResultado as? ResultadoProxima.Erro)?.mensagem
                    ) as AgendaPacienteUiState
                }
            }
            interno.catch { e ->
                Log.e("Goianinho", "Agenda do paciente falhou", e)
                emit(AgendaPacienteUiState.Erro(mensagemDeErro(e)))
            }
        }
        .catch { e ->
            Log.e("Goianinho", "Agenda do paciente falhou (rede de segurança)", e)
            emit(AgendaPacienteUiState.Erro(mensagemDeErro(e)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AgendaPacienteUiState.Carregando)

    // Um listener só para a janela de 14 dias: trocar de dia é instantâneo (filtro no cliente)
    @OptIn(ExperimentalCoroutinesApi::class)
    private val consultasPeriodoFlow: Flow<Carga<List<Consulta>>> =
        combine(diasFlow, retryMedico) { dias, _ -> dias }
            .flatMapLatest { dias ->
                val medicoId = auth.usuarioLogadoUid
                if (medicoId == null) {
                    flowOf(Carga.Erro(ERRO_SESSAO_EXPIRADA))
                } else {
                    val (inicio, fim) = intervaloDoPeriodo(dias)
                    repo.ouvirConsultasDoPeriodo(medicoId, inicio, fim)
                        .map { lista -> lista.filter { it.status != "cancelada" } }
                        .comoCarga("ouvirConsultasDoPeriodo")
                }
            }

    // Grade de horários do dia selecionado (livres e ocupados)
    @OptIn(ExperimentalCoroutinesApi::class)
    private val horariosDoDiaFlow: Flow<Carga<List<Horario>>> =
        combine(diaMedicoFlow, retryMedico) { dia, _ -> dia }
            .flatMapLatest { dia ->
                val medicoId = auth.usuarioLogadoUid
                if (medicoId == null) {
                    flowOf(Carga.Erro(ERRO_SESSAO_EXPIRADA))
                } else {
                    repo.ouvirHorariosDoDia(medicoId, dia).comoCarga("ouvirHorariosDoDia")
                }
            }

    // PA-07: Pronto = o conjunto; Erro = null + aviso (status indisponível, não "sem pendência").
    // Fica sob o retryMedico: o comoCarga termina o fluxo da fila quando ela falha.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val pendentesFlow: Flow<Carga<Set<String>>> = retryMedico.flatMapLatest {
        documentoRepo.ouvirPendentes(auth.usuarioLogadoUid.orEmpty())
            .map { lista -> lista.map { it.pacienteId }.toSet() }
            .comoCarga("ouvirPendentes")
    }

    // PA-04: nomes dos pacientes com cache (mesmo molde do RevisaoViewModel)
    private val nomesPacientes = MutableStateFlow<Map<String, String>>(emptyMap())
    private val nomesEmBusca = mutableSetOf<String>()

    private fun buscarNomePaciente(id: String) {
        if (id.isBlank() || nomesPacientes.value.containsKey(id) || !nomesEmBusca.add(id)) return
        viewModelScope.launch {
            auth.buscarUsuario(id).map { it.nome }
                .onSuccess { nome -> nomesPacientes.update { it + (id to nome) } }
                .onFailure { e -> Log.e("Goianinho", "Agenda: falha ao buscar o nome do paciente", e) }
            nomesEmBusca.remove(id)
        }
    }

    // Já mostrou a agenda alguma vez: depois disso, falhas viram aviso inline em vez de tela cheia
    private var jaCarregouAgendaMedico = false

    val uiStateMedico: StateFlow<AgendaMedicoUiState> = combine(
        diasFlow,
        diaMedicoFlow,
        consultasPeriodoFlow.onEach { carga ->
            if (carga is Carga.Pronto) carga.valor.forEach { buscarNomePaciente(it.pacienteId) }
        },
        horariosDoDiaFlow,
        pendentesFlow, tickerDeUmMinuto(), nomesPacientes
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val dias = args[0] as List<DiaAgenda>
        val diaKey = args[1] as String
        @Suppress("UNCHECKED_CAST")
        val carga = args[2] as Carga<List<Consulta>>
        @Suppress("UNCHECKED_CAST")
        val horariosCarga = args[3] as Carga<List<Horario>>
        @Suppress("UNCHECKED_CAST")
        val pendentesCarga = args[4] as Carga<Set<String>>
        @Suppress("UNCHECKED_CAST")
        val nomes = args[6] as Map<String, String>
        val comPendencia = (pendentesCarga as? Carga.Pronto)?.valor
        val aviso = (pendentesCarga as? Carga.Erro)?.mensagem
        val hojeKey = dias.first().data
        val horarios = (horariosCarga as? Carga.Pronto)?.valor
        val horariosErro = (horariosCarga as? Carga.Erro)?.mensagem
        val consultasDaJanela = when (carga) {
            Carga.Carregando ->
                if (jaCarregouAgendaMedico) emptyList() else return@combine AgendaMedicoUiState.Carregando
            is Carga.Erro ->
                if (jaCarregouAgendaMedico) emptyList() else return@combine AgendaMedicoUiState.Erro(carga.mensagem)
            is Carga.Pronto -> carga.valor
        }
        jaCarregouAgendaMedico = true
        val consultasDoDia = consultasDoDia(consultasDaJanela, diaKey)
        val itens = montarLinhaDoTempo(
            consultasDoDia, horarios.orEmpty(), nomes, comPendencia, diaKey, hojeKey
        )
        AgendaMedicoUiState.Sucesso(
            mesAno = mesEAno(diaKey),
            dias = dias,
            consultasPorDia = contagemPorDia(consultasDaJanela),
            diaSelecionado = diaKey,
            eHoje = ehHoje(diaKey, hojeKey),
            itens = itens,
            totalConsultas = consultasDoDia.size,
            vagasLivres = if (horarios != null) vagasLivres(itens) else null,
            horariosCarregando = horariosCarga is Carga.Carregando,
            horariosErro = horariosErro,
            erroConsultas = (carga as? Carga.Erro)?.mensagem,
            aviso = aviso
        ) as AgendaMedicoUiState
    }
        .catch { e ->
            Log.e("Goianinho", "Agenda do médico falhou", e)
            emit(AgendaMedicoUiState.Erro(mensagemDeErro(e)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AgendaMedicoUiState.Carregando)

    fun selecionarDia(data: String) {
        diaSelecionadoManual.value = data
        horarioSelecionadoId.value = null
    }

    fun selecionarDiaMedico(data: String) { diaMedicoManual.value = data }

    fun voltarParaHoje() { diaMedicoManual.value = null }

    fun selecionarHorario(horario: HorarioUi) {
        if (estadoReserva.value.reservando) return
        horarioSelecionadoId.value = horario.id
    }

    fun tentarDeNovoPerfil() { retryPerfil.update { it + 1 } }

    fun tentarDeNovoHorarios() { retryHorarios.update { it + 1 } }

    fun tentarDeNovoProxima() { retryProxima.update { it + 1 } }

    fun recarregarMedico() { retryMedico.update { it + 1 } }

    fun limparAviso() { estadoReserva.update { it.copy(aviso = null) } }

    fun limparErroReserva() { estadoReserva.update { it.copy(erro = null) } }

    // RN-08 e RNF-03: clique duplo não cria duas consultas
    fun confirmarReserva() {
        if (estadoReserva.value.reservando) return
        val perfil = perfilPaciente.value as? PerfilAgenda.Pronto ?: return
        val horario = (uiStatePaciente.value as? AgendaPacienteUiState.Sucesso)?.horarioSelecionado ?: return
        // RN-14: o horário pode ter passado entre o toque e a confirmação
        if (!horario.instante.after(Date())) {
            horarioSelecionadoId.value = null
            estadoReserva.update { it.copy(erro = ERRO_HORARIO_PASSOU, aviso = null) }
            return
        }

        viewModelScope.launch {
            estadoReserva.update { it.copy(reservando = true, erro = null, aviso = null) }
            repo.reservar(
                horario = Horario(id = horario.id, medicoId = perfil.medicoId, data = horario.data, hora = horario.hora),
                pacienteId = perfil.pacienteId,
                dataHora = Timestamp(horario.instante)
            ).onSuccess {
                horarioSelecionadoId.value = null
                estadoReserva.update {
                    it.copy(reservando = false, aviso = "Consulta marcada para ${rotuloCurto(horario.data)} às ${horario.hora}!")
                }
            }.onFailure { e ->
                Log.e("Goianinho", "reservar falhou", e)
                estadoReserva.update { it.copy(reservando = false, erro = mensagemDeErro(e)) }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as GoianinhoApp
                AgendaViewModel(
                    app.container.agendaRepository,
                    app.container.documentoRepository,
                    app.container.authRepository
                )
            }
        }
    }
}

// ---------- Privado ao arquivo ----------

private const val QTD_DIAS_SELETOR = 14

private sealed interface ResultadoHorarios {
    data object Carregando : ResultadoHorarios
    data class Erro(val mensagem: String) : ResultadoHorarios
    data class Sucesso(val horarios: List<HorarioUi>) : ResultadoHorarios
}

// Amarelo 1: erro da próxima consulta vira mensagem visível, não some em silêncio
private sealed interface ResultadoProxima {
    data object Carregando : ResultadoProxima
    data class Erro(val mensagem: String) : ResultadoProxima
    data class Sucesso(val consulta: ProximaConsultaUi?) : ResultadoProxima
}

private val FORMATO_DIA_MES_BARRA = SimpleDateFormat("dd/MM", Locale.getDefault())
private val FORMATO_HORA = SimpleDateFormat("HH:mm", Locale.getDefault())

private fun rotuloCurto(diaKey: String): String =
    runCatching { FORMATO_DATA.parse(diaKey) }.getOrNull()?.let(::formatarDiaSemanaEData) ?: diaKey

private fun formatarDiaSemanaEData(data: Date): String {
    val calendario = Calendar.getInstance().apply { time = data }
    val diaSemana = NOMES_DIA_SEMANA[calendario.get(Calendar.DAY_OF_WEEK)].orEmpty()
    return "$diaSemana, ${FORMATO_DIA_MES_BARRA.format(data)}"
}

private fun formatarHora(data: Date): String = FORMATO_HORA.format(data)
