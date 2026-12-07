# 12 — Análise de funções — Design

## Pacotes

```
feature/graph/
├── domain/
│   ├── model/        FunctionAnalysis.kt (pontos por função + interseções + truncado), ValueTable.kt, GraphPreferences.kt, StoredGraphFunction.kt
│   ├── repository/   GraphFunctionRepository.kt, GraphPreferencesRepository.kt
│   └── analysis/     FunctionAnalyzer.kt (orquestra raízes, extremos, interseções), ValueTableBuilder.kt
├── data/
│   ├── local/        GraphDatabase.kt (@Database version 1), GraphFunctionEntity.kt, GraphFunctionDao.kt
│   ├── repository/   RoomGraphFunctionRepository.kt, DataStoreGraphPreferencesRepository.kt (internal)
│   └── mapper/       GraphFunctionMapper.kt
├── di/               GraphDataModule.kt (val graphDataModule: GraphDatabase, DAO, repositórios, FunctionAnalyzer, ValueTableBuilder; em app.AppModules)
└── presentation/
    ├── component/    CriticalPointMarkers.kt, CriticalPointCard.kt, CriticalPointList.kt, ValueTableSheet.kt
    └── …             estado/eventos ganham as famílias AnalysisEvent e TableEvent
```

## Decisões

| # | Decisão | Motivo |
|---|---|---|
| D1 | **Banco Room próprio da feature** (`graph.db`), não uma tabela no `CalculatorDatabase` | `core` não pode importar `feature` (a entidade teria de viver em `core`); com banco próprio a feature fica extraível para `:feature:graph` sem tocar no `core` e sem migração no banco das operações |
| D2 | Preferências do gráfico no DataStore único (`core.datastore`), chaves com prefixo `graph_` | Um só arquivo de preferências no app (como a spec 04) |
| D3 | Análise só com o viewport parado (300 ms) | Custo de raízes/extremos por quadro inviável durante o gesto |
| D4 | Forma por tipo de ponto | Cor não pode ser a única pista (acessibilidade) |

## Contratos

```kotlin
data class FunctionAnalysis(
    val pointsByFunction: Map<String, List<CriticalPoint>>,   // raízes e extremos
    val intersections: List<CriticalPoint>,                  // functionIds com 2 ids
    val truncatedFunctionIds: Set<String>,                   // > 50 pontos
)

// domain/analysis — puro e síncrono; o VM chama no dispatcher DEFAULT
class FunctionAnalyzer(
    private val rootFinder: RootFinder, private val extremaFinder: ExtremaFinder, private val intersectionFinder: IntersectionFinder,
) { fun analyze(functions: List<PlotFunction>, viewport: Viewport, angleMode: AngleMode): FunctionAnalysis }

class ValueTableBuilder { fun build(functions: List<PlotFunction>, start: BigDecimal, step: BigDecimal, angleMode: AngleMode): ValueTable }

// di/GraphDataModule.kt
val graphDataModule = module {
    single { Room.databaseBuilder(androidContext(), GraphDatabase::class.java, "graph.db").build() }
    single { get<GraphDatabase>().graphFunctionDao() }
    single<GraphFunctionRepository> { RoomGraphFunctionRepository(get(), get(named(DispatcherNames.IO))) }
    single<GraphPreferencesRepository> { DataStoreGraphPreferencesRepository(get(), get(named(DispatcherNames.IO))) }
    factory { FunctionAnalyzer(RootFinder(), ExtremaFinder(), IntersectionFinder()) }
    factory { ValueTableBuilder() }
}
// graphModule (11): o GraphViewModel ganha FunctionAnalyzer, ValueTableBuilder, GraphFunctionRepository e GraphPreferencesRepository

@Entity(tableName = "graph_functions")
data class GraphFunctionEntity(@PrimaryKey val id: String, val position: Int, val source: String,
                               @ColumnInfo(name = "color_index") val colorIndex: Int, @ColumnInfo(name = "is_visible") val isVisible: Boolean)

@Dao interface GraphFunctionDao {
    @Query("SELECT * FROM graph_functions ORDER BY position") suspend fun getAll(): List<GraphFunctionEntity>
    @Transaction suspend fun replaceAll(entities: List<GraphFunctionEntity>) { deleteAll(); insertAll(entities) }
    @Insert suspend fun insertAll(entities: List<GraphFunctionEntity>)
    @Query("DELETE FROM graph_functions") suspend fun deleteAll()
}
```

- No VM: `combine(functions, viewport, angleMode, isAnalysisEnabled).debounce(300).mapLatest { withContext(defaultDispatcher) { analyzer.analyze(...) } }` (o `debounce` com o dispatcher de teste é controlado por tempo virtual).
- Gravação: `functions.drop(1).debounce(500).collectLatest { graphFunctionRepository.replaceAll(it) }` (repositório direto); restauração no `init` quando o `SavedStateHandle` está vazio.
- Toque em marcador: *hit test* no `PlotCanvas` com raio de 24 dp ao redor do ponto mais próximo.
- `ValueTableBuilder`: gera `x_k = início + k·passo` (k < 200) com `BigDecimal` para não acumular erro de ponto flutuante no `x` exibido; avalia com `Double`.

## Decisões de UseCase
Nenhum UseCase. `FunctionAnalyzer` e `ValueTableBuilder` são regras só do gráfico: classes de domínio da feature, puras, chamadas pelo `GraphViewModel` (que troca para o `DEFAULT`). Ler, gravar e limpar funções e preferências é delegação pura: o ViewModel usa `GraphFunctionRepository` e `GraphPreferencesRepository` direto. Em Robolectric, o `TestPersistentCalculatorApp` reinicia o Koin a cada teste, então o `single<GraphDatabase>` aponta para o `Context` do teste atual; banco em memória por override do `single`.

## Testes mínimos
- `FunctionAnalyzerTest`: `x²−4` e `x` → raízes `±2`, `0`; mínimo em `(0, −4)`; interseções `x²−4 = x`; truncamento > 50.
- `ValueTableBuilderTest`: início `−1`, passo `0.1`, 21 linhas com `x` exatos (`0.3`, não `0.30000000000000004`); passo ≤ 0 rejeitado; `NaN`.
- `GraphFunctionDaoTest` (Room em memória): `replaceAll` atômico, ordem por `position`.
- `DataStoreGraphPreferencesRepositoryTest`.
- `GraphViewModelTest` (novos; repositórios fake): análise só após 300 ms parado; resultado obsoleto descartado; marcador tocado abre cartão; item da lista emite `AnimateViewportTo` centrado; gravação adiada 500 ms; restauração do banco quando o `SavedStateHandle` está vazio e prioridade do `SavedStateHandle` quando presente; limpar com confirmação.
- `CriticalPointMarkersRobolectricTest`: formas por tipo (tag com o tipo), cartão, lista acessível.
- Ponta a ponta: plotar `x^2-4`, ligar **Analisar**, ver dois marcadores de raiz e um de mínimo; recriar a Activity (e reabrir o app em teste com banco em arquivo temporário) e ver a função restaurada.
