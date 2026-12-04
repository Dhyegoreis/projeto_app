# Pendências da v1.6 — Plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Resolver todas as pendências de código do `docs/Pendencias-v1.6.md` (menos o PD-05), deixando a base pronta para publicar o `firestore.rules`.

**Architecture:** O trabalho segue em fases, na ordem das dependências: primeiro os bloqueadores, depois o Início em `Flow` e o fim das pontes, os ajustes 🟡, os testes e o fechamento. Para não repetir código, entram estes helpers compartilhados:
- `Carga<T>` + `Flow.comoCarga()` em `ui/comum`, para listas que falham sozinhas;
- `resultadoComTimeout` em `data/repository`, para escritas que relançam o cancelamento;
- `FalhaEnvio` + `classificarFalha` em `ui/comum`, a regra única de "timeout = na fila" (Chat e Documentos);
- `tickerDeUmMinuto` em `ui/comum`, para a Agenda e o Início;
- as constantes de erro em `Mensagens.kt`.

Cada ID ganha o seu commit.

**Tech Stack:** Kotlin, Jetpack Compose, ViewModel + `StateFlow`, Firebase Auth/Firestore, coroutines/Flow, JUnit 4 (só testes na JVM; `unitTests.isReturnDefaultValues = true` já está ligado).

**Spec:** `docs/superpowers/specs/2026-12-04-pendencias-v1.6-design.md`. Leia o spec antes de cada tarefa. Este plano mostra as decisões, e o spec explica o porquê.

## Global Constraints

- Branch `fix/pendencias-v1.6`. **Nunca iniciar emulador.** O teste no aparelho é do Dhyego, depois.
- Commits: `fix(<modulo>): <o que> (PX-NN)`, `test(<modulo>): ... (PG-02)`, `docs(<modulo>): ... (PC-NN)`. **Um ID por commit.** Um ID pode ter mais de um commit. Todo commit termina com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- No mesmo commit que resolve cada ID, marcar `[x]` na linha dele em `docs/Pendencias-v1.6.md`.
- Sem dependências novas no Gradle. Não mexer em `navigation/`, `theme/` ou `data/model/`.
- Repositório recebe `db` pelo construtor. A ViewModel tem `Factory` com o `AppContainer`. `Flow` usa `catch` + `Log.e("Goianinho", ...)`. Nenhum log leva texto do usuário ou dado de saúde (RNF-08).
- Texto de erro vem só de `mensagemDeErro(e)` ou de uma constante de `ui/comum/Mensagens.kt`.
- Depois de cada tarefa: `./gradlew testDebugUnitTest` e `./gradlew assembleDebug` verdes.
- `MEDICO_TESTE_ID` continua em `data/Constantes.kt` e no `AuthRepository.criarConta`.

## Review Focus

1. **Paciente com `medicoId` vazio ou com o valor de exemplo `COLOQUE_AQUI...`** abre a Agenda. Com o valor vazio, espera-se `ERRO_SEM_MEDICO`. Com o valor de exemplo, espera-se uma grade vazia, sem crash. A Task 5 testa o caso vazio em `avaliarPerfilPaciente`.
2. **Uma lista falha e as outras não.** No Início ou na Agenda do médico, o painel continua com as outras listas e mostra um aviso **com "Tentar de novo"**. Não pode virar tela de erro inteira nem dado falso, e o aviso não pode ficar sem saída: a lista que falhou termina o fluxo dela, então o botão é o único jeito de recuperar. A Task 4 (`comoCarga` não termina o fluxo de fora) e a Task 9 (`avisoDasListas`) testam a parte pura; o botão e o retry (Tasks 8 e 9) são conferidos na revisão do código.
3. **"Tentar de novo" repetido várias vezes** precisa reiniciar o fluxo, sem acumular listeners nem jobs. Os retries usam `MutableStateFlow` + `flatMapLatest`. O Documentos e a Revisão cancelam o `jobLista` antes. Isso é conferido na revisão do código, porque não há como testar sem Firestore.
4. **Nome do médico com só o título, em caixa mista ou com espaços** (`" dra "`, `"DR."`). Espera-se `"Doutor(a)"` e nunca `"Dr. Dr"`. A Task 2 testa.
5. **O documento fica na fila e o usuário toca de novo.** Não pode subir um segundo documento por causa de uma mensagem de erro que pediu para repetir. A Task 3 testa `classificarFalha` (agora em `ui/comum`), e a mensagem vira o aviso de "na fila".

---

## Fase 1 — Bloqueadores

### Task 1: Constantes de erro compartilhadas (PC-02)

**Files:**
- Modify: `app/src/main/java/com/goianinho/medicina/ui/comum/Mensagens.kt`
- Modify (trocar o texto solto pela constante): `ui/chat/ChatViewModel.kt` (apagar o `ERRO_SEM_MEDICO` local), `ui/home/HomeViewModel.kt`, `ui/home/HomePacienteScreen.kt:187`, `ui/documentos/DocumentosViewModel.kt`, `ui/documentos/RevisaoViewModel.kt`
- Test: `app/src/test/java/com/goianinho/medicina/ui/comum/MensagensTest.kt`

**Interfaces:**
- Produces: `const val ERRO_SESSAO_EXPIRADA`, `ERRO_SEM_MEDICO` e `ERRO_PERFIL_INVALIDO` em `com.goianinho.medicina.ui.comum`

