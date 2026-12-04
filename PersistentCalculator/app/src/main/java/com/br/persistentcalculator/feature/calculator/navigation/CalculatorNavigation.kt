package com.br.persistentcalculator.feature.calculator.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.br.persistentcalculator.core.navigation.CalculatorRoute
import com.br.persistentcalculator.feature.calculator.presentation.screen.CalculatorScreen

/** Destino da calculadora. Os efeitos de navegação do ViewModel chegam aqui como lambdas do `AppNavHost`. */
fun NavGraphBuilder.calculatorDestination(onNavigateToHistory: () -> Unit, onNavigateToGraph: () -> Unit) {
    composable<CalculatorRoute> {
        CalculatorScreen(onNavigateToHistory = onNavigateToHistory, onNavigateToGraph = onNavigateToGraph)
    }
}
