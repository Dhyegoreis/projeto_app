# Pendências da v1.6 — correção em fases

**Data:** 04/12/2026 · **Branch:** `fix/pendencias-v1.6`, criada a partir da `feature/chat-ia` (`9167b75`, que já tem o merge do Módulo 1)
**Fontes:** `docs/Pendencias-v1.6.md` (IDs PA/PH/PL/PD/PC/PG), os `doc.md` de cada módulo e `docs/Tarefas-Fase2-v1.6.pdf`.
**Autor da decisão:** Dhyego (líder). Este trabalho é do líder, então pode mexer em arquivos de todos os módulos e em `ui/comum/`.

## 1. Intenção e porquê

A revisão da v1.6 encontrou 26 pendências. As mais graves impedem a publicação do `firestore.rules`:
- a Agenda reserva com um paciente fixo, então **toda reserva dá `PERMISSION_DENIED`** depois que as regras entrarem;
- o Documentos **duplica o envio** quando falta internet;
- aparecem textos provisórios entre colchetes.

O objetivo é deixar a base pronta para publicar as regras e fechar as dívidas de código que a revisão apontou, em um PR só. Os itens seguem a ordem das dependências, e cada um ganha o seu próprio commit, para que o histórico possa ser rastreado por ID.

## 2. Metas, não-metas e anti-metas

**Metas**
- Resolver todas as pendências **de código** do `Pendencias-v1.6.md`, exceto o PD-05: PA-01 a PA-08, PH-01 a PH-03, PL-01, PL-02, PD-01 a PD-04, PD-06, PC-01 a PC-05, PG-01 e PG-02.
- Apagar as funções-ponte de callback de `AgendaRepository` e `DocumentoRepository`, porque depois do PH-01 e do PA-03 ninguém mais usa.
- Escrever no PR as notas que não mexem em código: PA-09, PH-04, PC-06 e PC-07.
- Marcar `[x]` no `Pendencias-v1.6.md` no mesmo commit que resolve cada item.

**Não-metas**
- **PD-05** (tirar a foto da lista e decodificar o Base64 fora da thread principal): muda a estrutura do Firestore e as regras, então fica para um spec próprio.
- Os passos do líder no console: índice `mensagens`, ajuste do `medicoId` dos pacientes, apagar a coleção `mensagens` e publicar o `firestore.rules`.
- O teste manual no celular, que o Dhyego faz depois, via Wi-Fi. **Não iniciar emulador.**
- Mudar o comportamento visível além do que cada pendência pede. Sem redesenho de telas.
- Novas dependências no Gradle (Robolectric, MockK etc.).

**Anti-metas** (falha mesmo que "funcione")
- Uma tela que mostra dado falso: "sem pendência" quando a busca falhou, lista vazia quando o perfil não carregou, nome errado.
- Ainda existir algum `"Dr. $nome"` escrito direto ou alguma das regras antigas do "Dr.".
- Documento duplicado ao tentar de novo sem internet.
- Um "Tentar de novo" que não faz nada.
- Um commit que junta dois IDs, ou um ID sem commit.
- Log com dado de saúde ou texto do usuário (RNF-08).

## 3. Restrições

- **Regras v1.6** (`firestore.rules`, ainda não publicadas): consulta com `pacienteId == uid` do paciente e `medicoId` do perfil dele. Documento com `pacienteId == uid` e `medicoId == meuPerfil().medicoId`. O código tem que obedecer a isso já.
- **Padrão da v1.6:**
  - repositório recebe `db` pelo construtor, sem `getInstance()`;
  - ViewModel com `Factory` que pega as dependências do `AppContainer`;
  - `Flow` com `catch` e `Log.e`;
  - `Result` nas escritas;
  - texto de erro via `mensagemDeErro` ou constante de `ui/comum/Mensagens.kt`.
- `MEDICO_TESTE_ID` continua existindo, porque o `AuthRepository.criarConta` usa (RN-12). Ele só sai da Agenda.
- **Testes:** só unitários, na JVM, com `./gradlew testDebugUnitTest`. O build é verificado com `./gradlew assembleDebug`. Não existe teste instrumentado e nenhum será criado.
- Commits no formato `fix(<modulo>): <o que> (PX-NN)`. Testes usam `test(<modulo>): ... (PG-02)`. Docs usam `docs(<modulo>): ... (PC-NN)`.

