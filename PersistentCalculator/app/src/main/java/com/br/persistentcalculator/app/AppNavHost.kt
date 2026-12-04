package com.br.persistentcalculator.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.br.persistentcalculator.core.navigation.CalculatorRoute
import com.br.persistentcalculator.core.navigation.HistoryRoute
import com.br.persistentcalculator.feature.calculator.navigation.calculatorDestination
import com.br.persistentcalculator.feature.history.navigation.historyDestination

/** Grafo de navegação do app: único lugar que registra destinos (cada feature expõe o seu). */
@Composable
fun AppNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = CalculatorRoute(),
        modifier = modifier,
    ) {
        calculatorDestination(
            // Toque duplo no botão não empilha dois históricos.
            onNavigateToHistory = { navController.navigate(HistoryRoute) { launchSingleTop = true } },
            // Gráficos chegam na spec 11.
            onNavigateToGraph = {},
        )
        historyDestination(
            // navigateUp não sai do destino inicial: um toque duplo em voltar não deixa a pilha vazia.
            onNavigateBack = { navController.navigateUp() },
        )
    }
}