- [ ] **Step 1: Teste**
```kotlin
@Test fun constantesDeErro() {
    assertEquals("Sessão expirada. Entre novamente.", ERRO_SESSAO_EXPIRADA)
    assertEquals("Você ainda não tem um médico vinculado. Peça para a clínica vincular sua conta.", ERRO_SEM_MEDICO)
    assertEquals("Perfil de usuário inválido.", ERRO_PERFIL_INVALIDO)
}
```
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests '*MensagensTest*'` → FAIL (não compila)
- [ ] **Step 3:** Criar as 3 constantes e trocar todos os usos. Conferir com `grep -rn '"Sessão expirada\|"Perfil de usuário inválido\|"Você ainda não tem um médico' app/src/main`: só pode aparecer em `Mensagens.kt`.
- [ ] **Step 4:** Testes e `assembleDebug` → PASS
- [ ] **Step 5:** Commit `fix(comum): textos de erro de sessao, perfil e medico em Mensagens.kt (PC-02)`

### Task 2: Regra única do "Dr." (PH-02)

**Files:**
- Modify: `ui/comum/NomeDoMedico.kt`
- Create: `app/src/test/java/com/goianinho/medicina/ui/comum/NomeDoMedicoTest.kt`

**Interfaces:**
- Produces: `fun nomeDoMedico(nome: String): String`, com a assinatura de hoje e a regra do `nomeDoMedicoChat`

- [ ] **Step 1: Teste.** São os mesmos casos de `ChatRegrasTest.kt:63-74`, chamando `nomeDoMedico`:
```kotlin
@Test fun semTitulo() = assertEquals("Dr. Fulano", nomeDoMedico("Fulano"))
@Test fun comDr() = assertEquals("Dr. Fulano", nomeDoMedico(" Dr. Fulano "))
@Test fun comDra() = assertEquals("Dra. Ana", nomeDoMedico("Dra. Ana"))
@Test fun minusculo() = assertEquals("dra. ana", nomeDoMedico(" dra. ana "))
@Test fun drSemPonto() = assertEquals("Dr Fulano", nomeDoMedico("Dr Fulano"))
@Test fun maiusculo() = assertEquals("DR. X", nomeDoMedico("DR. X"))
@Test fun vazioEEspacos() = assertEquals(listOf("Doutor(a)", "Doutor(a)"), listOf("", "   ").map(::nomeDoMedico))
@Test fun soTitulo() = assertEquals(List(6) { "Doutor(a)" },
    listOf("Dr.", "Dra.", "Dr", "dra", " DR. ", " dra ").map(::nomeDoMedico))
```
- [ ] **Step 2:** Rodar → FAIL em `soTitulo`
- [ ] **Step 3:** Tratar o título sozinho como vazio (comparar `trim()` com `dr`, `dr.`, `dra`, `dra.`, sem diferenciar maiúscula de minúscula)
- [ ] **Step 4:** Rodar → PASS
- [ ] **Step 5:** Commit `fix(comum): nomeDoMedico trata titulo sozinho como vazio (PH-02)`

### Task 3: Documento na fila sem internet (PD-01)

**Files:**
- Create: `app/src/main/java/com/goianinho/medicina/data/repository/ResultadoComTimeout.kt` (mover `TIMEOUT_GRAVAR_MS` e `resultadoComTimeout` de `ChatRepository.kt`, sem mudar o comportamento; o import de `ChatRegrasTest` continua o mesmo, porque o pacote não muda)
- Create: `app/src/main/java/com/goianinho/medicina/ui/comum/FalhaEnvio.kt` (mover `enum class FalhaEnvio` e `fun classificarFalha` de `ui/chat/ChatRegras.kt`, sem mudar o comportamento)
- Modify: `data/repository/ChatRepository.kt`, `data/repository/DocumentoRepository.kt` (`registrar`), `ui/chat/ChatRegras.kt`, `ui/chat/ChatViewModel.kt` (import de `ui.comum.classificarFalha`/`FalhaEnvio`), `ui/documentos/DocumentosViewModel.kt` (`gravar`), `ui/comum/Mensagens.kt`
- Test: `app/src/test/java/com/goianinho/medicina/ui/comum/FalhaEnvioTest.kt` (os testes `timeout_ficaNaFila` e `permissaoNegada_recusada` saem do `ChatRegrasTest` e vêm para cá), `ui/comum/MensagensTest.kt`

**Interfaces:**
- Produces: `internal suspend fun <T> resultadoComTimeout(ms: Long = TIMEOUT_GRAVAR_MS, bloco: suspend () -> T): Result<T>` (a assinatura atual); `enum class FalhaEnvio { NA_FILA, RECUSADA }` e `fun classificarFalha(e: Throwable): FalhaEnvio` em `com.goianinho.medicina.ui.comum` (as de hoje, só mudam de pacote); `const val AVISO_DOCUMENTO_NA_FILA = "Sem conexão. Seu documento será enviado quando a internet voltar."`
- **Não criar** uma segunda regra (como `ehNaFila`): o Documentos usa o mesmo `classificarFalha` do Chat.

- [ ] **Step 1: Teste**
```kotlin
// FalhaEnvioTest.kt (package ui.comum)
@Test fun timeout_ficaNaFila() = assertEquals(
    FalhaEnvio.NA_FILA,
    classificarFalha(runBlocking { resultadoComTimeout(ms = 10) { delay(100) } }.exceptionOrNull()!!)
)
@Test fun permissaoNegada_recusada() = assertEquals(
    FalhaEnvio.RECUSADA,
    classificarFalha(FirebaseFirestoreException("x", FirebaseFirestoreException.Code.PERMISSION_DENIED))
)
// MensagensTest.kt
@Test fun avisoDocumentoNaFila() = assertEquals(
    "Sem conexão. Seu documento será enviado quando a internet voltar.", AVISO_DOCUMENTO_NA_FILA)
