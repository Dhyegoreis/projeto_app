# Layout igual ao protótipo — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deixar as 9 telas (e o Cadastro) visualmente iguais ao protótipo, sem mudar o comportamento.

**Architecture:** Primeiro o sistema visual (fonte, cores, tipografia, componentes em `ui/comum/visual/`, barra inferior, ícone Sair). Depois cada tela é refeita sobre esses componentes, separando um `…Conteudo(estado, callbacks)` sem ViewModel para ter `@Preview` com os dados do protótipo. Só duas regras novas (Agenda do médico e abas da Revisão), cada uma com teste.

**Tech Stack:** Kotlin 2.0.21, Jetpack Compose (BOM 2024.09.00), Material3, Navigation Compose, JUnit 4. Roborazzi + Robolectric opcionais (só `testImplementation`).

**Spec:** `docs/superpowers/specs/2026-12-04-layout-prototipo-design.md` — leia o spec inteiro antes da Task 1. As medidas de cada tela estão em `docs/telas/prototipo/<Tela>.dc.html` (1 px = 1 dp/sp).

## Global Constraints

- **Nunca abrir emulador** (`emulator`, `adb emu`, AVD). Conferência: `@Preview`, capturas da Task 3 e o celular do usuário.
- Nenhuma cor fora da paleta da §3.1 do spec; nenhum `Color(0x…)` fora de `ui/theme/Color.kt`.
- Nenhum `fontSize`/`fontWeight` solto nas telas: use os estilos de `Type.kt` (§3.2). Exceções: o horário das bolhas (11 sp) e números de contador (22/20 sp), definidos uma vez no componente.
- ViewModels, `*Regras.kt` e repositórios não mudam, fora o que as Tasks 10 e 12 dizem.
- Alvos de toque ≥ 48 dp; todo ícone clicável com `contentDescription`; `widthIn(max = 600.dp)` no conteúdo das telas (RNF-04); texto nunca em altura fixa (H-06).
- Estados Carregando/Erro/Vazio e "Tentar de novo" de cada tela continuam existindo, restilizados.
- Commits: `style(<modulo>): …` para visual, `feat(<modulo>): …` para regra nova, sempre com `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- Ao fim de cada task: `./gradlew assembleDebug testDebugUnitTest` sem erro.

## Review Focus

1. **Fonte grande do sistema (escala 1.3):** chips, contadores, botões lado a lado e abas quebram linha ou rolam; nada é cortado. → cada task de tela inclui um `@Preview(fontScale = 1.3f)`.
2. **Nomes longos** ("Maria Aparecida dos Santos Figueiredo", "Dra. Ana Beatriz …") em cabeçalho, card escuro, aba da Revisão e linha de lista: quebram em até 2 linhas ou terminam em "…", sem empurrar o ícone Sair para fora. → previews com nome longo nas Tasks 6, 7, 11 e 12.
3. **Agenda de hoje depois da última consulta:** sem card escuro e lista vazia → aparece o `CardBase` "Nada mais para hoje", não uma tela em branco. → teste na Task 12.
4. **Revisão: confirmar o último documento da aba selecionada** → a seleção vai para a primeira aba que sobrou; sem nenhuma, o card de vazio. → teste na Task 10.
5. **Teclado aberto no chat:** o campo e os chips sobem com o teclado, e a barra inferior não fica por cima (`imePadding` que já existe continua). → conferência manual no celular, item na lista da Task 13.

---

### Task 1: Fonte, cores e tipografia

**Files:**
- Create: `app/src/main/res/font/plus_jakarta_sans.ttf`
- Modify: `app/src/main/java/com/goianinho/medicina/ui/theme/Color.kt`, `Type.kt`, `Theme.kt`

**Interfaces:**
- Produces: as cores da §3.1 do spec com os nomes exatos de lá (`BordaCard`, `BordaChip`, `VerdeBrilho`, `VerdeHalo`, `TextoSobreVerde`, `TextoSobreVerdeForte`, `AvatarFundo`, `AvatarAnel`, `AvatarBrilho`, `SegmentoFundo`, `NeutroFundo`, `CardEscuroInterno`, `AlertaBorda`, `AlertaPonto`, `CorrigidoFundo`, `CorrigidoTexto`, `FonteTexto`); `val PlusJakartaSans: FontFamily`; `Typography` com os 11 estilos da §3.2.

- [ ] **Step 1:** Baixe a fonte variável oficial (licença OFL) para o arquivo de fonte: `curl -L -o app/src/main/res/font/plus_jakarta_sans.ttf "https://github.com/google/fonts/raw/main/ofl/plusjakartasans/PlusJakartaSans%5Bwght%5D.ttf"`. Confira com `file app/src/main/res/font/plus_jakarta_sans.ttf` (esperado: "TrueType Font data").
- [ ] **Step 2:** Em `Type.kt`, defina `PlusJakartaSans` com 4 `Font(R.font.plus_jakarta_sans, weight = W, variationSettings = FontVariation.Settings(FontVariation.weight(W.weight)))` para 400/500/600/700, e `Typography` com a tabela da §3.2 (tamanho em sp, `lineHeight` = tamanho × altura de linha quando a tabela diz; `labelSmall` com `letterSpacing = 0.02.em`).
- [ ] **Step 3:** Em `Theme.kt`, preencha também `surfaceContainerLowest/Low/…/Highest` (= `Branco`), `surfaceVariant` (= `VerdeResumo`), `outlineVariant` (= `BordaCard`), `inverseSurface` (= `AzulNoite`), `inverseOnSurface` (= `Branco`) e `error`/`onError` (= `AlertaTexto`/`Branco`), para nada cair no lilás padrão.
- [ ] **Step 4:** `./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL.
- [ ] **Step 5:** Commit: `style(tema): fonte Plus Jakarta Sans, paleta e tipografia do protótipo`.

