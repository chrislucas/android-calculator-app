# 13 — Tema claro e escuro — Design

## Referência

Projeto de estudo `android-interviews/switch-dark-and-light-theme-android` (`feature/switchthemeeffect`):

| Peça da referência | O que aproveitamos | O que muda aqui |
|---|---|---|
| `calculateRevealRadius(origin, size)` | Igual: distância até o canto mais distante (`hypot` nos 4 cantos), com os casos de referência como testes | — |
| `resolveRevealOrigin(centerInRoot, wrapperPositionInRoot, size)` | Igual: raiz → local, `Unspecified` → centro, ponto fora → `coerceIn` | — |
| `CircularRevealThemeWrapper` (duas camadas vivas com `movableContentOf`) | `Animatable` do raio, `drawWithContent` + `clipPath`, origem fixada no início, `snapshotFlow { size }.first { it != Zero }` | **Uma camada viva + foto do tema antigo** (D2) |
| `ThemePreferenceManager` (DataStore próprio, `Flow<Boolean>` com padrão `false`) | Booleano no DataStore | DataStore **único** do app (`core.datastore`), chave `theme_is_dark`, `Flow<Boolean?>` (`null` = segue o sistema, D1), repositório por interface |
| `ThemeViewModel` (`stateIn` + `toggleTheme()` lendo o próprio `StateFlow`) | `stateIn(WhileSubscribed(5 000))` | MVI (`ThemeUiState`/`ThemeUiEvent`), Koin, troca **otimista** e o tema visível vem da UI (R3.2) |
| `SystemBarsAppearanceEffect` | Igual: `enableEdgeToEdge(SystemBarStyle.auto(TRANSPARENT, TRANSPARENT) { isDark })` | Chamado no dono do estado (raiz do app) |
| `StatelessThemeToggleButton` (centro do botão por `onGloballyPositioned` + `positionInRoot`) | Igual para o centro | Ícone sol/lua na barra da calculadora, semântica de chave |
| `AnimatedAppTheme` (anima 7 cores do `colorScheme`) | Não usado | O círculo já é a transição; animar cores junto faria a base "desbotar" (a própria referência descarta isso no reveal) |

## Pacotes

```
core/designsystem/theme/
├── CalculatorColors.kt        @Immutable data class com os papéis (R1.1) + isDark
├── CalculatorPalettes.kt      DarkCalculatorColors, LightCalculatorColors (internal object CalculatorPalettes)
├── CalculatorTheme.kt         object CalculatorTheme { val colors @Composable @ReadOnlyComposable get() = LocalCalculatorColors.current }
├── Theme.kt                   PersistentCalculatorTheme(darkTheme = isSystemInDarkTheme(), content): colorScheme a partir dos tokens; sem cor dinâmica
├── Color.kt                   apagado (Purple80…, CalculatorBackground… saem; os hex vão para as paletas)
└── PlotPalette.kt             intocado (escolhe a variante pela luminância de colors.background)
core/designsystem/reveal/
├── RevealGeometry.kt          calculateRevealRadius, resolveRevealOrigin (puras, Offset/Size)
└── CircularThemeReveal.kt     CircularThemeRevealHost + rememberCircularThemeReveal (D2)
feature/theme/
├── domain/repository/         ThemePreferencesRepository (isDarkTheme: Flow<Boolean?>, setDarkTheme(Boolean))
├── data/repository/           DataStoreThemePreferencesRepository (internal; chave theme_is_dark; IOException → null + log)
├── presentation/state/        ThemeUiState (Loading | Ready(savedDarkTheme: Boolean?))
├── presentation/event/        ThemeUiEvent (Toggled(isDarkThemeVisible: Boolean))
├── presentation/viewmodel/    ThemeViewModel
├── presentation/              AppTheme.kt: AppTheme(content: @Composable (onToggleTheme: (Offset) -> Unit) -> Unit)
│                              SystemBarsAppearanceEffect.kt
└── di/                        ThemeModule.kt (repositório + viewModelOf(::ThemeViewModel)), em AppModules
feature/calculator/presentation/component/
└── ThemeToggleButton.kt       sol/lua, centro do botão, semântica de chave
```

`feature.theme` é uma feature sem destino de navegação: quem a usa é o `app` (`MainActivity`). A calculadora **não** importa `feature.theme`: recebe `onToggleTheme: (Offset) -> Unit` pelo `calculatorDestination`, como já recebe as navegações, e lê o tema visível de `CalculatorTheme.colors.isDark`.

