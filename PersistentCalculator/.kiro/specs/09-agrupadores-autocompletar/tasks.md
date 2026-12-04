# 09 — Agrupadores e autocompletar — Tarefas

- [x] 1. Motor (TDD): `GroupingKind.BRACKET/BRACE`, lexer, pilha no validador, `MismatchedGrouping` + mensagem/strings no mesmo commit, implícita com os novos agrupadores (R1.1–R1.4).
- [ ] 2. `missingClosings` (TDD) (R1.5).
- [ ] 3. `GroupingMatcher` (TDD) e, no `CalculatorViewModel`, `missingClosings` + avaliação de `expression + ghostClosings` pelo `ExpressionEngine` direto.
- [ ] 4. Editor: `OpenGroup(kind)` e `( )` fechando pelo tipo do topo (R2.4, R3.1).
- [ ] 5. ViewModel: `ghostClosings`, prévia com autocompletar, `=` completando, realce temporizado + testes (R2.1–R2.3, R3.2).
- [ ] 6. UI: fantasmas atenuados, realce, descrição de acessibilidade, menu de toque longo; previews; strings/plurals en/pt-BR (R2.1, R3).
- [ ] 7. Testes de UI + ponta a ponta: digitar `2×(3+[4−1` mostra prévia `12` e `=` grava `2×(3+[4−1])`.
- [ ] 8. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] `[ ]` e `{ }` funcionam no motor com fechamento do mesmo tipo; mistura errada dá `MismatchedGrouping` com posição (testes).
- [ ] Fantasmas aparecem, entram na prévia e são incorporados no `=` (testes).
- [ ] O histórico mostra a expressão completa gravada (ponta a ponta).
- [ ] O realce some após 600 ms e não anima com animações desligadas.
- [ ] Leitor de tela não lê os fantasmas como texto digitado e anuncia quantos faltam.
- [ ] Cobertura de `core.expression` continua ≥ 90%.
