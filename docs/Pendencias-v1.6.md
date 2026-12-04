# Pendências da Fase 2 (v1.6)

Levantadas em 04/12/2026, na branch `feature/chat-ia` depois do merge da `feature/login`: validação do Chat e revisão de cada módulo contra o seu `doc.md`.
Gravidade: 🔴 alta · 🟠 média · 🟡 baixa. Marque `[x]` quando resolver e cite o ID no commit (`fix(<modulo>): ... (PA-01)`).

## Antes de publicar o `firestore.rules`

Resolver, nesta ordem: **PA-01, PA-02, PA-04, PA-05, PD-01**. Depois, os passos do líder no fim deste arquivo.

## Módulo 4 · Agenda

| | ID | Grav. | Onde | Problema | O que fazer |
|---|---|---|---|---|---|
| [x] | PA-01 | 🔴 | `ui/agenda/AgendaViewModel.kt:307` | `PACIENTE_ID = "paciente-teste-1"` fixo: todo paciente reserva com esse ID, e a próxima consulta da Agenda não é a do paciente logado. Com o `firestore.rules` publicado (`pacienteId == uid`), **toda reserva dá `PERMISSION_DENIED`**. A consulta marcada não aparece no Início do paciente real, o que reprova o critério de aceite e o item 5 do Módulo 4 no PDF. | Usar o uid do usuário logado (`authRepository.usuarioLogadoUid`); o `AgendaViewModel` passa a receber o `AuthRepository` pela Factory. |
| [x] | PA-02 | 🟠 | `ui/agenda/AgendaViewModel.kt:141, 209, 214, 278` | O médico vê a agenda do `MEDICO_TESTE_ID`, e não a dele. O paciente usa `MEDICO_TESTE_ID`, e não o `medicoId` do perfil. Só funciona porque existe um único médico. | Médico: uid logado. Paciente: `medicoId` de `usuarios/{uid}` via `buscarUsuario`. |
| [x] | PA-03 | 🟡 | `ui/agenda/AgendaViewModel.kt:420` (`ouvirPendentesComoFlow`) | Usa a função antiga de callback, mas `DocumentoRepository.ouvirPendentes` em `Flow` já existe (linha 55). O erro vira `RuntimeException(mensagem)` e perde o tipo, então `mensagemDeErro` não reconhece a falta de internet. Quando as funções antigas forem apagadas, a Agenda para de compilar. | Trocar por `documentoRepo.ouvirPendentes(medicoId)` direto. |
| [x] | PA-04 | 🟠 | `ui/agenda/AgendaViewModel.kt:211, 230, 236, 407-411` | **Textos provisórios aparecem para o usuário:** o paciente vê `"Dr. [NOME DO MÉDICO]"` e o médico vê `"[PACIENTE]"` e `"Motivo relatado: [MOTIVO DA CONSULTA]"`. O A-09 não foi corrigido e o visual não fica igual ao protótipo. `nomeDoMedicoExibicao` também transforma "Dra. Ana" em "Dr. Dra. Ana". | Nome do médico via `buscarUsuario(medicoId)`; nomes dos pacientes com cache (como no Início e no Chat); briefing com texto fixo sem colchetes; apagar `nomeDoMedicoExibicao` e usar `ui/comum/nomeDoMedico` (ver PG-01). |
| [x] | PA-05 | 🟠 | `ui/agenda/AgendaViewModel.kt:221-248` (`uiStateMedico`) | O "Tentar de novo" do médico não faz nada: o `.catch` final encerra o fluxo, e depois disso mudar `retryMedico` não reinicia nada. Só sair da tela e esperar mais de 5 s faz a lista voltar. | Pôr o `catch` dentro do `flatMapLatest` de `consultasHojeFlow` (emitindo um resultado de erro, como já é feito em `horariosFlow`), para o fluxo de fora nunca terminar. |
| [x] | PA-06 | 🟡 | `data/repository/AgendaRepository.kt:36` | `db` com valor padrão `FirebaseFirestore.getInstance()`. O passo 3a do PDF diz que o repositório "para de chamar `getInstance()`". O motivo era o Chat e o Login, que já migraram. | Tirar o valor padrão. |
| [x] | PA-07 | 🟡 | `ui/agenda/AgendaViewModel.kt:214-219` (`pendentesFlow`) | Se `ouvirPendentes` falhar, devolve um conjunto vazio sem avisar: todo paciente aparece como "sem resumo pendente" (dado falso). | Mostrar o status como indisponível ("–") e um aviso, em vez de "sem pendência". |
| [x] | PA-08 | 🟡 | `data/repository/AgendaRepository.kt:52` (`reservar`) | O `runCatching` captura também o cancelamento da coroutine. | Mesmo molde do `comTimeout` do `AuthRepository` (relança `CancellationException`, mas não o timeout). |
| [ ] | PA-09 | 🟡 | Histórico de commits | Os commits usam "Vermelho-4", "Laranja-1" e "Amarelo-2" em vez de A-XX: A-02 a A-11 não podem ser rastreados pelo histórico. | No PR, listar qual commit corrige cada A-XX. |

