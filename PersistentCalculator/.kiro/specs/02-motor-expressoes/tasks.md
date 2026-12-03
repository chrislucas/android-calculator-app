# 02 — Motor de expressões — Tarefas

Todas as tasks de regra são **TDD**: escreva os testes da tabela do design primeiro, veja-os falhar, implemente.

- [x] 1. Modelos (`ExpressionResult`, `ExpressionError` + subtipos, `Token`, `BinaryOperator`, `PostfixOperator`, `GroupingKind`, `MathFunction`, `MathConstant`, `AngleMode`, `EvaluationContext`) (R1.3, R1.4).
- [x] 2. `ExpressionNormalizer` + `Lexer` por Regex com posições + `LexerTest` (R2).
- [x] 3. `TokenPostProcessor` (unário, multiplicação implícita, separação `2πx`) + `TokenPostProcessorTest` (R3).
- [x] 4. `SyntaxValidator` (máquina de estados, `isIncomplete`) + `SyntaxValidatorTest` (R4).
- [x] 5. `ShuntingYardConverter` + `ShuntingYardConverterTest` (R5).
- [x] 6. `BigDecimalRpnEvaluator` + `BigDecimalMath` (aritmética DECIMAL128, potência, fatorial, transcendentais com 15 dígitos e *snap* de zero, DEG/RAD, domínio, overflow, porcentagem contextual, constantes) + `BigDecimalRpnEvaluatorTest` (R6).
- [x] 7. `CompiledExpression` + `DoubleRpnEvaluator` (opcodes, pilha pré-alocada, NaN em erro) + `DoubleRpnEvaluatorTest` + `BigDecimalDoubleParityTest` + `CompiledExpressionPerformanceTest` (R7).
- [x] 8. `ExpressionEngine` (fachada, construtor simples; `expressionModule` em `core.di` incluído em `coreModules`, coberto pelo `KoinModulesVerificationTest`) + `ExpressionEngineTest` com a tabela completa do design (R1.1, R1.2).
- [ ] 9. Remover `ArithmeticEngine`, `TrigonometricFunctions` e testes, migrando os casos úteis (R8).
- [ ] 10. Regra de cobertura do pacote (≥ 90% linhas) no `jacocoDebugCoverageVerification`.
- [ ] 11. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md) (itens de UI: n/a).

- [ ] Toda linha da tabela de `ExpressionEngineTest` do design existe como caso de teste e passa.
- [ ] `ShuntingYardConverterTest` confere a RPN dos cinco exemplos do design.
- [ ] Erros têm o tipo e a posição esperados; `isIncomplete` verdadeiro só para `2+`, `(2+3`, `sin(` e vazio.
- [ ] Paridade `BigDecimal` × `Double` verificada numa tabela de ≥ 30 expressões válidas (diferença relativa < 1e-12) e erros viram `NaN`.
- [ ] Teste de sanidade de desempenho (10 000 avaliações < 50 ms) verde.
- [ ] `core.expression` sem `import android`/`R`/Compose (conferido por busca).
- [ ] Cobertura de linhas de `core.expression` ≥ 90% (relatório JaCoCo; número no PR).
- [ ] `ArithmeticEngine`/`TrigonometricFunctions` removidos; casos migrados listados no PR.
