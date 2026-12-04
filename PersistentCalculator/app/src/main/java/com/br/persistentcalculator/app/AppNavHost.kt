package com.br.persistentcalculator.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.br.persistentcalculator.core.navigation.CalculatorRoute
import com.br.persistentcalculator.feature.calculator.navigation.calculatorDestination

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
            // Destinos ainda não existem: histórico chega na spec 07 e gráficos na spec 11.
            onNavigateToHistory = {},
            onNavigateToGraph = {},
        )
    }
}
