# Layout igual ao protótipo — design

Data: 04/12/2026 · Branch: `feature/layout-prototipo` (criada a partir de `fix/pendencias-v1.6`)

## 1. Intenção

O app funciona, mas o visual está "desconexo" do protótipo aprovado. A meta é que as 9 telas fiquem **iguais às imagens de `docs/telas/*.png`**, mantendo tudo o que já funciona (ViewModels, repositórios, regras, Firestore).

Referências, em ordem de autoridade:
1. `docs/telas/prototipo/*.dc.html` — código-fonte do protótipo (claude.ai/artifact/4mYTUtWr2hiNwCJp4pTK9Z). **Medidas, cores e pesos exatos vêm daqui.** 1 px do protótipo = 1 dp/sp no app (o protótipo tem 390 px de largura, como um celular comum).
2. `docs/telas/0X-*.png` — imagens das telas.
3. `docs/telas/atual/*.jpeg` — prints do app hoje (04/12), para comparar antes/depois.

| Tela | Protótipo | Imagem | Print atual |
|---|---|---|---|
| Login (+ Cadastro) | `Main.dc.html` | `01-login.png` | `atual/01-login.jpeg` |
| Início paciente | `Home.dc.html` | `02-inicio-paciente.png` | `atual/02-inicio-paciente.jpeg` |
| Assistente (paciente) | `Chat.dc.html` | `03-chat-paciente.png` | `atual/03-chat-paciente.jpeg` |
| Documentos | `Documentos.dc.html` | `04-documentos.png` | `atual/04-documentos.jpeg` |
| Agenda paciente | `Agenda.dc.html` | `05-agenda.png` | `atual/05-agenda.jpeg` |
| Início médico | `MedicoHome.dc.html` | `06-inicio-medico.png` | `atual/06-inicio-medico.jpeg` |
| Goianinho (médico) | `MedicoChat.dc.html` | `07-chat-medico.png` | `atual/07-chat-medico.jpeg` |
| Revisões | `MedicoRevisao.dc.html` | `08-revisao.png` | `atual/08-revisao.jpeg` |
| Agenda do médico | `MedicoAgenda.dc.html` | `09-agenda-medico.png` | `atual/09-agenda-medico-hoje.jpeg`, `atual/09b-...` |

## 2. Objetivos, não-objetivos, anti-objetivos

**Objetivos**
- Fonte, cores, tamanhos, raios, bordas e espaçamentos do protótipo em todas as telas.
- Componentes visuais compartilhados, para as telas não divergirem de novo.
- Barra inferior igual ao protótipo (branca, linha no topo, aba ativa verde, sem "pílula").
- O que o app tem a mais que o protótipo continua, **vestido com o mesmo sistema visual** (ver §5).

**Não-objetivos**
- Mudar regra de negócio, repositório, Firestore ou `firestore.rules`.
- Modo escuro, animações novas, cor dinâmica.
- Trocar textos de conteúdo que vêm dos dados (nomes, resumos, mensagens).

**Anti-objetivos (falhou mesmo que compile)**
- Qualquer cor fora da paleta da §3.1 (ex.: o lilás padrão do Material que aparece hoje na barra). Única exceção: o fundo preto do `VisualizadorDocumento` (§4.10).
- Elemento "solto" na tela: tudo fica dentro de um card, linha de lista, cabeçalho ou seção com rótulo.
- Regressão de comportamento: estados Carregando/Erro/Vazio, "Tentar de novo", acessibilidade (alvos de 48 dp, `contentDescription`), `widthIn(max = 600.dp)` (RNF-04), fonte grande sem cortar (H-06).

## 3. Sistema visual (`ui/theme` + `ui/comum/visual`)

### 3.1 Cores
Já existem em `Color.kt` e batem com o protótipo: `VerdePrincipal #0F6E6A`, `VerdeEscuro #0A4F4C`, `VerdeClaro #E3F1EF`, `VerdeResumo #EEF5F4`, `AzulNoite #10302E`, `CinzaTexto #4A5F5D`, `CinzaBorda #C9D8D5`, `FundoApp #F4F7F6`, `Branco`, `AlertaTexto #7A4A00`, `AlertaFundo #FBEFD5`.

Novas (todas tiradas do protótipo):