## Tokens (R1)

```kotlin
@Immutable
data class CalculatorColors(
    val isDark: Boolean,
    val background: Color,        // fundo das telas e do gráfico
    val keySurface: Color,        // teclas, cartões, chips
    val overlaySurface: Color,    // etiqueta do cursor, banners sobre conteúdo (antes ButtonBackground 0.9)
    val content: Color,           // texto e ícones principais (antes Color.White)
    val contentMuted: Color,      // texto secundário (antes 0xFF9E9E9E, LightGray, Gray, White 0.7)
    val contentDisabled: Color,   // ícones desabilitados (antes DarkGray); isento de contraste (WCAG 1.4.3)
    val accent: Color,            // roxo: operadores, `=`, destaques
    val onAccent: Color,
    val accentContainer: Color,   // realce de par de agrupadores (antes Purple 0.16)
    val accentSecondary: Color,   // bege: funções científicas, fantasmas
    val error: Color,
    val onError: Color,           // ícone sobre o fundo vermelho de excluir no histórico
    val outline: Color,           // bordas de chips e campos (≥ 3:1)
    val divider: Color,           // divisórias e linha do tempo (decorativo)
    val gridLine: Color,          // papel quadriculado (antes White 0.1)
    val axisLine: Color,          // eixos (antes White 0.5)
)
```

| Papel | Escura (atual) | Clara |
|---|---|---|
| `background` | `#000000` | `#F7F5FA` |
| `keySurface` | `#262626` | `#FFFFFF` |
| `overlaySurface` | `#262626` α 0,9 | `#FFFFFF` α 0,92 |
| `content` | `#FFFFFF` | `#1C1B1F` |
| `contentMuted` | `#9E9E9E` | `#5E5A66` |
| `contentDisabled` | `#444444` (`DarkGray`) | `#B9B5BF` |
| `accent` / `onAccent` | `#BB86FC` / `#000000` | `#6B2FD0` / `#FFFFFF` |
| `accentContainer` | `#BB86FC` α 0,16 | `#6B2FD0` α 0,12 |
| `accentSecondary` | `#D4B99D` | `#7A5230` |
| `error` / `onError` | `#F44336` / `#FFFFFF` | `#C62828` / `#FFFFFF` |
| `outline` | `#FFFFFF` α 0,4 | `#7A7582` |
| `divider` | `#444444` | `#DDD8E3` |
| `gridLine` / `axisLine` | `#FFFFFF` α 0,1 / α 0,5 | `#1C1B1F` α 0,1 / α 0,55 |

Contraste conferido ao escrever a spec (fórmula WCAG 2.1). Piores casos: escura `error` sobre `keySurface` 4,11, usado só no rótulo **grande** da tecla AC (limite 3); como texto normal o vermelho aparece sobre `background` (5,70); `onError` sobre `error` 3,68 (escura, ícone; limite 3) e 5,62 (clara); `contentMuted` 7,84/5,65 (escura, fundo/tecla) e 6,20/6,71 (clara); `outline` 3,66 (escura) e 4,13 (clara); `axisLine` 5,32 (escura) e 3,76 (clara). O teste `CalculatorColorsContrastTest` fixa esses limites (R1.3) para as duas paletas; quem mudar um hex e quebrar o contraste vê o teste falhar.

`MaterialTheme.colorScheme` (R1.4): `darkColorScheme`/`lightColorScheme` com `primary = accent`, `onPrimary = onAccent`, `primaryContainer = accentContainer`, `secondary = accentSecondary`, `background`/`surface = background`, `surfaceContainer*`/`surfaceVariant = keySurface`, `onBackground`/`onSurface = content`, `onSurfaceVariant = contentMuted`, `outline = outline`, `outlineVariant = divider`, `error = error`, `inverseSurface`/`inverseOnSurface` invertidos (Snackbar). Os componentes Material 3 (`OutlinedTextField`, `SuggestionChip`, `Snackbar`, `DropdownMenu`, `AlertDialog`) param de receber cor manual onde ela só existia para "ficar branco no preto".

## Persistência e estado (R2, R3)

