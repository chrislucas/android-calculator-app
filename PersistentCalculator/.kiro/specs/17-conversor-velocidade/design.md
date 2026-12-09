# 17 — Conversor de unidades: velocidade e menu lateral — Design

## 1. Onde fica cada parte

Feature nova `feature.converter`, no `:app`, organizada por pacotes como as outras (arquitetura §3). O domínio é Kotlin puro e já nasce pronto para virar um módulo `:feature:converter:domain` com a convention `persistentcalculator.jvm.library` da spec 14, se houver motivo; esta spec **não** cria o módulo. O menu lateral fica em `app`, o único pacote que conhece todas as áreas.

| Parte | Pacote | Android? |
|---|---|---|
| `ExactFactor`, `MeasurementUnit`, `DistanceUnit`, `TimeUnit`, `SpeedUnit`, `UnitCategory`, `UnitConverter` (R1, R2, R6) | `feature.converter.domain.model` / `domain.conversion` | não |
| `ConversionInput` (R3) | `feature.converter.domain.input` | não |
| `ConverterPreferencesRepository` (interface, R7.2) | `feature.converter.domain.repository` | não |
| `DataStoreConverterPreferencesRepository` | `feature.converter.data.repository` | sim |
| `ConverterViewModel`, `ConverterUiState/Event/Effect` | `feature.converter.presentation.*` | sim |
| `UnitLabels` (unidade → símbolo, nome, apelido) | `feature.converter.presentation.mapper` | sim (`@StringRes`) |
| `ConverterScreen`, `ConverterContent`, `SpeedUnitSelector`, `ConversionResultCard`, `AllUnitsList`, `ConverterKeypad` | `feature.converter.presentation.{screen,component}` | sim |
| `converterDestination` | `feature.converter.navigation` | sim |
| `converterModule` | `feature.converter.di` | sim |
| `ConverterRoute(categoryId)` | `core.navigation` | sim |
| `AppDrawer`, `AppDrawerItem` (R8) | `app` | sim |
| Linha de ferramentas com ☰ no lugar de gráficos (R8.3) | `feature.calculator.presentation.component.CalculatorToolbar` | sim |
| Linha de ferramentas do conversor: ☰, título, inverter, copiar | `feature.converter.presentation.component.ConverterToolbar` | sim |

Nenhuma feature importa outra: calculadora e conversor só recebem `onOpenDrawer`; o menu e as regras de pilha ficam em `app`.

## 2. Domínio

```kotlin
/** Fração exata numerator / denominator, ambos > 0, sempre reduzida. */
data class ExactFactor(val numerator: BigInteger, val denominator: BigInteger = BigInteger.ONE) {
    operator fun div(other: ExactFactor): ExactFactor
    companion object {
        fun of(decimal: String): ExactFactor          // "0.3048" → 381/1250
        fun ratio(numerator: Long, denominator: Long = 1): ExactFactor
    }
}

/** Unidade de uma categoria. [id] é estável: vai para o DataStore e para as testTags. */
sealed interface MeasurementUnit {
    val id: String
    val factor: ExactFactor
}

enum class DistanceUnit(val id: String, val meters: ExactFactor) {
    MILLIMETER("mm", ratio(1, 1000)), CENTIMETER("cm", ratio(1, 100)), METER("m", ratio(1)), KILOMETER("km", ratio(1000)),
    INCH("in", of("0.0254")), FOOT("ft", of("0.3048")), YARD("yd", of("0.9144")), MILE("mi", of("1609.344")),
    NAUTICAL_MILE("nmi", ratio(1852)),
}

enum class TimeUnit(val id: String, val seconds: ExactFactor) {
    SECOND("s", ratio(1)), MINUTE("min", ratio(60)), HOUR("h", ratio(3600)), DAY("d", ratio(86_400)),
}

sealed interface SpeedUnit : MeasurementUnit {
    data class Compound(val distance: DistanceUnit, val time: TimeUnit) : SpeedUnit {
        override val id = "${distance.id}_per_${time.id}"
        override val factor = distance.meters / time.seconds
    }
    data object LightSpeed : SpeedUnit {
        override val id = "light_speed"
        override val factor = ratio(299_792_458)
    }
    companion object {
        /** 36 compostas (tempo por tempo, distâncias na ordem de R1.1) e depois `c`. */
        val all: List<SpeedUnit>
        fun of(distance: DistanceUnit, time: TimeUnit): Compound
    }
}

enum class UnitCategory(val id: String, val units: List<MeasurementUnit>, val defaultFrom: MeasurementUnit, val defaultTo: MeasurementUnit) {
    SPEED("speed", SpeedUnit.all, SpeedUnit.of(KILOMETER, HOUR), SpeedUnit.of(METER, SECOND)),
    // DATA_STORAGE: spec 18
    ;
    fun unitById(id: String): MeasurementUnit?
    companion object { fun byId(id: String): UnitCategory? }
}

object UnitConverter {
    /** R2.1: value × (from.num × to.den) / (from.den × to.num), uma divisão só, DECIMAL128. R2.2: from == to devolve value. */
    fun convert(value: BigDecimal, from: MeasurementUnit, to: MeasurementUnit): BigDecimal
}
```