## 4. Abordagens consideradas

| | Abordagem | Troca | Decisão |
|---|---|---|---|
| **A** | Um spec, um plano e um PR, em fases que seguem as dependências (bloqueadores → Início → ajustes 🟡 → testes → notas do PR). | Uma revisão só e a ordem garantida. O custo é um PR grande, que os commits por ID tornam navegável. | ✅ **Escolhida** pelo Dhyego |
| B | Dois PRs: um só com os bloqueadores, outro com o resto. | Libera a publicação das regras mais cedo, mas pede duas revisões, e o segundo PR depende do primeiro estar mergeado. | Descartada |
| C | Um PR por módulo. | Cada PR fica fácil de revisar, mas o PG-01 toca 4 módulos e cria dependências cruzadas entre os PRs. | Descartada |

## 5. Desenho, por fase

### Fase 1 — Bloqueadores do `firestore.rules`

**1.1 PH-02 + PG-01 (base) — uma regra só para o "Dr."**
- `ui/comum/nomeDoMedico` passa a tratar o título sozinho (`"Dr"`, `"Dr."`, `"Dra"`, `"Dra."`, com qualquer caixa e espaços) como vazio, e devolve `"Doutor(a)"`. É a mesma regra do `nomeDoMedicoChat`.
- Os testes de `nomeDoMedicoChat` em `ChatRegrasTest` vão para um `NomeDoMedicoTest` em `ui/comum`.
- Dois commits: `fix(comum): ... (PH-02)` e, quando cada uso antigo for trocado, o commit do ID daquele uso (veja PA-04, PD-04 e PC-01). O PG-01 fica `[x]` quando o último uso antigo for apagado.

**1.2 PA-01 + PA-02 — a Agenda usa os IDs de verdade**
- A `AgendaViewModel` passa a receber `AuthRepository` (a Factory pega do `AppContainer`).
- **Médico:** `medicoId = auth.usuarioLogadoUid` em `consultasHojeFlow` e `pendentesFlow`.
- **Paciente:** `pacienteId = auth.usuarioLogadoUid`, e o `medicoId` vem de `buscarUsuario(uid)`, guardado em um `Flow` de perfil que um contador de retry pode reiniciar.
  - Enquanto o perfil carrega, `uiStatePaciente` fica em `Carregando`.
  - Se o perfil falhar, fica em `Erro(mensagemDeErro(e))`, com "Tentar de novo", que repete a busca do perfil.
  - Se o `medicoId` vier vazio, fica em `Erro(ERRO_SEM_MEDICO)` (constante do PC-02).
  - `uid` nulo vira `Erro(ERRO_SESSAO_EXPIRADA)`.
- A reserva usa `horario.medicoId = medicoId do perfil` e `pacienteId = uid`.
- `PACIENTE_ID` e o import de `MEDICO_TESTE_ID` saem do arquivo.
- Um commit para cada ID:
  - o **PA-01** cobre todo o lado do paciente: o `uid` logado, o `medicoId` vindo do perfil (horários, próxima consulta e reserva) e a saída de `PACIENTE_ID`. O `medicoId` do paciente fica no PA-01 porque o perfil é carregado uma vez só e alimenta tudo; separar deixaria um commit intermediário que reserva com o uid real e o médico de teste;
  - o **PA-02** cobre o lado do médico (`consultasHojeFlow` e `pendentesFlow` com o uid logado) e a saída do import de `MEDICO_TESTE_ID`.
- `tentarDeNovoPerfil()` é um método da `AgendaViewModel`, porque mexe no contador de retry privado.

