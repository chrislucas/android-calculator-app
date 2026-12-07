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

## Desvios na implementação (spec 07)

| Design | Implementado | Motivo |
|---|---|---|
| `java.time` (`ZoneId`, `LocalDate`, `DateTimeFormatter`) com `minSdk` 24 | *Core library desugaring* no convention plugin do app (`desugar_jdk_libs` 2.1.5) | As APIs são da 26; o Lint reprovaria com `NewApi` |
| `HistoryViewModel(…, mainDispatcher)` | `defaultDispatcher`: o agrupamento roda com `flowOn(DEFAULT)`; efeitos por `trySend`/`send` no `viewModelScope` | O trabalho pesado é o agrupamento; a main só recebe o estado pronto |
| `HistorySectionMapper(ZoneId.systemDefault(), get())` dentro do `viewModel { }` | `factory<ZoneId>` em `core.di` e `factory { HistorySectionMapper(get(), get()) }` | O `verify` do Koin confere os tipos do construtor; `factory` pega o fuso atual a cada tela |
| Efeitos sem `NavigateBack` | `HistoryUiEvent.BackPressed` → `HistoryUiEffect.NavigateBack` | R4.2 lista `NavigateBack` |
| Só `pendingDeletionIds` | Também `deletedIds`: o confirmado segue escondido até o Room emitir | Tirar do conjunto logo após o `delete` fazia o item piscar de volta |
| Falha ao excluir não prevista | Item volta e Snackbar `history_delete_error` | Excluir que falha em silêncio pareceria funcionar |
| Copiar "o valor completo" | `toPlainString()` sem zeros à direita, com `-` e `.` (sem formatação de locale) | Colar em qualquer app ou planilha; a tela mostra no locale |
| Resultado completo no detalhe | `NumberFormatter.formatFullResult` (mesmas regras de `formatResult`, sem arredondar) | O `NumberFormatter` cortava em 12 dígitos |
| Barra da tela | `Row` própria (voltar, título, menu com "Limpar histórico"), botões de 48 dp | Os insets já vêm do `Scaffold` da `MainActivity`; o `IconButton` do M3 mede 40 dp |
| Diálogo de limpar | Estado local `rememberSaveable` na `HistoryContent` | Só a confirmação vai ao ViewModel (`ClearAllConfirmed`) |
| Deslizar para excluir | Para qualquer lado, e também uma ação de acessibilidade "Excluir" | O gesto não chega ao TalkBack |
| — | Snackbar novo fecha o anterior (que confirma aquela exclusão) | O `SnackbarHostState` enfileira; sem isso, excluir vários esperaria um por um |
| R5 com 5 000 itens no emulador | Medido no AVD com GPU do host e build de release; `HistorySectionMapperPerformanceTest` na JVM | Ver `docs/desempenho-historico.md` (renderizador por software do AVD distorcia a primeira medição) |

Limitação conhecida: girar a tela com o Snackbar de desfazer aberto cancela o Snackbar; a conta segue escondida e é apagada ao sair da tela (`onCleared`), sem nova chance de desfazer.

