package com.br.persistentcalculator.feature.calculator.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.br.persistentcalculator.core.navigation.CalculatorRoute
import com.br.persistentcalculator.feature.calculator.presentation.screen.CalculatorScreen

/** Destino da calculadora. A spec 03 troca a tela visual pela versão com ViewModel e liga o gráfico. */
fun NavGraphBuilder.calculatorDestination(onNavigateToHistory: () -> Unit) {
    composable<CalculatorRoute> {
        CalculatorScreen(onHistoryClick = onNavigateToHistory)
    }
}
