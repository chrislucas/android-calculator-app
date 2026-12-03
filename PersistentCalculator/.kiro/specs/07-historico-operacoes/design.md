# 07 — Histórico de operações — Design

## Pacotes

```
feature/history/
├── presentation/
│   ├── state/        HistoryUiState.kt, OperationItemUi.kt, HistorySectionUi.kt, OperationDetailUi.kt
│   ├── event/        HistoryUiEvent.kt
│   ├── effect/       HistoryUiEffect.kt
│   ├── mapper/       HistorySectionMapper.kt (agrupa por dia com ZoneId/TimeProvider injetados)
│   ├── viewmodel/    HistoryViewModel.kt
│   ├── screen/       HistoryScreen.kt (HistoryScreen + HistoryContent)
│   └── component/    OperationItem.kt, OperationDetailSheet.kt, ClearHistoryDialog.kt, EmptyHistory.kt
├── navigation/       HistoryNavigation.kt (historyDestination)
└── di/               HistoryModule.kt (val historyModule; registrado em app.AppModules)
```

Sem `data` nem `domain` próprios: o `HistoryViewModel` injeta `OperationRepository` (`core.operation`) direto. Nenhum UseCase (ver "Decisões de UseCase").

## Contratos

```kotlin
sealed class HistoryUiState {
    data object Loading : HistoryUiState()
    data object Empty : HistoryUiState()
    data class Content(val sections: List<HistorySectionUi>, val selectedDetail: OperationDetailUi?) : HistoryUiState()
}
data class HistorySectionUi(val day: DayLabel, val items: List<OperationItemUi>)
sealed interface DayLabel { data object Today : DayLabel; data object Yesterday : DayLabel; data class Date(val date: LocalDate) : DayLabel }

sealed interface HistoryUiEvent {
    data class ItemClicked(val operationId: String) : HistoryUiEvent
    data object DetailDismissed : HistoryUiEvent
    data class CopyResultClicked(val operationId: String) : HistoryUiEvent
    sealed interface DeleteEvent : HistoryUiEvent {
        data class DeleteRequested(val operationId: String) : DeleteEvent
        data class UndoDeleteClicked(val operationId: String) : DeleteEvent
        data class DeleteSnackbarDismissed(val operationId: String) : DeleteEvent
        data object ClearAllConfirmed : DeleteEvent
    }
}

sealed interface HistoryUiEffect {
    data class ShowUndoDelete(val operationId: String) : HistoryUiEffect
    data class CopyToClipboard(val plainResult: String) : HistoryUiEffect
    data class ShowMessage(@param:StringRes val messageRes: Int) : HistoryUiEffect
}
```

- **Exclusão com desfazer**: o ViewModel mantém `pendingDeletionIds: MutableStateFlow<Set<String>>`; o estado é `combine(operations, pendingDeletionIds)` filtrando os pendentes. `DeleteSnackbarDismissed` chama `operationRepository.delete(id)`; `UndoDeleteClicked` só remove do conjunto. Ao sair da tela (`onCleared`), pendentes são confirmados num escopo de aplicação (`single<CoroutineScope>(named(ScopeNames.APPLICATION)) { CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>(named(DispatcherNames.IO))) }`, criado em `core.di` nesta spec; `ScopeNames` em `core.common`) para não se perderem.
- `RoomOperationRepository.deleteAll()` passa a fazer `dao.deleteAll()` e depois `sessionLog.clear()` (coordena as próprias fontes; nenhum UseCase).

```kotlin
// di/HistoryModule.kt
val historyModule = module {
    viewModel {
        HistoryViewModel(
            operationRepository = get(),
            sectionMapper = HistorySectionMapper(ZoneId.systemDefault(), get()),
            applicationScope = get(named(ScopeNames.APPLICATION)),
            mainDispatcher = get(named(DispatcherNames.MAIN)),
        )
    }
}
```
- O agrupamento por dia fica num mapper puro com `ZoneId` e `TimeProvider` injetados (testável na virada do dia).
- Datas formatadas na UI com `DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)` no locale da configuração.
- Área de transferência: `LocalClipboard`/`ClipboardManager` só na `HistoryScreen`; Snackbar de confirmação só em API < 33.

## Decisões de UseCase
Nenhum UseCase. Observar, excluir e limpar são delegação pura ao `OperationRepository`; a coordenação banco + fita do "limpar" fica no próprio repositório. O agrupamento por dia é regra só desta tela: `HistorySectionMapper` puro.

## Testes mínimos
- `HistorySectionMapperTest`: hoje/ontem/data, virada da meia-noite, fuso diferente.
- `HistoryViewModelTest` (`FakeOperationRepository`): `Loading` → `Empty`/`Content`; nova operação aparece; excluir esconde, desfazer devolve, *dismiss* apaga no repositório; limpar tudo chama banco e fita; copiar emite o valor completo.
- `RoomOperationRepositoryTest` (novo caso): `deleteAll` limpa o banco e a fita.
- `HistoryContentRobolectricTest`: cabeçalhos, item com indicador de continuação, estado vazio, diálogo de confirmação, *bottom sheet* com RPN.
- Ponta a ponta: calcular na calculadora, abrir o histórico, ver o item; excluir e desfazer.