### Task 2: Ícones e componentes visuais compartilhados

**Files:**
- Create: `res/drawable/ic_goianinho.xml`, `ic_upload.xml`, `ic_camera.xml`, `ic_video.xml`, `ic_imagem.xml`, `ic_check.xml`, `ic_sair.xml`
- Create: `ui/comum/visual/Cards.kt`, `Botoes.kt`, `Etiqueta.kt`, `Cabecalho.kt`, `Campos.kt`, `Avatar.kt`, `Chips.kt`
- Modify: `ui/comum/AvisoErro.kt`, `ui/comum/EstadosDeTela.kt` (restilizar `TelaErro`/`TelaCarregando` com os componentes novos)
- Test: `app/src/test/java/com/goianinho/medicina/ui/comum/EtiquetaTest.kt`

**Interfaces** (pacote `com.goianinho.medicina.ui.comum.visual`):
- `enum class TipoEtiqueta { Alerta, Ok, Corrigido, Neutro }`
- `fun etiquetaDoDocumento(status: String, visaoMedico: Boolean): Pair<String, TipoEtiqueta>`
- `@Composable fun Etiqueta(texto: String, tipo: TipoEtiqueta, compacta: Boolean = false)`
- `@Composable fun CabecalhoTela(titulo: String, onSair: () -> Unit, subtitulo: String? = null, linhaAcima: String? = null, acao: (@Composable () -> Unit)? = null)`
- `@Composable fun BotaoSair(onSair: () -> Unit, tint: Color = CinzaTexto)`
- `@Composable fun CardBase(modifier: Modifier = Modifier, raio: Dp = 18.dp, padding: PaddingValues = PaddingValues(16.dp), onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit)`
- `enum class Destaque { Verde, Escuro }` + `@Composable fun CardDestaque(destaque: Destaque, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)`
- `@Composable fun LinhaLista(titulo: String, subtitulo: String, onClick: (() -> Unit)? = null, inicio: @Composable () -> Unit, fim: (@Composable () -> Unit)? = null)` e `@Composable fun CaixaIcone(@DrawableRes icone: Int, fundo: Color, tint: Color)`
- `@Composable fun RotuloSecao(texto: String, acao: String? = null, onAcao: (() -> Unit)? = null)`
- `@Composable fun BotaoPrimario / BotaoEscuro / BotaoContorno(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, @DrawableRes icone: Int? = null, altura: Dp = 52.dp)` e `BotaoSobreDestaque(texto, onClick, solido: Boolean, …)`
- `@Composable fun ChipSugestao(texto: String, onClick: () -> Unit)`, `ChipSobreVerde(texto, onClick)`
- `@Composable fun CampoComRotulo(rotulo: String, valor: String, onValor: (String) -> Unit, placeholder: String, senha: Boolean = false, erro: String? = null, teclado: KeyboardOptions = KeyboardOptions.Default)`
- `enum class EstiloAvatar { SobreVerde, Claro, Escuro }` + `@Composable fun AvatarGoianinho(tamanho: Dp = 44.dp, estilo: EstiloAvatar)`
- `@Composable fun SnackbarGoianinho(data: SnackbarData)` (fundo `AzulNoite`, texto branco, raio 12): todo `SnackbarHost` das telas passa a usá-lo em `snackbar = { SnackbarGoianinho(it) }`.