| Nome | Hex | Uso |
|---|---|---|
| `BordaCard` | `#DCE6E4` | borda de cards, linhas da lista, barra inferior, cabeçalho do chat |
| `BordaChip` | `#B9D3CF` | chips de sugestão do chat |
| `VerdeBrilho` | `#5FC4B8` | contorno dos chips/botões sobre fundo verde ou escuro; brilho do avatar do médico |
| `VerdeHalo` | `#D6ECE9` | anel do logo e do avatar; fundo da etiqueta "Confirmado" |
| `TextoSobreVerde` | `#CDEAE6` | texto secundário e rótulos sobre verde/escuro |
| `TextoSobreVerdeForte` | `#E3F4F1` | linhas de apoio dentro dos cards verde/escuro |
| `AvatarFundo` | `#0A5552` | círculo do avatar no card do Início do paciente |
| `AvatarAnel` | `#2D8580` | anel do avatar sobre verde |
| `AvatarBrilho` | `#7FD1C8` | brilho do avatar (sombra difusa) |
| `SegmentoFundo` | `#E3ECEA` | fundo do seletor Paciente/Médico |
| `NeutroFundo` | `#E6ECEB` | etiqueta neutra ("Arquivado", "Sem exames novos") |
| `CardEscuroInterno` | `#1D4A46` | caixa do briefing dentro do card escuro; anel do avatar no chat do médico |
| `AlertaBorda` | `#F0D9A8` | borda do contador "para revisar" |
| `AlertaPonto` | `#C98A00` | bolinha de "Revisar ..." em "Precisa de você" |
| `CorrigidoFundo` / `CorrigidoTexto` | `#E3E8F7` / `#27407A` | etiqueta "Corrigido" |
| `FonteTexto` | `#2F4F4C` | texto da caixa "Fonte" no chat do paciente |

O `lightColorScheme` em `Theme.kt` também define `surfaceContainer*`, `surfaceVariant`, `secondaryContainer` etc. com essas cores, para nenhum componente Material cair no lilás padrão.

### 3.2 Tipografia
**Plus Jakarta Sans** (licença OFL), pesos 400/500/600/700, em `res/font/` como **4 arquivos `.ttf` estáticos** (`plus_jakarta_sans_regular`, `_medium`, `_semibold`, `_bold`), no APK, sem depender do Google Play Services. Estáticos em vez da fonte variável porque o Robolectric (capturas da §7) pode não aplicar o peso de uma fonte variável, e as capturas mentiriam. `Type.kt` define a escala abaixo, e as telas usam esses estilos em vez de `fontSize` solto:

| Estilo | Tamanho/peso | Uso |
|---|---|---|
| `displaySmall` | 28/700, altura de linha 1.2 | título do Login |
| `headlineSmall` | 24/700 | título de cada tela ("Documentos", "Olá, …") |
| `titleLarge` | 20/700 | nome em card de destaque (próxima consulta) |
| `titleMedium` | 17/700 | nome no cabeçalho do chat |
| `titleSmall` | 16/700 | título de card ("Hemograma completo") |
| `bodyLarge` | 15/400, 1.45 | texto de bolha, campos, botões secundários |
| `bodyMedium` | 14/400, 1.45 | subtítulo de tela, pontos do resumo |
| `bodySmall` | 13/400 | linha secundária de card, data no topo |
| `labelLarge` | 15/600 | título de linha de lista, botões |
| `labelMedium` | 13/600–700 | chips, rótulos de campo, "Ver todas" |
| `labelSmall` | 12/700 | etiquetas de status, rótulo de seção em maiúsculas (espaçamento 0.02–0.04 em) |

Tamanhos do protótipo fora da escala: 18 (número do dia na `FaixaDeDias`), 20/22 (números dos contadores) e 20 (número na caixa de data do Início) ficam **dentro do componente** que os usa, em `ui/comum/visual/`, nunca numa tela. O 19 do card escuro do Início do médico vira `titleLarge` (20/700): 1 sp de diferença, para não criar um estilo de uso único.

### 3.3 Componentes compartilhados (novos, em `ui/comum/visual/`)
Cada um copia as medidas do protótipo e é usado por todas as telas:

