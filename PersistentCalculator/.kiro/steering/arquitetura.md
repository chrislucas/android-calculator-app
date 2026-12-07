---
inclusion: always
---

# Arquitetura obrigatória da Calculadora Persistente

> Arquitetura de referência para **todo** código do projeto PersistentCalculator, implementado conforme as specs em `.kiro/specs/` (índice em `.kiro/specs/README.md`). Segue a imagem [`docs/arch_android.jpeg`](../../docs/arch_android.jpeg) ("Scalable Android App Architecture for Jetpack Compose": Clean Architecture + MVVM + modularização por feature) no estágio **1 — Small App, módulo único organizado por pacotes**, com a camada de apresentação no estilo **MVVM + MVI** (State / Event / Effect). Toda tarefa das specs segue este documento.

> **DI é Koin. Não use Hilt nem Dagger** (nem `@Inject`, `@HiltViewModel`, `@AndroidEntryPoint`, KSP para DI). A versão original da imagem citava Hilt; ela foi editada para Koin, por decisão do autor (§3.1).

## 1. Princípios

- **Módulo de app único (`:app`), organização por PACOTES** (estágio "Small App" da imagem). Os convention plugins ficam num build incluído à parte, `build-logic/`. Nada de `:core:*`/`:feature:*` como módulos Gradle nesta fase.
- **Pronto para modularizar sem reescrever**: os pacotes espelham o que seriam módulos (`core/*`, `feature/*`). Valem as mesmas regras de dependência que valeriam entre módulos.
- **Feature-first + Clean Architecture dentro de cada feature**: `data/ domain/ presentation/`.
- **Fluxo unidirecional (UDF)**: `View → ViewModel → (UseCase, só se a regra for compartilhada) → Repository → Data Source → volta ao ViewModel → View`.
- **UseCase só para regra compartilhada entre ViewModels** (política do projeto). O ViewModel injeta direto a **interface do repositório** ou a classe de domínio pura de que precisa (`ExpressionEngine`, `ExpressionEditor`, `FunctionSampler`). Um **UseCase** (`operator fun invoke`, sem estado, nomeado como verbo) só é criado quando uma **regra de negócio é usada por 2+ ViewModels**: ela sai dos ViewModels e vai para um UseCase do qual ambos dependem, em `domain/usecase` do lugar comum (`core.<x>.domain.usecase` se for entre features). **Delegação pura a repositório** (observar, buscar por id, gravar, apagar) **nunca** vira UseCase, mesmo que dois ViewModels a usem: isso não é regra. Regra de uma tela só fica num helper/classe de domínio pura da própria feature, testada isoladamente. O repositório orquestra as próprias fontes de dados (ex.: Room + fita em memória). Cada `design.md` registra a decisão na seção "Decisões de UseCase".
- **Exponha só o necessário** (prefira `internal`). A API pública de uma feature é: o destino de navegação (`navigation/<Feature>Navigation.kt`) e o módulo Koin (`di/<Feature>Module.kt`).
- **Código compartilhado vai para `core`**; uma feature **não** importa outra.
- **UI burra**: nenhuma regra de negócio em `@Composable`.
- **Repositórios por interface** no domínio; implementação na camada de dados.
- **Nomes sugestivos.** Nada de `a`, `b`, `t` soltos em cálculos: `leftOperand`, `exponent`, `samplesPerPixel`, `viewportWidth`. Índice `i`/`index` é aceitável. Números mágicos viram `const val` com nome (`MAX_SIGNIFICANT_DIGITS = 12`, `DRAW_ANIMATION_MILLIS = 800`).

## 2. Tech stack

