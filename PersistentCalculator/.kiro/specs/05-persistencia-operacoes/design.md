# 05 — Persistência de operações — Design

## Pacotes

```
core/database/         CalculatorDatabase.kt (@Database(entities = [OperationEntity::class], version = 1, exportSchema = true)), DatabaseModule.kt (val databaseModule, Koin; em coreModules)
core/operation/
├── domain/
│   ├── model/         Operation.kt, NewOperation.kt
│   └── repository/    OperationRepository.kt
├── data/
│   ├── local/         OperationEntity.kt, OperationDao.kt
│   ├── mapper/        OperationMapper.kt
│   └── repository/    RoomOperationRepository.kt (internal)
└── di/                OperationModule.kt (val operationModule; em coreModules)
```

`CalculatorDatabase` em `core.database` referencia a entidade de `core.operation.data`: dependência infra → agregado, ambos em `core`, aceitável (como no AndroidEventScheduler).

## Room

```kotlin
@Entity(
    tableName = "operations",
    foreignKeys = [ForeignKey(entity = OperationEntity::class, parentColumns = ["id"], childColumns = ["parent_id"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("parent_id"), Index("timestamp")],
)
data class OperationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "parent_id") val parentId: String?,
    val timestamp: Long,
    val expression: String,
    val postfix: String,
    val result: String,
    @ColumnInfo(name = "angle_mode") val angleMode: String,
)

@Dao
interface OperationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(entity: OperationEntity)
    @Query("SELECT * FROM operations ORDER BY timestamp DESC") fun observeAll(): Flow<List<OperationEntity>>
    @Query("SELECT * FROM operations WHERE id = :id") suspend fun getById(id: String): OperationEntity?
    @Query("SELECT * FROM operations WHERE id = :id") fun observeById(id: String): Flow<OperationEntity?>
    @Query("SELECT * FROM operations WHERE parent_id = :parentId ORDER BY timestamp ASC") suspend fun getChildren(parentId: String): List<OperationEntity>
    @Query("""
        WITH RECURSIVE lineage(id, parent_id, timestamp, expression, postfix, result, angle_mode, depth) AS (
            SELECT id, parent_id, timestamp, expression, postfix, result, angle_mode, 0 FROM operations WHERE id = :id
            UNION ALL
            SELECT o.id, o.parent_id, o.timestamp, o.expression, o.postfix, o.result, o.angle_mode, l.depth + 1
            FROM operations o JOIN lineage l ON o.id = l.parent_id
            WHERE l.depth < :maxDepth
        )
        SELECT id, parent_id, timestamp, expression, postfix, result, angle_mode FROM lineage ORDER BY depth DESC
    """) suspend fun getLineage(id: String, maxDepth: Int = MAX_LINEAGE_DEPTH): List<OperationEntity>
    @Query("DELETE FROM operations WHERE id = :id") suspend fun deleteById(id: String)
    @Query("DELETE FROM operations") suspend fun deleteAll()
}
```

- `MAX_LINEAGE_DEPTH = 1000`: defesa contra ciclo (não deveria existir: o pai sempre é mais antigo).
- `PRAGMA foreign_keys` é ligado pelo Room quando há `foreignKeys`; o teste de `SET NULL` confirma.
- Convention `persistentcalculator.room`: plugin `androidx.room` + `room { schemaDirectory("$projectDir/schemas") }`, KSP.

## Encadeamento na calculadora

`EditorState` ganha `lastOperationId: String?` (id gravado no último `=`) e `parentOperationId: String?` (pai da expressão em edição):

| Ação | `parentOperationId` |
|---|---|
| `=` com sucesso | grava com `parentOperationId`; `lastOperationId` = novo id |
| operador/`%`/`!` com resultado exibido | `parentOperationId = lastOperationId` |
| dígito, ponto, `(` com resultado exibido; **C** | `null` |
| `=` de novo sem edição | não grava (R4.3) |

Os dois ids vão para o `SavedStateHandle`.

```kotlin
// core/operation/domain
data class NewOperation(
    val expression: String,
    val postfixNotation: String,
    val result: BigDecimal,
    val angleMode: AngleMode,
    val parentId: String?,
)

interface OperationRepository {
    suspend fun record(newOperation: NewOperation): Operation   // atribui id e timestamp
    fun observeAll(): Flow<List<Operation>>
    suspend fun getById(id: String): Operation?
    fun observeById(id: String): Flow<Operation?>
    suspend fun getChildren(id: String): List<Operation>
    suspend fun getLineage(id: String): List<Operation>          // a 08 troca o retorno por OperationLineage?
    suspend fun delete(id: String)
    suspend fun deleteAll()
}

// core/operation/data
internal class RoomOperationRepository(
    private val dao: OperationDao,
    private val idProvider: IdProvider,
    private val timeProvider: TimeProvider,
    private val ioDispatcher: CoroutineDispatcher,
) : OperationRepository {
    override suspend fun record(newOperation: NewOperation): Operation = withContext(ioDispatcher) {
        val operation = newOperation.toOperation(id = idProvider.newId(), timestamp = timeProvider.nowMillis())
        dao.insert(OperationMapper.toEntity(operation))
        operation
    }
    // …
}

// core/operation/di/OperationModule.kt
val operationModule = module {
    single { get<CalculatorDatabase>().operationDao() }
    single<OperationRepository> { RoomOperationRepository(get(), get(), get(), get(named(DispatcherNames.IO))) }
}

// core/database/DatabaseModule.kt
val databaseModule = module {
    single { Room.databaseBuilder(androidContext(), CalculatorDatabase::class.java, "persistent_calculator.db").build() }
}
```