- **Por que fração e não `BigDecimal`:** `km/h = 1000/3600 m/s` e `m/min = 1/60 m/s` são dízimas. Guardado como decimal, `36 km/h → m/s` daria `9,999…`; como fração, a única divisão é `36 × 5 / 18 = 10`. Fatores com casas finitas (`0,3048`) entram por `ExactFactor.of` e também viram fração.
- **Composição em vez de lista:** as 36 unidades saem de `DistanceUnit × TimeUnit`; o fator composto é `metros ÷ segundos`, ainda exato. Uma distância ou um tempo novo gera todas as combinações sem lista à mão.
- **Conversão direta:** não passa pela unidade base em dois passos (dois arredondamentos); multiplica os termos cruzados e divide uma vez.
- **`sealed interface`:** `UnitLabels` mapeia por `when` exaustivo (`Compound` → distância e tempo, também enums exaustivos; `LightSpeed`). Unidade nova sem texto não compila. A spec 18 acrescenta `DataUnit : MeasurementUnit`.

### 2.1 Entrada (`ConversionInput`)

```kotlin
/** Valor digitado em texto canônico (ponto decimal). [isInitial] marca o `1` de abertura (R3.4). */
data class ConversionInput(val text: String = INITIAL, val isInitial: Boolean = true) {
    fun appendDigit(digit: Int): ConversionInput     // R3.2, R3.3, R3.4
    fun appendDecimalPoint(): ConversionInput        // R3.2, R3.3, R3.4
    fun backspace(): ConversionInput                 // R3.5
    fun clear(): ConversionInput                     // R3.5 → "0", isInitial = false
    fun toBigDecimal(): BigDecimal                   // "12." vale 12
    companion object { const val INITIAL = "1"; const val MAX_DIGITS = 15 }
}
```

Regras pequenas e muitas bordas: TDD junto do `UnitConverter`. O separador do locale só aparece na apresentação (`NumberFormatter.formatExpression`), como na calculadora.

## 3. Dados

```kotlin
interface ConverterPreferencesRepository {
    /** Último par da categoria; ids desconhecidos ou par repetido já resolvidos para o padrão (R7.3). */
    fun units(category: UnitCategory): Flow<Pair<MeasurementUnit, MeasurementUnit>>
    suspend fun saveUnits(category: UnitCategory, from: MeasurementUnit, to: MeasurementUnit)
}
```

- Chaves no DataStore único (`core.datastore`): `converter_<categoria>_from` e `converter_<categoria>_to` (ex.: `converter_speed_from = km_per_h`). Não há "última categoria": quem escolhe é o menu.
- Gravação no dispatcher `IO`, a cada troca de unidade (não a cada tecla).

## 4. Apresentação do conversor

### 4.1 Estado, eventos e efeitos