## Módulo 1 · Início

| | ID | Grav. | Onde | Problema | O que fazer |
|---|---|---|---|---|---|
| [x] | PH-01 | 🟠 | `ui/home/HomeViewModel.kt:63-66, 126-150` | **A tarefa principal não foi feita** (item 2 do doc e item 1 do PDF: "`combine` dos Flow num UiState"). Continua com 4 `ListenerRegistration`, os callbacks `onErro`/`onMudou`, o `onCleared()` manual e um contador `fontesQueChegaram` no lugar do `combine`. Os erros que chegam por essas funções não geram `Log.e` (RNF-07). Por causa disso, as funções antigas de Agenda e Documentos não podem ser apagadas. | Migrar para os `Flow` com `combine` + `UiState` Carregando/Sucesso/Erro (ver §6.1 do `ui/home/doc.md`). Depois, o líder apaga as funções antigas de `AgendaRepository` e `DocumentoRepository`. |
| [x] | PH-02 | 🟡 | `ui/comum/NomeDoMedico.kt` | `nomeDoMedico("Dr")` devolve `"Dr. Dr"` e `nomeDoMedico("Dr.")` devolve `"Dr."`: nome que é só o título não vira `"Doutor(a)"`. | Tratar o título sozinho como vazio, como faz o `nomeDoMedicoChat` (ver PG-01). |
| [x] | PH-03 | 🟡 | `ui/home/HomeViewModel.kt:103-108` · `HomePacienteScreen.kt` / `HomeMedicoScreen.kt` | Se a busca do perfil falha, o painel aparece com "Olá, " sem nome e "Você não tem consultas marcadas", e o erro fica só no topo. É o mesmo sintoma do H-02, no caminho do erro. | Erro do perfil: `TelaErro` com "Tentar de novo" no lugar do painel. O aviso no topo fica só para falha de **uma** lista. |
| [ ] | PH-04 | 🟡 | Histórico de commits | H-07 e H-09 não têm commit. | No PR, registrar que o H-07 ficou sem efeito com a RN-12 e que o H-09 foi resolvido pela Agenda (`consultaDoMomento`). |

## Módulo 1 · Login

| | ID | Grav. | Onde | Problema | O que fazer |
|---|---|---|---|---|---|
| [x] | PL-01 | 🟡 | `ui/login/LoginScreen.kt:62-69` | O aviso "Sua conta é de médico/paciente" segura a navegação durante todo o Snackbar curto (~4 s), com os botões habilitados. Um novo toque em Entrar repete o login. | Manter `carregando = true` até navegar, ou levar o aviso para o Início (Snackbar lá). |
| [x] | PL-02 | 🟡 | `ui/login/ContaRecemcriada.kt` | O nome do arquivo não bate com o objeto `ContaRecemCriada`. É um estado global mutável fora da ViewModel e se perde se o processo for encerrado. | Renomear o arquivo. Se der, passar o e-mail pelo `savedStateHandle` da navegação. |