```kotlin
interface ThemePreferencesRepository {
    val isDarkTheme: Flow<Boolean?>          // null: nada gravado → segue o sistema
    suspend fun setDarkTheme(isDark: Boolean)
}

sealed class ThemeUiState {
    data object Loading : ThemeUiState()
    data class Ready(val savedDarkTheme: Boolean?) : ThemeUiState()
}

sealed interface ThemeUiEvent {
    data class Toggled(val isDarkThemeVisible: Boolean) : ThemeUiEvent   // a UI manda o que está na tela
}
```

- `ThemeViewModel(repository, ioDispatcher)`: `uiState = combine(repository.isDarkTheme, sessionOverride) { saved, override -> Ready(override ?: saved) }.stateIn(viewModelScope, WhileSubscribed(5_000), Loading)`.
- `Toggled(visible)`: `sessionOverride.value = !visible` (troca **otimista**: a UI muda no mesmo quadro, antes do disco) e `launch { runCatching { repository.setDarkTheme(!visible) }.onFailure { log } }`. Falha de gravação mantém o `sessionOverride` (R2.4). O `sessionOverride` também vai para o `SavedStateHandle`, então girar no meio da animação termina no tema novo (R4.4) mesmo se a gravação ainda não terminou.
- O tema visível é resolvido **na UI**: `val isDark = (state as? Ready)?.savedDarkTheme ?: isSystemInDarkTheme()`. Com `null` o app acompanha o sistema ao vivo (R2.2), porque `isSystemInDarkTheme()` recompõe quando a configuração muda.
- `Loading`: `AppTheme` não emite o conteúdo (R5.2). O fundo da janela vem de `Theme.PersistentCalculator` em `values/themes.xml` (pai `android:Theme.Material.Light.NoActionBar`, `windowBackground` = fundo claro) e `values-night/themes.xml` (pai `android:Theme.Material.NoActionBar`, fundo preto). Hoje só existe o claro: quem usa o sistema escuro vê um clarão branco ao abrir.
- Nenhum UiEffect: a troca não tem efeito único além do estado.

## Revelação circular (R4) — decisão D2

A referência compõe **o mesmo conteúdo duas vezes** (camada base com o tema antigo, camada do círculo com o novo), com `movableContentOf`. Ela funciona para um botão isolado, mas **não serve para o app inteiro**: `movableContentOf` chamado em dois lugares ao mesmo tempo cria um segundo conteúdo com estado novo; aqui isso significaria um segundo `NavHost` (com pilha própria), um segundo `rememberSaveable` de cada tela e o dobro de composição e desenho de todas as telas, gráfico incluído, durante 500 ms.

Aqui: **uma** camada viva no tema novo e, por cima dela, a **foto** da tela no tema antigo, recortada **fora** do círculo.

```kotlin
@Stable
class CircularThemeReveal internal constructor(private val layer: GraphicsLayer) {
    var snapshot: ImageBitmap? by mutableStateOf(null); private set
    var origin: Offset by mutableStateOf(Offset.Zero); private set
    val radius = Animatable(0f)
    val isRunning: Boolean get() = snapshot != null

    /** Fotografa o quadro atual, troca o tema ([switchTheme]) e abre o círculo a partir de [originInRoot]. */
    suspend fun run(originInRoot: Offset, hostPositionInRoot: Offset, hostSize: Size, switchTheme: () -> Unit)
}

@Composable
fun CircularThemeRevealHost(reveal: CircularThemeReveal, modifier: Modifier = Modifier, content: @Composable () -> Unit)
// Box(modifier.fillMaxSize().onGloballyPositioned { … }.drawWithContent {
//     layer.record { this@drawWithContent.drawContent() }       // o quadro atual fica gravado no GraphicsLayer
//     drawLayer(layer)
//     reveal.snapshot?.let { old ->
//         path.rewind(); path.addOval(Rect(reveal.origin, reveal.radius.value))
//         clipPath(path, ClipOp.Difference) { drawImage(old) }   // tema antigo só fora do círculo
//     }
// }) { content() }
```

Sequência de `run`:
1. `snapshot = layer.toImageBitmap()` — o tema antigo, como está na tela (inclusive atrás das barras do sistema, porque o host fica **fora** do `Scaffold` da `MainActivity`).
2. `origin = resolveRevealOrigin(…)`, `radius.snapTo(0f)`, `switchTheme()` (manda `ThemeUiEvent.Toggled`; a árvore recompõe no tema novo **embaixo** da foto, então nada pisca).
3. `radius.animateTo(calculateRevealRadius(origin, hostSize), tween(500, easing = FastOutSlowInEasing))`.
4. `finally { snapshot = null }` (cancelamento ou fim; a foto nunca fica presa).