```kotlin
sealed class ConverterUiState {
    data object Loading : ConverterUiState()
    data class Ready(
        val category: UnitCategory,
        val input: ConversionInput,
        val from: MeasurementUnit,
        val to: MeasurementUnit,
        val result: BigDecimal,
        val allUnits: List<UnitValue>,                // todas as unidades da categoria menos a origem, na ordem de `units`
    ) : ConverterUiState()
}

data class UnitValue(val unit: MeasurementUnit, val value: BigDecimal)

sealed interface ConverterUiEvent {
    sealed interface InputEvent : ConverterUiEvent {
        data class Digit(val digit: Int) : InputEvent
        data object DecimalPoint : InputEvent
        data object Backspace : InputEvent
        data object Clear : InputEvent
    }
    sealed interface UnitEvent : ConverterUiEvent {
        data class FromSelected(val unitId: String) : UnitEvent
        data class ToSelected(val unitId: String) : UnitEvent    // também o toque numa linha da lista (R4.3)
        data object Swap : UnitEvent
    }
    data object CopyResultClicked : ConverterUiEvent
}

sealed interface ConverterUiEffect {
    data class CopyResult(val value: BigDecimal) : ConverterUiEffect   // a tela formata, copia e mostra a Snackbar
}
```

- `ConverterViewModel(savedStateHandle, preferencesRepository, mainDispatcher)`. A categoria vem de `savedStateHandle.toRoute<ConverterRoute>()`; id desconhecido cai em `SPEED`. `Loading` até a primeira leitura das preferências; o `SavedStateHandle` vence o DataStore (R7.1), como no gráfico (spec 12).
- `allUnits` traz as 36 outras unidades com valor: 36 divisões de `BigDecimal` por tecla, bem abaixo de um quadro. Sem dispatcher `DEFAULT` nem `debounce`.
- O ViewModel não sabe de distância nem de tempo: recebe ids prontos. É isso que o deixa intocado na spec 18.
- Chaves no `SavedStateHandle`: `converter_input`, `converter_input_initial`, `converter_from`, `converter_to`.

### 4.2 Tela

Retrato (de cima para baixo), no mesmo modelo da calculadora: sem barra de topo, ações numa linha de ferramentas entre o conteúdo e o teclado (R8.7, decisão D11):

```
┌────────────────────────────────────┐
│ De   [ km ▾ ] / [ h ▾ ]            │   seletor em duas partes (R5.1)
│      100                           │   valor digitado, autoSize, separador do locale
│ Para [ m ▾ ] / [ s ▾ ]             │
│      27,7777777778                 │   resultado (liveRegion)
├────────────────────────────────────┤
│ ( /s )  /min   /h   /d             │   filtro de tempo da lista (R4.3), começa no tempo do destino
│ mm/s   27.777,7777778              │
│ cm/s   2.777,77777778              │
│ …                                  │
│ c      0,0000000926566931106       │
├────────────────────────────────────┤
│ ☰  Velocidade          [⇅]  [⧉]   │   ConverterToolbar: menu, título (heading), inverter (R4.2), copiar (R4.4)
├────────────────────────────────────┤
│  7  8  9                           │   teclado (R3.1): CalculatorButton do core.designsystem
│  4  5  6                           │
│  1  2  3                           │
│  C  0  ,  ⌫                        │
└────────────────────────────────────┘
```