**1.3 PA-04 — sem textos provisórios na Agenda**
- `medicoNome` do paciente: o nome do médico vem de `buscarUsuario(medicoId)` e é exibido com `nomeDoMedico`. Se a busca do nome falhar, mostra `"Doutor(a)"` e registra `Log.e`. A tela não fica em erro por causa disso.
- Nomes dos pacientes do médico: cache com guarda de "busca em andamento", no mesmo molde do `RevisaoViewModel.buscarNomePaciente`. O cache vira um `StateFlow<Map<String,String>>` que entra no `combine` do `uiStateMedico`. Enquanto o nome não chega, mostra `"Paciente"`.
- Briefing com texto fixo, sem colchetes: `"Resumo do paciente aguardando sua revisão."` quando `resumoPendente == true`, e `"Nenhum resumo pendente para esta consulta."` quando é `false`. Quando o status é desconhecido (PA-07), mostra `"Status do resumo indisponível."`.
- Apagar `nomeDoMedicoExibicao`. A `AgendaPacienteScreen` passa a chamar `nomeDoMedico`.
- `dicaEngajamento` deixa de ser `"Dica de engajamento (texto fixo nesta fase)"` e passa a ser `"Confira o resumo e os documentos do paciente antes da consulta."` (decidido pelo Dhyego em 04/12). O grep da §6 também procura `texto fixo nesta fase`.

**1.4 PA-05 — o "Tentar de novo" do médico funciona**
- `consultasHojeFlow` passa a emitir um resultado selado (`Carregando`/`Sucesso(lista)`/`Erro(msg)`). O `catch` e o `Log.e` ficam **dentro** do `flatMapLatest`, como em `horariosFlow`.
- O `combine` de fora não termina mais. `Erro` vira `AgendaMedicoUiState.Erro`, e `recarregarMedico()` reinicia só o fluxo interno.
- O `.catch` final pode ficar como rede de segurança.

**1.5 PD-01 — sem documento duplicado quando falta internet**
- Um helper único de timeout: `resultadoComTimeout(ms, bloco)` sai de `ChatRepository.kt` e vai para `data/repository/ResultadoComTimeout.kt`, sem mudar o comportamento. Ele devolve `Result.failure(TimeoutCancellationException)` no timeout e relança outra `CancellationException`. O Chat continua usando o helper, com 3 s.
- Uma regra única para "timeout = na fila": `FalhaEnvio` e `classificarFalha` saem de `ui/chat/ChatRegras.kt` e vão para `ui/comum/FalhaEnvio.kt`, sem mudar o comportamento. O Chat e o Documentos usam a mesma função; não se cria uma segunda regra (como um `ehNaFila`).
- `DocumentoRepository.registrar` usa o helper com 10 s. Isso também resolve o `registrar` do PD-06 (o `runCatching` sai). O commit é do PD-01, e o PR registra que o `registrar` do PD-06 entrou nele; o commit do PD-06 cuida do `decidir`.
- No `DocumentosViewModel.gravar`:
  - falha com `classificarFalha(e) == NA_FILA` (timeout: o `add()` fica na fila do Firestore) mostra a nova constante `AVISO_DOCUMENTO_NA_FILA = "Sem conexão. Seu documento será enviado quando a internet voltar."` como `mensagem`, e não como `erro`. `salvando` volta para `false`, e o aviso não pede para tentar de novo.
  - Qualquer outra falha continua como `erro = mensagemDeErro(e)`.
- A classificação "timeout = na fila" vale só para o `registrar`. `confirmar` e `corrigir` continuam mostrando erro.

### Fase 2 — Início em `Flow` e fim das pontes

**2.1 PA-03 — a Agenda usa o `Flow` do Documentos**
Trocar `ouvirPendentesComoFlow(...)` por `documentoRepo.ouvirPendentes(medicoId)` e apagar o adaptador `callbackFlow`.

**2.2 PH-01 + PH-03 — `HomeViewModel` com `combine`**

Estado selado:
```kotlin
sealed interface HomeUiState {
    data object Carregando : HomeUiState
    data class Erro(val mensagem: String) : HomeUiState          // perfil/sessão: TelaErro + "Tentar de novo" (PH-03)
    data class Paciente(
        val nome: String, val dataHoje: String, val nomeMedico: String, val temMedico: Boolean,
        val proximaConsulta: Consulta?, val documentos: List<Documento>,
        val aviso: String?                                         // falha de UMA lista (PH-03)
    ) : HomeUiState
    data class Medico(
        val nome: String, val dataHoje: String,
        val consultasHoje: List<Consulta>, val proximaDoDia: Consulta?, val rotuloProximaDoDia: String,
        val pendentes: List<Documento>, val semResposta: Int, val nomesPacientes: Map<String, String>,
        val aviso: String?
    ) : HomeUiState
}
```
- `recarregar: MutableStateFlow<Int>` → `flatMapLatest`.
  - `uid` nulo vira `Erro(ERRO_SESSAO_EXPIRADA)`.
  - O perfil vem de `buscarUsuario`. Se falhar, vira `Erro(mensagemDeErro)` com `Log.e`. Perfil desconhecido vira `Erro(ERRO_PERFIL_INVALIDO)`.
  - Com o perfil carregado, `combine` das listas do perfil.
