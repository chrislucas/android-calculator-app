# 06 — Sessão e desfazer/refazer — Tarefas

- [x] 1. `MonotonicTimeProvider` (TDD) (R1.3).
- [ ] 2. `SessionOperationLog` + `InMemorySessionOperationLog` + `single`s no `operationModule` (Koin) + testes; `KoinModulesVerificationTest` verde (R1.1, R1.2, R1.5).
- [ ] 3. `RoomOperationRepository.record` com `MonotonicTimeProvider` grava no banco e depois na fita + testes (R1.3, R1.4).
- [ ] 4. `EditHistory` (TDD) (R3.1, R3.2).
- [ ] 5. ViewModel (recebe `SessionOperationLog` direto): eventos de desfazer/refazer e fita, `canUndo`/`canRedo`, `tape` no estado + testes (R2.2, R3).
- [ ] 6. UI: `SessionTape` (rolagem para o fim, recolher em tela baixa), botões de desfazer/refazer com estado habilitado e descrições; previews; strings en/pt-BR (R2, R3.4).
- [ ] 7. `SessionTapeRobolectricTest` + ponta a ponta: três cálculos aparecem na fita; desfazer volta à expressão anterior ao `=`.
- [ ] 8. Verificação final conforme `criterios-de-aceite.md`.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] A fita é uma estrutura chave (timestamp) → valor (`Operation`) ordenada, *thread-safe*, limitada a 200 (testes).
- [ ] Dois `=` no mesmo milissegundo geram chaves diferentes (teste com relógio parado).
- [ ] Operação só entra na fita depois de gravada no banco (teste com falha do banco).
- [ ] Desfazer/refazer funcionam, inclusive depois do `=`, sem apagar operação gravada (testes).
- [ ] Botões desabilitados quando não há o que desfazer/refazer (teste de UI).
- [ ] Tocar numa linha da fita insere o resultado na expressão.