- `ConverterToolbar`: mesma altura e mesmo estilo da `CalculatorToolbar` (alvos de 48 dp com o `CalculatorIconButton` do `core.designsystem`, ícone de 20 dp, cores por papel). O `ToolbarButton` da calculadora é privado da feature; se a cópia passar de poucas linhas, ele sobe para `core.designsystem` nesta spec, e a calculadora passa a usá-lo de lá. O título é o nome da categoria, com `semantics { heading() }` (R9.1), e encolhe com reticências se faltar largura (fonte 200%). Como na calculadora, as ações ficam perto do polegar.
- Paisagem e largura ≥ 600 dp: resultado, lista e linha de ferramentas à esquerda, teclado à direita (R9.4), como a calculadora em paisagem (spec 04).
- `SpeedUnitSelector`: dois `ExposedDropdownMenuBox` lado a lado. O de distância lista as 9 distâncias (símbolo e nome) e, depois de um divisor, "c · velocidade da luz"; com `c`, o de tempo some. O seletor monta a unidade com `SpeedUnit.of(distance, time)` e emite `FromSelected(id)`/`ToSelected(id)`. O último tempo de cada lado, para voltar de `c`, é estado de UI (`rememberSaveable`).
- Linha de apoio **opcional** da unidade escolhida (`UnitLabels.supportingText`): apelido na velocidade (`mi/h` → "mph", `nmi/h` → "nó (kn)"); a spec 18 usa a mesma linha para `10⁶ bytes` × `2²⁰ bytes`.
- `AllUnitsList`: o filtro de tempo (`FilterChip`s) é estado de UI (`rememberSaveable`, chaveado pelo tempo do destino, R4.3 e R7.1) e filtra `allUnits` por `(unit as? SpeedUnit.Compound)?.time`; `c` passa sempre. Em categorias sem unidade composta (spec 18), a linha de filtros não aparece.
- Teclas: `CalculatorButton` (`core.designsystem`), com as descrições faladas da calculadora. Nenhum componente sai da `feature.calculator`.
- Cores só por `CalculatorTheme.colors` (arquitetura §5.4); nenhum papel novo previsto.

### 4.3 Textos

- Distâncias e tempos: `unit_distance_<id>_symbol`, `_name`; `unit_time_<id>_symbol`, `_name`. Símbolos iguais com `translatable="false"`; traduzidos: `in` → `pol`, `ft` → `pé`, `yd` → `jd`, `nmi` → `MN`.
- Composição: `unit_speed_symbol` = `%1$s/%2$s`; `unit_speed_name` = `%1$s per %2$s` / `%1$s por %2$s`. Apelidos: `unit_alias_mph`, `unit_alias_knot`. Luz: `unit_light_speed_symbol` (`c`), `unit_light_speed_name`.
- Valor com unidade (resultado e linhas, para leitura) por `converter_value_with_unit` = `%1$s, %2$s` (valor formatado, nome da unidade); sem `plurals`, porque o valor quase nunca é inteiro.
- Tela: título da categoria (`converter_category_speed`), "De", "Para", "Inverter unidades", "Copiar resultado", "Resultado copiado", "Distância", "Tempo".

## 5. Menu lateral (R8)

### 5.1 Estrutura

```kotlin
// app
sealed interface AppDrawerItem {
    data object Calculator : AppDrawerItem
    data object History : AppDrawerItem
    data object Graph : AppDrawerItem
    data class Converter(val category: UnitCategory) : AppDrawerItem    // um por categoria (R8.1)
}
```

- `MainActivity` → `AppTheme { AppDrawer(navController) { AppNavHost(navController, onOpenDrawer = …) } }`. `AppDrawer` usa `ModalNavigationDrawer` + `ModalDrawerSheet` + `NavigationDrawerItem`, com o título de seção "Conversores" antes dos itens de categoria. Os itens de categoria saem de `UnitCategory.entries`: a spec 18 ganha o item sem mexer no menu (só o ícone e o texto da categoria).
- `app` importa `UnitCategory` de `feature.converter.domain` só para montar os itens: `app` é a composição e pode conhecer todas as features (arquitetura §3).
- **Seleção (R8.4):** `currentBackStackEntryAsState()`; `destination.hasRoute<CalculatorRoute>()`, `<HistoryRoute>()`, `<OperationLineageRoute>()` (marca Histórico), `<GraphRoute>()`, e para o conversor `toRoute<ConverterRoute>().categoryId`.
- **Abrir (R8.2):** `drawerState.open()` pelo `onOpenDrawer` que a calculadora e o conversor recebem pela navegação. `gesturesEnabled` = menu aberto **ou** destino atual é a calculadora: no gráfico o arraste é do viewport (spec 11), e nas outras telas o arraste da borda brigaria com o voltar por gesto.
- **Voltar (R8.2):** `BackHandler(enabled = drawerState.isOpen) { close() }`.