- `CabecalhoTela(titulo, subtitulo?, linhaAcima?, onSair)` — título 24/700, subtítulo 14 `CinzaTexto` (ou linha de data 13 acima), **ícone Sair** à direita (§5.4).
- `BotaoSair(tint)` — ícone `ic_sair` 22 dp num alvo de 48 dp, `contentDescription = "Sair"`.
- `CardBase` — fundo branco, borda 1 dp `BordaCard`, raio 16 (linha de lista) ou 18 (card de conteúdo), padding 14×16 ou 16.
- `CardDestaque(variante = Verde | Escuro)` — `VerdePrincipal` ou `AzulNoite`, raio 20, padding 18.
- `LinhaLista(icone/caixa, titulo, subtitulo, trailing)` — caixa de ícone 40 dp, raio 12; título 15/600; subtítulo 13.
- `Etiqueta(tipo)` — pílula 12/700, padding 6×10 (4×8 na agenda do médico). Tipos: `Alerta` (Aguardando…), `Ok` (Confirmado), `Corrigido`, `Neutro` (Arquivado/Sem exames).
- `RotuloSecao(texto, acao?)` — 13/700 maiúsculas `CinzaTexto` + link opcional ("Ver todas").
- `BotaoPrimario` (52 dp, raio 14, `VerdePrincipal`), `BotaoEscuro` (`AzulNoite`), `BotaoContorno` (branco, borda `CinzaBorda`), `BotaoSobreDestaque` (contorno `VerdeBrilho` / branco sólido), cada um com estado desabilitado na própria cor com 40% de opacidade (nunca o cinza do Material).
- `ChipSugestao` (36 dp, borda `BordaChip`, texto `VerdePrincipal` 13/600) e `ChipSobreVerde` (34 dp, borda `VerdeBrilho`, texto branco).
- `CampoComRotulo(rotulo, placeholder)` — rótulo 13/600 acima, campo 50 dp, raio 12, borda `CinzaBorda`, fundo branco. Feito com `BasicTextField` + `decorationBox` (o `OutlinedTextField` do Material tem altura mínima de 56 dp e não chega aos 50/48 dp do protótipo). O mesmo vale para `CampoMensagem` e para a caixa de observação da Revisão.
- `Contador(numero, rotulo, alerta)` — raio 14, padding 12, número 22/700 (20/700 na versão compacta da faixa do chat do médico), rótulo 12; `alerta = true` usa `AlertaFundo` + borda `AlertaBorda`.
- `AvatarGoianinho(tamanho, variante)` — círculo com o ícone `ic_goianinho` (o "asterisco" de 8 raios do protótipo), anel de 4 dp e brilho difuso.
- `FaixaDeDias` (em `ui/comum/visual/`, substitui o `SeletorDeDias`) — chips de 64 dp de altura, número do dia 18/700, raio 14, 4 visíveis por vez com rolagem horizontal; cor do selecionado por perfil (paciente `VerdePrincipal`, médico `AzulNoite`); bolinha opcional embaixo (dia com consultas).
- `CampoMensagem(onEnviar, onVoz)` — campo 48 dp raio 24; **enviar** (círculo cheio 48 dp, cor do perfil) e depois **microfone** (círculo branco com borda), nessa ordem.
- `BarraInferior` — reescrita sem `NavigationBar`: fundo branco, linha de 1 dp `BordaCard` no topo, padding 8/8/16, ícone 22 dp + rótulo 12; ativa `VerdePrincipal` 700, inativa `CinzaTexto` 600; respeita a área de gestos do sistema.
- `AvisoErro` — restilizado: card `AlertaFundo`, texto `AlertaTexto`, "Tentar de novo" como link `VerdePrincipal` 13/700 dentro do card.
- Snackbar: fundo `AzulNoite`, texto branco, raio 12.

Ícones novos em `res/drawable/`, convertidos dos SVGs do protótipo (traço 1.8, pontas redondas, cor pelo `tint`): `ic_goianinho`, `ic_upload`, `ic_camera`, `ic_video`, `ic_imagem`, `ic_check`, `ic_sair`. O `ic_sair` não existe no protótipo: porta com seta saindo, no mesmo traço.

## 4. Telas

Medidas omitidas aqui = as do arquivo `.dc.html` da tela. Toda tela com scroll usa padding 24/20/20 e espaço vertical de 16–20 entre blocos, como no protótipo.

