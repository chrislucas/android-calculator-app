package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.expression.CompiledExpression
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.axis.AxisTicks
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import com.br.persistentcalculator.feature.graph.presentation.effect.GraphUiEffect
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.FunctionEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ModeEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.TraceEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent
import com.br.persistentcalculator.feature.graph.presentation.state.AxisUi
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceUi
import com.br.persistentcalculator.feature.graph.presentation.state.TraceValueUi
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Tela de gráficos (spec 11). Sem UseCase: compila com o [parser] e amostra com o [sampler] direto (design, "Decisões de
 * UseCase").
 *
 * Fluxo do viewport (R4.1): gestos mudam o viewport no mesmo evento; as curvas são amostradas em coordenadas do mundo,
 * fora da main ([defaultDispatcher], uma `async` por função visível), com margem de [SAMPLING_MARGIN] além das bordas.
 * `conflate` + `collectLatest`: um pedido novo cancela a amostragem em curso e nunca há fila de trabalho obsoleto (R2.2).
 */
class GraphViewModel(
    private val savedStateHandle: SavedStateHandle,
    parser: FunctionDefinitionParser,
    private val sampler: FunctionSampler,
    idProvider: IdProvider,
    private val defaultDispatcher: CoroutineDispatcher,
    private val mainDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val functions = GraphFunctions(savedStateHandle, parser, idProvider, viewModelScope, mainDispatcher, defaultDispatcher)
    private val viewport = GraphViewport(savedStateHandle)
    private val angleMode = MutableStateFlow(savedStateHandle.get<String>(KEY_ANGLE_MODE)?.let(AngleMode::valueOf) ?: AngleMode.RAD)
    private val trace = MutableStateFlow<TraceUi?>(null)
    private val plots = MutableStateFlow<List<PlotUi>>(emptyList())

    val uiState: StateFlow<GraphUiState> =
        combine(functions.entries, viewport.state, plots, trace, angleMode, ::toUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.Eagerly,
                toUiState(functions.entries.value, viewport.state.value, emptyList(), null, angleMode.value),
            )

    private val _uiEffect = Channel<GraphUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<GraphUiEffect> = _uiEffect.receiveAsFlow()

    init {
        viewModelScope.launch(mainDispatcher) {
            combine(functions.entries.map(::plotInputs).distinctUntilChanged(), viewport.state, angleMode, ::SamplingRequest)
                .conflate()
                .collectLatest { request -> plots.value = sample(request) }
        }
    }

    fun onEvent(event: GraphUiEvent) {
        when (event) {
            is FunctionEvent -> onFunctionEvent(event)
            is ViewportEvent -> onViewportEvent(event)
            is TraceEvent -> onTraceEvent(event)
            is ModeEvent -> onModeEvent(event)
        }
    }

    private fun onFunctionEvent(event: FunctionEvent) {
        when (event) {
            FunctionEvent.AddClicked -> if (!functions.add()) sendEffect(GraphUiEffect.ShowMessage(R.string.graph_function_limit))
            is FunctionEvent.TextChanged -> functions.changeText(event.id, event.text)
            is FunctionEvent.VisibilityToggled -> functions.toggleVisibility(event.id)
            is FunctionEvent.RemoveClicked -> functions.remove(event.id)
        }
    }

    private fun onViewportEvent(event: ViewportEvent) {
        when (event) {
            is ViewportEvent.CanvasSized -> viewport.resize(event.widthPx, event.heightPx)
            is ViewportEvent.Transformed -> viewport.transform(event.panPx, event.zoom, event.centroidPx)
            is ViewportEvent.AnimationFrame -> viewport.set(event.viewport)
            is ViewportEvent.DoubleTapped -> animateTo(viewport.zoomedAt(ZOOM_STEP, event.positionPx))
            ViewportEvent.ZoomInClicked -> animateTo(viewport.zoomedAt(ZOOM_STEP))
            ViewportEvent.ZoomOutClicked -> animateTo(viewport.zoomedAt(1 / ZOOM_STEP))
            ViewportEvent.FitClicked -> animateTo(viewport.standard())
            is ViewportEvent.AccessibilityPan -> animateTo(viewport.panned(event.direction))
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
                angleMode.value = if (angleMode.value == AngleMode.RAD) AngleMode.DEG else AngleMode.RAD
                savedStateHandle[KEY_ANGLE_MODE] = angleMode.value.name
                trace.value = trace.value?.let { traceAtWorld(it.x) }
            }
        }
    }

    /** R4.3: um valor por função visível e válida; `NaN` quando ela não está definida em [x]. */
    private fun traceAtWorld(x: Double): TraceUi = TraceUi(
        x = x,
        values = plotInputs(functions.entries.value).map {
            TraceValueUi(it.id, it.colorIndex, it.compiled.evaluateDouble(x, angleMode.value))
        },
    )

    private fun animateTo(target: Viewport) = sendEffect(GraphUiEffect.AnimateViewportTo(target))

    private fun sendEffect(effect: GraphUiEffect) {
        viewModelScope.launch(mainDispatcher) { _uiEffect.send(effect) }
    }

    private suspend fun sample(request: SamplingRequest): List<PlotUi> {
        val size = request.viewport.canvasSize ?: return emptyList()
        val area = request.viewport.viewport.expandedBy(SAMPLING_MARGIN)
        val widthPx = (size.width * (1 + 2 * SAMPLING_MARGIN)).roundToInt()
        val heightPx = (size.height * (1 + 2 * SAMPLING_MARGIN)).roundToInt()
        return coroutineScope {
            request.inputs.map { input ->
                async(defaultDispatcher) {
                    val segments = sampler.sample({ x -> input.compiled.evaluateDouble(x, request.angleMode) }, area, widthPx, heightPx)
                    PlotUi(input.id, input.colorIndex, input.revision, segments)
                }
            }.awaitAll()
        }
    }

    /** Funções que entram no desenho: visíveis e com a última validação boa. */
    private data class PlotInput(val id: String, val colorIndex: Int, val revision: Int, val compiled: CompiledExpression)

    private data class SamplingRequest(val inputs: List<PlotInput>, val viewport: ViewportState, val angleMode: AngleMode)

    private companion object {
        const val SAMPLING_MARGIN = 0.25
        const val ZOOM_STEP = 2.0
        const val X_TICK_TARGET = 8
        const val MIN_Y_TICK_TARGET = 2
        const val MAX_Y_TICK_TARGET = 16
        const val KEY_ANGLE_MODE = "graph.angle_mode"

        fun plotInputs(entries: List<FunctionEntry>): List<PlotInput> = entries.mapNotNull { entry ->
            entry.compiled?.takeIf { entry.isVisible }?.let { PlotInput(entry.id, entry.colorIndex, entry.revision, it) }
        }

        fun toUiState(
            entries: List<FunctionEntry>,
            viewportState: ViewportState,
            plots: List<PlotUi>,
            trace: TraceUi?,
            angleMode: AngleMode,
        ) = GraphUiState.Ready(
            functions = entries.map(FunctionEntry::toUi),
            viewport = viewportState.viewport,
            plots = plots,
            axis = axisFor(viewportState),
            trace = trace,
            angleMode = angleMode,
        )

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