```
- [ ] **Step 2:** Rodar → FAIL (não compila: `classificarFalha` ainda está em `ui.chat`)
- [ ] **Step 3:**
  - Mover `resultadoComTimeout`/`TIMEOUT_GRAVAR_MS` para `ResultadoComTimeout.kt` e `FalhaEnvio`/`classificarFalha` para `ui/comum/FalhaEnvio.kt`. Ajustar os imports do `ChatViewModel` e apagar os 2 testes movidos do `ChatRegrasTest`.
  - Fazer `registrar` usar `resultadoComTimeout(10_000) { col.add(...).await() }.map { }` (isso também tira o `runCatching` do `registrar`, que é parte do PD-06: anotar para o texto do PR).
  - No `gravar`, falha com `classificarFalha(e) == FalhaEnvio.NA_FILA` vira `copy(salvando = false, mensagem = AVISO_DOCUMENTO_NA_FILA)` (com `Log.e` sem dado do usuário), e qualquer outra falha continua como `erro = mensagemDeErro(e)`.
- [ ] **Step 4:** Testes (inclusive `ChatRegrasTest` e `ChatRepositoryTest`) → PASS. `grep -rn "fun classificarFalha\|ehNaFila" app/src/main` mostra só `ui/comum/FalhaEnvio.kt`.
- [ ] **Step 5:** Commit `fix(documentos): sem internet o documento fica na fila e nao pede para repetir (PD-01)`

### Task 4: `Carga` compartilhada e "Tentar de novo" do médico na Agenda (PA-05)

**Files:**
- Create: `app/src/main/java/com/goianinho/medicina/ui/comum/Carga.kt`
- Modify: `ui/agenda/AgendaViewModel.kt` (`consultasHojeFlow`, `uiStateMedico`)
- Test: `app/src/test/java/com/goianinho/medicina/ui/comum/CargaTest.kt`

**Interfaces:**
- Produces:
```kotlin
sealed interface Carga<out T> {
    data object Carregando : Carga<Nothing>
    data class Erro(val mensagem: String) : Carga<Nothing>
    data class Pronto<T>(val valor: T) : Carga<T>
}
fun <T> Flow<T>.comoCarga(oQueFalhou: String): Flow<Carga<T>>   // onStart Carregando · map Pronto · catch { Log.e("Goianinho", "$oQueFalhou falhou", e); emit(Erro(mensagemDeErro(e))) }
```
- [ ] **Step 1: Teste**
```kotlin
@Test fun sucesso() = runBlocking {
    assertEquals(listOf(Carga.Carregando, Carga.Pronto(1)), flowOf(1).comoCarga("x").toList())
}
@Test fun falha_viraErroENaoLanca() = runBlocking {
    val r = flow<Int> { throw IllegalStateException() }.comoCarga("x").toList()
    assertEquals(listOf(Carga.Carregando, Carga.Erro("Algo deu errado. Tente de novo.")), r)
}
```
- [ ] **Step 2:** Rodar → FAIL
- [ ] **Step 3:** Criar `Carga.kt`. `consultasHojeFlow` passa a ser `Flow<Carga<List<Consulta>>>`, com `.comoCarga("ouvirConsultasDoDia")` **dentro** do `flatMapLatest`. No `combine` do `uiStateMedico`: `Carregando` → `AgendaMedicoUiState.Carregando`, `Erro` → `AgendaMedicoUiState.Erro(msg)`, `Pronto` → `Sucesso`. O `.catch` final fica.
- [ ] **Step 4:** Testes e build → PASS
- [ ] **Step 5:** Commit `fix(agenda): tentar de novo do medico reinicia a lista do dia (PA-05)`

### Task 5: Agenda com os IDs do usuário logado (PA-01, PA-02)

**Files:**
- Modify: `ui/agenda/AgendaViewModel.kt` (construtor, Factory, `horariosFlow`, `proximaConsultaFlow`, `consultasHojeFlow`, `pendentesFlow`, `confirmarReserva`, `uiStatePaciente`; apagar `PACIENTE_ID` e o import de `MEDICO_TESTE_ID`)
- Modify: `ui/agenda/AgendaPacienteScreen.kt:63` (o `TelaErro` passa a chamar `viewModel::tentarDeNovoPerfil`)
- Create: `app/src/main/java/com/goianinho/medicina/ui/agenda/AgendaRegras.kt`
- Test: `app/src/test/java/com/goianinho/medicina/ui/agenda/AgendaRegrasTest.kt`

**Interfaces:**
- Consumes: `AuthRepository.usuarioLogadoUid: String?`, `suspend AuthRepository.buscarUsuario(uid): Result<Usuario>`, `ERRO_*` (Task 1)
- Produces:
```kotlin
class AgendaViewModel(repo: AgendaRepository, documentoRepo: DocumentoRepository, auth: AuthRepository)
internal sealed interface PerfilAgenda {
    data class Pronto(val pacienteId: String, val medicoId: String) : PerfilAgenda
    data class Erro(val mensagem: String) : PerfilAgenda
}
internal fun avaliarPerfilPaciente(uid: String?, usuario: Result<Usuario>?): PerfilAgenda   // usuario == null quando uid é nulo
// método da AgendaViewModel (não extensão): mexe no retryPerfil, que é privado
fun tentarDeNovoPerfil()
```
- [ ] **Step 1: Teste**
```kotlin
@Test fun semSessao() = assertEquals(PerfilAgenda.Erro(ERRO_SESSAO_EXPIRADA), avaliarPerfilPaciente(null, null))
@Test fun semMedico() = assertEquals(PerfilAgenda.Erro(ERRO_SEM_MEDICO),
    avaliarPerfilPaciente("p1", Result.success(Usuario(uid = "p1", perfil = "paciente", medicoId = " "))))
