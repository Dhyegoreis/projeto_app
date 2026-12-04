# Pendências da Fase 2 (v1.6)

Levantadas na validação de 04/12/2026 (branch `feature/chat-ia`, depois do merge da `feature/login`).
Gravidade: 🔴 alta · 🟠 média · 🟡 baixa. Marque `[x]` quando resolver e cite o ID no commit.

## Módulo 4 · Agenda (já na `main`)

| | ID | Grav. | Onde | Problema | O que fazer |
|---|---|---|---|---|---|
| [ ] | PA-01 | 🔴 | `ui/agenda/AgendaViewModel.kt:307` | `PACIENTE_ID = "paciente-teste-1"` fixo: todo paciente reserva com esse ID, e a próxima consulta da Agenda não é a do paciente logado. Com o `firestore.rules` publicado (`pacienteId == uid`), **toda reserva dá `PERMISSION_DENIED`**. A Agenda e o Início mostram consultas diferentes (item 5 do Módulo 4). | Usar o uid do usuário logado (`authRepository`, já com `Result` depois do Módulo 1). **Corrigir antes de publicar as regras.** |
| [ ] | PA-02 | 🟠 | `ui/agenda/AgendaViewModel.kt:141, 209, 214, 278` | O médico vê a agenda do `MEDICO_TESTE_ID`, e não a dele. O paciente usa `MEDICO_TESTE_ID`, e não o `medicoId` do perfil. | Médico: uid logado. Paciente: `medicoId` de `usuarios/{uid}`. |
| [ ] | PA-03 | 🟡 | `ui/agenda/AgendaViewModel.kt:420` (`ouvirPendentesComoFlow`) | Usa a função antiga de callback, mas `DocumentoRepository.ouvirPendentes` em `Flow` já existe (linha 55). O erro vira `RuntimeException(mensagem)` e perde o tipo, então `mensagemDeErro` não reconhece a falta de internet. Quando as funções antigas forem apagadas, a Agenda para de compilar. | Trocar por `documentoRepo.ouvirPendentes(medicoId)` direto. |

## Módulo 1 · Início (veio com o merge da `feature/login`)

| | ID | Grav. | Onde | Problema | O que fazer |
|---|---|---|---|---|---|
| [ ] | PH-01 | 🟡 | `ui/home/HomeViewModel.kt:63-66, 126-150` | Ainda usa as funções antigas de callback (`onErro`/`onMudou`) e o `ListenerRegistration`. Por isso as funções antigas de `AgendaRepository` e `DocumentoRepository` ainda não podem ser apagadas. | Migrar para os `Flow` com `combine` (item 1 do Início no PDF). Depois o líder apaga as funções antigas. |
| [ ] | PH-02 | 🟡 | `ui/comum/NomeDoMedico.kt` | `nomeDoMedico("Dr")` devolve `"Dr. Dr"` e `nomeDoMedico("Dr.")` devolve `"Dr."`: nome que é só o título não vira `"Doutor(a)"`. | Tratar o título sozinho como vazio, como faz o `nomeDoMedicoChat` (ver PC-01). |

## Módulo 2 · Chat

| | ID | Grav. | Onde | Problema | O que fazer |
|---|---|---|---|---|---|
| [ ] | PC-01 | 🟡 | `data/repository/RespostasSimuladas.kt:3` | `data` importa `ui.chat.nomeDoMedicoChat` (camada invertida). | Depois do PH-02, trocar `nomeDoMedicoChat` por `ui/comum/nomeDoMedico` em todo o chat e apagar o helper local e os testes dele. |
| [ ] | PC-02 | 🟡 | `ui/chat/ChatViewModel.kt` | Textos de erro escritos direto na ViewModel ("Sessão expirada. Entre novamente.", `ERRO_SEM_MEDICO`, "Perfil de usuário inválido."). O doc diz que ninguém escreve texto de erro solto. | Mover para constantes em `ui/comum/Mensagens.kt` (combinar com o líder). |
| [ ] | PC-03 | 🟡 | `ui/chat/doc.md` | Trechos desatualizados: (a) "Estado da base" e o comentário do Padrão 1 ainda falam em `MensagemRepository()`; (b) a §3 item 4 diz `suspend enviar(...)`, mas é `fun enviar(...): Boolean`; (c) o exemplo da §6.3 usa `items(key = { it.id })` e `enabled = !state.enviando`, mas o código usa `itemsIndexed` com chave alternativa e `podeEnviar`. | Alinhar o texto ao código. |
| [ ] | PC-04 | 🟡 | `doc.md` de todos os módulos | O `grep` do "teste rápido" (`getInstance()`) acha `Calendar.getInstance()` e parece erro. | Trocar por `grep -rn "Firebase\.\|FirebaseFirestore.getInstance\|FirebaseAuth.getInstance"`. |
| [ ] | PC-05 | 🟡 | `ui/chat/ChatPacienteScreen.kt:56` | A boas-vindas diz "levar tudo pronto para **ele**", o que fica errado com "Dra.". | Texto neutro: "…levar tudo pronto para a consulta". |
| [ ] | PC-06 | — | `docs/Tarefas-Fase2-v1.6.pdf`, Módulo 2, item 5 | O PDF manda devolver o texto ao campo em toda falha. Pela decisão do líder, sem internet a mensagem fica na fila (`AVISO_NA_FILA`) e só a recusa do servidor devolve o texto. | Atualizar o PDF ou avisar no PR. |
| [ ] | PC-07 | — | Histórico de commits | O PDF pede um commit por erro, mas `14093cb` junta C-05 com C-11 e `0717965` junta C-06 com C-09. | Só avisar no PR. |

## Testes manuais e passos do líder

- [ ] Criar o índice composto `mensagens`: `donoId ↑` + `criadaEm ↑`.
- [ ] Teste no celular, nos dois perfis: modo avião, 360 dp, deitado, fonte grande e visual igual ao protótipo (checklist de pronto).
- [ ] Antes de publicar `firestore.rules`: resolver o PA-01, ajustar o `medicoId` dos pacientes e apagar a coleção `mensagens`.
