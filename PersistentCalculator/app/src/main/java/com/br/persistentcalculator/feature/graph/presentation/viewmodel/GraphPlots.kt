package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import com.br.persistentcalculator.core.expression.CompiledExpression
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.PlotFunction
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import com.br.persistentcalculator.feature.graph.presentation.state.PlotUi
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.conflate

/** Função que entra no desenho e na análise: visível e com a última validação boa. */
internal data class PlotInput(val id: String, val colorIndex: Int, val revision: Int, val compiled: CompiledExpression) {
    fun toPlotFunction() = PlotFunction(id = id, source = "", compiled = compiled, colorIndex = colorIndex)
}

internal fun List<FunctionEntry>.plotInputs(): List<PlotInput> = mapNotNull { entry ->
    entry.compiled?.takeIf { entry.isVisible }?.let { PlotInput(entry.id, entry.colorIndex, entry.revision, it) }
}

internal data class SamplingRequest(val inputs: List<PlotInput>, val viewport: ViewportState, val angleMode: AngleMode)

/**
 * Curvas amostradas do gráfico (spec 11, R2.2), dono do [GraphViewModel]. Amostra em coordenadas do mundo, fora da main
 * ([defaultDispatcher], uma `async` por função visível), com margem de [SAMPLING_MARGIN] além das bordas. `conflate` +
 * `collectLatest`: um pedido novo cancela a amostragem em curso e nunca há fila de trabalho obsoleto.
 */
internal class GraphPlots(private val sampler: FunctionSampler, private val defaultDispatcher: CoroutineDispatcher) {
    private val _state = MutableStateFlow<List<PlotUi>>(emptyList())
    val state: StateFlow<List<PlotUi>> = _state.asStateFlow()

    suspend fun run(requests: Flow<SamplingRequest>) {
        requests.conflate().collectLatest { request -> _state.value = sample(request) }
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

    private companion object {
        const val SAMPLING_MARGIN = 0.25
    }
}