No `=`, o `CalculatorViewModel` já avaliou no dispatcher `DEFAULT`; ele obtém a RPN com `engine.compile(expression)` (custo desprezível; ou guarda a `CompiledExpression` da avaliação, se a API da 02 permitir) e chama `runCatching { operationRepository.record(NewOperation(…)) }`. Falha vira o efeito `ShowMessage` (R4.5).

## Decisões de UseCase
Nenhum UseCase. Atribuir `id`/`timestamp` é responsabilidade do repositório (`record`); montar a `NewOperation` é do `CalculatorViewModel`, o único que grava. Ler uma operação (`getById`, `observeById`), usado pela calculadora (08) e pelo histórico (07), é delegação pura ao repositório: não vira UseCase mesmo sendo compartilhado.

## Testes mínimos
- `OperationMapperTest`: ida e volta, `BigDecimal` de 34 dígitos sem perda, `angleMode`.
- `OperationDaoTest` (Robolectric, Room em memória): insert/getById; `observeAll` ordenado e reemitindo ao inserir (coleta em `backgroundScope` + `Channel`); `getChildren` ordenado; `getLineage` de profundidade 3 na ordem raiz → folha; apagar o pai põe `parent_id` dos filhos em `NULL`; `deleteAll`.
- `RoomOperationRepositoryTest` (Room em memória, `FakeIdProvider`, `FakeTimeProvider`, dispatcher de teste como `IO`): `record` atribui id/timestamp dos fakes, grava e devolve; mapeia; falha do DAO propaga.
- `CalculatorViewModelTest` (novos; `FakeOperationRepository` em `core.testing`): `=` grava uma vez com a RPN correta e o `parentId` certo; `=` repetido não grava; operador após resultado → `parentId` = última; dígito após resultado → `parentId = null`; falha ao gravar emite `ShowMessage` e mantém o resultado.
- Ponta a ponta Robolectric (Koin com banco em memória: `loadKoinModules(module { single { Room.inMemoryDatabaseBuilder(…).allowMainThreadQueries().build() } })` sobrescrevendo o `single<CalculatorDatabase>`): calcular `2+3=` e `×4=` e conferir no banco duas operações, a segunda filha da primeira.
- Schema `app/schemas/.../1.json` gerado e commitado.

## Desvios na implementação (spec 05)

| Design | Implementado | Motivo |
|---|---|---|
| `getLineage(id, maxDepth = MAX_LINEAGE_DEPTH)` com valor padrão no DAO | `getLineage(id, maxDepth)` sem padrão; `RoomOperationRepository.MAX_LINEAGE_DEPTH` passa o limite | Valor padrão em função abstrata de DAO depende do gerador do Room; o limite é regra do repositório |
| `record` grava `newOperation.parentId` como veio | Pai que não existe mais vira `null` (raiz) | O pai pode ser apagado no histórico (07) entre o `=` e a continuação; gravar o id violaria a chave estrangeira e a conta seria perdida |
| `engine.compile` além da avaliação | `=` compila **uma** vez e avalia a mesma `CompiledExpression` (RPN e valor da mesma árvore) | Evita compilar duas vezes; a prévia ao vivo continua com `engine.evaluate` |
| `runCatching { record }` | `runCatching` que repassa `CancellationException` e registra a falha no log | Cancelamento do `viewModelScope` não pode virar Snackbar |
| Encadeamento só no `=`, operador e dígito | Regras completas no `ExpressionEditor` (`EditorChainTest`): pós-fixos e `+/−` depois do resultado também geram filha; funções, constantes, `eˣ`, `10ˣ` geram raiz; **apagar** a conta exibida gera raiz; numa continuação o pai fica até a expressão ficar vazia | A tabela do design não cobria as teclas da 04 nem o apagar |
| `FakeOperationRepository` em `core.testing` | Idem, com `failOnRecord` e as mesmas regras do Room (ordem, pai apagado vira raiz) | Testes de falha (R4.5) e de cadeia sem banco |

Decisões não previstas: o resultado aparece depois da gravação (alguns ms no dispatcher `IO`), para que continuar logo depois do `=` já tenha o id do pai; a coluna `result` guarda `BigDecimal.toString()` (ex.: `2E+1`), que volta com o mesmo valor **e** escala; Snackbar com `SnackbarHost` sobre o conteúdo no `CalculatorScreen` (o conteúdo segue stateless) e mostrado numa corrotina própria, para não segurar os efeitos de navegação; `CALCULATOR_SNACKBAR` em `SemanticsTags`. O `MainDispatcherRuleTest` (spec 01) vazava uma exceção não capturada para o próximo `runTest` da mesma JVM e passou a usar um `CoroutineExceptionHandler` local (a nova ordem dos testes expôs o defeito).