## Módulo 3 · Documentos

| | ID | Grav. | Onde | Problema | O que fazer |
|---|---|---|---|---|---|
| [x] | PD-01 | 🟠 | `data/repository/DocumentoRepository.kt` (`registrar`) · `ui/documentos/DocumentosViewModel.kt` (`gravar`) | **Sem internet, o documento é duplicado.** O timeout de 10 s mostra "Sem conexão. Verifique sua internet e tente de novo", mas o `add()` continua na fila do Firestore. Se o paciente tenta de novo, sobem **dois documentos** quando a internet volta. | No timeout, tratar como "na fila": mostrar `AVISO_NA_FILA` (como no Chat) e não pedir para repetir. |
| [x] | PD-02 | 🟡 | `data/repository/DocumentoRepository.kt:19` | `db` com valor padrão `FirebaseFirestore.getInstance()` (passo 3a do PDF). | Tirar o valor padrão. |
| [x] | PD-03 | 🟡 | `ui/documentos/DocumentosViewModel.kt` (`tentarDeNovo`) · `ui/documentos/RevisaoViewModel.kt` (`tentarDeNovo`) | Documentos: se a busca do perfil falhou, o retry ouve `pacienteId = ""` e mostra "Você ainda não enviou documentos" (falso). Revisão: o retry pula a checagem de que o usuário é médico (D-11). | O retry repete o fluxo inteiro: perfil → checagens → lista. |
| [x] | PD-04 | 🟡 | `ui/documentos/DocumentosScreen.kt:271` | `"Aguardando revisão do Dr. $nomeMedico"` com o "Dr." escrito direto: "Dra. Ana" vira "Dr. Dra. Ana". | Usar `ui/comum/nomeDoMedico` (ver PG-01). |
| [ ] | PD-05 | 🟡 | `DocumentoRepository.ouvirDoPaciente` (usado pela lista, pelo Início e pelo Chat) · `RevisaoScreen.kt` (`FotoDoDocumento`) | As listas baixam o `imagemBase64` inteiro (até ~930 KB por documento) só para mostrar nome e status: até 20 documentos na lista do paciente. Na Revisão, o Base64 é decodificado na thread principal. | Mover a foto para uma subcoleção ou documento à parte, lido só no "Ver no documento". Decodificar o Base64 fora da thread principal. |
| [x] | PD-06 | 🟡 | `data/repository/DocumentoRepository.kt` (`registrar`, `decidir`) | O `runCatching` captura também o cancelamento da coroutine. | Mesmo molde do `comTimeout` do `AuthRepository`. |

## Módulo 2 · Chat

