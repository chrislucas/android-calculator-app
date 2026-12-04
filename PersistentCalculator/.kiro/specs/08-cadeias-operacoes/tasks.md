# 08 — Cadeias de operações — Tarefas

- [x] 1. Domínio e dados: `OperationLineage`, `OperationWithChildCount`, `OperationRepository.getLineage(id): OperationLineage?` montado no `RoomOperationRepository`, `observeAllWithChildCount` no DAO/repositório; `FakeOperationRepository` atualizado + testes (R3).
- [x] 2. Rota: `ContinueMode` e `CalculatorRoute(continueFromOperationId, continueMode)` (R1.3).
- [x] 3. `ContinuationStateFactory` (TDD, helper puro da calculadora) (R1.1, R1.2, R3.3).
- [x] 4. Calculadora: leitura da rota, `Loading`, consumo único, Snackbar de não encontrada, `ContinuationBanner` com descartar vínculo + testes (R1.2–R1.4, R1.6).
- [x] 5. Histórico: ações **Continuar do resultado**, **Editar expressão** e **Ver cadeia** no detalhe; contagem de filhas no item (R2.5).
- [x] 6. Tela da cadeia: estado/eventos/efeitos, `LineageViewModel` (repositório direto; registrado no `historyModule`), `LineageScreen`, `LineageTimeline`, `BranchSwitcher`; previews (raiz, meio com ramos, `NotFound`); strings en/pt-BR (R2.1–R2.4).
- [x] 7. Navegação: `lineageDestination`, regras de `popUpTo`/`launchSingleTop` (R1.5, design).
- [x] 8. Testes de UI + ponta a ponta do design.
- [x] 9. Verificação final conforme `criterios-de-aceite.md`; marco M3 se houver emulador.

## Critérios de aceite

A spec só é considerada concluída, e o PR só é aberto, quando **todos** estiverem `[x]`, cada um verificado de fato, somados aos critérios gerais de [`criterios-de-aceite.md`](../criterios-de-aceite.md).

- [x] Continuar (nos dois modos) e calcular grava uma operação **filha** da escolhida (teste ponta a ponta conferindo `parent_id`): `ContinuationEndToEndRobolectricTest`.
- [x] O argumento de continuação é consumido uma vez (teste de rotação/recriação): `CalculatorViewModelContinuationTest` (ViewModel recriado com o mesmo `SavedStateHandle`) e `scenario.recreate()` no ponta a ponta.
- [x] Tela da cadeia mostra ancestrais raiz → atual, filhas e "ramo X de N"; navegar entre ramos não empilha (teste de navegação): `LineageContentRobolectricTest`, `AppNavigationRobolectricTest`.
- [x] Operação excluída mostra `NotFound` na cadeia e Snackbar na calculadora: `LineageViewModelTest`, `CalculatorViewModelContinuationTest`, `AppNavigationRobolectricTest`.
- [x] Contagem de filhas por uma única consulta agregada (teste de DAO): `OperationDaoTest` (0, 1 e 3 filhas, sem linhas repetidas).
- [x] Nenhuma pilha com calculadoras repetidas depois de continuar várias vezes (teste de navegação): `AppNavigationRobolectricTest`.
- [x] Marco M3 executado no AVD `Pixel_Tablet_Google_Api` (build debug): `2+3=`, app encerrado (`am force-stop`) e reaberto, histórico → Continuar do resultado → `×4=`; no banco do aparelho a nova linha tem `parent_id` = id de `2+3`; o histórico mostra "1 continuation" no pai e a cadeia da filha mostra `2+3 = 5` → `5×4 = 20` (atual em destaque). O M3 revelou pouco contraste nos botões da cadeia (corrigido).
