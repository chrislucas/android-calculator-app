# 03 — Calculadora básica — Design

## Pacotes

```
feature/calculator/
├── domain/
│   └── editor/   ExpressionEditor.kt, EditorState.kt, CalculatorKey.kt
├── presentation/
│   ├── state/    CalculatorUiState.kt, ResultPreview.kt
│   ├── event/    CalculatorUiEvent.kt
│   ├── effect/   CalculatorUiEffect.kt
│   ├── viewmodel/CalculatorViewModel.kt
│   ├── mapper/   ExpressionErrorMessages.kt (ExpressionError → @StringRes), DisplayExpressionMapper.kt
│   ├── screen/   CalculatorScreen.kt (CalculatorScreen + CalculatorContent)
│   └── component/ CalculatorDisplay.kt, CalculatorToolbar.kt, BasicCalculatorKeyboard.kt, …
├── navigation/   CalculatorNavigation.kt
└── di/           CalculatorModule.kt (val calculatorModule; registrado em app.AppModules)
core/ui/format/   NumberFormatter.kt
```

Não há camada `data` na calculadora nesta spec (o motor é `core.expression`). A spec 05 acrescenta a gravação.

## Domínio

```kotlin
data class EditorState(val expression: String = "", val isResultShown: Boolean = false, val lastResult: BigDecimal? = null)

sealed interface CalculatorKey {
    data class Digit(val value: Int) : CalculatorKey      // 0..9 (require)
    data object DecimalPoint : CalculatorKey
    data class Operator(val operator: BinaryOperator) : CalculatorKey
    data object Parenthesis : CalculatorKey
    data object Percent : CalculatorKey
    data object ToggleSign : CalculatorKey
}

class ExpressionEditor {
    fun press(state: EditorState, key: CalculatorKey): EditorState
    fun backspace(state: EditorState): EditorState
    fun clear(): EditorState
    fun showResult(state: EditorState, result: BigDecimal): EditorState   // isResultShown = true, lastResult = result
}
```

`ExpressionEditor` é lógica pura de edição (regra própria, testada isoladamente), não um UseCase. Continuação depois do `=` (R3.3) usa `ResultSerializer.toCanonical(lastResult)`: `toPlainString()` quando `-20 < expoente < 20`, senão `toString()` (`1.2E+25`, que o lexer aceita).

Sem `EvaluateExpressionUseCase`: avaliar é chamar o motor, e só a calculadora faz isso (o gráfico usa `compile` + `evaluateDouble`). O ViewModel chama o motor no dispatcher `DEFAULT` injetado:

```kotlin
class CalculatorViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val engine: ExpressionEngine,
    private val editor: ExpressionEditor,
    private val defaultDispatcher: CoroutineDispatcher,   // named(DispatcherNames.DEFAULT)
) : ViewModel() {
    private suspend fun evaluate(expression: String): ExpressionResult<BigDecimal> =
        withContext(defaultDispatcher) { engine.evaluate(expression, EvaluationContext(AngleMode.RAD)) }
    // …
}

// di/CalculatorModule.kt
val calculatorModule = module {
    factory { ExpressionEditor() }
    viewModel {
        CalculatorViewModel(
            savedStateHandle = get(),
            engine = get(),
            editor = get(),
            defaultDispatcher = get(named(DispatcherNames.DEFAULT)),
        )
    }
}
```

`SavedStateHandle` entra nas `extraTypes` do `KoinModulesVerificationTest`.

## Presentation

```kotlin
sealed class CalculatorUiState {
    data object Loading : CalculatorUiState()
    data class Ready(
        val expression: String,              // canônica; a UI converte para exibição
        val preview: ResultPreview,
        val isResultShown: Boolean,
    ) : CalculatorUiState()
}

sealed interface ResultPreview {
    data object None : ResultPreview
    data class Value(val value: BigDecimal) : ResultPreview
    data class Error(val error: ExpressionError, val isFinal: Boolean) : ResultPreview   // isFinal: veio do "="
}

sealed interface CalculatorUiEvent {
    sealed interface InputEvent : CalculatorUiEvent {
        data class DigitPressed(val digit: Int) : InputEvent
        data object DecimalPointPressed : InputEvent
        data class OperatorPressed(val operator: BinaryOperator) : InputEvent
        data object ParenthesisPressed : InputEvent
        data object PercentPressed : InputEvent
        data object ToggleSignPressed : InputEvent
    }
    sealed interface EditEvent : CalculatorUiEvent {
        data object BackspacePressed : EditEvent
        data object ClearPressed : EditEvent
    }
    data object EqualsPressed : CalculatorUiEvent
    sealed interface NavigationEvent : CalculatorUiEvent {
        data object HistoryClicked : NavigationEvent
        data object GraphClicked : NavigationEvent
    }
}

sealed interface CalculatorUiEffect {
    data object NavigateToHistory : CalculatorUiEffect
    data object NavigateToGraph : CalculatorUiEffect
}
```

### ViewModel (fluxo)

