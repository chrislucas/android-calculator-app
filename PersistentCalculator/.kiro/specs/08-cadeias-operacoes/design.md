# 08 — Cadeias de operações — Design

## Pacotes

```
core/navigation/       CalculatorRoute(continueFromOperationId: String? = null, continueMode: ContinueMode = ContinueMode.FROM_RESULT)
core/operation/
├── domain/model/      OperationLineage.kt, OperationWithChildCount.kt
├── domain/repository/ OperationRepository: getLineage(id): OperationLineage?, observeAllWithChildCount()
├── data/local/        OperationDao: observeAllWithChildCount()
└── data/repository/   RoomOperationRepository monta OperationLineage (DAO getLineage + getChildren do pai e da atual)
feature/calculator/
├── domain/editor/     ContinuationStateFactory.kt (operação → EditorState inicial; helper puro)
└── presentation/      Loading na abertura com argumento; ContinuationBanner.kt
feature/history/
├── presentation/lineage/  LineageUiState/Event/Effect, LineageViewModel, LineageScreen, LineageTimeline, BranchSwitcher
├── navigation/        lineageDestination
└── di/                historyModule ganha viewModel { LineageViewModel(get(), get(), get(named(DispatcherNames.MAIN))) }
```

A tela de cadeia fica em `feature.history` (mesma área de produto; mesma corrente de arquivos).

## Contratos

```kotlin
enum class ContinueMode { FROM_RESULT, EDIT_EXPRESSION }   // core.navigation (serializável)

data class OperationLineage(
    val ancestors: List<Operation>,        // raiz primeiro, sem a atual
    val current: Operation,
    val children: List<Operation>,         // mais antiga primeiro
    val siblings: List<Operation>,         // filhas do mesmo pai, incluindo a atual; vazia se raiz
    val siblingIndex: Int,                 // posição da atual em siblings
)

// feature/calculator/domain/editor — regra só da calculadora: helper puro, não UseCase
object ContinuationStateFactory {
    fun create(operation: Operation, mode: ContinueMode): EditorState =
        when (mode) {
            ContinueMode.FROM_RESULT -> EditorState(
                expression = ResultSerializer.toCanonical(operation.result), isResultShown = true,
                lastResult = operation.result, lastOperationId = operation.id, parentOperationId = null)
            ContinueMode.EDIT_EXPRESSION -> EditorState(expression = operation.expression, parentOperationId = operation.id)
        }
}

// No CalculatorViewModel:
// operationRepository.getById(id)?.let { ContinuationStateFactory.create(it, mode) } ?: emit ShowMessage(not found)
```

- No modo `FROM_RESULT`, o vínculo nasce pela regra da 05 (operador após resultado → `parentOperationId = lastOperationId`), então a filha só é criada se o usuário continuar com operador; isso é o comportamento desejado.
- `LineageViewModel` observa `operationRepository.observeById(id)` (para `NotFound` quando excluída, R2.4) e, a cada emissão não nula, chama `operationRepository.getLineage(id)`.
- `CalculatorViewModel` lê a rota com `savedStateHandle.toRoute<CalculatorRoute>()`; marca `KEY_CONTINUATION_CONSUMED = true` no `SavedStateHandle` depois de aplicar.

```kotlin
sealed class LineageUiState {
    data object Loading : LineageUiState()
    data object NotFound : LineageUiState()
    data class Content(val lineage: OperationLineageUi) : LineageUiState()
}
sealed interface LineageUiEvent {
    data class OperationClicked(val operationId: String) : LineageUiEvent
    data object PreviousBranchClicked : LineageUiEvent
    data object NextBranchClicked : LineageUiEvent
    data class ContinueClicked(val mode: ContinueMode) : LineageUiEvent
    data object BackClicked : LineageUiEvent
}
sealed interface LineageUiEffect {
    data class NavigateToLineage(val operationId: String) : LineageUiEffect
    data class NavigateToCalculator(val operationId: String, val mode: ContinueMode) : LineageUiEffect
    data object NavigateBack : LineageUiEffect
}
```

- Ir para outro ramo **substitui** a entrada atual da pilha (`popUpTo<OperationLineageRoute> { inclusive = true }`) para o voltar não percorrer todos os ramos; ir para ancestral/filha **empilha**.
- `observeAllWithChildCount`:
```sql
SELECT o.*, COUNT(c.id) AS child_count FROM operations o
LEFT JOIN operations c ON c.parent_id = o.id
GROUP BY o.id ORDER BY o.timestamp DESC
```
  O histórico (07) passa a consumir esta consulta.

