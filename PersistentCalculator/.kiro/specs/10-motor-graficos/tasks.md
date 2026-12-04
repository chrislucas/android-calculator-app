# 10 — Motor de gráficos — Tarefas

Todas as tasks são **TDD**.

- [x] 1. `PlotFunction`, `FunctionDefinitionParser` + testes (R1).
- [x] 2. `Viewport` + `ScreenMapper` + testes (R2).
- [x] 3. `DiscontinuityDetector` + `FunctionSampler` (base, refinamento, quebra, limite de `Float`, teto) + testes + teste de sanidade de desempenho (R3).
- [x] 4. `AxisTicks` + testes (R4).
- [x] 5. `NumericDerivative` + `RootFinder` (Newton com salvaguarda, falsas raízes, deduplicação, raiz dupla) + testes (R5.1, R5.2, R5.4).
- [ ] 6. `ExtremaFinder` (seção áurea) + testes (R5.3).
- [ ] 7. `IntersectionFinder` + testes (R5.5, R5.6).
- [ ] 8. Regra de cobertura do pacote `feature.graph.domain` ≥ 90% linhas.
- [ ] 9. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md) (itens de UI: n/a).

- [ ] `tan(x)` e `1/x` são amostrados sem nenhuma linha atravessando assíntotas (teste que percorre os pares de pontos).
- [ ] Raízes de `x²−2` com erro < 1e-12; 7 raízes de `sin(x)` em [−10, 10]; nenhuma "raiz" nas assíntotas de `tan`; raiz dupla de `x²` reportada.
- [ ] Extremos e interseções dos exemplos do design corretos.
- [ ] Zoom mantém o ponto de foco no mesmo pixel (teste).
- [ ] Sanidade de desempenho (< 20 ms para 1080 px) verde.
- [ ] `feature.graph.domain` sem Android (busca); cobertura ≥ 90%.