| Camada | Tecnologia | Observação |
|---|---|---|
| UI | Jetpack Compose + Material 3 | Tema próprio (`PersistentCalculatorTheme`) claro e escuro, cores por papel em `CalculatorTheme.colors` (spec 13), edge-to-edge |
| DI | **Koin** (BOM `koin-bom`: `koin-android`, `koin-androidx-compose`, `koin-test`, `koin-test-junit4`) | Decisão do autor. Sem KSP para DI. **Nunca** Hilt/Dagger |
| Banco | **Room** (+ KSP), schema exportado, sem migração destrutiva | Spec 05. **Um banco por dono**: `CalculatorDatabase` (`core.database`) para dados compartilhados entre features; dados de uma feature só ficam num banco **da própria feature** (`graph.db` em `feature.graph.data.local`, spec 12), porque `core` não importa `feature` e a feature continua extraível para um módulo sem migração no banco das operações |
| Preferências | **DataStore Preferences** | Um só arquivo (`core.datastore`); chaves com o prefixo do dono: `calculator_` (spec 04), `theme_` (spec 13), `graph_` (viewport, modo de ângulo e **Analisar**, spec 12) |
| Assíncrono | Kotlin Coroutines + Flow | Dispatchers injetados por qualificador |
| Navegação | **Navigation Compose** com rotas tipadas (`@Serializable`) | Como na imagem |
| Números | `java.math.BigDecimal` (calculadora) e `Double` (gráficos) | Ver §6 |
| Gráficos | Compose `Canvas` + `Animatable` + gestos do Compose | Sem biblioteca de gráficos externa |
| Testes | JUnit4 + MockK + kotlinx-coroutines-test + Robolectric + Compose UI Test | **Sem Turbine**; JUnit5 sai na spec 01 |
| Qualidade | detekt + ktlint (+ regras Compose) + Android Lint via **`build-logic`** | Spec 00 |

As versões vivem em `gradle/libs.versions.toml` (fonte única, também lida pelo `build-logic`). Nenhuma dependência é declarada com string literal no `build.gradle.kts`.

## 3. Pacotes e camadas

Pacote base: `com.br.persistentcalculator`.

```
com.br.persistentcalculator/
├── app/                          # composição: único lugar que conhece todas as features
│   ├── PersistentCalculatorApp.kt  # startKoin { androidContext(this); modules(appModules) }
│   ├── AppModules.kt               # coreModules + módulos das features
│   └── AppNavHost.kt               # NavHost agregando os destinos das features
├── MainActivity.kt               # enableEdgeToEdge, setContent { AppTheme { Scaffold { AppNavHost() } } }
├── core/
│   ├── designsystem/             # tema (CalculatorColors, paletas), revelação circular, tipografia, componentes base
│   ├── ui/                       # CollectEffects, SemanticsTags, format/ (formatação de números para exibição)
│   ├── navigation/               # rotas @Serializable (sem NavHost)
│   ├── common/                   # DispatcherNames, ScopeNames, TimeProvider/IdProvider (relógio, UUID)
│   ├── di/                       # módulos Koin de infraestrutura (dispatchers, providers, escopo de aplicação)
│   ├── database/                 # CalculatorDatabase (Room) e databaseModule (Koin)
│   ├── datastore/                # DataStore<Preferences> único
│   ├── expression/               # MOTOR de expressões (domínio puro): lexer, validador, Shunting Yard, avaliador RPN
│   ├── operation/                # domínio + dados compartilhados de Operation (usado por calculator e history)
│   └── testing/                  # MainDispatcherRule, FakeTimeProvider, FakeIdProvider, fakes de repositório
└── feature/
    ├── calculator/               # visor, teclados básico e científico, desfazer/refazer, fita da sessão
    ├── history/                  # lista de operações, detalhe, cadeia (linhagem), continuar
    ├── theme/                    # tema claro/escuro: preferência, ThemeViewModel, AppTheme (sem destino; usado pela MainActivity)
    └── graph/                    # plotagem interativa e análise de funções
        ├── data/                 # repository/, local/ (Room/DataStore), mapper/
        ├── domain/               # model/, repository/ (interfaces), usecase/ (só regra compartilhada entre ViewModels)
        ├── presentation/         # screen/, component/, state/, event/, effect/, viewmodel/, mapper/
        ├── navigation/           # <Feature>Navigation.kt: NavGraphBuilder.<feature>Destination(...)
        └── di/                   # módulo Koin da feature
```

Fora do pacote, na raiz do projeto Gradle: `build-logic/` (convention plugins; substitui o `buildSrc/` da imagem por ser um build incluído com cache melhor), `config/` (detekt, lint), `docs/`, `.githooks/`, `scripts/`. A CI fica em `../.github/workflows/` (raiz do repositório git, um nível acima).

