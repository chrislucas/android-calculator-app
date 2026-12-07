package com.br.persistentcalculator.feature.graph.presentation.state

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.Viewport

/**
 * Estado da tela de gráficos (specs 11 e 12). `Loading` só na primeira abertura do processo, enquanto as funções e as
 * preferências gravadas são lidas (spec 12, R3.3); com o `SavedStateHandle` a tela nasce `Ready`.
 */
sealed class GraphUiState {
    data object Loading : GraphUiState()

    /**
     * [analysis] é `null` com **Analisar** desligado ou enquanto a análise das funções atuais não chegou; [selectedPoint]
     * abre o cartão; [table] abre a folha da tabela; [isClearConfirmationVisible] abre a confirmação de **Limpar gráficos**.
     */
    data class Ready(
        val functions: List<FunctionInputUi>,
        val viewport: Viewport,
        val plots: List<PlotUi>,
        val axis: AxisUi,
        val trace: TraceUi?,
        val angleMode: AngleMode,
        val isAnalysisEnabled: Boolean = false,
        val analysis: AnalysisUi? = null,
        val selectedPoint: CriticalPointUi? = null,
        val table: ValueTableUi? = null,
        val isClearConfirmationVisible: Boolean = false,
    ) : GraphUiState() {
        val canAddFunction: Boolean get() = functions.size < MAX_FUNCTIONS
    }

    companion object {
        const val MAX_FUNCTIONS = 6
    }
}
