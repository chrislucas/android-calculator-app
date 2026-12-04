package com.br.persistentcalculator.feature.calculator.presentation.state

import com.br.persistentcalculator.core.expression.model.AngleMode

sealed class CalculatorUiState {
    /** Até ler as preferências (modo de ângulo, painel): evita mostrar o modo errado e trocar na frente do usuário. */
    data object Loading : CalculatorUiState()

    /** [expression] é canônica (`.` decimal, `× ÷ −`); a tela a converte para o locale. */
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
    ) : CalculatorUiState()
}