- Cada lista é envolvida em um resultado (`Carregando`/`Sucesso`/`Erro`), com `catch` + `Log.e` **dentro**. Assim, uma lista que falha não derruba as outras (PH-03).
  - O painel fica `Carregando` até **todas** as listas emitirem (H-02).
  - Uma lista em `Erro` vira `aviso` no topo, e a lista aparece vazia. **O "Tentar de novo" continua ao lado do `aviso`** (como o `TextButton` que hoje acompanha o `bloqueio`) e chama `recarregar()`. Sem ele não há como recuperar: a lista que falhou termina o fluxo dela, e isso seria a volta do H-03.
- A próxima consulta do paciente vem de `combine(agendaRepo.ouvirProximaConsulta(uid), ticker)` com `consultaDoMomento`, no mesmo molde da Agenda.
- **Dia que vira (H-05):** a chave do dia vem de um `ticker` de 1 minuto (`tickerDeUmMinuto`, que sai do `AgendaViewModel` e vai para `ui/comum/Ticker.kt`, usado pela Agenda e pelo Início; a cópia privada do `AgendaRepository` é apagada na 2.3), com `distinctUntilChanged`. Ela alimenta `dataHoje` e o intervalo de `ouvirConsultasDoDia` (via `flatMapLatest`). AGORA/PRÓXIMA é recalculado a cada tick.
- Nome do médico do paciente e nomes dos pacientes do médico: mesmo cache em `StateFlow`, como na 1.3.
- Sai do arquivo: `ListenerRegistration`, `onCleared` manual, `fontesQueChegaram`, `mostrarErro` e o relógio em `Job`. `sair()` continua chamando `auth.sair()`.
- `HomePacienteScreen` e `HomeMedicoScreen` passam a fazer `when` no estado. `Erro` mostra a `TelaErro` com "Tentar de novo" no lugar do painel (PH-03). `aviso` aparece no topo, como hoje. O visual de `Sucesso` não muda.
- Commits: `fix(home): ... (PH-01)` com a ViewModel e as telas, e `fix(home): ... (PH-03)` se a separação de erro de perfil e de lista ficar em um passo próprio.

**2.3 Apagar as pontes**
Apagar as funções de callback de `AgendaRepository` (`ouvirConsultasDoDia` e `ouvirProximaConsulta` com `onErro`/`onMudou`, mais o `tickerDeUmMinuto` privado e os imports de `ui/comum`) e de `DocumentoRepository` (`ouvirDoPaciente` e `ouvirPendentes` com callback). Commit: `refactor(data): apaga funções-ponte de callback`. Marcar o item correspondente em "Passos do líder".

### Fase 3 — Ajustes 🟡