- [ ] **Step 1: Teste que falha** — `EtiquetaTest`:
```kotlin
@Test fun aguardandoPaciente() = assertEquals("Aguardando médico" to TipoEtiqueta.Alerta, etiquetaDoDocumento(StatusDocumento.AGUARDANDO_MEDICO, visaoMedico = false))
@Test fun aguardandoMedico() = assertEquals("Aguardando você" to TipoEtiqueta.Alerta, etiquetaDoDocumento(StatusDocumento.AGUARDANDO_MEDICO, visaoMedico = true))
@Test fun confirmado() = assertEquals("Confirmado" to TipoEtiqueta.Ok, etiquetaDoDocumento(StatusDocumento.CONFIRMADO, false))
@Test fun corrigidoPaciente() = assertEquals("Corrigido" to TipoEtiqueta.Corrigido, etiquetaDoDocumento(StatusDocumento.CORRIGIDO, false))
@Test fun corrigidoMedico() = assertEquals("Corrigido por você" to TipoEtiqueta.Corrigido, etiquetaDoDocumento(StatusDocumento.CORRIGIDO, true))
@Test fun arquivado() = assertEquals("Arquivado" to TipoEtiqueta.Neutro, etiquetaDoDocumento(StatusDocumento.ARQUIVADO, false))
@Test fun desconhecido() = assertEquals("Aguardando médico" to TipoEtiqueta.Alerta, etiquetaDoDocumento("xyz", false))
```
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "*EtiquetaTest"` → FAIL (não compila).
- [ ] **Step 3:** Implemente `etiquetaDoDocumento` e os componentes acima com as medidas da §3.3 do spec. Os ícones são `<vector>` 24×24 com `strokeWidth="1.8"`, pontas redondas e `strokeColor="#FF000000"` (a cor vem do `tint`). Copie os `path d=` dos SVGs: `ic_goianinho` de `Main.dc.html`, `ic_upload`/`ic_camera`/`ic_imagem` de `Documentos.dc.html`, `ic_video` de `Agenda.dc.html`, `ic_check` de `Home.dc.html`. `ic_sair`: `M15 4h4v16h-4` + `M10 8l-4 4 4 4` + `M6 12h10`. Para o brilho do avatar, use `Modifier.shadow(…, spotColor = AvatarBrilho, ambientColor = AvatarBrilho)` sobre o círculo + `border(4.dp, anel, CircleShape)` por fora.
- [ ] **Step 4:** `./gradlew testDebugUnitTest --tests "*EtiquetaTest"` → PASS. Crie `ui/comum/visual/PreviewComponentes.kt` com um `@Preview` mostrando todos os componentes.
- [ ] **Step 5:** Commit: `style(comum): componentes visuais e ícones do protótipo`.

### Task 3: Capturas sem emulador (Roborazzi) — com saída

**Files:**
- Modify: `gradle/libs.versions.toml`, `app/build.gradle.kts`
- Create: `app/src/test/java/com/goianinho/medicina/ui/CapturasTest.kt`

**Interfaces:**
- Produces: `./gradlew recordRoborazziDebug` grava PNGs em `app/build/outputs/roborazzi/`; cada task de tela adiciona um teste `@Test fun <tela>() = captureRoboImage("…/<nn>-<tela>.png") { <Tela>Preview() }` com `@Config(qualifiers = "w390dp-h844dp-xxhdpi")`.

- [ ] **Step 1:** Adicione `testImplementation` de `io.github.takahirom.roborazzi:roborazzi-compose`, `org.robolectric:robolectric` e `androidx.compose.ui:ui-test-junit4`, o plugin `io.github.takahirom.roborazzi` e `testOptions.unitTests.isIncludeAndroidResources = true`. Use as versões estáveis mais recentes compatíveis com AGP 9.1.
- [ ] **Step 2:** `CapturasTest` com `@RunWith(AndroidJUnit4::class)`, `@GraphicsMode(GraphicsMode.Mode.NATIVE)` e um teste que captura o `@Preview` da Task 2.
- [ ] **Step 3:** `./gradlew recordRoborazziDebug` → gera o PNG. Abra o PNG com a ferramenta Read e confira se a fonte é a Plus Jakarta Sans e se as cores batem.
- [ ] **Step 4 (saída):** se em uma tentativa honesta (incluindo trocar versões uma vez) não funcionar com o AGP 9.1, desfaça as mudanças desta task, registre o erro em uma linha no fim deste plano e siga só com `@Preview` + celular. Nas tasks de tela, os passos "captura" passam a ser "conferir o `@Preview`".
- [ ] **Step 5:** Commit: `test(ui): capturas de tela sem emulador (Roborazzi)`.

### Task 4: Barra inferior e Sair em todas as abas

**Files:**
- Modify: `ui/home/BarraInferior.kt`, `navigation/AppNavigation.kt`
- Modify (só a assinatura + `BotaoSair` provisório no topo, até a task de cada tela): `ChatPacienteScreen.kt`, `ChatMedicoScreen.kt`, `DocumentosScreen.kt`, `RevisaoScreen.kt`, `AgendaPacienteScreen.kt`, `AgendaMedicoScreen.kt`

**Interfaces:**
- Produces: todas as telas de aba recebem `onSair: () -> Unit`, e `DocumentosScreen` também `onAbrirChat: () -> Unit`. Em `AppNavigation`, `onSair = { navController.sairDoApp(abasX.map { it.rota }) }` e `onAbrirChat = { navController.irParaAba(Rotas.CHAT_PACIENTE, Rotas.HOME_PACIENTE) }`. Telas que têm ViewModel com `sair()` chamam `viewModel.sair()` antes de `onSair()`. As que não têm usam `AppContainer.authRepository` via um `SairViewModel` mínimo (`ui/comum/SairViewModel.kt`, `fun sair()` delega ao `AuthRepository`).

- [ ] **Step 1:** Reescreva `BarraInferior` sem `NavigationBar` (§3.3: `Row` de 4 colunas iguais, fundo branco, `HorizontalDivider` 1 dp `BordaCard` no topo, padding 8/8/16 + `navigationBarsPadding()`, ícone 22 dp, rótulo `labelSmall` 12; ativo `VerdePrincipal`/700, inativo `CinzaTexto`/600; cada item com `Modifier.selectable(role = Role.Tab)`, altura ≥ 48 dp).
- [ ] **Step 2:** Adicione `onSair` (e `onAbrirChat` em Documentos) nas telas e ligue-os em `AppNavigation`.
- [ ] **Step 3:** Captura `00-barra.png` do Preview da barra (as duas versões, Início ativo) e compare com o rodapé de `docs/telas/02-inicio-paciente.png`.
- [ ] **Step 4:** `./gradlew assembleDebug testDebugUnitTest` → OK.
- [ ] **Step 5:** Commit: `style(navegacao): barra inferior do protótipo e Sair em todas as abas`.

### Task 5: Login e Cadastro

**Files:** Modify `ui/login/LoginScreen.kt`, `ui/login/SeletorPerfil.kt`, `ui/login/CadastroScreen.kt`

**Interfaces:** Consumes `CampoComRotulo`, `BotaoPrimario`, `BotaoContorno` (Task 2). Produces `LoginConteudo(state: LoginUiState, …callbacks)` e `CadastroConteudo(state, …)` sem ViewModel, mais `LoginPreview()`/`CadastroPreview()`.

- [ ] **Step 1:** Separe `LoginConteudo`/`CadastroConteudo` e refaça o visual conforme a §4.1 e `Main.dc.html`. O logo é um `Box` 56 dp, raio 18, com borda externa de 6 dp `VerdeHalo` e `ic_goianinho` 28 dp. O `SeletorPerfil` usa `SegmentoFundo` (some o `Color(0xFFE0EAE7)`). O rodapé "Ainda não tem conta? **Criar conta**" vai para o fim da tela (`Spacer(Modifier.weight(1f))` dentro de uma coluna com `verticalScroll` + `height(IntrinsicSize…)`, ou `fillMaxHeight` com rolagem).
- [ ] **Step 2:** Captura `01-login.png` (+ `01b-cadastro.png`, + `fontScale = 1.3f`) e compare com `docs/telas/01-login.png`. Corrija até bater.
- [ ] **Step 3:** `./gradlew assembleDebug testDebugUnitTest` → OK.
- [ ] **Step 4:** Commit: `style(login): layout do protótipo em Login e Cadastro`.

### Task 6: Início do paciente

**Files:** Modify `ui/home/HomePacienteScreen.kt`

**Interfaces:** Consumes `CabecalhoTela`, `CardDestaque(Verde)`, `AvatarGoianinho(SobreVerde)`, `ChipSobreVerde`, `CardBase`, `RotuloSecao`, `LinhaLista`, `CaixaIcone` (Task 2). Produces `HomePacienteConteudo(s: HomeUiState.Paciente, …callbacks)` + previews (dados do protótipo; nome longo; `fontScale = 1.3f`).

- [ ] **Step 1:** Refaça conforme a §4.2 e `Home.dc.html`. O botão do campo usa `ic_mic`. A caixa de ícone do acompanhamento segue a tabela de status da §4.2. Sai o `TextButton("Sair")`.
- [ ] **Step 2:** Captura `02-inicio-paciente.png` e compare com `docs/telas/02-inicio-paciente.png`.
- [ ] **Step 3:** `./gradlew assembleDebug testDebugUnitTest` → OK.
- [ ] **Step 4:** Commit: `style(home): layout do protótipo no Início do paciente`.

### Task 7: Início do médico

**Files:** Modify `ui/home/HomeMedicoScreen.kt`

**Interfaces:** Produces `HomeMedicoConteudo(s: HomeUiState.Medico, …)` + previews (com consulta; **sem consulta**; nome longo; `fontScale = 1.3f`).

- [ ] **Step 1:** Refaça conforme a §4.6 e `MedicoHome.dc.html`. O contador "para revisar" usa `AlertaFundo` + borda `AlertaBorda`. Sem consulta, o card escuro fica do mesmo tamanho, com "HOJE", "Nenhuma consulta marcada" e "Quando um paciente marcar, o briefing aparece aqui.". Linhas de "Precisa de você" com bolinha de 10 dp. Campo "Pergunte ao Goianinho…" com botão `AzulNoite` + `ic_goianinho`.
- [ ] **Step 2:** Captura `06-inicio-medico.png` e compare com `docs/telas/06-inicio-medico.png`.
- [ ] **Step 3:** `./gradlew assembleDebug testDebugUnitTest` → OK.
- [ ] **Step 4:** Commit: `style(home): layout do protótipo no Início do médico`.

### Task 8: Chats (paciente e médico)

**Files:** Modify `ui/chat/BolhaMensagem.kt`, `ui/chat/ChatConteudo.kt`, `ui/chat/ChatPacienteScreen.kt`, `ui/chat/ChatMedicoScreen.kt`. Create `ui/comum/visual/CampoMensagem.kt`.

**Interfaces:**
- Produces `@Composable fun CampoMensagem(texto: String, onTexto: (String) -> Unit, placeholder: String, podeEnviar: Boolean, onEnviar: () -> Unit, onVoz: () -> Unit, corEnviar: Color)` (campo 48 dp raio 24, depois enviar 48 dp cheio, depois microfone 48 dp com borda; desabilitado = `corEnviar` com 40% de opacidade).
- `BolhaMensagem` ganha `corUsuario: Color` (paciente `VerdePrincipal`, médico `AzulNoite`) e mantém o horário (§5.3: 11 sp; `CinzaTexto` na IA, `TextoSobreVerde` na do usuário).

- [ ] **Step 1:** Refaça conforme a §4.3/§4.7 e `Chat.dc.html`/`MedicoChat.dc.html`: cabeçalhos (branco com "Online" + Sair `CinzaTexto` / `AzulNoite` com Sair branco), faixa de contadores do médico, raios assimétricos 18/18/4/18 e 18/18/18/4, largura máxima 78% e 84% (86% no médico), caixa de fonte, chips `ChipSugestao`.
- [ ] **Step 2:** Previews com as mensagens do protótipo (copiar o `messages` do `.dc.html`). Captura `03-chat-paciente.png` e `07-chat-medico.png`; compare com as imagens.
- [ ] **Step 3:** `./gradlew assembleDebug testDebugUnitTest` → OK (os `ChatRegrasTest` continuam passando).
- [ ] **Step 4:** Commit: `style(chat): layout do protótipo nos chats do paciente e do médico`.

### Task 9: Documentos

**Files:** Modify `ui/documentos/DocumentosScreen.kt`

**Interfaces:** Consumes `etiquetaDoDocumento(…, visaoMedico = false)`, `LinhaLista`, `Etiqueta`, `BotaoPrimario`/`BotaoContorno` com ícone. Produces `DocumentosConteudo(state: DocumentosUiState, nomeMedico: String, onEnviarArquivo, onTirarFoto, onAbrirChat, …)` + previews (mais recente "Aguardando"; mais recente "Confirmado" com 3 pontos; "Corrigido" com observação; lista vazia; `fontScale = 1.3f`).

- [ ] **Step 1:** Refaça conforme a §4.4 e `Documentos.dc.html`: botões lado a lado (cada um `Modifier.weight(1f)`); card aberto do mais recente; caixa "Resumo do Goianinho" com o conteúdo da regra RN-05 da §4.4 (aguardando → "Aguardando revisão do {nomeDoMedico(nome)}"; arquivado → "Este documento foi arquivado."; corrigido → linha `CorrigidoTexto` + pontos + "Observação do médico"); link "Perguntar ao Goianinho sobre este exame" → `onAbrirChat`. "ANTERIORES" com `LinhaLista`; tocar alterna aberto/fechado no lugar (`rememberSaveable` com o id).
- [ ] **Step 2:** Captura `04-documentos.png` (preview "Aguardando" com pontos ocultos e preview "Confirmado") e compare com `docs/telas/04-documentos.png`.
- [ ] **Step 3:** `./gradlew assembleDebug testDebugUnitTest` → OK.
- [ ] **Step 4:** Commit: `style(documentos): layout do protótipo em Documentos`.

### Task 10: Revisões — abas por paciente

**Files:**
- Modify: `ui/documentos/DocumentosRegras.kt`, `ui/documentos/RevisaoViewModel.kt`, `ui/documentos/RevisaoScreen.kt`
- Test: `app/src/test/java/com/goianinho/medicina/ui/documentos/AbasRevisaoTest.kt`

**Interfaces:**
- Produces: `data class AbaRevisao(val pacienteId: String, val rotulo: String)`; `internal fun abasDaRevisao(pendentes: List<Documento>, nomes: Map<String, String>, consultasHoje: List<Consulta>, agora: Date): List<AbaRevisao>`; `internal fun abaValida(selecionada: String?, abas: List<AbaRevisao>): String?`.
- `RevisaoUiState` ganha `abas: List<AbaRevisao>` e `abaSelecionada: String?`; `RevisaoViewModel` ganha `agenda: AgendaRepository` (Factory: `app.container.agendaRepository`) e `fun selecionarAba(pacienteId: String)`.
- "Consulta que ainda não terminou" = `dataHora + 30 min > agora` (status ≠ `cancelada`).

- [ ] **Step 1: Teste que falha** — `AbasRevisaoTest` (helper `doc(pac, segundos)` e `consulta(pac, "HH:mm")` no próprio teste):
```kotlin
@Test fun rotuloComHora() = assertEquals(listOf(AbaRevisao("a", "Ana · 09:30")), abasDaRevisao(listOf(doc("a", 1)), mapOf("a" to "Ana"), listOf(consulta("a", "09:30")), agora("08:00")))
@Test fun semConsultaSoNome() = assertEquals("Bia", abasDaRevisao(listOf(doc("b", 1)), mapOf("b" to "Bia"), emptyList(), agora("08:00")).single().rotulo)
@Test fun consultaTerminadaSoNome() = assertEquals("Ana", abasDaRevisao(listOf(doc("a", 1)), mapOf("a" to "Ana"), listOf(consulta("a", "07:00")), agora("08:00")).single().rotulo)
@Test fun duasConsultasPegaAMaisCedoQueNaoTerminou() = assertEquals("Ana · 10:00", abasDaRevisao(listOf(doc("a", 1)), mapOf("a" to "Ana"), listOf(consulta("a", "14:00"), consulta("a", "10:00")), agora("08:00")).single().rotulo)
@Test fun umaAbaPorPaciente() = assertEquals(1, abasDaRevisao(listOf(doc("a", 1), doc("a", 2)), mapOf("a" to "Ana"), emptyList(), agora("08:00")).size)
@Test fun ordemHoraDepoisDocMaisAntigo() = assertEquals(listOf("c", "a", "b", "d"), abasDaRevisao(listOf(doc("b", 5), doc("d", 9), doc("a", 1), doc("c", 7)), mapOf(), listOf(consulta("a", "14:00"), consulta("c", "09:30")), agora("08:00")).map { it.pacienteId })
@Test fun semNomeUsaPaciente() = assertEquals("Paciente", abasDaRevisao(listOf(doc("x", 1)), emptyMap(), emptyList(), agora("08:00")).single().rotulo)
@Test fun selecaoQueSumiuVaiParaPrimeira() = assertEquals("b", abaValida("a", listOf(AbaRevisao("b", "B"), AbaRevisao("c", "C"))))
@Test fun selecaoQueExisteFica() = assertEquals("c", abaValida("c", listOf(AbaRevisao("b", "B"), AbaRevisao("c", "C"))))
@Test fun semAbasNulo() = assertNull(abaValida("a", emptyList()))
```
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "*AbasRevisaoTest"` → FAIL (não compila).
- [ ] **Step 3:** Implemente as duas funções. No ViewModel, combine os pendentes que já existem com `agenda.ouvirConsultasDoDia(medicoId, inicioDeHoje, fimDeHoje)` (use o mesmo cálculo de "hoje" que o `AgendaViewModel`; se o fluxo falhar, siga com `emptyList()` e `Log.e`), além de `selecionarAba`. Sem aviso na tela.
- [ ] **Step 4:** `./gradlew testDebugUnitTest --tests "*AbasRevisaoTest"` → PASS.
- [ ] **Step 5:** Refaça `RevisaoScreen` conforme a §4.8 e a §5.2 (`RevisaoConteudo(state, …)` + previews com 3 abas; vazio; nome longo; `fontScale = 1.3f`). "Ver no documento" em cada ponto abre o `VisualizadorDocumento` atual. "JÁ REVISADOS" usa `LinhaLista` + `etiquetaDoDocumento(…, visaoMedico = true)`, sem miniatura; tocar abre o visualizador.
- [ ] **Step 6:** Captura `08-revisao.png` e compare com `docs/telas/08-revisao.png`. `./gradlew assembleDebug testDebugUnitTest` → OK.
- [ ] **Step 7:** Commit: `feat(documentos): abas por paciente na Revisão com layout do protótipo`.

