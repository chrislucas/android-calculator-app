# 06 — Sessão e desfazer/refazer — Design

## Pacotes

```
core/common/              MonotonicTimeProvider.kt (decorador de TimeProvider; single no Koin)
core/operation/
├── domain/session/       SessionOperationLog.kt (interface)
├── data/memory/          InMemorySessionOperationLog.kt (internal; single no Koin)
└── data/repository/      RoomOperationRepository (record grava no Room e depois na fita)
feature/calculator/
├── domain/editor/        EditHistory.kt (Memento: pilhas de EditorState)
└── presentation/component/ SessionTape.kt, UndoRedoButtons.kt
```

## Fita da sessão

```kotlin
interface SessionOperationLog {
    suspend fun put(operation: Operation)
    fun observe(): Flow<List<Operation>>
    fun get(timestamp: Long): Operation?
    suspend fun clear()
}

internal class InMemorySessionOperationLog : SessionOperationLog {
    private val mutex = Mutex()
    private val entries = java.util.TreeMap<Long, Operation>()          // chave = timestamp (requisito original)
    private val snapshot = MutableStateFlow<List<Operation>>(emptyList())
    override suspend fun put(operation: Operation) = mutex.withLock {
        entries[operation.timestamp] = operation
        while (entries.size > MAX_ENTRIES) entries.pollFirstEntry()
        snapshot.value = entries.values.toList()
    }
    override fun observe(): Flow<List<Operation>> = snapshot.asStateFlow()
    override fun get(timestamp: Long): Operation? = snapshot.value.firstOrNull { it.timestamp == timestamp }
    override suspend fun clear() = mutex.withLock { entries.clear(); snapshot.value = emptyList() }
    private companion object { const val MAX_ENTRIES = 200 }
}
```

`TreeMap` deixa explícita a estrutura chave → valor ordenada pedida no requisito; o `StateFlow` dá a leitura reativa para a UI.

```kotlin
class MonotonicTimeProvider(private val systemTimeProvider: TimeProvider) {
    private val lastIssued = AtomicLong(Long.MIN_VALUE)
    fun nextTimestamp(): Long = lastIssued.updateAndGet { previous -> maxOf(previous + 1, systemTimeProvider.nowMillis()) }
}
```

O repositório coordena banco + fita (sem UseCase):

```kotlin
internal class RoomOperationRepository(
    private val dao: OperationDao,
    private val sessionLog: SessionOperationLog,
    private val idProvider: IdProvider,
    private val monotonicTime: MonotonicTimeProvider,   // no lugar do TimeProvider da 05
    private val ioDispatcher: CoroutineDispatcher,
) : OperationRepository {
    override suspend fun record(newOperation: NewOperation): Operation = withContext(ioDispatcher) {
        val operation = newOperation.toOperation(idProvider.newId(), monotonicTime.nextTimestamp())
        dao.insert(OperationMapper.toEntity(operation))   // lança → a fita não recebe
        sessionLog.put(operation)
        operation
    }
}

// core/operation/di/OperationModule.kt (acréscimos)
single { MonotonicTimeProvider(get()) }                 // single: o "último emitido" é do processo
single<SessionOperationLog> { InMemorySessionOperationLog() }
single<OperationRepository> { RoomOperationRepository(get(), get(), get(), get(), get(named(DispatcherNames.IO))) }
```

`single` no Koin = escopo do processo, como pede R1.2. Em Robolectric, o `TestPersistentCalculatorApp` reinicia o Koin a cada teste, então a fita começa vazia em cada um.

## Memento

```kotlin
class EditHistory(private val capacity: Int = MAX_UNDO_STEPS) {
    private val undoStack = ArrayDeque<EditorState>()
    private val redoStack = ArrayDeque<EditorState>()
    val canUndo get() = undoStack.isNotEmpty()
    val canRedo get() = redoStack.isNotEmpty()
    fun record(previous: EditorState) { undoStack.addLast(previous); if (undoStack.size > capacity) undoStack.removeFirst(); redoStack.clear() }
    fun undo(current: EditorState): EditorState? = undoStack.removeLastOrNull()?.also { redoStack.addLast(current) }
    fun redo(current: EditorState): EditorState? = redoStack.removeLastOrNull()?.also { undoStack.addLast(current) }
}
```

- `EditorState` é imutável: é o próprio memento. O ViewModel é o *caretaker*; o `ExpressionEditor`, o *originator*.
- Mudanças que não alteram o estado (tecla ignorada) **não** geram passo.
- Família nova de eventos: `HistoryEditEvent.UndoPressed`, `RedoPressed` (dentro de `EditEvent`), e `TapeEvent.EntryClicked(timestamp)`.
- `Ready` ganha `canUndo`, `canRedo` e `tape: List<TapeEntryUi>`.

## Decisões
| # | Decisão | Motivo |
|---|---|---|
| D1 | Fita só em memória, banco como verdade | É o requisito não funcional original; o histórico persistente é a spec 07 |
| D2 | Pilhas de desfazer não sobrevivem à morte do processo | Custo de serializar 100 estados × benefício baixo; a expressão atual já sobrevive (spec 03) |
| D3 | Desfazer não apaga operação gravada | Gravar é fato consumado; apagar é ação explícita do histórico (07) |

## Decisões de UseCase
Nenhum UseCase. Gravar no banco e depois na fita é coordenação de fontes de dados, papel do `OperationRepository.record`; observar a fita é delegação pura ao `SessionOperationLog`, injetado direto no `CalculatorViewModel`. `EditHistory` (Memento) é helper puro da feature.

## Testes mínimos
- `InMemorySessionOperationLogTest`: ordem por chave, limite 200, `clear`, concorrência (100 `put` paralelos sem perda).
- `MonotonicTimeProviderTest`: relógio parado gera `t`, `t+1`, `t+2`; relógio que volta não gera chave repetida.
- `EditHistoryTest`: desfazer/refazer, nova edição limpa refazer, capacidade 100.
- `RoomOperationRepositoryTest` (novos): `record` grava no banco e depois na fita; falha do banco não põe na fita; timestamps estritamente crescentes com relógio parado.
- `CalculatorViewModelTest` (novos): `canUndo`/`canRedo`; desfazer após `=` volta à expressão; tocar na fita insere o resultado; tecla ignorada não cria passo.
- `SessionTapeRobolectricTest`: lista, rolagem até o fim, clique.
