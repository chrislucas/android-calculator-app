# 04 — Modo científico — Tarefas

- [x] 1. Domínio (TDD): novas `CalculatorKey`, `ScientificKeyLayout` e regras do `ExpressionEditor` (inserção de função, pós-fixos, apagar função inteira) + testes (R1).
- [x] 2. `core.datastore` (DataStore único) + `CalculatorPreferences`, `CalculatorPreferencesRepository`, implementação `internal`, `dataStoreModule` em `coreModules` + repositório no `calculatorModule` (Koin) + `DataStoreCalculatorPreferencesRepositoryTest` (R3.1, R3.2, R3.4).
- [x] 3. `FakeCalculatorPreferencesRepository` em `core.testing` (ou no teste da feature) + `KoinModulesVerificationTest` verde com os módulos novos.
- [x] 4. ViewModel com `CalculatorPreferencesRepository` direto (sem UseCase): `Loading` até as preferências, família `ScientificEvent`, `2nd` uma vez, modo de ângulo na prévia + testes (R2, R3.3).
- [x] 5. UI: `ScientificKeyboard` com rótulos/descrições trocados por `2nd`, indicador DEG/RAD no visor, `AnimatedVisibility` em retrato e painel lateral em paisagem/≥ 600 dp; previews (retrato, paisagem, `2nd` ativo, RAD) (R4).
- [x] 6. Strings en/pt-BR dos rótulos e descrições faladas.
- [x] 7. `ScientificKeyboardRobolectricTest` + ponta a ponta com `MainActivity`.
- [x] 8. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [x] Todas as teclas de R1.1 funcionam, inclusive as inversas com `2nd` (testes de layout e de editor).
- [x] `sin(30)` = `0.5` em DEG e `−0.988031624092862` em RAD; alternar o modo recalcula a prévia sem nova digitação.
- [x] Modo de ângulo e painel persistem entre aberturas do app (ponta a ponta).
- [x] `Loading` aparece até ler as preferências e não há troca visível de modo (teste de VM).
- [x] Paisagem/≥ 600 dp mostra o painel ao lado (teste com `qualifiers` de paisagem).
- [x] Apagar remove uma função inteira.
- [x] Rótulos e descrições faladas em en e pt-BR.