### 4.1 Login (`Main.dc.html`) e Cadastro
- Logo: quadrado 56 dp, raio 18, `VerdePrincipal`, anel de 6 dp `VerdeHalo`, ícone `ic_goianinho` 28 dp. Some a "estrela" atual.
- Título 28/700, subtítulo 15 `CinzaTexto`.
- "Entrar como": seletor de 2 segmentos (`SegmentoFundo`, padding 5, raio 14; segmento ativo branco, raio 10, texto `VerdePrincipal`).
- E-mail e Senha com **rótulo acima** (`CampoComRotulo`), placeholders `voce@email.com` e `••••••••`.
- "Esqueci minha senha" à direita, 13/600. "Entrar" `BotaoPrimario`. "Continuar com Google" branco com borda e texto `AzulNoite`.
- Rodapé: "Ainda não tem conta? **Criar conta**" 14, centralizado, preso ao fim da tela.
- **Cadastro**: mesma estrutura (logo, título 28/700 "Crie sua conta", campos com rótulo acima, `BotaoPrimario`, link para voltar ao login no rodapé). Mantém os campos e as validações de hoje.

### 4.2 Início do paciente (`Home.dc.html`)
- `CabecalhoTela` com a data (13) acima de "Olá, {nome}" e o ícone Sair à direita.
- Card verde: `AvatarGoianinho` 44 dp (fundo `AvatarFundo`, anel `AvatarAnel`, brilho `AvatarBrilho`) ao lado de "Em que posso ajudar hoje?" 16/700 e da linha 13 `TextoSobreVerde`. Campo branco de 48 dp, raio 24, com placeholder "Fale ou escreva para o Goianinho…" e botão de **microfone** (`ic_mic`, não `ic_chat`) num círculo verde de 36 dp; tocar nele faz o mesmo de hoje (o aviso `AVISO_VOZ`, "O comando de voz chega em breve…"). Chips `ChipSobreVerde`.
- Próxima consulta: `CardBase` raio 18 com a caixa de data 52 dp (`VerdeClaro`, texto `VerdeEscuro`), "PRÓXIMA CONSULTA" 12/700, nome do médico 16/700, "Teleconsulta · hh:mm" 13 e o link "Ver" 14/700.
- "ACOMPANHAMENTO": `LinhaLista` com a caixa colorida pelo status. Aguardando: `AlertaFundo` + `ic_documento` em `AlertaTexto`. Confirmado/Corrigido: `VerdeHalo` + `ic_check` em `VerdeEscuro`. Arquivado: `NeutroFundo` + `ic_documento` em `CinzaTexto`.

### 4.3 Assistente do paciente (`Chat.dc.html`)
- Cabeçalho branco com borda inferior `BordaCard`: `AvatarGoianinho` 44 (fundo `VerdePrincipal`, anel `VerdeHalo`), "Goianinho" 17/700, "Assistente do {médico}" 13, etiqueta "Online" (12/600, `VerdePrincipal` sobre `VerdeClaro`) e o ícone Sair no fim.
- Bolhas: usuário `VerdePrincipal`, raio 18/18/4/18, largura máx. 78%. IA: branca, borda `BordaCard`, raio 18/18/18/4, largura máx. 84%. Texto 15, altura de linha 1.45.
- Caixa "Fonte" (quando houver): `VerdeResumo`, raio 10, ícone de documento + texto 12 `FonteTexto`.
- **Horário das mensagens fica** (§5.3).
- Chips `ChipSugestao` com rolagem horizontal. `CampoMensagem` com enviar `VerdePrincipal`.