**Regras de dependência (nunca invertê-las):**
- `presentation → domain`; `data → domain`; `domain` não depende de `data` nem de `presentation` e **não importa `android.*`, `R`, Compose, Room nem Koin** (construtores simples; a ligação fica nos módulos Koin em `di/`).
- `core` não importa `feature` nem `app`. Por isso o `AppNavHost` fica em `app`.
- `feature.<a>` nunca importa `feature.<b>`. O que for comum sobe para `core` (por isso `Operation` vive em `core.operation`: calculadora grava, histórico lê).
- `core.expression` é **Kotlin puro** (JVM), sem Android: é o candidato natural ao primeiro módulo `:core:expression` quando o projeto crescer.

### 3.1 Alinhamento com a imagem e desvios intencionais

| Imagem | Aqui | Motivo |
|---|---|---|
| `buildSrc/` | `build-logic/` (build incluído) | Pedido explícito; cache incremental melhor; mesmo propósito |
| `core/network` | ausente | App offline. Criar só se surgir rede |
| `NavHost` em `core/navigation` | rotas em `core.navigation`, host em `app` | O host conhece todas as telas; `core` não pode importar `feature` |
| `data/remote` | `data/local` | Persistência local |
| `core` só infraestrutura | `core.expression` e `core.operation` são domínio compartilhado | Usados por 2+ features; uma feature não importa outra |
| `presentation/` sem mapper | `presentation/mapper/` opcional | Formatar UI model fora do Composable |
| ViewModel com LiveData **ou** StateFlow | **só `StateFlow`** (estado) e **`Channel`** (efeitos) | Padrão MVI pedido |
| Hilt (versão original da imagem) | **Koin** | Decisão do autor. A imagem `docs/arch_android.jpeg` foi editada para dizer Koin, porque a versão com Hilt induzia LLMs a usá-lo. **Nunca** introduza Hilt/Dagger |
| UseCase sempre entre ViewModel e Repository | **UseCase só para regra compartilhada entre 2+ ViewModels** | Evita classes de delegação pura; o fluxo unidirecional permanece |

### 3.2 Evolução para multi-módulo

O projeto está no estágio 1 da imagem. Extrair um pacote para módulo só quando houver dor real (build lento, conflitos): (1) confirmar que não importa outra feature; (2) criar o módulo aplicando os convention plugins do `build-logic`; (3) mover o pacote; (4) expor só `navigation` + `di` (módulo Koin); (5) `app` depende do módulo; (6) rodar a verificação completa. `core.expression` é o primeiro candidato.

## 4. Contrato da camada de presentation: MVVM + MVI (State / Event / Effect)

Toda tela segue o trio **State + Event + Effect**. **Não há ViewModel base** nem helpers `setState`/`sendEffect`: cada ViewModel estende `androidx.lifecycle.ViewModel` e gerencia o próprio estado e efeitos de forma explícita.

- **UiState** = `sealed class` imutável com as variantes da tela (`Loading`, `Ready(...)`/`Content(...)` e, quando fizer sentido, `Empty`/`Error`). Exposto como `StateFlow<XxxUiState>`. A UI só lê e faz `when` exaustivo.
- **UiEvent** = `sealed interface` com as intenções do usuário, enviadas por `onEvent(event)`. Telas com muitos eventos (a calculadora) agrupam-nos em **famílias** (`sealed interface` aninhadas: `InputEvent`, `EditEvent`, `ModeEvent`…). O `onEvent` despacha por família e cada handler faz `when` exaustivo. Proibido `else ->` sobre `sealed` e `@Suppress("CyclomaticComplexMethod")` para contornar o detekt.
- **UiEffect** = `sealed interface` de ações **one-shot** (navegar, Snackbar, vibrar, copiar). **Nunca** vão no `UiState`.

### 4.1 Exemplo