| | ID | Grav. | Onde | Problema | O que fazer |
|---|---|---|---|---|---|
| [x] | PC-01 | 🟡 | `data/repository/RespostasSimuladas.kt:3` | `data` importa `ui.chat.nomeDoMedicoChat` (camada invertida). | Depois do PH-02, trocar `nomeDoMedicoChat` por `ui/comum/nomeDoMedico` em todo o chat e apagar o helper local e os testes dele (ver PG-01). |
| [x] | PC-02 | 🟡 | `ui/chat/ChatViewModel.kt` | Textos de erro escritos direto na ViewModel ("Sessão expirada. Entre novamente.", `ERRO_SEM_MEDICO`, "Perfil de usuário inválido."). O doc diz que ninguém escreve texto de erro solto. Os mesmos textos se repetem no Início e no Documentos. | Mover para constantes em `ui/comum/Mensagens.kt` e usar nos 3 módulos (combinar com o líder). |
| [x] | PC-03 | 🟡 | `ui/chat/doc.md` | Trechos desatualizados: (a) "Estado da base" e o comentário do Padrão 1 ainda falam em `MensagemRepository()`; (b) a §3 item 4 diz `suspend enviar(...)`, mas é `fun enviar(...): Boolean`; (c) o exemplo da §6.3 usa `items(key = { it.id })` e `enabled = !state.enviando`, mas o código usa `itemsIndexed` com chave alternativa e `podeEnviar`. | Alinhar o texto ao código. |
| [x] | PC-04 | 🟡 | `doc.md` de todos os módulos | O `grep` do "teste rápido" (`getInstance()`) acha `Calendar.getInstance()` e parece erro. | Trocar por `grep -rn "Firebase\.\|FirebaseFirestore.getInstance\|FirebaseAuth.getInstance"`. |
| [x] | PC-05 | 🟡 | `ui/chat/ChatPacienteScreen.kt:56` | A boas-vindas diz "levar tudo pronto para **ele**", o que fica errado com "Dra.". | Texto neutro: "…levar tudo pronto para a consulta". |
| [ ] | PC-06 | — | `docs/Tarefas-Fase2-v1.6.pdf`, Módulo 2, item 5 | O PDF manda devolver o texto ao campo em toda falha. Pela decisão do líder, sem internet a mensagem fica na fila (`AVISO_NA_FILA`) e só a recusa do servidor devolve o texto. | Atualizar o PDF ou avisar no PR. |
| [ ] | PC-07 | — | Histórico de commits | O PDF pede um commit por erro, mas `14093cb` junta C-05 com C-11 e `0717965` junta C-06 com C-09. | Só avisar no PR. |

## Gerais (vários módulos)

| | ID | Grav. | Onde | Problema | O que fazer |
|---|---|---|---|---|---|
| [x] | PG-01 | 🟡 | `ui/comum/NomeDoMedico.kt`, `ui/chat/ChatRegras.kt`, `ui/agenda/AgendaViewModel.kt`, `ui/documentos/DocumentosScreen.kt` | **Quatro regras diferentes para o "Dr."** (`nomeDoMedico`, `nomeDoMedicoChat`, `nomeDoMedicoExibicao` e `"Dr. $nome"` escrito direto). É o erro do C-06/H-04/A-09 de volta em dois módulos. | Uma regra só: corrigir `ui/comum/nomeDoMedico` (PH-02), levar os testes do `ChatRegrasTest` para ela, usar nos 4 lugares e apagar as outras (PA-04, PD-04, PC-01). |
| [x] | PG-02 | 🟡 | `app/src/test` | Só o Chat e o `ui/comum` têm testes unitários. Login, Início, Documentos e Agenda não têm nenhum, nem para regras puras como `fotoParaBase64`, `horarioUiValido`, `proximosDias` e a validação de e-mail e senha. | Cada módulo cobre as suas regras puras na JVM (molde: `ChatRegrasTest`). |

## Passos do líder e testes manuais

- [x] Criar o índice composto `documentos`: `medicoId ↑` + `enviadoEm ↓` (histórico da Revisão; o link aparece no Logcat na primeira abertura). (criado no console em 04/12/2026, ID `CICAgJiUsZIK`)
- [x] Criar o índice composto `mensagens`: `donoId ↑` + `criadaEm ↑`. (conferido no console em 04/12/2026, junto com os de `documentos` e `consultas`)
- [ ] Teste no celular, nos dois perfis: modo avião, 360 dp, deitado, fonte grande e visual igual ao protótipo (checklist de pronto).
- [x] Depois do PH-01: apagar as funções antigas de callback de `AgendaRepository` e `DocumentoRepository`.
- [x] Antes de publicar `firestore.rules`: resolver PA-01, PA-02, PA-04, PA-05 e PD-01, ajustar o `medicoId` dos pacientes e apagar a coleção `mensagens`. (feito em 04/12/2026: 10 pacientes ajustados, `mensagens` apagada e regras publicadas)
