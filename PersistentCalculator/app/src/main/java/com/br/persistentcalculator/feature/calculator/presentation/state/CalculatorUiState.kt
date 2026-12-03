package com.br.persistentcalculator.feature.calculator.presentation.state

sealed class CalculatorUiState {
    /** Reservado para a spec 08 (abrir continuando de uma operação salva). */
    data object Loading : CalculatorUiState()

    /** [expression] é canônica (`.` decimal, `× ÷ −`); a tela a converte para o locale. */
    data class Ready(val expression: String, val preview: ResultPreview, val isResultShown: Boolean) : CalculatorUiState()
}