### 4.4 Documentos (`Documentos.dc.html`)
- `CabecalhoTela("Documentos", "O Goianinho lê, resume e leva para o seu médico revisar.")`.
- Dois botões **lado a lado**: "Enviar arquivo" (`BotaoPrimario` com `ic_upload`) e "Tirar foto" (`BotaoContorno` com `ic_camera`).
- **Documento mais recente** em card aberto: título 16/700, linha "Enviado {quando} · {TIPO}" 13, `Etiqueta` no canto superior direito; caixa "Resumo do Goianinho" (`VerdeResumo`, raio 14, ícone `ic_goianinho` 16 + título 13/700 verde, pontos 14 com a fonte 12 embaixo, aviso 12 "Resumo organizado pela IA. O resultado só vale após confirmação do médico."); link "Perguntar ao Goianinho sobre este exame" 14/700, que **só troca para a aba Assistente** (sem levar o exame ao chat; `DocumentosScreen` ganha um `onAbrirChat`).
- **RN-05 continua valendo** (regra de negócio, não muda): os pontos só aparecem depois da confirmação do médico. Antes disso, a mesma caixa "Resumo do Goianinho" mostra, no lugar dos pontos, "Aguardando revisão do {Dr. nome}" (14) e o aviso 12. Arquivado: "Este documento foi arquivado." na caixa. Corrigido: a linha "O médico corrigiu este resumo." (13/600 `CorrigidoTexto`) acima dos pontos, e a "Observação do médico" (14) embaixo deles, ainda dentro da caixa. Ou seja: com status Confirmado/Corrigido a tela fica igual à imagem; com Aguardando, só a caixa muda de conteúdo.
- "ANTERIORES": `LinhaLista` compacta (caixa `VerdeClaro` com `ic_documento` ou `ic_imagem`, nome 15/600, "dd/MM · TIPO" 13, `Etiqueta` à direita). Tocar abre o card no mesmo formato do mais recente (expande no lugar).
- Rótulos dos status, conforme RF-19: "Aguardando médico", "Confirmado", "Corrigido", "Arquivado".

### 4.5 Agenda do paciente (`Agenda.dc.html`)
- `CabecalhoTela("Agenda")` com Sair.
- Card verde da próxima consulta: rótulo 12/700 `TextoSobreVerde`, médico 20/700, linha 14 `TextoSobreVerdeForte`, botão branco de 48 dp "Entrar na chamada" com `ic_video` em `VerdePrincipal`, lembrete 13.
- "Marcar nova consulta" 15/700 + `FaixaDeDias` (paciente).
- "Horários disponíveis" 13/600 `CinzaTexto` + grade de 3 colunas (44 dp, raio 12; selecionado `VerdeClaro`, borda `VerdePrincipal`, texto `VerdeEscuro`).
- Confirmar: `BotaoEscuro` 52 dp "Confirmar Qui, 24/09 às 09:30"; sem horário escolhido, o mesmo botão desabilitado com "Escolha um horário".
- Dica 13 `CinzaTexto` no fim. Estado "sem horários" dentro de um `CardBase`, não como texto solto.

### 4.6 Início do médico (`MedicoHome.dc.html`)
- `CabecalhoTela` com data + "Bom dia, {Dr. nome}" + Sair.
- 3 `Contador` (raio 14, padding 12, número 22/700, rótulo 12). "para revisar" com `alerta = true`.
- Card escuro (`AzulNoite`): "PRÓXIMA · hh:mm" (ou "AGORA · hh:mm") 12/700, "{paciente} · teleconsulta" `titleLarge` 20/700 (o protótipo usa 19, ver §3.2), briefing 13 `TextoSobreVerdeForte`, botões "Ver briefing" (contorno `VerdeBrilho`) e "Iniciar" (branco). **Sem consulta hoje:** o card continua escuro e do mesmo tamanho, com "HOJE" + "Nenhuma consulta marcada" + "Quando um paciente marcar, o briefing aparece aqui." e sem botões. Some a faixa escura fina que aparece hoje.
- "PRECISA DE VOCÊ" + "Ver todas": linhas com bolinha 10 dp (`AlertaPonto` para revisar, `CinzaTexto` para sem resposta). Vazio: `CardBase` "Nada precisa de você agora".
- Campo "Pergunte ao Goianinho…" (48 dp, borda `CinzaBorda`) com o botão 36 dp `AzulNoite` + `ic_goianinho` + brilho `VerdeBrilho`.

### 4.7 Goianinho do médico (`MedicoChat.dc.html`)
- Cabeçalho `AzulNoite`: avatar 44 (`VerdePrincipal`, anel `CardEscuroInterno`, brilho `VerdeBrilho`), "Goianinho" 17/700 branco, "Seu assistente · {Dr. nome}" 13 `TextoSobreVerde`, Sair em branco.
- Faixa de contadores branca com borda inferior (`Contador` compacto, número 20/700; "para revisar" em `AlertaTexto`).
- Bolha do médico `AzulNoite`. Fonte: link "{arquivo} · ver trecho" 12/600 `VerdeEscuro` sobre `VerdeResumo`.
- `CampoMensagem` com enviar `AzulNoite`. Horário nas bolhas fica (§5.3).

