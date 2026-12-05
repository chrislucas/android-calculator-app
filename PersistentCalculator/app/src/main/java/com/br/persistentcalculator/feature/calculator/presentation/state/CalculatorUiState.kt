package com.br.persistentcalculator.feature.calculator.presentation.state

import com.br.persistentcalculator.core.expression.model.AngleMode

sealed class CalculatorUiState {
    /**
     * Até ler as preferências (modo de ângulo, painel) e, ao abrir continuando de uma operação, até lê-la (spec 08): evita
     * mostrar um estado e trocar na frente do usuário.
     */
    data object Loading : CalculatorUiState()

    /**
     * [expression] é canônica (`.` decimal, `× ÷ −`); a tela a converte para o locale. [ghostClosings] são os fechamentos
     * que faltam, mostrados atenuados depois dela (spec 09); [highlightedGroupingRange] vai do aberto ao fechamento do par
     * realçado (índices de [expression]).
     */
    data class Ready(
        val expression: String,
        val preview: ResultPreview,
        val isResultShown: Boolean,
        val angleMode: AngleMode = AngleMode.DEG,
        val isSecondFunctionActive: Boolean = false,
        val isScientificPanelVisible: Boolean = false,
        val canUndo: Boolean = false,
        val canRedo: Boolean = false,
        val tape: List<TapeEntryUi> = emptyList(),
        val continuation: ContinuationUi? = null,
        val ghostClosings: String = "",
        val highlightedGroupingRange: IntRange? = null,
    ) : CalculatorUiState()
}