@Test fun falhaNoPerfil() = assertEquals(PerfilAgenda.Erro("Algo deu errado. Tente de novo."),
    avaliarPerfilPaciente("p1", Result.failure(IllegalStateException())))
@Test fun ok() = assertEquals(PerfilAgenda.Pronto("p1", "m1"),
    avaliarPerfilPaciente("p1", Result.success(Usuario(uid = "p1", perfil = "paciente", medicoId = "m1"))))
```
- [ ] **Step 2:** Rodar → FAIL
- [ ] **Step 3 (PA-01, todo o lado do paciente: `uid` logado + `medicoId` do perfil):**
  - Criar `perfilPacienteFlow`: `retryPerfil.flatMapLatest { flow { emit(avaliarPerfilPaciente(uid, uid?.let { auth.buscarUsuario(it) })) } }`, com `Log.e` na falha.
  - `horariosFlow` (com o `medicoId` do `Pronto`, no lugar de `MEDICO_TESTE_ID`) e `proximaConsultaFlow` (com o `pacienteId` do `Pronto`) passam a depender dele: a lista só é ouvida com `Pronto`.
  - `uiStatePaciente`: `Erro` do perfil → `AgendaPacienteUiState.Erro` (emitido como valor, não pelo `.catch` final, para o retry funcionar); enquanto o perfil não chegou → `Carregando`.
  - `confirmarReserva` usa `pacienteId` e `medicoId` do `Pronto`.
  - `tentarDeNovoPerfil()` incrementa `retryPerfil`. `AgendaPacienteScreen.kt:63` passa a chamar `viewModel::tentarDeNovoPerfil`.
  - Apagar `PACIENTE_ID`.
  - A Factory passa `app.container.authRepository`.
  - Rodar os testes e o build. Commit `fix(agenda): paciente usa o proprio uid e o medico do perfil (PA-01)`.
- [ ] **Step 4 (PA-02, lado do médico):** No médico, `consultasHojeFlow` e `pendentesFlow` passam a usar `auth.usuarioLogadoUid.orEmpty()`. Com o uid nulo, `uiStateMedico` vira `Erro(ERRO_SESSAO_EXPIRADA)`. Apagar o import de `MEDICO_TESTE_ID` e conferir que não sobra nenhum `MEDICO_TESTE_ID` em `ui/agenda`. Testes e build → PASS. Commit `fix(agenda): medico ve a propria agenda (PA-02)`.

### Task 6: Agenda sem textos provisórios (PA-04)

**Files:**
- Modify: `ui/agenda/AgendaViewModel.kt` (`medicoNome`, `pacienteNome`, `briefing`, `dicaEngajamento`; apagar `nomeDoMedicoExibicao`), `ui/agenda/AgendaPacienteScreen.kt:228`, `ui/agenda/AgendaRegras.kt`
- Test: `AgendaRegrasTest.kt`

**Interfaces:**
- Consumes: `nomeDoMedico` (Task 2), `PerfilAgenda.Pronto.medicoId` (Task 5)
- Produces: `internal fun briefingDaConsulta(resumoPendente: Boolean?): String`; `internal const val DICA_ENGAJAMENTO`

- [ ] **Step 1: Teste**
```kotlin
@Test fun briefing() = assertEquals(
    listOf("Resumo do paciente aguardando sua revisão.", "Nenhum resumo pendente para esta consulta.", "Status do resumo indisponível."),
    listOf(true, false, null).map(::briefingDaConsulta))