```kotlin
// presentation/state
sealed class HistoryUiState {
    data object Loading : HistoryUiState()
    data object Empty : HistoryUiState()
    data class Content(val items: List<OperationItemUi>) : HistoryUiState()
}

// presentation/event
sealed interface HistoryUiEvent {
    data class OperationClicked(val operationId: String) : HistoryUiEvent
    data class ContinueClicked(val operationId: String) : HistoryUiEvent
    data object ClearAllConfirmed : HistoryUiEvent
}

// presentation/effect
sealed interface HistoryUiEffect {
    data class NavigateToLineage(val operationId: String) : HistoryUiEffect
    data class NavigateToCalculator(val continueFromOperationId: String) : HistoryUiEffect
    data class ShowMessage(@param:StringRes val messageRes: Int) : HistoryUiEffect
}

// presentation/viewmodel — sem UseCase: o histórico só delega ao repositório (§1)
class HistoryViewModel(
    private val operationRepository: OperationRepository,
    private val mainDispatcher: CoroutineDispatcher,   // get(named(DispatcherNames.MAIN))
) : ViewModel() {

    private val _uiState = MutableStateFlow<HistoryUiState>(HistoryUiState.Loading)
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    // Channel BUFFERED: cada efeito é entregue exatamente uma vez, mesmo com a tela girando.
    private val _uiEffect = Channel<HistoryUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<HistoryUiEffect> = _uiEffect.receiveAsFlow()

    init {
        viewModelScope.launch(mainDispatcher) {
            operationRepository.observeAll().collect { operations ->
                _uiState.value = if (operations.isEmpty()) HistoryUiState.Empty
                else HistoryUiState.Content(operations.map(OperationItemUiMapper::toUi))
            }
        }
    }

    fun onEvent(event: HistoryUiEvent) {
        when (event) {
            is HistoryUiEvent.OperationClicked -> sendEffect(HistoryUiEffect.NavigateToLineage(event.operationId))
            is HistoryUiEvent.ContinueClicked -> sendEffect(HistoryUiEffect.NavigateToCalculator(event.operationId))
            HistoryUiEvent.ClearAllConfirmed -> viewModelScope.launch(mainDispatcher) {
                runCatching { operationRepository.deleteAll() }
                    .onFailure { _uiEffect.send(HistoryUiEffect.ShowMessage(R.string.history_clear_error)) }
            }
        }
    }

    private fun sendEffect(effect: HistoryUiEffect) {
        viewModelScope.launch(mainDispatcher) { _uiEffect.send(effect) }
    }
}

// di/HistoryModule.kt — registrado em app.AppModules e coberto pelo KoinModulesVerificationTest
val historyModule = module {
    viewModel { HistoryViewModel(operationRepository = get(), mainDispatcher = get(named(DispatcherNames.MAIN))) }
}
```

```kotlin
// presentation/screen: coleta efeitos uma vez; conteúdo stateless
@Composable
internal fun HistoryScreen(
    onNavigateToLineage: (String) -> Unit,
    onNavigateToCalculator: (String) -> Unit,
    viewModel: HistoryViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    CollectEffects(viewModel.uiEffect) { effect ->
        when (effect) {
            is HistoryUiEffect.NavigateToLineage -> onNavigateToLineage(effect.operationId)
            is HistoryUiEffect.NavigateToCalculator -> onNavigateToCalculator(effect.continueFromOperationId)
            is HistoryUiEffect.ShowMessage -> snackbarHostState.showSnackbar(resources.getString(effect.messageRes))
        }
    }
    HistoryContent(uiState = uiState, onEvent = viewModel::onEvent, snackbarHostState = snackbarHostState)
}
```