| ID | O que fazer |
|---|---|
| PA-06 | `AgendaRepository(private val db: FirebaseFirestore)` sem valor padrão. Tirar o comentário sobre isso. |
| PD-02 | O mesmo no `DocumentoRepository`. |
| PA-07 | Se `pendentesFlow` falhar, ele emite `null` ("indisponível") em vez de `emptySet()`. `resumoPendente` passa a ser `Boolean?`. A `AgendaMedicoScreen` mostra `"–"` no selo quando o valor é `null`, e `AgendaMedicoUiState.Sucesso` ganha `aviso: String?` com a mensagem do erro. O `pendentesFlow` passa a ficar dentro de `retryMedico.flatMapLatest`, e a tela mostra "Tentar de novo" (`recarregarMedico`) ao lado do `aviso`. Sem isso, a fila que falhou termina o fluxo e o médico fica com "–" para sempre. |
| PA-08 | `reservar` usa `resultadoComTimeout(10_000)`. A exceção de horário ocupado lançada dentro da transação continua virando `Result.failure`. |
| PD-06 | `registrar` (já feito em 1.5) e `decidir` usam `resultadoComTimeout(10_000)`. |
| PD-03 | Hoje o botão "Tentar de novo" só aparece quando a lista falha (`erroNaLista`). Se a busca do perfil falha, a tela mostra o erro sem nenhum botão, e o usuário fica preso. Correção (decisão de Claude): `tentarDeNovo` repete o fluxo inteiro: sessão → perfil → checagens (sem médico; D-11 só médico) → lista. Extrair `iniciar()`, chamado pelo `init` e pelo retry, que cancela o `jobLista` anterior. O estado ganha `podeTentarDeNovo` (true quando a lista ou o perfil falham por erro de rede ou outro erro, false para sessão expirada, sem médico ou "só para médicos"). `DocumentosScreen` e `RevisaoScreen` mostram o botão com base nele, no lugar de `erroNaLista`. Quando o paciente não tem médico, a lista continua carregando como hoje, para ele ver os documentos antigos. |
| PD-04 | `DocumentosScreen` usa `"Aguardando revisão do ${nomeDoMedico(nomeMedico)}"`. |
| PL-01 | `LoginViewModel`: depois do login com sucesso, `carregando` continua `true` até a navegação. Os botões ficam desabilitados enquanto o Snackbar aparece, e um novo toque em Entrar não faz nada. |
| PL-02 | `git mv ContaRecemcriada.kt ContaRecemCriada.kt`. **Fica de fora:** trocar o objeto global pelo `savedStateHandle`, porque isso mexe na `navigation/` e o item diz "se der". Registrar no PR. |
| PC-01 | O Chat (`ChatRegras`, `RespostasSimuladas` e as telas) passa a usar `ui/comum/nomeDoMedico`. Apagar `nomeDoMedicoChat` e os testes dele. Com isso, `data` deixa de importar de `ui.chat` e passa a importar de `ui.comum`, como `AgendaRepository` e `DocumentoRepository` já fazem. Mover `ui/comum` para outra camada fica fora deste trabalho. Fecha o PG-01. |
| PC-02 | Em `ui/comum/Mensagens.kt`: `ERRO_SESSAO_EXPIRADA = "Sessão expirada. Entre novamente."`, `ERRO_SEM_MEDICO = "Você ainda não tem um médico vinculado. Peça para a clínica vincular sua conta."` e `ERRO_PERFIL_INVALIDO = "Perfil de usuário inválido."`. Usar em Chat, Início, Documentos, Revisão e Agenda, inclusive no texto da `HomePacienteScreen`. Apagar a constante local do Chat. |
| PC-03 | Alinhar o `ui/chat/doc.md` ao código: `ChatRepository(db)`, `fun enviar(...): Boolean`, `itemsIndexed` e `podeEnviar`. O parágrafo "Estado da base (decisão B)" (linha 123), que ainda cita `MensagemRepository()`, `DocumentoRepository()` e `AgendaRepository()` sem argumentos, é o mesmo nos **5** `doc.md`: corrigir nos cinco, no mesmo commit. |
| PC-04 | Nos 5 `doc.md`, o grep do teste rápido passa a ser `grep -rn "Firebase\.\|FirebaseFirestore.getInstance\|FirebaseAuth.getInstance"`. |
| PC-05 | A boas-vindas do `ChatPacienteScreen` passa a dizer "…levar tudo pronto para a consulta". |

As constantes do PC-02 são usadas antes, nas fases 1 e 2. Então o commit do PC-02 **vem primeiro na prática**: ele é o primeiro commit da Fase 1, antes do 1.2, e cria as constantes já trocando os usos que existem.

### Fase 4 — PG-02: testes das regras puras (JVM)

