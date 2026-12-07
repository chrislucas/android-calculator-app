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

## Desvios na implementação (spec 09)

| Design | Implementado | Motivo |
|---|---|---|
| `ghostClosings` calculado no dispatcher `DEFAULT`, junto da avaliação | `engine.ghostClosings(expression)` (só lexer + pilha, sem avaliar) no `toUiState`, de forma síncrona; a prévia continua no `DEFAULT` avaliando `expression + ghostClosings` | Vindo da avaliação (`collectLatest`), os fantasmas ficariam um quadro atrás da expressão; o custo é só tokenizar |
| Realce calculado e limpo pelo ViewModel | `GroupingHighlight` (mesmo pacote, `viewModelScope` + dispatcher injetado) publica `Highlight(expression, range)`; o estado só mostra o realce se a expressão ainda é a mesma | O ViewModel passaria do `TooManyFunctions` do detekt (padrão da 06/08, agora no steering). Apagar, desfazer ou limpar tiram o realce na hora, sem esperar os 600 ms |
| Realce "com animações desligadas, sem animação" | Fundo roxo atenuado nos dois caracteres do par, que aparece e some sem animação nenhuma | Não há animação a desligar; o tempo (600 ms) é testado com tempo virtual |
| Um `buildAnnotatedString` com expressão, fantasmas e realce; fantasmas em `onSurface.copy(alpha = 0.38f)` | Expressão em `AnnotatedString` (realce) e fantasmas num `Text` separado na mesma `Row` rolável (`DISPLAY_GHOST_CLOSINGS`, `hideFromAccessibility`), na cor do visor (`CalculatorBeige`) com alpha 0.38 | O leitor de tela não lê os fantasmas como digitados; a `contentDescription` da expressão ganha "faltam fechar N agrupadores" (`plurals`) só quando há fantasmas, e os testes existentes de `DISPLAY_EXPRESSION` continuam lendo só o digitado. O visor não usa `onSurface` |
| `=` falhando | O erro vem da expressão completada: `2×(3+` e `=` mostra "Falta um número" (`MissingOperand` no `)` fantasma), não "Expressão incompleta"; nada é gravado e os fantasmas continuam fantasmas | O `=` avalia `expression + ghostClosings` (design); o erro descreve o que foi avaliado |
| `missingClosings`: lista vazia se o lexer falhar | Também vazia quando há fechamento que acrescentar não conserta (tipo errado ou fechamento sobrando: `(2+3]`, `2)+(`) | Fantasmas não balanceariam a expressão; o erro aparece na prévia e no `=` |
| `GroupingMatcher` só para o realce | Também no `ExpressionEditor`: o `( )` inteligente fecha com o tipo de `GroupingMatcher.openGroupings(expression).last()` | Uma varredura só para as duas regras |
| — | `SyntaxError.UnbalancedParentheses` e `EmptyParentheses` mantidos (nome e mensagem) para `[ ]` e `{ }` | Inalcançáveis pelo teclado: não há tecla de `]`/`}`, o `( )` só fecha quando há aberto e sempre com o tipo certo, e o `=` completa os fantasmas |
| Toque longo no `( )` | `CalculatorButton` ganhou `onLongClick`/`onLongClickLabel` (`combinedClickable`); o TalkBack anuncia "escolher agrupador" | Ação de toque longo acessível sem botão extra |
| Testes em `ExpressionEditorTest`, `CalculatorViewModelTest` e `CalculatorDisplayRobolectricTest` | `GroupingExpressionEngineTest`, `GroupingMatcherTest`, `GroupingEditorTest`, `CalculatorViewModelGroupingTest`, `GroupingRobolectricTest` (inclui fonte 200% e paisagem) e `GroupingEndToEndRobolectricTest` (`MainActivity` + Room em memória) | Classes existentes já grandes; um arquivo por assunto da spec, como na 08 |
