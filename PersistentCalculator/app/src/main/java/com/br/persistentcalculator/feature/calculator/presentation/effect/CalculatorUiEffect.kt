package com.br.persistentcalculator.feature.calculator.presentation.effect

sealed interface CalculatorUiEffect {
    data object NavigateToHistory : CalculatorUiEffect

    data object NavigateToGraph : CalculatorUiEffect
}