### 5.2 Pilha (R8.5)

As regras ficam no `AppNavHost` (arquitetura §4, "regras de pilha só no `AppNavHost`"); o menu só chama `onItemSelected(item)` e fecha.

| Item | Navegação |
|---|---|
| Calculadora | `popBackStack<CalculatorRoute>(inclusive = false)` |
| Histórico | `navigate(HistoryRoute) { popUpTo<CalculatorRoute>(); launchSingleTop = true }` |
| Gráficos | `navigate(GraphRoute) { popUpTo<CalculatorRoute>(); launchSingleTop = true }` |
| Conversor (categoria) | `navigate(ConverterRoute(category.id)) { popUpTo<CalculatorRoute>() }`, **sem** `launchSingleTop`: ele reaproveitaria a entrada do topo com a categoria antiga (arquitetura §4) |

`popUpTo<CalculatorRoute>()` sem `inclusive` mantém a calculadora (e o `SavedStateHandle` dela) na base: voltar de qualquer área retorna à expressão intacta.

### 5.3 Barra da calculadora (R8.3)

- O ☰ entra na **linha de ferramentas que já existe** (`CalculatorToolbar`, entre o visor e o teclado), no lugar do botão de gráficos. Ordem: ☰, histórico, tema, científico | desfazer, refazer, apagar. Nada de `TopAppBar` na tela nem de `topBar` no `Scaffold` da `MainActivity` (R8.7, D11). `PortraitKeyLayout.TOOLBAR_AND_DIVIDER` continua 56 + 16,5 dp, e o `PortraitKeyLayout` não muda.
- `CalculatorToolbar(onMenuClick, onHistoryClick, onThemeClick, onScientificClick, onUndoClick, onRedoClick, onBackspaceClick, …)`: sai `onGraphClick`; o ☰ (`ic_menu`) é o primeiro à esquerda. Continuam 7 alvos de 48 dp em 360 dp, então o avanço de 8 dp de cada lado da spec 13 (`ToolbarLayout.BLEED`) **fica** como está.
- `calculatorDestination(onOpenDrawer, onNavigateToHistory, onToggleTheme)`: sai `onNavigateToGraph`, e o evento/efeito de navegação para o gráfico no `CalculatorViewModel` (`NavigationEvent.GraphClicked`) sai junto. O caminho do histórico não muda.
- Tags: entra `TOOLBAR_MENU`; `TOOLBAR_GRAPH` sai de `SemanticsTags`; `TOOLBAR_HISTORY` fica. Menu: `DRAWER`, `DRAWER_ITEM_CALCULATOR`, `DRAWER_ITEM_HISTORY`, `DRAWER_ITEM_GRAPH`, `DRAWER_ITEM_CONVERTER_PREFIX` + id da categoria.
- **Testes existentes que tocam a barra:** os 9 usos de `TOOLBAR_HISTORY` ficam como estão. Os 7 usos de `TOOLBAR_GRAPH`, em 5 arquivos (`AppNavigationRobolectricTest`, `CalculatorToolbarRobolectricTest`, `CalculatorContentRobolectricTest`, `GraphAnalysisEndToEndRobolectricTest`, `ThemeEndToEndRobolectricTest`), passam a abrir o menu e tocar em Gráficos, por um helper de teste `openDrawerItem(tag)` em `core.testing`. A asserção de cada teste não muda; o PR lista os arquivos.
- **Spec 15:** o roteiro MC-4 (histórico) continua valendo, porque o botão de histórico fica. O preparo do MC-3 e o `GraphProfileGenerator` abrem o gráfico: se a 15 já estiver mergeada, esta spec troca esse passo por abrir o menu e tocar em Gráficos; se não, a 15 é executada já com o menu.

### 5.4 Textos e ícones do menu

