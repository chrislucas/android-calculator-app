package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.analysis.FunctionAnalyzer
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.FunctionAnalysis
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.presentation.state.AnalysisUi
import com.br.persistentcalculator.feature.graph.presentation.state.CriticalPointUi
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionPointsUi
import kotlin.math.max
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

/** O que a análise olha: as funções desenhadas, o intervalo visível e o modo de ângulo. */
internal data class AnalysisRequest(val inputs: List<PlotInput>, val viewport: Viewport, val angleMode: AngleMode)

/** Análise pronta e o pedido que a gerou, para a tela saber se ela ainda vale para as funções atuais. */
internal data class AnalyzedState(val request: AnalysisRequest, val analysis: FunctionAnalysis)

/**
 * Pontos notáveis do gráfico (spec 12, R1.1, R1.2 e R1.4), dono do [GraphViewModel].
 *
 * - Liga e desliga com **Analisar** (guardado no [SavedStateHandle]).
 * - Roda só depois de [ANALYSIS_DELAY_MILLIS] sem mudança de funções, viewport ou modo de ângulo (D3: nada durante o
 *   gesto), no [defaultDispatcher]. `collectLatest` faz a espera e descarta o resultado obsoleto: um pedido novo cancela a
 *   espera ou a análise em curso, e o resultado dela nunca chega ao estado. A análise é síncrona: `ensureActive` entre os
 *   buscadores faz o cancelamento parar o trabalho, não só descartar o resultado.
 * - [selected] é o ponto do cartão. Uma análise nova o troca pelo mesmo ponto recalculado ([AnalysisUi.pointMatching]: os
 *   últimos algarismos mudam com o viewport), ou o tira se o ponto deixou de existir.
 */
internal class GraphAnalysis(
    private val analyzer: FunctionAnalyzer,
    private val savedStateHandle: SavedStateHandle,
    private val defaultDispatcher: CoroutineDispatcher,
) {
    private val _isEnabled = MutableStateFlow(savedStateHandle.get<Boolean>(KEY_ENABLED) ?: false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _result = MutableStateFlow<AnalyzedState?>(null)
    val result: StateFlow<AnalyzedState?> = _result.asStateFlow()

    private val _selected = MutableStateFlow<CriticalPointUi?>(null)
    val selected: StateFlow<CriticalPointUi?> = _selected.asStateFlow()

    fun setEnabled(isEnabled: Boolean) {
        _isEnabled.value = isEnabled
        savedStateHandle[KEY_ENABLED] = isEnabled
        if (!isEnabled) _selected.value = null
    }

    fun select(point: CriticalPointUi?) {
        _selected.value = point
    }

    suspend fun run(requests: Flow<AnalysisRequest>) {
        combine(requests, isEnabled) { request, isEnabled -> request.takeIf { isEnabled } }
            .collectLatest { request ->
                delay(ANALYSIS_DELAY_MILLIS)
                val previousWidth = _result.value?.request?.viewport?.width ?: 0.0
                val analyzed = request?.takeIf { it.inputs.isNotEmpty() }?.let { analyze(it) }
                _result.value = analyzed
                _selected.value = _selected.value?.let { point -> analyzed?.let { follow(point, it, previousWidth) } }
            }
    }

    /** Tolerância pela maior das duas larguras: depois de um zoom forte, a anterior é a que mede o erro do ponto antigo. */
    private fun follow(point: CriticalPointUi, analyzed: AnalyzedState, previousWidth: Double): CriticalPointUi? =
        toUi(analyzed, analyzed.request.inputs, analyzed.request.angleMode)
            ?.pointMatching(point, SELECTION_MATCH_FRACTION * max(previousWidth, analyzed.request.viewport.width))

    private suspend fun analyze(request: AnalysisRequest): AnalyzedState = withContext(defaultDispatcher) {
        val functions = request.inputs.map { it.toPlotFunction() }
        AnalyzedState(request, analyzer.analyze(functions, request.viewport, request.angleMode, checkCancelled = ::ensureActive))
    }

    companion object {
        const val ANALYSIS_DELAY_MILLIS = 300L

        /**
         * Quanto o ponto do cartão pode ter andado numa reanálise, em fração da largura visível: bem abaixo de um pixel e
         * da distância entre dois pontos da mesma função (a grade dos buscadores tem 1000 intervalos).
         */
        const val SELECTION_MATCH_FRACTION = 1e-4
        private const val KEY_ENABLED = "graph.analysis_enabled"

        /**
         * A análise para a tela, se ela foi feita para as funções e o modo de ângulo de agora (o viewport pode ter andado:
         * os pontos estão em coordenadas do mundo). Uma função editada perde os marcadores na hora, sem esperar a próxima.
         */
        fun toUi(state: AnalyzedState?, inputs: List<PlotInput>, angleMode: AngleMode): AnalysisUi? {
            if (state == null || state.request.inputs != inputs || state.request.angleMode != angleMode) return null
            val colors = inputs.associate { it.id to it.colorIndex }
            fun CriticalPoint.toUi() = CriticalPointUi(type, x, y, functionIds.mapNotNull(colors::get).sorted())
            return AnalysisUi(
                functions = inputs.map { input ->
                    FunctionPointsUi(
                        functionId = input.id,
                        colorIndex = input.colorIndex,
                        points = state.analysis.pointsByFunction[input.id].orEmpty().map { it.toUi() },
                        isTruncated = input.id in state.analysis.truncatedFunctionIds,
                    )
                },
                intersections = state.analysis.intersections.map { it.toUi() },
            )
        }
    }
}
