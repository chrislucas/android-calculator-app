# 11 — Plotagem interativa — Tarefas

- [x] 1. `PlotPalette` no design system (6 cores, claro/escuro, checagem de contraste e de distinção para daltonismo documentada) (R1.4).
- [x] 2. `Viewport.expandedBy` (TDD) + `graphModule` (Koin: parser, detector, amostrador, `GraphViewModel` com dispatchers por `named`) registrado em `AppModules`; `KoinModulesVerificationTest` verde (R2.2).
- [x] 3. Estado, eventos (famílias) e efeitos; `GraphViewModel` (parser, motor e `FunctionSampler` direto) com funções, viewport imediato, amostragem conflada e paralela no `DEFAULT`, trace, modo de ângulo, `SavedStateHandle` + `GraphViewModelTest` (R1, R4, R5).
- [ ] 4. `PlotCanvas`: grade, eixos, rótulos, curvas (sem animação ainda) + previews com amostras fixas (R2.1, R2.3).
- [ ] 5. Gestos: arrastar, pinça, toque duplo, cursor de leitura, inércia (R4, R3.3).
- [ ] 6. Animações: traçado progressivo por `revision`; viewport animado via `AnimateViewportTo` + `AnimationFrame`; respeito à escala 0 (R3).
- [ ] 7. Lista de funções com campos, chips, visibilidade, remover, erro inline; botões de zoom/enquadrar; alternância DEG/RAD; previews (vazio, 3 funções, erro, trace ativo) (R1, R4.4).
- [ ] 8. Acessibilidade: descrição resumida, ações personalizadas, `liveRegion` no cursor, tags; strings en/pt-BR (R6).
- [ ] 9. Navegação `graphDestination` + botão da calculadora (R5.1).
- [ ] 10. Testes Robolectric e ponta a ponta do design.
- [ ] 11. Marco M4 no emulador (fluidez, assíntotas de `tan`, animações removidas) (R7) ou `(não verificado: motivo)`.
- [ ] 12. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] Até 6 funções com cor, rótulo, visibilidade, remoção e erro inline (testes).
- [ ] Arrastar/pinça atualizam o viewport no mesmo evento; amostragem obsoleta descartada (testes de VM).
- [ ] Traçado animado em funções novas/alteradas; viewport animado em enquadrar/toque duplo/zoom; inércia ao soltar.
- [ ] Com animações desligadas, tudo aparece pronto (teste).
- [ ] Cursor de leitura mostra `x` e `fₙ(x)` de cada função visível, com `indefinido` para `NaN` (teste).
- [ ] Descrição de acessibilidade e ações personalizadas funcionando (teste).
- [ ] Funções e viewport restaurados após recriação (teste com `SavedStateHandle`).
- [ ] Sem linha vertical nas assíntotas de `tan(x)` na tela (marco M4 ou teste de camada).
- [ ] Marco M4 executado (fluidez registrada no PR) ou marcado `(não verificado: motivo)`.