@Test fun dica() = assertEquals("Confira o resumo e os documentos do paciente antes da consulta.", DICA_ENGAJAMENTO)
```
- [ ] **Step 2:** Rodar → FAIL
- [ ] **Step 3:**
  - **Nome do médico:** `nomeMedicoFlow` vem de `buscarUsuario(medicoId)` e emite o nome cru (`""` se falhar, com `Log.e`). O `Sucesso` traz `medicoNome = nomeDoMedico(nome)` (com `""`, sai `"Doutor(a)"`). A tela mostra `medicoNome` direto.
  - **Nomes dos pacientes:** `nomesPacientes: MutableStateFlow<Map<String,String>>` + `nomesEmBusca`, no molde de `RevisaoViewModel.buscarNomePaciente`. Ele é chamado para cada consulta recebida, entra no `combine` do `uiStateMedico`, e `pacienteNome = nomes[id] ?: "Paciente"`.
  - **Textos:** `briefing = briefingDaConsulta(...)`, `dicaEngajamento = DICA_ENGAJAMENTO`. Apagar `nomeDoMedicoExibicao`.
- [ ] **Step 4:** `grep -rn '\[NOME\|\[PACIENTE\|\[MOTIVO\|texto fixo nesta fase\|nomeDoMedicoExibicao' app/src/main` vazio. Testes e build → PASS.
- [ ] **Step 5:** Commit `fix(agenda): nomes reais e textos fixos sem colchetes (PA-04)`

## Fase 2 — Início em Flow e fim das pontes

### Task 7: Agenda usa o `Flow` do Documentos (PA-03)

**Files:** Modify: `ui/agenda/AgendaViewModel.kt` (trocar `ouvirPendentesComoFlow(...)` por `documentoRepo.ouvirPendentes(medicoId)` e apagar o adaptador e os imports que sobrarem)

- [ ] **Step 1:** Fazer a troca. Testes e build → PASS
- [ ] **Step 2:** Commit `fix(agenda): pendentes pelo Flow do DocumentoRepository (PA-03)`

### Task 8: Pendentes indisponíveis em vez de "sem pendência" (PA-07)

**Files:** Modify: `ui/agenda/AgendaViewModel.kt` (`pendentesFlow`, `ConsultaProximaUi`, `ConsultaAtualUi`, `AgendaMedicoUiState.Sucesso`), `ui/agenda/AgendaMedicoScreen.kt:208`, `ui/agenda/AgendaRegras.kt` · Test: `AgendaRegrasTest.kt`

**Interfaces:**
- Produces: `internal fun statusDoResumo(pacienteId: String, comPendencia: Set<String>?): Boolean?`; `resumoPendente: Boolean?` nas duas classes de UI; `AgendaMedicoUiState.Sucesso.aviso: String?`

- [ ] **Step 1: Teste**
```kotlin
@Test fun statusResumo() = assertEquals(listOf(true, false, null),
    listOf(setOf("p1"), setOf("p2"), null).map { statusDoResumo("p1", it) })
```
- [ ] **Step 2:** Rodar → FAIL
- [ ] **Step 3:**
  - `pendentesFlow` passa a ser `retryMedico.flatMapLatest { documentoRepo.ouvirPendentes(uid).map { ... }.comoCarga("ouvirPendentes") }`. **Ele precisa ficar sob o `retryMedico`**: o `comoCarga` termina o fluxo da fila quando ela falha, e sem o retry o médico ficaria com "–" para sempre.
  - `Pronto` → o conjunto; `Erro` → `null` + `aviso = mensagem`; `Carregando` → `null`, sem aviso.
  - A tela mostra `"–"` no selo quando o valor é `null`. O `aviso` aparece acima da lista com `AvisoErro` de `ui/comum` (sem `onSumir`, fixo) e, logo abaixo, `TextButton("Tentar de novo")` chamando `viewModel::recarregarMedico` (o mesmo molde do Início hoje).
- [ ] **Step 4:** Testes e build → PASS
- [ ] **Step 5:** Commit `fix(agenda): status do resumo indisponivel quando a fila falha (PA-07)`

### Task 9: Início com `combine` e erro de perfil em tela própria (PH-01, PH-03)

**Files:**
- Modify (reescrever): `ui/home/HomeViewModel.kt`
- Modify: `ui/home/HomePacienteScreen.kt`, `ui/home/HomeMedicoScreen.kt`
- Create: `app/src/main/java/com/goianinho/medicina/ui/home/HomeRegras.kt`
- Create: `app/src/main/java/com/goianinho/medicina/ui/comum/Ticker.kt` (mover `tickerDeUmMinuto()` do `AgendaViewModel`, que passa a importar daqui; a cópia privada do `AgendaRepository` sai na Task 10)
- Test: `app/src/test/java/com/goianinho/medicina/ui/home/HomeRegrasTest.kt`

**Interfaces:**
- Consumes: `Carga`/`comoCarga` (Task 4), `ERRO_*` (Task 1), `agendaRepo.ouvirProximaConsulta(uid): Flow<List<Consulta>>`, `agendaRepo.ouvirConsultasDoDia(medicoId, inicio, fim): Flow<List<Consulta>>`, `documentoRepo.ouvirDoPaciente(uid, limite)` / `ouvirPendentes(uid)`: `Flow<List<Documento>>`
- Produces: o `sealed interface HomeUiState` do spec §5 Fase 2.2 (`Carregando`, `Erro(mensagem)`, `Paciente(...)`, `Medico(...)`, com os campos exatamente como no spec), e também:
```kotlin
val uiState: StateFlow<HomeUiState>; fun recarregar(); fun sair()
internal fun avisoDasListas(vararg cargas: Carga<*>): String?        // 1ª mensagem de Erro, ou null
internal fun algumaCarregando(vararg cargas: Carga<*>): Boolean
internal fun dataDeHoje(hoje: LocalDate = LocalDate.now()): String   // "Quinta, 23/10" (move do ViewModel)
internal fun consultaDoDia(consultas: List<Consulta>, agora: Date): Pair<Consulta?, String>  // ignora "cancelada"; rótulo "AGORA"/"PRÓXIMA"
```
- [ ] **Step 1: Teste**
```kotlin
@Test fun aviso_primeiroErro() = assertEquals("b",
    avisoDasListas(Carga.Pronto(1), Carga.Erro("b"), Carga.Erro("c")))
@Test fun aviso_semErro() = assertNull(avisoDasListas(Carga.Pronto(1), Carga.Carregando))
@Test fun carregando() = assertTrue(algumaCarregando(Carga.Pronto(1), Carga.Carregando))
@Test fun data() = assertEquals("Quinta, 23/10", dataDeHoje(LocalDate.of(2025, 10, 23)))
private val agora = Date(1_800_000_000_000)
private fun emMinutos(min: Long) = Timestamp(Date(agora.time + min * 60_000))