- Toque durante a animação: `if (reveal.isRunning) return` (R4.4).
- Escala de animação 0: o `Animatable` respeita o `MotionDurationScale` e vai direto ao alvo; a foto sai no mesmo quadro (R4.5). Teste com `createComposeRule(effectContext = MotionDurationScale 0)`, como a 11.
- Falha ao fotografar (`toImageBitmap` lança, ex.: sem superfície de hardware em teste): troca sem animação e registra no log. Nunca deixa de trocar o tema.
- Rotação no meio: a Activity é recriada; a foto (em `remember`) some e o tema novo já está no `ViewModel`/`SavedStateHandle`: termina no tema novo, sem círculo.
- Memória: uma foto ARGB do tamanho da tela (~10 MB num 1080×2400) durante 500 ms, liberada no `finally`.
- Semântica para testes: o host expõe `ThemeRevealRunning: Boolean` e `ThemeRevealRadiusFraction: Float` (como `PlotRevealedFraction` da 11), para os testes verem a animação sem olhar pixels.
- Leitor de tela: a foto é só desenho (sem nós de semântica); o foco fica no botão, que anuncia o novo estado (R6.2).

Barras do sistema (R5.1): `SystemBarsAppearanceEffect(isDark)` no `AppTheme`, chaveado no tema **novo**, então os ícones viram no começo da animação.

## Raiz do app

```kotlin
// MainActivity
enableEdgeToEdge()
setContent {
    AppTheme { onToggleTheme ->
        Scaffold(Modifier.fillMaxSize()) { padding ->
            AppNavHost(modifier = Modifier.padding(padding), onToggleTheme = onToggleTheme)
        }
    }
}

// feature.theme.presentation.AppTheme
@Composable
fun AppTheme(viewModel: ThemeViewModel = koinViewModel(), content: @Composable (onToggleTheme: (Offset) -> Unit) -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val ready = state as? ThemeUiState.Ready ?: return            // R5.2
    val isDark = ready.savedDarkTheme ?: isSystemInDarkTheme()
    val reveal = rememberCircularThemeReveal()
    val scope = rememberCoroutineScope()
    SystemBarsAppearanceEffect(isDark)
    PersistentCalculatorTheme(darkTheme = isDark) {
        CircularThemeRevealHost(reveal) {
            content { originInRoot ->
                if (!reveal.isRunning) scope.launch { reveal.run(originInRoot) { viewModel.onEvent(ThemeUiEvent.Toggled(isDark)) } }
            }
        }
    }
}
```

`AppNavHost(onToggleTheme)` → `calculatorDestination(onToggleTheme)` → `CalculatorScreen` → `CalculatorToolbar(onToggleThemeClick)` → `ThemeToggleButton(isDarkTheme = CalculatorTheme.colors.isDark, onToggle = { centerInRoot -> … })`.

## Botão (R3.1, R6)

```kotlin
@Composable
internal fun ThemeToggleButton(isDarkTheme: Boolean, onToggle: (centerInRoot: Offset) -> Unit, modifier: Modifier = Modifier)
```

- `IconButton` 48 dp; ícone `Icons.Outlined.DarkMode` (lua) no claro e `Icons.Outlined.LightMode` (sol) no escuro, tingido com `content`.
- Centro: `onGloballyPositioned { center = it.positionInRoot() + it.size.center }`, guardado num `MutableState` lido só no clique (sem recomposição), como na referência.
- Semântica: `Modifier.toggleable(value = isDarkTheme, role = Role.Switch, onValueChange = { onToggle(center) })` com `contentDescription = "Dark theme"/"Tema escuro"` e `stateDescription = "On"/"Ativado"` ou `"Off"/"Desativado"`; `testTag(SemanticsTags.THEME_TOGGLE)`.

## Migração das telas (R1.6, R1.7)

Trocas mecânicas, arquivo por arquivo (21 arquivos, ~170 usos):