### Task 11: Agenda do paciente + FaixaDeDias

**Files:** Modify `ui/agenda/SeletorDeDias.kt` (vira a `FaixaDeDias`), `ui/agenda/AgendaPacienteScreen.kt`

**Interfaces:**
- Produces `@Composable fun FaixaDeDias(dias: List<DiaAgenda>, selecionado: String, onSelecionar: (String) -> Unit, corSelecionado: Color, diasComMarca: Set<String> = emptySet())`: chips de 64 dp, raio 14, largura = (largura disponível − 3 × 8 dp) / 4, `LazyRow`, bolinha de 6 dp `VerdePrincipal` embaixo dos dias de `diasComMarca`.
- Produces `AgendaPacienteConteudo(estado: AgendaPacienteUiState.Sucesso, …)` + previews.

- [ ] **Step 1:** Refaça conforme a §4.5 e `Agenda.dc.html`. "Confirmar …" é um `BotaoEscuro`, que desabilitado mostra "Escolha um horário". "Sem horários livres neste dia. Escolha outro dia." fica dentro de um `CardBase`.
- [ ] **Step 2:** Captura `05-agenda.png` (com um horário selecionado) e compare com `docs/telas/05-agenda.png`.
- [ ] **Step 3:** `./gradlew assembleDebug testDebugUnitTest` → OK.
- [ ] **Step 4:** Commit: `style(agenda): layout do protótipo na Agenda do paciente`.