@Test fun consultaDoDia_ignoraCancelada() {
    val cancelada = Consulta(id = "c", status = "cancelada", dataHora = emMinutos(10))
    val agendada = Consulta(id = "a", dataHora = emMinutos(120))
    assertEquals("a" to "PRÓXIMA", consultaDoDia(listOf(cancelada, agendada), agora).let { it.first?.id to it.second })
}
@Test fun consultaDoDia_jaComecou_ehAgora() {
    val emAndamento = Consulta(id = "x", dataHora = emMinutos(-10))
    assertEquals("x" to "AGORA", consultaDoDia(listOf(emAndamento), agora).let { it.first?.id to it.second })
}
@Test fun consultaDoDia_vazia() = assertEquals(null to "PRÓXIMA", consultaDoDia(emptyList(), agora))
```
- [ ] **Step 2:** Rodar → FAIL
- [ ] **Step 3 (PH-01, ViewModel):**
  - `recarregar = MutableStateFlow(0)`, e `uiState = recarregar.flatMapLatest { ... }.stateIn(viewModelScope, WhileSubscribed(5_000), Carregando)`.
  - Uid nulo → `Erro(ERRO_SESSAO_EXPIRADA)`. Falha do perfil → `Log.e` + `Erro(mensagemDeErro)`. Perfil diferente de `"paciente"`/`"medico"` → `Erro(ERRO_PERFIL_INVALIDO)`.
  - **Paciente:** `combine` de:
    - `documentos.comoCarga`, com limite 5 como hoje;
    - `combine(ouvirProximaConsulta(uid), ticker) { consultaDoMomento(it) }.comoCarga`;
    - `chaveDoDia`;
    - nome do médico (`buscarUsuario(medicoId)`, `""` se falhar).
  - **Médico:** `combine` de:
    - `pendentes.comoCarga`;
    - `chaveDoDia.flatMapLatest { ouvirConsultasDoDia(uid, início, fim).comoCarga }`;
    - `ticker`;
    - `nomesPacientes` (cache em `StateFlow`, como na Task 6).
  - Regras comuns aos dois perfis:
    - enquanto `algumaCarregando` → `Carregando`;
    - lista em `Erro` → vazia + `aviso = avisoDasListas(...)`;
    - `ticker` = `tickerDeUmMinuto()` de `ui/comum/Ticker.kt`, e `chaveDoDia` = data do ticker com `distinctUntilChanged`.
  - Apagar `ListenerRegistration`, `onCleared`, `fontesQueChegaram`, `mostrarErro`, `relogio` e `pararTudo`. `sair()` chama `auth.sair()`.
- [ ] **Step 4 (PH-01, telas):** Cada tela faz `when (val s = state)`:
  - `Carregando` → o loader de hoje;
  - `Erro` → `TelaErro(s.mensagem, onTentarDeNovo = viewModel::recarregar)` no lugar do painel (PH-03), com o botão Sair ainda acessível;
  - o tipo do próprio perfil → o painel de hoje lendo de `s`, com `aviso` no lugar de `bloqueio`. **O `TextButton("Tentar de novo")` que hoje acompanha o `bloqueio` continua ao lado do `aviso`** e chama `viewModel::recarregar`: a lista que falhou terminou o fluxo dela, e sem o botão não há como recuperar (volta do H-03);
  - o tipo do outro perfil → `Carregando`.

  O visual do painel não muda. Testes e build → PASS. Commit `fix(home): Inicio com combine de Flow e UiState selado (PH-01)`.
- [ ] **Step 5 (PH-03):** Se a separação entre erro de perfil (`TelaErro`) e erro de lista (`aviso`) já entrou no Step 4, fazer um commit só com a marcação do PH-03 e o comentário no código que explica a separação: `fix(home): erro do perfil vira tela de erro, falha de lista vira aviso (PH-03)`.

### Task 10: Apagar as pontes de callback

**Files:** Modify: `data/repository/AgendaRepository.kt` (apagar as 2 funções com `onErro`/`onMudou`, `tickerDeUmMinuto` e os imports `ListenerRegistration`, `CoroutineScope`, `consultaDoMomento`, `mensagemDeErro` etc.), `data/repository/DocumentoRepository.kt` (apagar as 2 funções-ponte e os imports)

- [ ] **Step 1:** `grep -rn "onMudou\|ListenerRegistration" app/src/main` mostra só `ListenerRegistration` dentro dos `callbackFlow`, ou nada
- [ ] **Step 2:** Testes e build → PASS. Marcar "Depois do PH-01: apagar as funções antigas" em `Pendencias-v1.6.md`.
- [ ] **Step 3:** Commit `refactor(data): apaga funcoes-ponte de callback de Agenda e Documentos`

## Fase 3 — Ajustes 🟡

### Task 11: Repositórios — `db` obrigatório e cancelamento preservado (PA-06, PD-02, PA-08, PD-06)

**Files:** Modify: `data/repository/AgendaRepository.kt`, `data/repository/DocumentoRepository.kt` · Test: `app/src/test/java/com/goianinho/medicina/data/ChatRepositoryTest.kt` (já cobre o `resultadoComTimeout`, inclusive o cancelamento relançado em `cancelamentoDeVerdade_eRelancado`; não precisa de teste novo)

- [ ] **Step 1 (PA-06):** `class AgendaRepository(private val db: FirebaseFirestore)`, sem o comentário do valor padrão. Build. Commit `fix(agenda): AgendaRepository sem getInstance padrao (PA-06)`.
- [ ] **Step 2 (PD-02):** O mesmo no `DocumentoRepository`. Commit `fix(documentos): DocumentoRepository sem getInstance padrao (PD-02)`.
- [ ] **Step 3 (PA-08):** `reservar` = `resultadoComTimeout(10_000) { ...transação... }`. A `HorarioOcupadoException` continua saindo como `Result.failure`. Testes e build. Commit `fix(agenda): reservar nao engole o cancelamento (PA-08)`.
- [ ] **Step 4 (PD-06):** `decidir` = `resultadoComTimeout(10_000) { ... }.map { }`. O `registrar` já foi trocado na Task 3 (registrar isso no texto do PR). Commit `fix(documentos): decidir nao engole o cancelamento (PD-06)`.

### Task 12: Documentos e Revisão — retry do fluxo inteiro e "Dr." (PD-03, PD-04)

**Files:** Modify: `ui/documentos/DocumentosViewModel.kt`, `RevisaoViewModel.kt`, `DocumentosScreen.kt:121, 271`, `RevisaoScreen.kt:92`

**Interfaces:**
- Produces: `podeTentarDeNovo: Boolean` em `DocumentosUiState` e `RevisaoUiState`, que substitui o `erroNaLista` (o campo `erroNaLista` é apagado)

- [ ] **Step 1 (PD-03):**
  - Extrair `private fun iniciar()`, que faz sessão → perfil → checagens → lista e cancela o `jobLista` anterior. `init` e `tentarDeNovo()` chamam só `iniciar()`.
  - `podeTentarDeNovo = true` quando o perfil ou a lista falham. É `false` para `ERRO_SESSAO_EXPIRADA`, `ERRO_SEM_MEDICO` e `"Esta tela é só para médicos."`.
  - O paciente sem médico continua carregando a lista.
  - As telas mostram o botão quando `podeTentarDeNovo`.
  - Testes e build. Commit `fix(documentos): tentar de novo repete perfil, checagens e lista (PD-03)`.
- [ ] **Step 2 (PD-04):** `"Aguardando revisão do ${nomeDoMedico(nomeMedico)}"`. Commit `fix(documentos): aguardando revisao usa nomeDoMedico (PD-04)`.

### Task 13: Login (PL-01, PL-02)

**Files:** Modify: `ui/login/LoginViewModel.kt:116` · Rename: `ui/login/ContaRecemcriada.kt` → `ContaRecemCriada.kt`

- [ ] **Step 1 (PL-01):** No `onSuccess` do `entrar()`, `carregando` continua `true`, e a navegação acontece com `carregando` ainda `true`. Depois que o usuário sai e volta ao Login, a tela tem que aparecer habilitada. Conferir se o `continuarSemSessao`/`verificarSessao` ou a nova instância da ViewModel zera isso. Se não zerar, chamar `carregando = false` em `avisoMostrado()` **depois** da navegação, a partir da `LoginScreen`. Build. Commit `fix(login): botoes travados ate navegar depois do login (PL-01)`.
- [ ] **Step 2 (PL-02):** `git mv` do arquivo. Build. Commit `fix(login): nome do arquivo ContaRecemCriada (PL-02)`. O `savedStateHandle` fica de fora (vai como nota no PR).

### Task 14: Chat (PC-01, PC-05) e docs (PC-03, PC-04)

**Files:** Modify: `ui/chat/ChatRegras.kt` (apagar `nomeDoMedicoChat`), `data/repository/RespostasSimuladas.kt:3,162`, `ui/chat/ChatPacienteScreen.kt:56,88`, `ui/chat/ChatMedicoScreen.kt:60,92`, `app/src/test/.../ui/chat/ChatRegrasTest.kt` (apagar os testes `nome_*`), `ui/chat/doc.md`, `ui/{agenda,chat,documentos,home,login}/doc.md`

- [ ] **Step 1 (PC-01):** Trocar todos os `nomeDoMedicoChat` por `nomeDoMedico` e apagar o helper e os testes dele. `grep -rn "nomeDoMedicoChat\|import com.goianinho.medicina.ui.chat" app/src/main/java/com/goianinho/medicina/data` vazio. Testes e build. Marcar também o **PG-01**. Commit `fix(chat): usa a regra unica nomeDoMedico de ui/comum (PC-01)`.
- [ ] **Step 2 (PC-05):** A boas-vindas do paciente termina em "…levar tudo pronto para a consulta". Commit `fix(chat): boas-vindas sem pronome do medico (PC-05)`.
- [ ] **Step 3 (PC-03):**
  - No `ui/chat/doc.md`, corrigir as 3 divergências listadas no PC-03, a linha 335 (`nomeDoMedicoChat` → `nomeDoMedico`) e as referências a `classificarFalha` (agora em `ui/comum`, Task 3).
  - O parágrafo "Estado da base (decisão B)" (linha 123) é o mesmo nos **5** `doc.md` (`agenda`, `chat`, `documentos`, `home`, `login`) e ainda diz que o `AppContainer` cria `MensagemRepository()`, `DocumentoRepository()` e `AgendaRepository()` sem argumentos. Corrigir nos cinco: hoje todos recebem `db` e são criados pelo `AppContainer`.
  - `grep -rn "MensagemRepository\|nomeDoMedicoChat" app/src/main/java/com/goianinho/medicina/ui/*/doc.md` vazio.
  - Commit `docs(chat): doc.md alinhado ao codigo (PC-03)`.
- [ ] **Step 4 (PC-04):** Nos 5 `doc.md`, o grep do teste rápido passa a ser `grep -rn "Firebase\.\|FirebaseFirestore.getInstance\|FirebaseAuth.getInstance"`. Commit `docs: grep do teste rapido nao pega Calendar.getInstance (PC-04)`.

## Fase 4 — Testes das regras puras

### Task 15: PG-02

**Files:**
- Modify: `ui/agenda/AgendaRegras.kt` (mover para cá, como `internal`, `horarioUiValido`, `horarioAindaValeAPena`, `proximosDias`, `intervaloDoDia` e `rotuloDeConsultas`. Para testar o "hoje", adicionar o parâmetro `agora: Date = Date()` a `horarioAindaValeAPena` e `proximosDias`)
- Create: `ui/login/LoginRegras.kt` com `internal fun erroSenha(senha: String): String?` (`"A senha precisa ter pelo menos 6 caracteres."` se `length < 6`) e `internal fun erroNome(nome: String): String?` (`"Digite seu nome."` se estiver em branco). `LoginViewModel` e `CadastroViewModel` passam a usar as duas.
- Create: `ui/documentos/DocumentosRegras.kt` com `internal fun escalaDaFoto(largura: Int, altura: Int): Float` (`minOf(1f, 1280f / maxOf(largura, altura))`) e `internal fun cabeNoLimite(tamanhoEmBytes: Int): Boolean` (`<= 700_000`), com as constantes `LADO_MAX` e `LIMITE_BYTES` vindas de `Foto.kt`. O `fotoParaBase64` passa a chamar as duas; o comportamento não muda.
- Test: `AgendaRegrasTest.kt`, `app/src/test/.../ui/login/LoginRegrasTest.kt`, `app/src/test/.../ui/documentos/DocumentosRegrasTest.kt` e `HomeRegrasTest.kt` (já criado na Task 9)

- [ ] **Step 1:** Testes:
  - **Agenda:**
    - `horarioUiValido` com `hora = "25:99"` devolve `null`;
    - `horarioUiValido` com `"2026-12-04"` e `"09:30"` monta o instante certo;
    - um horário de hoje que já passou é filtrado, e um de amanhã não;
    - `proximosDias(14, agora)` tem 14 itens, o primeiro é a data de `agora`, e o dia da semana aparece abreviado ("Sex" para 04/12/2026);
    - `intervaloDoDia("2026-12-04")` vai de 00:00 do dia 04 até 00:00 do dia 05;
    - `rotuloDeConsultas(1) == "1 consulta"` e `rotuloDeConsultas(3) == "3 consultas"`.
  - **Login:**
    - `erroSenha("12345")` dá a mensagem, e `erroSenha("123456")` dá `null`;
    - `erroNome("  ")` dá a mensagem, e `erroNome("Ana")` dá `null`.
  - **Documentos:**
    - `escalaDaFoto(2560, 1440) == 0.5f`, `escalaDaFoto(1440, 2560) == 0.5f` (o lado maior é que manda);
    - `escalaDaFoto(800, 600) == 1f` (foto pequena não é ampliada);
    - `cabeNoLimite(700_000)` é `true`, e `cabeNoLimite(700_001)` é `false`.
- [ ] **Step 2:** Rodar → FAIL. Mover e extrair. Rodar → PASS. Build.
- [ ] **Step 3:** Commits separados, todos com `(PG-02)`: `test(agenda): regras puras da Agenda`, `test(login): regras de nome e senha`, `test(documentos): regras de tamanho da foto`. Ficam fora só a compressão JPEG e o Base64 do `fotoParaBase64` (dependem do Android) e o e-mail (depende de `Patterns`); o motivo vai no PR. Marcar o PG-02.

## Fase 5 — Fechamento

### Task 16: Verificação final e texto do PR

- [ ] **Step 1:** `./gradlew testDebugUnitTest assembleDebug` → BUILD SUCCESSFUL
- [ ] **Step 2:** Rodar os greps do spec §6. Todos têm que voltar vazios, nas exceções indicadas: `MEDICO_TESTE_ID` só em `Constantes.kt` e `AuthRepository.kt`; `"Dr\. \$` só em `ui/comum/NomeDoMedico.kt`; `FirebaseFirestore.getInstance` só em `AppContainer.kt`.
- [ ] **Step 3:** Conferir no `Pendencias-v1.6.md` que todos os IDs de código estão `[x]`, menos PD-05 e PA-09/PH-04/PC-06/PC-07, que são notas de PR.
- [ ] **Step 4:** Entregar ao Dhyego (na conversa, sem commitar e sem abrir PR) o texto do PR com:
  - a tabela ID → commit (`git log --oneline feature/chat-ia..HEAD`);
  - as notas PA-09, PH-04, PC-06 e PC-07;
  - o PL-02 parcial;
  - o `registrar` do PD-06 que entrou no commit do PD-01;
  - o PG-02 sem a compressão/Base64 do `fotoParaBase64` e sem a validação de e-mail;
  - o PD-05 para depois;
  - o checklist do celular do spec §6, inclusive o pré-requisito do `MEDICO_TESTE_ID`.
