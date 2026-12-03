# 03 — Calculadora básica — Tarefas

- [ ] 1. Domínio (TDD): `CalculatorKey`, `EditorState`, `ExpressionEditor`, `ResultSerializer` + `ExpressionEditorTest` e `ResultSerializerTest` (R1, R3.3).
- [ ] 2. `calculatorModule` (Koin: `ExpressionEditor`, `CalculatorViewModel` com `named(DispatcherNames.DEFAULT)`) registrado em `AppModules`; `KoinModulesVerificationTest` verde com `SavedStateHandle` em `extraTypes` (R2.4).
- [ ] 3. `core.ui.format.NumberFormatter` + `NumberFormatterTest` (R4).
- [ ] 4. Presentation: `CalculatorUiState`, `ResultPreview`, `CalculatorUiEvent` (famílias), `CalculatorUiEffect`, `PreviewPolicy`, `CalculatorViewModel` (`SavedStateHandle`) + `PreviewPolicyTest` e `CalculatorViewModelTest` (R2, R3, R6).
- [ ] 5. `ExpressionErrorMessages` + strings en/pt-BR + `ExpressionErrorMessagesTest` (R5).
- [ ] 6. Tela: `CalculatorScreen` + `CalculatorContent` stateless, `CalculatorDisplay` com fonte adaptativa e `liveRegion`, teclado ligado aos eventos, tags/descrições, previews por estado; remover o botão de régua e seus recursos (R7).
- [ ] 7. Navegação: `calculatorDestination(onNavigateToHistory, onNavigateToGraph)` consumindo os efeitos; no `AppNavHost` os lambdas ficam vazios até 07/11 (comentário apontando as specs).
- [ ] 8. `CalculatorContentRobolectricTest` e `CalculatorEndToEndRobolectricTest`.
- [ ] 9. Verificação final conforme `criterios-de-aceite.md`; marco manual M1 (`ordem-de-execucao.md` §1), se houver emulador.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] Tabela de `ExpressionEditorTest` do design completa e verde.
- [ ] Prévia ao vivo: aparece para expressão válida, some para incompleta, mostra erro matemático discreto (teste de ViewModel).
- [ ] `=` mostra o resultado; continuação com operador usa o valor completo; dígito recomeça (teste).
- [ ] Expressão e "resultado exibido" restaurados do `SavedStateHandle` (teste).
- [ ] Formatação correta em en e pt-BR, inclusive notação científica (teste).
- [ ] Todo `ExpressionError` tem mensagem nas duas línguas (teste).
- [ ] Ponta a ponta com a `MainActivity`: `2(3+4)×5−8÷2=` → `66`.
- [ ] `CalculatorViewModel` sem `else ->` sobre `sealed` e sem `@Suppress`; detekt verde sem baseline novo.
- [ ] Botão de régua, `ic_ruler` e a string `ruler` removidos; Lint sem `UnusedResources`.
- [ ] Marco M1 executado em emulador ou marcado `(não verificado: sem emulador)`.