### 4.8 Revisões (`MedicoRevisao.dc.html`)
- `CabecalhoTela("Revisões", "O Goianinho organiza. Você confirma ou corrige.")`.
- **Abas por paciente** (rolagem horizontal, 34 dp): uma por paciente com resumo pendente, "{nome} · hh:mm" quando ele tem consulta hoje que ainda não terminou (a mais cedo, se houver duas), senão só "{nome}". Ordem: primeiro quem tem consulta hoje, por hora; depois os outros, pelo documento mais antigo. Selecionada `AzulNoite`/branco, as outras brancas com borda `CinzaBorda`. A primeira começa selecionada; se a aba selecionada some (tudo revisado), seleciona a primeira.
- Para a hora, o `RevisaoViewModel` passa a receber o `AgendaRepository` pela Factory e ouve `ouvirConsultasDoDia(medicoId, inicio, fim)` com o intervalo de hoje (`intervaloDoDia`), a mesma consulta que o Início e o Chat do médico já fazem (sem regra nem índice novo no Firestore). Combina com `tickerDeUmMinuto()`, para a hora sair da aba quando a consulta termina e o dia virar sem reabrir a tela. A montagem das abas fica numa função pura em `DocumentosRegras.kt`, com teste. Se esse fluxo falhar, as abas aparecem só com o nome (sem aviso: a hora é enfeite).
- "Consulta que ainda não terminou" é a **mesma regra de `consultaDoMomento`**: status ≠ `cancelada` e `dataHora + DURACAO_CONSULTA_MIN ≥ agora`.
- Card do documento (raio 18): título 16/700, "{paciente} · enviado {quando}" 13, `Etiqueta` ("Aguardando você" / "Confirmado" / "Corrigido por você"). Cada ponto numa caixa `VerdeResumo` raio 12 com texto 14, fonte 12 e o link **"Ver no documento"** 12/700 (abre o `VisualizadorDocumento` de hoje). "Sua observação (opcional)" 13/600 + caixa de texto (72 dp, raio 12). Botões "Corrigir" (contorno) e "Confirmar" (`BotaoPrimario`) lado a lado, 48 dp. Aviso 12 sobre a Res. CFM 2.454/2026.
- Paciente com mais de um documento pendente: os cards ficam empilhados sob a aba.
- Sem pendentes: `CardBase` "Nenhum resumo aguardando você" no lugar das abas e do card.
- **"JÁ REVISADOS" fica** (§5.2).

### 4.9 Agenda do médico (`MedicoAgenda.dc.html` + escolha A, §5.1)
- Detalhada na §5.1.

### 4.10 Telas de apoio (sem protótipo)
- `ChamadaEmBreveScreen` (aberta por "Entrar na chamada" e "Iniciar"): fundo `FundoApp`, `CardBase` com `ic_video` numa `CaixaIcone`, título `headlineSmall`, texto `bodyMedium` `CinzaTexto` e `BotaoPrimario` "Voltar". Mesmo comportamento de hoje.
- `TelaEmConstrucao`: mesmo formato (card + texto), sem cor fora da paleta.
- `VisualizadorDocumento`: continua com fundo preto e texto branco (padrão de visualizador de foto em tela cheia). É a **única exceção** à paleta da §3.1, e usa `Color.Black`/`Color.White`, não `Color(0x…)`.

## 5. O que o app tem a mais que o protótipo (decidido em 04/12)

### 5.1 Agenda do médico: hoje igual ao protótipo + outros dias (abordagem A)
Os apps de agenda médica testam três jeitos de mostrar o dia atual junto com os outros dias:
- **A — faixa de dias no topo, com o "hoje" igual ao protótipo.** Mesmo padrão da Doctoralia Pro, do iClinic e do Google Agenda. **Escolhida.**
- B — alternar "Hoje"/"Semana" (Feegow, Calendly). Descartada: duas telas para manter, e as vagas ficam a um toque a mais.
- C — tela igual à imagem com "Ver outros dias" numa folha que sobe (Doctolib Pro). Descartada: esconde demais o que o médico usa todo dia.

