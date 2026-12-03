# 09 — Agrupadores e autocompletar — Design

## Motor (`core.expression`)

- `GroupingKind` ganha `BRACKET` e `BRACE`, cada um com `open`/`close` (`'['`, `']'`…). A regex do lexer ganha os quatro caracteres nos grupos `open`/`close`.
- `SyntaxValidator` passa a manter uma **pilha de `GroupingKind`** em vez de um contador; fechamento de tipo diferente → `MismatchedGrouping`.
- `SyntaxError.MismatchedGrouping(position, expected, found)` novo, com mensagem em `ExpressionErrorMessages` (spec 03) e strings en/pt-BR **no mesmo commit** (o `when` exaustivo do mapper quebra a compilação sem ele: `fluxo-de-trabalho.md` §1.1).
- `missingClosings` reaproveita o lexer e a pilha do validador, ignorando o resto da validação; se o lexer falhar, devolve lista vazia.

## Calculadora

```kotlin
data class Ready(
    // … campos anteriores
    val ghostClosings: String,                  // ex.: "])"
    val highlightedGroupingRange: IntRange?,    // par destacado; limpo após 600 ms pelo VM
) : CalculatorUiState()
```

- O ViewModel calcula `ghostClosings` com `ExpressionEngine.missingClosings(expression)` (no dispatcher `DEFAULT`, junto da avaliação) e a prévia avalia `expression + ghostClosings`.
- `=`: `expression = expression + ghostClosings`, depois o fluxo normal (avaliar, gravar, resultado).
- `ExpressionEditor.press(Parenthesis)` fecha com o tipo do topo da pilha; `CalculatorKey.OpenGroup(kind)` novo para `[` e `{`.
- Realce: ao inserir um fechamento, o VM calcula o índice do aberto correspondente (`GroupingMatcher`, puro) e publica `highlightedGroupingRange`; um `delay(HIGHLIGHT_MILLIS)` com o dispatcher injetado limpa (testável com tempo virtual).
- UI: `buildAnnotatedString` com a expressão normal, os fantasmas em `onSurface.copy(alpha = 0.38f)` e o par realçado com fundo; a descrição de acessibilidade do visor lê a expressão **sem** os fantasmas e acrescenta "faltam fechar N agrupadores" (`plurals`).
- Toque longo em `( )`: `DropdownMenu` com `(`, `[`, `{` (cada item com `testTag` e descrição).

## Decisões de UseCase
Nenhum UseCase: só a calculadora autocompleta. O `CalculatorViewModel` chama `missingClosings` e `evaluate` do `ExpressionEngine` direto; `GroupingMatcher` (realce do par) é helper puro da feature.

## Testes mínimos
- Motor (TDD): `[2+3]*{4}` = `20`; `(2+3]` → `MismatchedGrouping`; `sin[30]` → `FunctionWithoutParenthesis`; `2[3+1]` = `8`; `missingClosings("2×(3+[4−1")` = `[BRACKET, PARENTHESIS]`; `missingClosings("2+3")` vazio; `missingClosings("2#(")` vazio.
- `GroupingMatcherTest`: pares aninhados e mistos.
- `ExpressionEditorTest` (novos): `( )` fecha com o tipo certo; abrir `[` e `{`.
- `CalculatorViewModelTest` (novos): fantasmas no estado; prévia com autocompletar; `=` grava a expressão completa; realce some após 600 ms (tempo virtual).
- `CalculatorDisplayRobolectricTest`: fantasmas desenhados e descrição de acessibilidade sem eles.
