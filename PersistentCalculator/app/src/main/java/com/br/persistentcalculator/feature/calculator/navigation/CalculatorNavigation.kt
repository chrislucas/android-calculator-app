package com.br.persistentcalculator.feature.calculator.navigation

import androidx.compose.ui.geometry.Offset
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.br.persistentcalculator.core.navigation.CalculatorRoute
import com.br.persistentcalculator.feature.calculator.presentation.screen.CalculatorScreen

/**
 * Destino da calculadora. Os efeitos de navegação do ViewModel chegam aqui como lambdas do `AppNavHost`; [onToggleTheme]
 * vem do tema na raiz do app (spec 13), que a calculadora não importa.
 */
fun NavGraphBuilder.calculatorDestination(
    onNavigateToHistory: () -> Unit,
    onNavigateToGraph: () -> Unit,
    onToggleTheme: (centerInRoot: Offset) -> Unit,
) {
    composable<CalculatorRoute> {
        CalculatorScreen(onNavigateToHistory = onNavigateToHistory, onNavigateToGraph = onNavigateToGraph, onToggleTheme = onToggleTheme)
    }
}