Layout:
```
Agenda de hoje                      [⎋]   ← "Agenda" quando o dia não é hoje
Sexta, 04/12 · 2 consultas · 2 vagas livres
[Sex 04][Sáb 05][Dom 06][Seg 07] →        ← FaixaDeDias do médico, bolinha nos dias com consulta
                                          ← link "Hoje" à direita da faixa quando outro dia está aberto
┌ AGORA · 09:30 ───────────────────────┐  ← só em hoje, quando existe consulta agora/próxima
│ [PACIENTE A]                          │     (card escuro do protótipo, igual)
│ ┌ Briefing do Goianinho ────────────┐ │
│ [ Ver resumo ]  [ ▶ Iniciar ]         │
└───────────────────────────────────────┘
PRÓXIMAS                                  ← "CONSULTAS" em outros dias
┌ 10:30  [PACIENTE B]                   ┐  ← card do protótipo: hora 15/700 (48 dp),
│        (Sem exames novos)             │     nome 15/600, Etiqueta, dica 12
│        {motivo ou dica}               │
└───────────────────────────────────────┘
┌ 14:00  Horário livre                  ┐  ← vaga livre: mesmo formato, fundo transparente,
└───────────────────────────────────────┘     borda tracejada CinzaBorda, texto CinzaTexto
┌ 15:30  Ocupado                        ┐  ← ItemOcupado: fundo NeutroFundo, texto CinzaTexto
```
- **Hoje:** o card escuro mostra a consulta marcada com `isAgora` (a atual ou a próxima, já calculada por `montarLinhaDoTempo`). Rótulo "AGORA · hh:mm" se ela já começou, "PRÓXIMA · hh:mm" se não (mesma regra `rotuloDaConsulta` do Início do médico). Essa consulta **sai da lista** embaixo. Em "PRÓXIMAS" ficam só os itens (consultas, vagas, ocupados) com hora depois dela; o que já passou some da tela de hoje. Sem consulta atual/próxima hoje: sem card escuro, e a lista mostra só os itens que ainda não passaram. O subtítulo conta o **dia inteiro** ("2 consultas · 2 vagas livres"), como hoje.
- **Outro dia:** sem card escuro; "CONSULTAS" lista tudo do dia em ordem de hora.
- O filtro "depois do card / ainda não passou" é uma função pura nova em `AgendaRegras.kt`, com teste.
- A hora de referência desse filtro (`horaAgora`, "HH:mm") entra no `AgendaMedicoUiState.Sucesso`, calculada no `AgendaViewModel` com **o mesmo `agora`** passado ao `montarLinhaDoTempo`, no tick de um minuto que já existe. Assim o estado muda a cada minuto e o que passou sai da tela sozinho; calcular `Date()` dentro da tela deixaria a hora parada até outra mudança de dados.
- Hoje, sem card escuro e sem nada restante (depois da última consulta): `CardBase` "Nada mais para hoje", nunca a tela em branco.
- Etiqueta da consulta: `resumoPendente == true` → `Alerta` "Resumo aguardando você"; `false` → `Ok` "Resumo em dia"; `null` (fila indisponível) → `Neutro` "Status indisponível" (PA-07 continua valendo).
- Dica (RF-29, Could): o `motivo` da consulta, se houver. Sem motivo, sem linha.
- Vazio: `CardBase` "Nenhuma consulta neste dia" + "Sem horários cadastrados para este dia" quando não há vagas.
- Some a linha do tempo atual (barra vertical + cards com faixa lateral).

### 5.2 "Já revisados" (Revisões)
Fica embaixo, sempre com todos os pacientes (não filtra pela aba), com o rótulo "JÁ REVISADOS" e linhas compactas iguais às de "ANTERIORES" em Documentos: caixa de ícone 40 dp, nome do documento, "{paciente} · dd/MM · TIPO" e a `Etiqueta` do status. A miniatura da foto sai da linha. Tocar abre o `VisualizadorDocumento`. Se a lista falhar, aparece o `AvisoErro` restilizado.

### 5.3 Horário nas bolhas do chat
Fica, discreto: 11 sp, alinhado à direita, embaixo do texto. Na bolha da IA, `CinzaTexto`; nas bolhas do paciente (verde) e do médico (escura), `TextoSobreVerde`.

