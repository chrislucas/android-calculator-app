package com.br.persistentcalculator.feature.graph.presentation.state

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.Viewport

/** Estado da tela de gráficos (spec 11). Não há `Loading`: a tela nasce pronta, com uma função vazia ou as restauradas. */
sealed class GraphUiState {
    data class Ready(
        val functions: List<FunctionInputUi>,
        val viewport: Viewport,
        val plots: List<PlotUi>,
        val axis: AxisUi,
        val trace: TraceUi?,
        val angleMode: AngleMode,
    ) : GraphUiState() {
        val canAddFunction: Boolean get() = functions.size < MAX_FUNCTIONS
    }

    companion object {
        const val MAX_FUNCTIONS = 6
    }
}