### Task 12: Agenda do médico (abordagem A)

**Files:**
- Modify: `ui/agenda/AgendaRegras.kt`, `ui/agenda/AgendaMedicoScreen.kt`
- Test: `app/src/test/java/com/goianinho/medicina/ui/agenda/AgendaRegrasTest.kt` (casos novos)

**Interfaces:**
- Produces: `internal data class VisaoDoDia(val destaque: ItemConsulta?, val lista: List<ItemAgenda>)` e `internal fun visaoDoDia(itens: List<ItemAgenda>, eHoje: Boolean, horaAgora: String): VisaoDoDia`. Hoje: `destaque` = o item com `isAgora`; `lista` = os itens com `hora` > `destaque.hora` (sem destaque: os itens com `hora` ≥ `horaAgora`). Outro dia: `destaque = null`, `lista = itens`.
- Consumes `FaixaDeDias(corSelecionado = AzulNoite, diasComMarca = dias com consultasPorDia > 0)` (Task 11), `rotuloDaConsulta` (`ui/comum/ConsultaDoMomento.kt`) e `CardDestaque(Escuro)`.

- [ ] **Step 1: Testes que falham** (`c(hora, agora)` cria `ItemConsulta`, `v(hora)` cria `ItemVagaLivre`, `o(hora)` cria `ItemOcupado`):
```kotlin
@Test fun hojeDestaqueSaiDaLista() { val r = visaoDoDia(listOf(c("08:00"), c("09:30", agora = true), v("10:00"), c("14:00")), eHoje = true, horaAgora = "09:40"); assertEquals("09:30", r.destaque?.hora); assertEquals(listOf("10:00", "14:00"), r.lista.map { it.hora }) }
@Test fun hojeSemDestaqueEscondePassado() = assertEquals(listOf("15:00"), visaoDoDia(listOf(o("08:00"), v("15:00")), true, "09:00").lista.map { it.hora })
@Test fun hojeDepoisDaUltima() { val r = visaoDoDia(listOf(c("08:00")), true, "18:00"); assertNull(r.destaque); assertTrue(r.lista.isEmpty()) }
@Test fun outroDiaListaTudo() { val r = visaoDoDia(listOf(c("08:00", agora = false), v("09:00")), eHoje = false, horaAgora = "23:00"); assertNull(r.destaque); assertEquals(2, r.lista.size) }
```
- [ ] **Step 2:** `./gradlew testDebugUnitTest --tests "*AgendaRegrasTest"` → FAIL.
- [ ] **Step 3:** Implemente `visaoDoDia` (comparar "HH:mm" como texto funciona, porque o formato é fixo).
- [ ] **Step 4:** `./gradlew testDebugUnitTest --tests "*AgendaRegrasTest"` → PASS.
- [ ] **Step 5:** Refaça `AgendaMedicoScreen` conforme a §5.1 e `MedicoAgenda.dc.html`:
  - Título "Agenda de hoje" ou "Agenda". Subtítulo "{Dia da semana}, dd/MM · " + `estado.resumo`.
  - `FaixaDeDias` e o link "Hoje" (`labelMedium` `VerdePrincipal`) quando `!eHoje`.
  - Card escuro com rótulo `"${rotuloDaConsulta(consulta)} · ${hora}"`, nome 20/700, caixa "Briefing do Goianinho" (`CardEscuroInterno`, raio 12) e "Ver resumo"/"Iniciar" com `ic_video`.
  - `RotuloSecao("PRÓXIMAS" | "CONSULTAS")`. Linhas: consulta = hora 15/700 em 48 dp, nome 15/600, `Etiqueta(compacta = true)` ("Resumo aguardando você"/Alerta, "Resumo em dia"/Ok, "Status indisponível"/Neutro), motivo 12. Vaga = borda tracejada `CinzaBorda` (`drawBehind` com `PathEffect.dashPathEffect`), "Horário livre". Ocupado = `NeutroFundo`, "Ocupado".
  - Vazios: hoje sem nada restante → `CardBase` "Nada mais para hoje". Outro dia sem itens → "Nenhuma consulta neste dia" / "Sem horários cadastrados para este dia".
  - Some a linha do tempo atual (barra vertical, faixa lateral e o `Quadruple`).
  - O `ItemConsulta` não guarda o `Timestamp`. Para o rótulo AGORA/PRÓXIMA, compare `destaque.hora` com `horaAgora` (mesma regra de `rotuloDaConsulta`: hora ≤ agora → "AGORA").