- Strings: `drawer_open` ("Abrir menu"), `drawer_section_converters` ("Conversores"), `calculator` ("Calculadora"); histórico e gráficos reaproveitam `history` e `graph`; categorias reaproveitam `converter_category_*`.
- Ícones novos: `ic_menu`, `ic_calculator`, `ic_speed`, `ic_swap_vert`. Vetores do Material Symbols (Apache 2.0), registrados em `docs/FONTES.md`.

## 6. Decisões

| # | Decisão | Alternativa | Motivo |
|---|---|---|---|
| D1 | **Menu lateral** com Calculadora, Histórico, Gráficos e Conversores; na barra, o ☰ ocupa o lugar de gráficos e o histórico fica | Oitavo botão na barra; menu "Ferramentas" só em 360 dp; tirar também o histórico da barra | Pedido do autor. Em 360 dp a barra já tem 7 alvos de 48 dp; trocar gráficos pelo ☰ mantém os 7. O histórico, área mais usada de uma calculadora persistente, continua a um toque; gráficos e conversores passam a dois. |
| D2 | Velocidade **composta** (distância × tempo) | Lista fixa de 10 unidades | Pedido do autor: todas as combinações (`m/min`, `m/h`, `km/s`…). A composição gera as 36 sem lista à mão. |
| D3 | Fator como **fração exata** e uma divisão | `BigDecimal` por unidade; `Double` | `km/h`, `m/min` e `m/d` são dízimas; `36 km/h = 10 m/s` precisa sair exato. |
| D4 | Lista com **filtro de tempo** | As 36 de uma vez; tabela distância × tempo | 36 linhas é rolagem demais; uma tabela 9 × 4 com números de 12 dígitos não cabe em 360 dp. |
| D5 | Seletor em duas partes (distância / tempo) | Um menu com 37 itens | Duas escolhas curtas em vez de procurar numa lista longa. |
| D6 | Categoria na **rota**, um item de menu por categoria | Abas na tela; "última categoria" no DataStore | Pedido do autor; menos estado: trocar de categoria é trocar de entrada na pilha. |
| D7 | ☰ só na calculadora e no conversor | ☰ em todas as telas | Histórico e gráficos têm navegação interna (linhagem, folhas) e seta de voltar; mudá-los está fora do escopo (R10). |
| D11 | ☰ na **linha de ferramentas** entre o visor e o teclado, sem barra de topo; o conversor segue o mesmo modelo | `TopAppBar` na tela, ou `topBar` no `Scaffold` da `MainActivity`, com o ☰ no canto superior (padrão do Material) | Decisão do autor. Uma barra de topo custa 64 dp: com o painel fechado, o teclado perderia uns 43 dp; com o painel aberto num celular de 411 × 891 dp, que já está no limite de 736,5 dp do `PortraitKeyLayout`, as 9 linhas de teclas cairiam para uns 42 dp, abaixo do alvo de 48 dp. A `topBar` do `Scaffold` da `MainActivity` apareceria em todas as telas, que já têm barras próprias. O ☰ perto do teclado fica ao alcance do polegar; o desvio do padrão do Material é aceito. |
| D8 | Só número, teclado próprio | Expressão pelo motor | Pedido enxuto (R10). |
| D9 | Valor inicial `1` que o primeiro toque substitui | `0` | Com `0`, a lista abre toda zerada; com `1`, mostra os fatores. |
| D10 | Conversão fora do histórico | Gravar como `Operation` | `Operation` guarda expressão e RPN da calculadora; conversão não se encadeia. |

**Decisões de UseCase:** nenhum. O ViewModel usa o `UnitConverter` e o repositório direto; só um ViewModel usa a regra.

## 7. Testes mínimos