**Regras do padrão:**
- Atualização de estado com `_uiState.value = …` ou `_uiState.update { … }`. Quando só uma variante é editável, um `private inline fun updateReady(transform: (Ready) -> Ready)` local é aceitável; helper compartilhado não.
- ViewModel que passaria do `TooManyFunctions` do detekt delega uma responsabilidade inteira a uma classe `internal` **do próprio pacote**, criada e possuída por ele (recebe dele o que usa: `viewModelScope`, `SavedStateHandle`, repositório, dispatcher injetado; expõe `StateFlow` que o ViewModel combina no `UiState`). Exemplos: `CalculatorEditorSession` (06), `CalculatorContinuation` (08), `GroupingHighlight` (09). Não é base nem helper compartilhado entre ViewModels, e nunca entra no Koin.
- Efeitos críticos por `Channel(Channel.BUFFERED).receiveAsFlow()`, coletados **uma vez** na tela com `CollectEffects` (`core.ui`, `repeatOnLifecycle(STARTED)`). Um `Channel` por ViewModel.
- Estado contínuo → `UiState`. Ação pontual → `UiEffect`. Nunca o contrário.
- Conteúdo `@Composable` **stateless**: `XxxContent(uiState, onEvent)`. Só a `XxxScreen` toca ViewModel, `Context` e efeitos.
- Dispatcher **injetado** por nome (`named(DispatcherNames.MAIN)` no ViewModel; `IO`/`DEFAULT` em repositórios e em trabalho pesado, como avaliar expressões ou amostrar gráficos). Nunca `Dispatchers.*` direto em regra.
- Tempo e ids **injetados** (`TimeProvider`, `IdProvider` em `core.common`): nada de `System.currentTimeMillis()` ou `UUID.randomUUID()` dentro de regra.
- Fuso **injetado** (`ZoneId`, `factory` em `core.di`, spec 07): datas por dia com `java.time` (disponível com `minSdk` 24 graças ao *core library desugaring*), nunca `ZoneId.systemDefault()` dentro de regra.
- Trabalho que precisa sobreviver ao ViewModel (ex.: confirmar exclusões pendentes no `onCleared`) vai para o escopo do processo, `get(named(ScopeNames.APPLICATION))` (IO + `SupervisorJob`, spec 07). Nunca `GlobalScope`.
- Estado que precisa sobreviver à morte do processo (expressão no visor, viewport do gráfico) vai para o `SavedStateHandle`.
- Argumento de rota que **inicializa** estado editável (ex.: `CalculatorRoute(continueFromOperationId)`, spec 08) é lido com `savedStateHandle.toRoute<…>()` e consumido **uma vez**: a marca de consumido fica no próprio `SavedStateHandle`, para rotação e morte do processo não reaplicarem o argumento por cima da edição. Testes que leem a rota usam `SavedStateHandle(route = …)` (`navigation-testing`) com Robolectric: o `toRoute` decodifica os argumentos por `Bundle`, que na JVM pura volta vazio (o JaCoCo do projeto não conta esses testes).
- Regras de pilha (`popUpTo`, `launchSingleTop`) ficam só no `AppNavHost`; as telas emitem efeitos com a intenção (abrir, trocar, continuar) e o `AppNavHost` decide o que cada uma faz com a pilha (spec 08). `launchSingleTop` não serve para o mesmo destino com outro argumento: reaproveitaria a entrada do topo.
- Erros chegam à UI como tipos (`ExpressionError`) mapeados para `@StringRes` na apresentação; nunca `e.message`.

## 5. Regras de UI

### 5.1 Preview obrigatório
Todo `@Composable` que emite UI tem `@Preview` **privada** no mesmo arquivo, chamada `<Composable>Preview`, dentro do `PersistentCalculatorTheme`, **nos dois temas** (`@PreviewLightDark`, ou um par de `@Preview` com `uiMode` quando a preview precisa de tamanho próprio; spec 13), **uma por estado relevante** (vazio, erro, resultado longo, modo científico…). Telas com ViewModel: a preview é do conteúdo stateless. Exceções (com comentário `// Sem preview: <motivo>`): wrappers sem UI própria e Activities.

### 5.2 Acessibilidade e semântica
- Todo elemento interativo tem `testTag` (constante em `core.ui.SemanticsTags`) e `contentDescription`/`role` quando aplicável. Tecla de símbolo (`÷`, `√`, `xʸ`) tem descrição falada ("dividir", "raiz quadrada", "x elevado a y").
- Alvos de toque ≥ 48 dp. Cor nunca é a única pista (ex.: função selecionada no gráfico também tem ícone/rótulo).
- Visor anuncia o resultado com `liveRegion = Polite`.
- Gestos do gráfico (arrastar, pinça) têm alternativa acessível: botões de zoom/enquadrar e ações de acessibilidade personalizadas.
- Animações respeitam a escala de animação do sistema: com animações desligadas, o gráfico aparece pronto.

### 5.3 Textos sempre de resources (pt-BR e en)
- O app tem **duas línguas**: `values/strings.xml` (en, padrão) e `values-pt-rBR/strings.xml`. Toda string nova entra **nas duas** no mesmo commit.
- Texto fixo → `stringResource(R.string.x)`; texto com variável → resource formatado (`%1$s`, `%2$d`) ou `plurals`; nunca concatenação.
- Símbolos matemáticos das teclas também vêm de resource (já é o padrão do projeto) e são marcados `translatable="false"` quando forem iguais em todas as línguas.
- O `domain` não conhece `R`: devolve tipos e a apresentação mapeia para resource.
- Separadores e montagens também são texto: lista na mesma frase por `listText` (`list_separator`), rótulo com símbolo por resource formatado (`%1$s · %2$s`).
- Expressão gravada é **canônica** (`sin`, `tan`, ponto decimal). Toda expressão exibida passa pelo `core.ui.format.ExpressionFormatter` (`rememberExpressionFormatter()`), que aplica o separador decimal e os nomes de função do idioma (`sen`, `tg` em pt-BR); nome de função em mensagem de erro vai como `MessageArg.FunctionName`. O motor aceita as grafias de todos os idiomas (`MathFunction.localSpellings`).
- Proibido em Composable: `context.getString(...)` e `LocalContext.current.resources` (use `stringResource`/`LocalResources`).

