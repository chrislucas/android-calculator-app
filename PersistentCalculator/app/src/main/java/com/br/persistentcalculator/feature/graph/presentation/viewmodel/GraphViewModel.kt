package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.analysis.FunctionAnalyzer
import com.br.persistentcalculator.feature.graph.domain.analysis.ValueTableBuilder
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser
import com.br.persistentcalculator.feature.graph.domain.repository.GraphFunctionRepository
import com.br.persistentcalculator.feature.graph.domain.repository.GraphPreferencesRepository
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import com.br.persistentcalculator.feature.graph.presentation.effect.GraphUiEffect
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.AnalysisEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ModeEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TableEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TraceEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AnalysisUi
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.CriticalPointUi
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceValueUi
import com.br.persistentcalculator.feature.graph.presentation.state.ValueTableUi
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Tela de gráficos (specs 11 e 12). Sem UseCase (design, "Decisões de UseCase"): compila com o parser, amostra, analisa e
 * monta a tabela com as classes de domínio da feature e lê/grava com os repositórios direto. Cada parte tem a sua classe
 * do pacote ([GraphFunctions], [GraphViewport], [GraphPlots], [GraphAnalysis], [GraphValueTable], [GraphStorage]).
 *
 * Abertura (spec 12, R3.3): com o [SavedStateHandle] preenchido (morte do processo), a tela nasce `Ready` com ele; sem
 * ele, fica `Loading` até ler as funções do `graph.db` e as preferências do DataStore. Curvas, análise e gravação só
 * começam depois disso, para a leitura nunca ser sobrescrita pela tela vazia.
 */