- [ ] **Step 6:** Previews: hoje com o card + 4 próximas do protótipo (copie os `rows` de `MedicoAgenda.dc.html`); outro dia com vagas; hoje depois da última; `fontScale = 1.3f`. Captura `09-agenda-medico.png` e compare com `docs/telas/09-agenda-medico.png`.
- [ ] **Step 7:** `./gradlew assembleDebug testDebugUnitTest` → OK.
- [ ] **Step 8:** Commit: `feat(agenda): Agenda do médico com o hoje do protótipo e os outros dias`.

### Task 13: Varredura final e entrega para o celular

**Files:** Modify os `doc.md` dos módulos (seção de estado visual, uma linha cada) e `README.md`, se ele cita telas.

- [ ] **Step 1:** `grep -rn "Color(0x" app/src/main/java | grep -v ui/theme` → nenhuma linha. `grep -rn "fontSize = " app/src/main/java/com/goianinho/medicina/ui | grep -v "ui/theme\|ui/comum/visual"` → só o horário das bolhas, se ele não estiver no componente.
- [ ] **Step 2:** `grep -rn "NavigationBar\b\|TopAppBar\|OutlinedTextField" app/src/main/java` → nenhuma linha (todos trocados pelos componentes).
- [ ] **Step 3:** `./gradlew assembleDebug testDebugUnitTest` → OK; com a Task 3 ativa, também `./gradlew recordRoborazziDebug` e uma folha de comparação `docs/telas/depois/` com as capturas finais.
- [ ] **Step 4:** Lista para o usuário conferir no celular, via Wi-Fi: as 10 telas; fonte grande do sistema; teclado aberto nos dois chats (Review Focus 5); Sair em cada aba; confirmar o último documento de uma aba da Revisão; Agenda do médico em hoje e em outro dia.
- [ ] **Step 5:** Commit: `docs: estado visual das telas após o layout do protótipo`.