| Hoje | Depois |
|---|---|
| `CalculatorBackground` | `CalculatorTheme.colors.background` |
| `ButtonBackground` | `keySurface` (`.copy(alpha = 0.9f)` → `overlaySurface`) |
| `CalculatorPurple` (`.copy(alpha = 0.16f)`) | `accent` (`accentContainer`) |
| `CalculatorBeige` (`.copy(alpha = 0.5f)`) | `accentSecondary` (`accentSecondary.copy(alpha = 0.5f)`, fantasmas) |
| `CalculatorRed` (ícone branco por cima) | `error` (`onError`) |
| `Color.White`, conteúdo sobre roxo | `content`, `onAccent` |
| `Color(0xFF9E9E9E)`, `Color.LightGray`, `Color.Gray`, `White α 0.7` | `contentMuted` |
| `Color.DarkGray` (desabilitado / divisória) | `contentDisabled` / `divider` |
| `White α 0.3–0.4` (bordas de chip, linha do tempo) | `outline` / `divider` |
| `White α 0.1` / `0.5` no gráfico | `gridLine` / `axisLine` |
| `PlotPalette.colorsFor(CalculatorBackground)` | `PlotPalette.colorsFor(colors.background)` (variante clara já existe) |

Constantes `private object` com cor (`SessionTape.TEXT_COLOR`, `OperationItem.SECONDARY_TEXT`, `LineageTimeline.SECONDARY_TEXT`) somem. Ao final, `grep -rnE 'Color\.(White|Black|Gray|DarkGray|LightGray)|Color\(0x' app/src/main/java | grep -v core/designsystem` volta vazio (R1.6). `Color.Transparent` continua permitido.

Previews: cada tela/componente com preview passa a ter as duas variantes com `@PreviewLightDark` (multipreview do `ui-tooling-preview`), mantendo uma preview privada por estado relevante. `PersistentCalculatorTheme()` sem argumento usa `isSystemInDarkTheme()`, que a preview resolve pelo `uiMode`.

## Decisões

| # | Decisão | Motivo |
|---|---|---|
| D1 | Sem chave gravada → tema do sistema; `Flow<Boolean?>` | Decisão do autor; respeita quem já configurou o aparelho, e o booleano continua sendo o único dado gravado |
| D2 | Foto do tema antigo + uma camada viva, em vez de duas camadas vivas com `movableContentOf` | O conteúdo é o app inteiro (`NavHost`, ViewModels, gráfico): compor duas vezes cria uma segunda pilha de navegação e dobra o custo durante a animação |
| D3 | Sem cor dinâmica (Material You) | A identidade preto/roxo/bege é da marca; a cor dinâmica já não chegava às telas |
| D4 | Tokens próprios (`CalculatorColors`) além do `colorScheme` | O app tem papéis que o Material não tem (tecla, fantasma, grade do gráfico); o `colorScheme` é derivado deles para os componentes M3 |
| D5 | `feature.theme` sem destino; calculadora recebe callback | Nenhuma feature importa outra; o dono do estado do tema é a raiz do app |
| D6 | Troca otimista no ViewModel (`sessionOverride` + `SavedStateHandle`) | O círculo começa no mesmo quadro do toque, sem esperar o disco; falha de gravação não desfaz a troca |
| D7 | Duração 500 ms, `FastOutSlowInEasing`, raio exato | Mesma duração da referência; com o raio exato o círculo termina de cobrir a tela no fim da animação |
| D8 | Ícones das barras viram no início da animação | Mais simples que acompanhar o círculo; a diferença dura menos de 500 ms |

## Decisões de UseCase
Nenhum UseCase: ler e gravar o booleano é delegação pura ao `ThemePreferencesRepository`, usado direto pelo `ThemeViewModel`, o único que o consome.

