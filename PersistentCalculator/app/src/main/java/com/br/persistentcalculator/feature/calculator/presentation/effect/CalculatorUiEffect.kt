package com.br.persistentcalculator.feature.calculator.presentation.effect

import androidx.annotation.StringRes

sealed interface CalculatorUiEffect {
    data object NavigateToHistory : CalculatorUiEffect

    data object NavigateToGraph : CalculatorUiEffect

    /** Aviso passageiro (Snackbar), ex.: falha ao gravar a operação (spec 05, R4.5). */
    data class ShowMessage(@param:StringRes val messageRes: Int) : CalculatorUiEffect
}