- Um arquivo de teste por módulo, no molde do `ChatRegrasTest`, sem Android (sem `Bitmap`, `Log` real ou Firebase).
- Funções `private` que forem testadas viram `internal`, de preferência extraídas para um arquivo `*Regras.kt` do módulo.
- Cobertura mínima:
  - **Agenda:** `horarioUiValido`, `horarioAindaValeAPena`, `proximosDias`, `intervaloDoDia`, `rotuloDeConsultas`.
  - **Login:** as regras de nome e senha do `LoginViewModel`/`CadastroViewModel`. **O e-mail fica de fora:** ele é validado com `android.util.Patterns`, que vale `null` na JVM. Trocar por uma regex própria mudaria quais e-mails são aceitos. Decisão de Claude: registrar no PR.
  - **Início:** a escolha de AGORA/PRÓXIMA e a montagem de `dataHoje`.
  - **Documentos:** as regras do `fotoParaBase64` separadas do `Bitmap` em `DocumentosRegras.kt`: `escalaDaFoto(largura, altura)` (fator para o lado maior caber em 1280 px, nunca maior que 1) e `cabeNoLimite(tamanhoEmBytes)` (até 700 KB). O `fotoParaBase64` passa a chamar as duas. Só a compressão JPEG e o Base64, que dependem do Android, ficam sem teste.
- Onde a função chama `Log.e`, o teste precisa de `unitTests.isReturnDefaultValues = true`. Conferir se já está no `build.gradle.kts`; se não estiver, a alternativa é tirar o `Log` da função pura. Não mexer no Gradle sem necessidade.

### Fase 5 — Fechamento

- Marcar `[x]` em tudo o que foi resolvido no `Pendencias-v1.6.md`.
- Na descrição do PR: a tabela A-XX → commit (PA-09); o H-07 sem efeito pela RN-12 e o H-09 resolvido pela Agenda (PH-04); a decisão do texto na fila do Chat (PC-06); os commits que juntam C-05+C-11 e C-06+C-09 (PC-07); o PL-02 parcial; o `registrar` do PD-06 que entrou no commit do PD-01; e o PD-05 para depois.
- O PR vai para a `feature/chat-ia`, ou para a `main` se a `feature/chat-ia` já tiver sido mergeada. Abrir só quando o Dhyego pedir.

## 6. Verificação

- Depois de cada fase: `./gradlew testDebugUnitTest` e `./gradlew assembleDebug` verdes.
- Ao final, todos estes greps têm que voltar vazios em `app/src/main`:
  - `MEDICO_TESTE_ID` fora de `AuthRepository`/`Constantes`;
  - `PACIENTE_ID`;
  - `\[NOME\|\[PACIENTE\|\[MOTIVO`;
  - `"Dr\. \$` fora do `ui/comum/NomeDoMedico.kt`;
  - `nomeDoMedicoChat\|nomeDoMedicoExibicao`;
  - `ListenerRegistration` fora dos `callbackFlow`;
  - `FirebaseFirestore.getInstance` fora do `AppContainer`;
  - `"Sessão expirada` fora do `Mensagens.kt`.
  - `texto fixo nesta fase`.
- **Pré-requisito do teste no celular:** `MEDICO_TESTE_ID` em `data/Constantes.kt` ainda vale `"COLOQUE_AQUI_O_UID_DO_MEDICO_TESTE"`. Depois do PA-02, um paciente com esse `medicoId` não vê nenhum horário. Antes do teste, o Dhyego coloca o uid do médico real e ajusta o `medicoId` dos pacientes no console.
- No celular, depois (checklist para o Dhyego, no PR):
  - reservar como paciente real;
  - agenda do médico com nomes;
  - "Tentar de novo" do médico em modo avião;
  - enviar documento em modo avião (aparece o aviso "na fila" e não duplica);
  - Início dos dois perfis com uma lista falhando: aparece o aviso com "Tentar de novo", e o botão traz a lista de volta;
  - Agenda do médico com a fila de pendentes falhando: aparece "–" e o aviso, e o "Tentar de novo" traz os selos de volta.

## 7. O que fica com quem implementa

- Nomes internos (selados de resultado, helpers, arquivos `*Regras.kt`), desde que sigam o estilo do módulo.
- Se o 1.2 e o 1.3 dividem a busca do perfil em um `Flow` compartilhado, ou em funções separadas.
- Quebrar um ID em mais de um commit, se ajudar a revisão. O que não pode é juntar dois IDs em um commit.
- O layout exato do `"–"` e do `aviso` na `AgendaMedicoScreen`, usando os componentes que já existem em `ui/comum`.