- Estado interno: `MutableStateFlow<EditorState>` inicializado do `SavedStateHandle` (`KEY_EXPRESSION`, `KEY_RESULT_SHOWN`, `KEY_LAST_RESULT` como string).
- `onEvent` despacha por família: `onInputEvent`, `onEditEvent`, `onEquals`, `onNavigationEvent` (cada um com `when` exaustivo).
- Prévia: `editorState.map { it.expression }.distinctUntilChanged().mapLatest { evaluate(it) }` combinada com o editor para formar `Ready`. Regras de R2.2/R2.3 num `PreviewPolicy` puro (testável).
- `onEquals`: avalia; sucesso → `editor.showResult(...)`; falha → `ResultPreview.Error(isFinal = true)`.
- Cada mudança do editor grava no `SavedStateHandle`.

### Tela

- `CalculatorScreen(onNavigateToHistory, onNavigateToGraph, viewModel = koinViewModel())`: coleta `uiState` e efeitos; delega a `CalculatorContent`.
- `CalculatorDisplay`: expressão (fonte reduz de 48 sp até 24 sp conforme o tamanho; `horizontalScroll` com `rememberScrollState` rolando ao fim), resultado (`liveRegion`), erro (cor `MaterialTheme.colorScheme.error`).
- Teclado: as funções de clique viram `onEvent(InputEvent.…)`; as teclas recebem `testTag` (`KEY_DIGIT_PREFIX + n`, `KEY_PLUS`, `KEY_EQUALS`…) e descrição falada.
- `NumberFormatter` usa `LocalConfiguration.current.locales[0]` lido na composição (sem `context.resources`).

## Decisões de UseCase
Nenhum UseCase. `ExpressionEditor` (regra só desta tela) é helper de domínio da feature; a avaliação é o `ExpressionEngine` chamado pelo ViewModel no dispatcher `DEFAULT`. Se uma segunda tela precisar da mesma regra de avaliação (ex.: avaliar com modo de ângulo + autocompletar), extraia-a para um UseCase nesse momento.

## Testes mínimos
- `ExpressionEditorTest` (tabela): `0`+`0` → `0`; `0`+`5` → `5`; `1.`+`.` → `1.`; vazio+`.` → `0.`; `2+`+`×` → `2×`; `2×`+`−` → `2×−`; vazio+`×` → vazio; vazio+`−` → `−`; `(`/`)` inteligentes (`2+(3` + `( )` → `2+(3)`; `2` + `( )` → `2(`); `%` só após operando; `+/−` em `5+3`, `5+(−3)` e `5+`; apagar e limpar; resultado exibido + dígito → novo; resultado + `+` → `14+`.
- `ResultSerializerTest`: `14`, `0.5`, `1E+25`, `-3`, 34 dígitos.
- `NumberFormatterTest`: en e pt-BR, 12 dígitos, notação científica nos limites, negativo, zero.
- `ExpressionErrorMessagesTest`: todo subtipo de `ExpressionError` tem string não vazia (en e pt-BR via Robolectric `qualifiers`).
- `PreviewPolicyTest`: número sozinho → `None`; incompleto → `None`; erro matemático → `Error(isFinal = false)`.
- `CalculatorViewModelTest` (motor real, dispatcher de teste injetado como `DEFAULT`): digitar `2(3+4)` produz prévia `14`; `=` exibe `14`; `+` depois continua com `14+`; dígito depois recomeça; `1÷0` mostra erro na prévia; `=` com `2+` mostra erro final; `SavedStateHandle` restaura expressão e "resultado exibido"; efeitos de navegação.
- `CalculatorContentRobolectricTest`: tags e semântica; clicar `7`, `×`, `6` mostra `7×6` e prévia `42`.
- `CalculatorEndToEndRobolectricTest` (com `MainActivity`): `2(3+4)×5−8÷2=` → `66`.

## Desvios na implementação (spec 03)

| Design | Implementado | Motivo |
|---|---|---|
| Teclas quadradas (`aspectRatio(1f)`) em coluna única | Linhas do teclado dividem a altura disponível (`weight`); em paisagem, visor e teclado lado a lado | Critério geral de paisagem e fonte 200%: com teclas quadradas o teclado não cabe na altura em paisagem |
| Erro do `=` em `MaterialTheme.colorScheme.error` | `CalculatorRed` do design system | O fundo do visor é sempre preto; com cor dinâmica clara o `error` do tema fica com contraste baixo |
| `ExpressionErrorMessages` → `@StringRes` | → `ErrorMessage(resId, formatArgs)` | Mensagens com nome da função ou variável ("Fora do domínio de √") |
| `DisplayExpressionMapper` | `NumberFormatter.formatExpression` | A conversão é só a troca do separador decimal; um mapper a mais seria delegação pura |
| Rótulo da tecla decimal na string `comma` (`,` fixo) | `NumberFormatter.decimalSeparator` do locale; string `comma` removida | R1.8/R4: em en a tecla precisa mostrar `.` |
| Prévia com `mapLatest` | `collectLatest` num `MutableStateFlow` | Mesmo efeito (só a última expressão vale) sem API experimental, que a trava de avisos exigiria `@OptIn` |
| `ExpressionErrorMessagesTest` | `ExpressionErrorMessagesRobolectricTest` | Convenção de nome de teste com Robolectric (arquitetura §7) |

Decisões não previstas: visor vazio mostra `0`; números negativos exibidos com `−` (o mesmo da expressão); `+/−` depois do `=` continua do resultado com o sinal trocado; o botão científico fica sem efeito e o teclado científico não aparece até a spec 04; `PreviewPolicy` em `presentation/state`; símbolos da expressão canônica em `domain/editor/ExpressionSymbols`.