### 5.4 Sair
Sai o botão de texto "Sair" do Início. Entra o `BotaoSair` no canto superior direito de **todas as abas** dos dois perfis:
- Telas com `CabecalhoTela` (Inícios, Documentos, Revisões, Agendas): à direita do título.
- Assistente do paciente: no cabeçalho branco, depois da etiqueta "Online", em `CinzaTexto`.
- Goianinho do médico: no cabeçalho escuro, em branco.

A ação é a mesma de hoje (`AuthRepository.sair()` + navegação de `sairDoApp`), agora num lugar só: o `sairDoApp` em `AppNavigation` chama `container.authRepository.sair()` antes de navegar. Cada tela recebe `onSair` pela navegação e só o repassa ao `BotaoSair`. As telas de Início deixam de chamar `viewModel.sair()`, e o `HomeViewModel.sair()`, que fica sem uso, sai.

## 6. Restrições
- Kotlin + Jetpack Compose + Material3 (o que o projeto já usa). Nenhuma dependência de produção nova além dos arquivos de fonte.
- **Nunca abrir emulador.** A conferência visual é feita no celular, via Wi-Fi, pelo usuário, e opcionalmente por capturas geradas no computador (§7).
- Repositórios, modelos, Firestore e `firestore.rules` **não mudam**. ViewModels e `*Regras.kt` não mudam, com uma exceção: dados que a tela nova precisa e ainda não estão no estado. São só três: abas da Revisão (§4.8), `horaAgora` na Agenda do médico (§5.1) e a remoção do `HomeViewModel.sair()` (§5.4). Esses dados entram como campos novos, calculados a partir de fluxos que já existem, com teste de unidade nas regras.
- Os testes atuais continuam passando (`./gradlew testDebugUnitTest`).
- Commits por tela: `style(<modulo>): layout do protótipo em <tela>`.

## 7. Como conferir
1. `./gradlew assembleDebug testDebugUnitTest` sem erro.
2. `@Preview` de cada tela com dados de exemplo iguais aos do protótipo (nomes com colchetes), para comparar lado a lado com o `.png`.
3. **Escolha minha:** testar o Roborazzi (só `testImplementation`, roda no JVM com Robolectric, sem emulador) para gerar um PNG de cada `@Preview` e comparar com `docs/telas/*.png`. Se não funcionar com o AGP 9.1 em até um passo do plano, fica só o `@Preview` + conferência no celular.
4. O usuário instala no celular e tira prints das mesmas telas para `docs/telas/depois/`.

## 8. Escolhas minhas (para conferir)
- Fonte empacotada em `res/font` em vez de "downloadable fonts" (funciona sem Google Play Services e sem internet no primeiro uso).
- Cor do dia selecionado: verde no paciente e escura no médico (a mesma cor de destaque de cada perfil no protótipo).
- Os "Anteriores" de Documentos expandem no lugar ao tocar, em vez de abrir outra tela.
- "Já revisados" sem miniatura da foto (a foto abre ao tocar).
- Card escuro do Início do médico sem consulta: mesmo tamanho, texto de vazio, sem botões.
- Texto do link Sair: só ícone, com `contentDescription` "Sair" para leitor de tela.
- RN-05 mantida em Documentos: com "Aguardando médico", a caixa do resumo mostra o aviso de espera em vez dos pontos (a imagem mostra os pontos, mas a regra vale mais).
- "Perguntar ao Goianinho sobre este exame" só abre a aba Assistente.
- Agenda de hoje do médico: a consulta do card escuro sai da lista e o que já passou some; o subtítulo conta o dia inteiro.
- Abas da Revisão: `RevisaoViewModel` ganha o `AgendaRepository` para mostrar a hora; ordem por hora da consulta de hoje; "Já revisados" não filtra pela aba.
- Fonte em 4 `.ttf` estáticos, não variável (capturas confiáveis no Robolectric).
- Nome no card escuro do Início do médico em 20 em vez de 19.
- Sair num lugar só (`sairDoApp`), sem `SairViewModel`.
- `VisualizadorDocumento` preto como única exceção à paleta.

## 9. O que fica para quem implementar
- Divisão exata dos componentes em arquivos dentro de `ui/comum/visual/`.
- Como passar `onSair` pela navegação (parâmetro em cada tela, a partir de `AppNavigation`).
- Ajustes de 1–2 dp para a fonte grande do sistema não cortar texto (H-06), sempre com rolagem ou quebra de linha, nunca altura fixa em texto.
