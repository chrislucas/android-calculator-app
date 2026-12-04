# 08 — Cadeias de operações — Tarefas

- [x] 1. Domínio e dados: `OperationLineage`, `OperationWithChildCount`, `OperationRepository.getLineage(id): OperationLineage?` montado no `RoomOperationRepository`, `observeAllWithChildCount` no DAO/repositório; `FakeOperationRepository` atualizado + testes (R3).
- [x] 2. Rota: `ContinueMode` e `CalculatorRoute(continueFromOperationId, continueMode)` (R1.3).
- [x] 3. `ContinuationStateFactory` (TDD, helper puro da calculadora) (R1.1, R1.2, R3.3).
- [x] 4. Calculadora: leitura da rota, `Loading`, consumo único, Snackbar de não encontrada, `ContinuationBanner` com descartar vínculo + testes (R1.2–R1.4, R1.6).
- [x] 5. Histórico: ações **Continuar do resultado**, **Editar expressão** e **Ver cadeia** no detalhe; contagem de filhas no item (R2.5).
- [x] 6. Tela da cadeia: estado/eventos/efeitos, `LineageViewModel` (repositório direto; registrado no `historyModule`), `LineageScreen`, `LineageTimeline`, `BranchSwitcher`; previews (raiz, meio com ramos, `NotFound`); strings en/pt-BR (R2.1–R2.4).
- [x] 7. Navegação: `lineageDestination`, regras de `popUpTo`/`launchSingleTop` (R1.5, design).
- [x] 8. Testes de UI + ponta a ponta do design.
- [ ] 9. Verificação final conforme `criterios-de-aceite.md`; marco M3 se houver emulador.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [ ] Continuar (nos dois modos) e calcular grava uma operação **filha** da escolhida (teste ponta a ponta conferindo `parent_id`).
- [ ] O argumento de continuação é consumido uma vez (teste de rotação/recriação).
- [ ] Tela da cadeia mostra ancestrais raiz → atual, filhas e "ramo X de N"; navegar entre ramos não empilha (teste de navegação).
- [ ] Operação excluída mostra `NotFound` na cadeia e Snackbar na calculadora.
- [ ] Contagem de filhas por uma única consulta agregada (teste de DAO).
- [ ] Nenhuma pilha com calculadoras repetidas depois de continuar várias vezes (teste de navegação).
- [ ] Marco M3 executado ou marcado `(não verificado: motivo)`.