### 5.4 Cores (spec 13)
- Cores **só** por papel: `CalculatorTheme.colors.<papel>` (`background`, `keySurface`, `content`, `contentMuted`, `accent`, `error`…). Cor fixa (`Color.White`, `Color.Gray`, `Color(0x…)`) é proibida fora de `core.designsystem`; `Color.Transparent` é permitido. A busca `grep -rnE 'Color\.(White|Black|Gray|DarkGray|LightGray)|Color\(0x' app/src/main/java | grep -v core/designsystem` volta vazia.
- Componentes do Material 3 (campos, chips, Snackbar, menus, diálogos) seguem o `colorScheme`, derivado dos mesmos papéis: não passe cor manual só para "ficar branco no preto".
- Papel novo entra em `CalculatorColors` nas **duas** paletas (`CalculatorPalettes`), com o contraste fixado no `CalculatorColorsContrastTest` (texto ≥ 4,5:1; texto grande, ícones e contornos ≥ 3:1).
- O tema é do app (`feature.theme`, na raiz): nenhuma feature importa `feature.theme`; quem precisa do tema visível lê `CalculatorTheme.colors.isDark`, e o botão de tema recebe o callback pela navegação.

## 6. Números, precisão e formatação

- **Calculadora**: `BigDecimal` com `MathContext.DECIMAL128` (34 dígitos) nas operações aritméticas (`0.1 + 0.2 = 0.3`, `docs/algoritmos-calculadora.md` Parte 2 §3).
- **Funções transcendentais** (`sin`, `ln`, `xʸ` com expoente não inteiro…): calculadas com `kotlin.math`/`java.lang.Math` em `Double` (o documento recomenda não reimplementar Taylor/CORDIC) e convertidas para `BigDecimal` arredondado a 15 dígitos significativos, eliminando ruído como `sin(π) = 1.22e-16`.
- **Gráficos**: `Double` puro (milhares de avaliações por quadro). O motor compila a expressão **uma vez** em RPN e avalia muitas vezes.
- **Exibição** (`core.ui.format.NumberFormatter`): até 12 dígitos significativos; notação científica fora de `[1e-9, 1e12)`; separador decimal do locale (`,` em pt-BR, `.` em en). A expressão digitada usa sempre o separador do locale na tela e `.` internamente.

## 7. Testes

**O que testar**: o motor de expressões e o de gráficos (prioridade máxima, TDD), helpers de domínio, UseCases (quando existirem), repositórios, ViewModels (estado e efeitos), mappers/formatadores, e telas por semântica.

- Nome dos testes: ``fun `given <contexto> when <ação> then <resultado>`()`` **em inglês**. Classe `XxxTest`; Robolectric `XxxRobolectricTest`.
- **Sem Turbine**: `StateFlow` → ler `.value` após `runCurrent()`/`advanceUntilIdle()`; efeitos → `launch { viewModel.uiEffect.toList(effects) }` + `cancel()`.
- `MainDispatcherRule` (`core.testing`) em todo teste de ViewModel; `FakeTimeProvider`/`FakeIdProvider` para determinismo.
- Tabelas de casos no motor de expressões: testes parametrizados (`@RunWith(Parameterized::class)`) ou listas de pares entrada → saída esperada.
- Room: banco em memória sob Robolectric; `Flow` do Room coletado em `backgroundScope` com `Channel` (a invalidação roda em thread do Room).
- Telas: Compose UI Test + Robolectric (`isIncludeAndroidResources = true`), asserções por `testTag`; tela alta: `@Config(qualifiers = "w411dp-h891dp")`. Testes com Activity real **esperam** (`waitUntil`) antes da primeira asserção.
- Koin em teste: `KoinModulesVerificationTest` verifica **todo** módulo (`module.verify(extraTypes = …)`; `checkModules` está deprecado no Koin 4). O Robolectric cria uma `Application` nova por teste e o `GlobalContext` do Koin é estático (`startKoin` duas vezes lança `KoinApplicationAlreadyStartedException`): os testes usam `TestPersistentCalculatorApp` (via `robolectric.properties`), que faz `stopKoin()` antes de `startKoin`, para que `single`s com Room/DataStore apontem para o `Context` do teste atual (lição do AndroidEventScheduler). Trocar dependência em teste: `loadKoinModules(module { … })` com o override, ou `koinApplication { }` isolado; banco em memória por um módulo de teste que sobrescreve o `single<CalculatorDatabase>`. Ponta a ponta que precisa do banco **em arquivo** (reabrir o app) usa o `Room.databaseBuilder` do próprio app: o diretório de dados do Robolectric é temporário e novo a cada teste. Esperas com `delay` na main (validação, análise, gravação) só andam com o relógio do looper: avance com `shadowOf(Looper.getMainLooper()).idleFor(…)` dentro do `waitUntil` (spec 12).