## Decisões de UseCase
Nenhum UseCase. Montar a `OperationLineage` (linhagem + filhas + irmãs) é composição de consultas, responsabilidade do `OperationRepository.getLineage`; o `LineageViewModel` usa o repositório direto. A conversão operação → `EditorState` é regra só da calculadora: helper puro `ContinuationStateFactory`. Buscar a operação (`getById`), usado pela calculadora e pelo histórico, é delegação pura: não vira UseCase.

## Testes mínimos
- `RoomOperationRepositoryTest` (novos, `getLineage`): raiz sem irmãs; filha do meio com 3 irmãs (índice correto); cadeia de profundidade 4; id inexistente → `null`.
- `OperationDaoTest` (novo): contagem de filhas correta com 0, 1 e 3 filhas.
- `ContinuationStateFactoryTest`: os dois modos. Operação inexistente é coberta no `CalculatorViewModelTest` (`ShowMessage`).
- `CalculatorViewModelTest` (novos): com argumento mostra `Loading` e depois o estado carregado; rotação não recarrega; continuar + `+2` + `=` grava filha; **C** remove o vínculo; operação inexistente emite `ShowMessage`.
- `LineageViewModelTest`: conteúdo, `NotFound` ao excluir, ramo anterior/próximo nos limites, efeitos de navegação.
- `LineageContentRobolectricTest`: linha do tempo, destaque, "ramo 2 de 3".
- Ponta a ponta: calcular `2+3=`; histórico → detalhe → **Continuar do resultado** → `×4=`; abrir **Ver cadeia** da nova operação e ver `2+3` como ancestral.

## Desvios na implementação (spec 08)

| Design | Implementado | Motivo |
|---|---|---|
| `siblingIndex` = "posição da atual em `siblings`" | `-1` quando não há irmãs (raiz); montagem pura em `OperationLineage.of(path, children, siblings)`, usada pelo repositório Room e pelo fake | Raiz tem `siblings` vazia; uma montagem só evita o fake divergir do Room |
| Leitura da rota e consumo no `CalculatorViewModel` | `CalculatorContinuation` (mesmo pacote) lê a rota, segura o `Loading`, aplica uma vez (`calculator.continuation_consumed` no `SavedStateHandle`) e observa a operação-pai para o aviso | O ViewModel passaria do `TooManyFunctions` do detekt; o mesmo padrão do `CalculatorEditorSession` (06) |
| `ContinuationBanner` com "ação para descartar o vínculo" | `EditEvent.DiscardContinuationPressed` e `CalculatorUiState.Ready.continuation: ContinuationUi?`; o aviso some se a operação-pai for apagada | O aviso observa a pai (`observeById`) em vez de guardar uma cópia |
| `LineageViewModel(get(), get(), get(named(DispatcherNames.MAIN)))` | `LineageViewModel(savedStateHandle, operationRepository, defaultDispatcher)`, leitura da cadeia com `flowOn(DEFAULT)` | Mesmo critério da 07: a main só recebe o estado pronto. O id vem da rota (`toRoute<OperationLineageRoute>()`) |
| `LineageUiEffect.NavigateToLineage` para ancestral, filha **e** ramo | `NavigateToLineage` (empilha) e `SwitchBranch` (substitui) | O `AppNavHost` precisa saber qual regra de pilha aplicar |
| — | `LineageUiState.Content(OperationLineageUi)` com `LineageNodeUi` e `BranchUi(position, total, previousId, nextId)`; falha de leitura vira `NotFound` | A tela não recebe modelos de domínio; `NotFound` oferece voltar em vez de travar em `Loading` |
| Ações do detalhe do histórico | `HistoryUiEvent.NavigationEvent` (`ContinueClicked(id, mode)`, `ViewLineageClicked(id)`) → `HistoryUiEffect.NavigateToCalculator`/`NavigateToLineage`; o detalhe passa a receber `onEvent` e quebra os botões em `FlowRow` | Cinco botões não cabem numa linha com fonte grande |
| Contagem de filhas no item | Texto "N continuações" (`plurals`); filhas com exclusão pendente não contam | Excluir uma filha e ver a contagem antiga pareceria erro |
| `AppNavHost` sem parâmetros | `AppNavHost(modifier, navController = rememberNavController())`; ancestral/filha empilham **sem** `launchSingleTop` | Testes de navegação conferem a pilha; `launchSingleTop` reaproveitaria a cadeia do topo (mesmo destino, outro id) |
| — | `testImplementation(libs.androidx.navigation.testing)` (já no catálogo desde a 01); testes de ViewModel que leem rota com Robolectric | O `toRoute` decodifica os argumentos por `Bundle`, que na JVM pura volta vazio (até `String`); por isso `feature.history.presentation.lineage` não entra na cobertura do JaCoCo |

No aviso em pt-BR a expressão segue o `formatExpression` do visor (vírgula decimal, sem separador de milhar: "1234,5×2"); o resultado é agrupado ("2.469").