- `ExactFactorTest` (TDD): `of("0.3048") == 381/1250`, redução, divisão, rejeita zero e negativo.
- `SpeedUnitTest` (TDD): 37 unidades, ids únicos; ids literais de algumas (`km_per_h`, `nmi_per_d`, `light_speed`) para pegar renomeação que quebraria o DataStore; ordem; `of(MILE, HOUR).factor == 1397/3125`.
- `UnitConverterTest` (TDD), tabela de referência (comparação por `compareTo`; dízimas depois de `round(MathContext(12))`):

  | Valor | De | Para | Esperado |
  |---|---|---|---|
  | 36 | km/h | m/s | 10 (exato) |
  | 100 | km/h | m/s | 27,7777777778 |
  | 1 | m/min | m/s | 0,0166666666667 |
  | 1 | km/s | m/h | 3 600 000 (exato) |
  | 100 | km/h | km/min | 1,66666666667 |
  | 1 | mi/h | m/s | 0,44704 (exato) |
  | 1 | mi/h | km/h | 1,609344 (exato) |
  | 1 | nmi/h | km/h | 1,852 (exato) |
  | 1 | mi/h | ft/s | 1,46666666667 |
  | 1 | ft/s | in/s | 12 (exato) |
  | 1 | yd/min | in/s | 0,6 (exato) |
  | 1 | m/d | mm/s | 0,0115740740741 |
  | 1 | km/d | m/h | 41,6666666667 |
  | 1 | c | km/h | 1 079 252 848,8 (exato) |
  | 1 | c | mi/s | 186 282,397051 |
  | 1 | m/s | c | 3,33564095198 × 10⁻⁹ |
  | 0 | qualquer | qualquer | 0 |

  Mais, por teste parametrizado: identidade nas 37 (R2.2) e ida e volta nos 1 332 pares com `1`, `0,001` e `123456789012345` (R2.3).
- `ConversionInputTest` (TDD): inicial substituído por dígito e por separador; zeros à esquerda; um separador só; limite de 15 dígitos (o separador não conta); apagar até `0`; limpar; `"12."` vale 12.
- `DataStoreConverterPreferencesRepositoryTest` (Robolectric): grava e lê o par; id desconhecido vira padrão; par repetido vira padrão.
- `ConverterViewModelTest`: categoria da rota (`SavedStateHandle(route = ConverterRoute("speed"))`, Robolectric) e id desconhecido → velocidade; `Loading` → `Ready` com km/h → m/s e entrada `1`; dígito substitui o inicial; resultado e `allUnits` (36) a cada tecla; inverter mantém o valor; escolher como origem o destino atual inverte (R5.2); copiar emite `CopyResult`; `SavedStateHandle` vence o DataStore; grava só em troca de unidade.
- `ConverterScreenRobolectricTest` (`w411dp-h891dp`, en e pt-BR): `100` em km/h mostra `27,7777777778` m/s (pt-BR) e `27.7777777778` (en); escolher `m` / `min` na origem; `c` esconde o tempo; filtro `/h` mostra `mm/h`…`nmi/h` e `c`; lista sem a origem; tocar numa linha muda o destino e o filtro; `mi/h` mostra "mph"; Snackbar ao copiar; descrições faladas por extenso.
- `AppDrawerRobolectricTest`: itens e seção; item atual selecionado (calculadora, histórico, linhagem → histórico, conversor de velocidade); ☰ abre; voltar fecha; arraste habilitado só na calculadora.
- `AppNavigationRobolectricTest` (casos novos): pelo menu, Histórico → voltar → calculadora com a expressão; Conversor → Gráficos → voltar → calculadora (pilha `[Calculator, Graph]`); Calculadora no menu volta à base.
- `CalculatorToolbarRobolectricTest`: sete botões na ordem do design §5.3, ☰ primeiro, sem botão de gráficos, nenhum alvo menor que 48 dp em `w360dp`; histórico continua navegando.
- `PortraitKeyLayoutTest` e os testes de altura das teclas existentes passam **sem mudança** (R8.7).
- `ConverterScreenRobolectricTest` (casos de layout): nenhum nó de barra de topo; ☰, inverter e copiar na `ConverterToolbar`, acima do teclado; título com `heading`.
- Ponta a ponta com a `MainActivity`: digitar uma expressão, abrir o menu, Velocidade, converter, voltar e conferir a expressão.
- `KoinModulesVerificationTest` cobre o `converterModule`.