## 8. Erros simples proibidos

- Aviso do compilador Kotlin ou do Lint é erro (`allWarningsAsErrors` e `warningsAsErrors`, ligados pelo `build-logic`). Corrigir na causa; nunca desligar a trava.
- `@Suppress` só com comentário do motivo, no menor escopo possível, e citado no PR. `@Suppress("DEPRECATION")` só em helper isolado.
- Nada de `?.`, `?:` ou `!!` sobre valor não nulo.
- `rememberX()` precisa usar `remember`; senão chama-se `x()`.
- Recurso morto (string, drawable) é removido no PR que deixou de usá-lo.
- Anotação de recurso em propriedade de construtor com alvo explícito: `@param:StringRes val messageRes: Int`.
- Dependência sempre pelo catálogo (`libs.*`), nunca string literal.
- Nada de `TODO()` em código que roda: stub vira implementação ou sai.

## 9. Mapeamento spec → pacotes

| Spec | Pacotes principais |
|---|---|
| 00 build-logic e qualidade | `build-logic/`, `config/`, `.githooks/`, `../.github/` |
| 01 fundação | `app`, `core.designsystem/ui/navigation/common/di/testing` |
| 02 motor de expressões | `core.expression` |
| 03 calculadora básica | `feature.calculator`, `core.ui.format` |
| 04 modo científico | `feature.calculator`, `core.datastore` |
| 05 persistência de operações | `core.operation`, `core.database` |
| 06 sessão e desfazer/refazer | `core.operation.data.memory`, `feature.calculator` |
| 07–08 histórico e cadeias | `feature.history` |
| 09 agrupadores e autocompletar | `core.expression`, `feature.calculator` |
| 10–12 gráficos | `feature.graph` |
| 13 tema claro e escuro | `core.designsystem` (`theme`, `reveal`), `feature.theme` |

## 10. Checklist de arquitetura (parte do DoD de toda tarefa)

- [ ] Código no pacote certo; composição só em `app`; nenhuma feature importa outra; `core` não importa `feature`/`app`.
- [ ] `domain` (e todo `core.expression`) sem `android.*`, `R`, Compose, Room ou Koin.
- [ ] ViewModel → Repository (interface no domínio); UseCase só para regra compartilhada entre 2+ ViewModels, justificado no `design.md`; nenhum UseCase de delegação pura.
- [ ] DI por Koin: módulo novo registrado em `AppModules` e coberto pelo `KoinModulesVerificationTest`; nenhum Hilt/Dagger.
- [ ] ViewModel estende `ViewModel` direto; `UiState` `sealed class` em `StateFlow`; `UiEvent` `sealed interface` (famílias se a tela for grande); `UiEffect` `sealed interface` em `Channel(BUFFERED)`.
- [ ] Dispatcher (por `named`), `TimeProvider` e `IdProvider` injetados.
- [ ] Conteúdo stateless `(uiState, onEvent)` com `@Preview` por estado; `testTag` e semântica presentes.
- [ ] Strings novas em en **e** pt-BR; nenhum texto literal na UI.
- [ ] Testes novos (given/when/then, sem Turbine); nenhum teste existente enfraquecido.
- [ ] `./gradlew ktlintCheck detekt testDebugUnitTest :app:assembleDebug :app:lintDebug` verde.