## Testes mínimos
- `RevealGeometryTest` (JVM): os casos da referência — origem no centro → meia diagonal; num canto → diagonal inteira; 1080×2400 com (540, 1500) → ≈ 1594,2; `Unspecified` → centro; ponto fora → preso à borda; conversão raiz → local.
- `CalculatorColorsContrastTest` (JVM, `Color.luminance()`): para cada paleta, `content`/`contentMuted`/`accent`/`accentSecondary` sobre `background` e `keySurface` ≥ 4,5; `error` sobre `background` ≥ 4,5 e sobre `keySurface` ≥ 3 (rótulo grande da AC); `onAccent` sobre `accent` ≥ 4,5; `onError` sobre `error`, `outline` e `axisLine` sobre `background` ≥ 3; a paleta escura igual aos hex atuais (R1.2).
- `DataStoreThemePreferencesRepositoryTest` (arquivo temporário, como o da 04): sem chave → `null`; grava `true`/`false` e relê; `IOException` na leitura → `null`.
- `ThemeViewModelTest` (repositório fake): `Loading` até a primeira emissão; `Ready(null)` sem chave; `Toggled(visible = false)` → `Ready(true)` imediatamente e grava `true`; falha de gravação mantém `Ready(true)`; `SavedStateHandle` restaura o override.
- `ThemeToggleButtonRobolectricTest`: ícone/descrição por tema, papel `Switch`, estado falado en/pt-BR, 48 dp, callback recebe o centro do botão.
- `CircularThemeRevealRobolectricTest` (relógio pausado): toque → `ThemeRevealRunning` e o tema novo já aplicado embaixo; 250 ms → fração entre 0 e 1; 500 ms → terminado; segundo toque durante a animação ignorado; escala 0 → termina no primeiro quadro; falha na foto → troca sem animação.
- `AppThemeRobolectricTest`: `Loading` não emite conteúdo; `null` segue o `uiMode` do sistema (`@Config(qualifiers = "night")` e sem); valor gravado vence o sistema.
- Ponta a ponta (`MainActivity`): tocar no botão → fundo da calculadora muda de papel (via `CalculatorTheme.colors.isDark` exposto na semântica do host); recriar a Activity → continua no tema escolhido; abrir histórico e gráficos → mesmo tema.
- Testes de tela existentes continuam verdes sem mudança de asserção (só o tema muda).

## Desvios na implementação (spec 13)

- **`=` com `onAccent`**: no escuro o rótulo do `=` passa de branco para preto. Branco sobre o roxo `#BB86FC` dava 2,3:1 e o teste de contraste (≥ 4,5) não passava; preto dá 9,0:1. Única mudança visível na paleta escura.
- **Ícone do botão de tema em `accentSecondary`** (o design dizia `content`): os outros ícones da barra (histórico, gráficos, apagar) já usavam o bege/marrom secundário, e o botão destoava.
- **Realce do visor em `accent` com α 0,5**, não em `accentContainer`: era o valor da aparência atual (`CalculatorPurple` α 0,5), e R1.2 manda manter a paleta escura.
- **Borda sem foco do campo de função em `outline`**: antes era o cinza padrão do M3 sobre preto. Agora `FunctionInputRow` só passa `focusedBorderColor` e `cursorColor`, e o resto vem do `colorScheme` derivado.
- **`ThemeViewModel` sem dispatcher injetado**: ele não faz trabalho pesado; o repositório já grava no IO do DataStore. As gravações ficam em fila (`previous?.join()`), e a última escolha é a que fica gravada.
- **`CircularThemeReveal` recebe `capture`** (função interna; a pública usa `GraphicsLayer.toImageBitmap()`): o Robolectric não tem superfície de hardware para a foto. Os testes da revelação usam uma foto falsa e `@GraphicsMode(NATIVE)`. A semântica do host também expõe `ThemeIsDark`, usado pelo teste ponta a ponta.
- **Barra da calculadora**: a 13 acrescenta o 7º botão de 48 dp (histórico, gráficos, tema \| desfazer, refazer, apagar), e ele não cabia em 360 dp com os espaços entre botões. O grupo da esquerda ficou sem espaço entre os botões, e a barra avança 8 dp sobre o padding da tela de cada lado (`bleedHorizontally`). `CalculatorToolbarRobolectricTest` em `w360dp`: o teste falha sem o avanço.
- **Ferramentas**: `.editorconfig` libera `LocalCalculatorColors` em `compose_allowed_composition_locals` (compose-rules). No detekt, `PreviewLightDark` entrou ao lado de `Preview` nas listas de anotações ignoradas: as previews nos dois temas contavam como funções no `TooManyFunctions` e no `UnusedPrivateMember`. Nenhuma regra desligada, nenhuma entrada no baseline.
- **Previews de tela com tamanho fixo**: usam o par `@Preview(name = "Claro"/"Escuro", uiMode = …)`, porque `@PreviewLightDark` não aceita `widthDp`/`heightDp`. Perderam o `showSystemUi`, que não combina com o `uiMode` sem dispositivo.
- **`highlightedExpression`** recebe a cor do realce por parâmetro: a função não é `@Composable` e não pode ler `CalculatorTheme`.
- **M5, "uma vez no gráfico"**: a tela de gráficos não tem botão de tema (R3.1). Troquei o tema na calculadora e conferi o gráfico com 3 funções nos dois temas; a fluidez foi medida na calculadora. Detalhes em `docs/tema-claro-escuro.md`.