class GraphViewModel(
    private val savedStateHandle: SavedStateHandle,
    parser: FunctionDefinitionParser,
    sampler: FunctionSampler,
    analyzer: FunctionAnalyzer,
    tableBuilder: ValueTableBuilder,
    functionRepository: GraphFunctionRepository,
    preferencesRepository: GraphPreferencesRepository,
    idProvider: IdProvider,
    defaultDispatcher: CoroutineDispatcher,
    private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val functions = GraphFunctions(savedStateHandle, parser, idProvider, viewModelScope, mainDispatcher, defaultDispatcher)
    private val viewport = GraphViewport(savedStateHandle)
    private val plots = GraphPlots(sampler, defaultDispatcher)
    private val analysis = GraphAnalysis(analyzer, savedStateHandle, defaultDispatcher)
    private val table = GraphValueTable(tableBuilder)
    private val storage = GraphStorage(functionRepository, preferencesRepository)
    private val angleMode = MutableStateFlow(savedStateHandle.get<String>(KEY_ANGLE_MODE)?.let(AngleMode::valueOf) ?: AngleMode.RAD)
    private val trace = MutableStateFlow<TraceUi?>(null)
    private val isClearConfirmationVisible = MutableStateFlow(false)
    private val isLoaded = MutableStateFlow(functions.hasSavedState || viewport.hasSavedState)

    private val plotInputs: StateFlow<List<PlotInput>> = functions.entries.map { it.plotInputs() }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, functions.entries.value.plotInputs())

    /** Só muda com funções, modo de ângulo ou análise nova: arrastar o gráfico não remonta os pontos. */
    private val analysisUi: StateFlow<AnalysisUi?> =
        combine(analysis.isEnabled, analysis.result, plotInputs, angleMode) { isEnabled, result, inputs, mode ->
            if (isEnabled) GraphAnalysis.toUi(result, inputs, mode) else null
        }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val tableUi: StateFlow<ValueTableUi?> =
        combine(table.input, plotInputs, angleMode, table::toUi)
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val screenParts: StateFlow<ScreenParts> =
        combine(functions.entries, viewport.state, plots.state, trace, angleMode, ::ScreenParts).stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            ScreenParts(functions.entries.value, viewport.state.value, plots.state.value, trace.value, angleMode.value),
        )

    private val analysisParts: StateFlow<AnalysisParts> =
        combine(analysis.isEnabled, analysisUi, analysis.selected, tableUi, isClearConfirmationVisible, ::AnalysisParts).stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            AnalysisParts(analysis.isEnabled.value, analysisUi.value, analysis.selected.value, tableUi.value, false),
        )

    val uiState: StateFlow<GraphUiState> =
        combine(isLoaded, screenParts, analysisParts, ::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(isLoaded.value, screenParts.value, analysisParts.value))

    private val _uiEffect = Channel<GraphUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<GraphUiEffect> = _uiEffect.receiveAsFlow()

    init {
        viewModelScope.launch(mainDispatcher) {
            if (!isLoaded.value) restoreStored()
            launch { plots.run(combine(plotInputs, viewport.state, angleMode, ::SamplingRequest)) }
            launch {
                analysis.run(
                    combine(plotInputs, viewport.state.map { it.viewport }.distinctUntilChanged(), angleMode, ::AnalysisRequest),
                )
            }
            launch { storage.saveFunctions(functions.entries) }
            launch { storage.saveViewports(viewport.state.map { it.viewport }) }
        }
    }

    fun onEvent(event: GraphUiEvent) {
        when (event) {
            is FunctionEvent -> onFunctionEvent(event)
            is ViewportEvent -> onViewportEvent(event)
            is TraceEvent -> onTraceEvent(event)
            is ModeEvent -> onModeEvent(event)
            is AnalysisEvent -> onAnalysisEvent(event)
            is TableEvent -> onTableEvent(event)
        }
    }

    private suspend fun restoreStored() {
        val stored = storage.load()
        functions.restoreStored(stored.functions)
        stored.preferences.viewport?.let(viewport::restoreStored)
        setAngleMode(stored.preferences.angleMode)
        analysis.setEnabled(stored.preferences.isAnalysisEnabled)
        isLoaded.value = true
    }

    private fun onFunctionEvent(event: FunctionEvent) {
        when (event) {
            FunctionEvent.AddClicked -> if (!functions.add()) sendEffect(GraphUiEffect.ShowMessage(R.string.graph_function_limit))

            is FunctionEvent.TextChanged -> functions.changeText(event.id, event.text)

            is FunctionEvent.VisibilityToggled -> functions.toggleVisibility(event.id)

            is FunctionEvent.RemoveClicked -> functions.remove(event.id)

            FunctionEvent.ClearAllClicked -> isClearConfirmationVisible.value = true

            FunctionEvent.ClearAllDismissed -> isClearConfirmationVisible.value = false

            FunctionEvent.ClearAllConfirmed -> {
                isClearConfirmationVisible.value = false
                functions.clear()
                trace.value = null
                analysis.select(null)
                table.close()
                viewModelScope.launch(mainDispatcher) { storage.clearFunctions() }
            }
        }
    }

    private fun onViewportEvent(event: ViewportEvent) {
        when (event) {
            is ViewportEvent.CanvasSized -> viewport.resize(event.widthPx, event.heightPx)
            is ViewportEvent.Transformed -> viewport.transform(event.panPx, event.zoom, event.centroidPx)
            is ViewportEvent.AnimationFrame -> viewport.set(event.viewport)
            is ViewportEvent.DoubleTapped -> sendEffect(GraphUiEffect.AnimateViewportTo(viewport.zoomedAt(ZOOM_STEP, event.positionPx)))
            ViewportEvent.ZoomInClicked -> sendEffect(GraphUiEffect.AnimateViewportTo(viewport.zoomedAt(ZOOM_STEP)))
            ViewportEvent.ZoomOutClicked -> sendEffect(GraphUiEffect.AnimateViewportTo(viewport.zoomedAt(1 / ZOOM_STEP)))
            ViewportEvent.FitClicked -> sendEffect(GraphUiEffect.AnimateViewportTo(viewport.standard()))
            is ViewportEvent.AccessibilityPan -> sendEffect(GraphUiEffect.AnimateViewportTo(viewport.panned(event.direction)))
        }
    }

    private fun onTraceEvent(event: TraceEvent) {
        trace.value = when (event) {
            is TraceEvent.Started -> traceAtWorld(viewport.worldX(event.positionPx))
            is TraceEvent.Moved -> traceAtWorld(viewport.worldX(event.positionPx))
            TraceEvent.Ended -> null
        }
    }

    private fun onModeEvent(event: ModeEvent) {
        when (event) {
            ModeEvent.AngleModeToggled -> {
                setAngleMode(if (angleMode.value == AngleMode.RAD) AngleMode.DEG else AngleMode.RAD)
                trace.value = trace.value?.let { traceAtWorld(it.x) }
                val mode = angleMode.value
                viewModelScope.launch(mainDispatcher) { storage.saveAngleMode(mode) }
            }
        }
    }

    private fun onAnalysisEvent(event: AnalysisEvent) {
        when (event) {
            AnalysisEvent.Toggled -> {
                val isEnabled = !analysis.isEnabled.value
                analysis.setEnabled(isEnabled)
                viewModelScope.launch(mainDispatcher) { storage.saveAnalysisEnabled(isEnabled) }
            }

            is AnalysisEvent.PointTapped -> analysis.select(event.point)

            AnalysisEvent.PointCardDismissed -> analysis.select(null)

            is AnalysisEvent.PointListItemClicked -> {
                analysis.select(event.point)
                sendEffect(GraphUiEffect.AnimateViewportTo(viewport.centeredOn(event.point.x, event.point.y)))
            }
        }
    }

    private fun onTableEvent(event: TableEvent) {
        when (event) {
            TableEvent.Opened -> table.open(axisFor(viewport.state.value).x)
            TableEvent.Dismissed -> table.close()
            is TableEvent.StartChanged -> table.changeStart(event.text)
            is TableEvent.StepChanged -> table.changeStep(event.text)
        }
    }

    private fun setAngleMode(mode: AngleMode) {
        angleMode.value = mode
        savedStateHandle[KEY_ANGLE_MODE] = mode.name
    }

    /** R4.3: um valor por função visível e válida; `NaN` quando ela não está definida em [x]. */
    private fun traceAtWorld(x: Double): TraceUi = TraceUi(
        x = x,
        values = plotInputs.value.map { TraceValueUi(it.id, it.colorIndex, it.compiled.evaluateDouble(x, angleMode.value)) },
    )

    private fun sendEffect(effect: GraphUiEffect) {
        viewModelScope.launch(mainDispatcher) { _uiEffect.send(effect) }
    }

    /** Partes do estado que vêm da spec 11. */
    private data class ScreenParts(
        val entries: List<FunctionEntry>,
        val viewport: ViewportState,
        val plots: List<PlotUi>,
        val trace: TraceUi?,
        val angleMode: AngleMode,
    )

    /** Partes do estado que vêm da spec 12. */
    private data class AnalysisParts(
        val isAnalysisEnabled: Boolean,
        val analysis: AnalysisUi?,
        val selected: CriticalPointUi?,
        val table: ValueTableUi?,
        val isClearConfirmationVisible: Boolean,
    )

    private companion object {
        const val ZOOM_STEP = 2.0
        const val X_TICK_TARGET = 8
        const val MIN_Y_TICK_TARGET = 2
        const val MAX_Y_TICK_TARGET = 16
        const val KEY_ANGLE_MODE = "graph.angle_mode"

        /** O cartão só fica aberto enquanto o ponto dele (ou ele recalculado: [AnalysisUi.pointMatching]) está na análise atual. */
        fun toUiState(isLoaded: Boolean, screen: ScreenParts, parts: AnalysisParts): GraphUiState {
            if (!isLoaded) return GraphUiState.Loading
            return GraphUiState.Ready(
                functions = screen.entries.map(FunctionEntry::toUi),
                viewport = screen.viewport.viewport,
                plots = screen.plots,
                axis = axisFor(screen.viewport),
                trace = screen.trace,
                angleMode = screen.angleMode,
                isAnalysisEnabled = parts.isAnalysisEnabled,
                analysis = parts.analysis,
                selectedPoint = parts.selected?.let { point ->
                    parts.analysis?.pointMatching(point, GraphAnalysis.SELECTION_MATCH_FRACTION * screen.viewport.viewport.width)
                },
                table = parts.table,
                isClearConfirmationVisible = parts.isClearConfirmationVisible,
            )
        }

        /** Marcas com o mesmo espaçamento em pixels nos dois eixos. */
        fun axisFor(state: ViewportState): AxisUi {
            val yTarget = state.canvasSize
                ?.let { (X_TICK_TARGET * it.height.toDouble() / it.width).roundToInt().coerceIn(MIN_Y_TICK_TARGET, MAX_Y_TICK_TARGET) }
                ?: X_TICK_TARGET
            return AxisUi(
                x = AxisTicks.compute(state.viewport.xMin, state.viewport.xMax, X_TICK_TARGET),
                y = AxisTicks.compute(state.viewport.yMin, state.viewport.yMax, yTarget),
            )
        }
    }
}
