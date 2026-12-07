package com.br.persistentcalculator.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.br.persistentcalculator.core.navigation.CalculatorRoute
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.navigation.GraphRoute
import com.br.persistentcalculator.core.navigation.HistoryRoute
import com.br.persistentcalculator.core.navigation.OperationLineageRoute
import com.br.persistentcalculator.feature.calculator.navigation.calculatorDestination
import com.br.persistentcalculator.feature.graph.navigation.graphDestination
import com.br.persistentcalculator.feature.history.navigation.historyDestination
import com.br.persistentcalculator.feature.history.navigation.lineageDestination

/**
 * Grafo de navegação do app: único lugar que registra destinos (cada feature expõe o seu) e que decide o que cada
 * navegação faz com a pilha. [navController] é parâmetro para os testes de navegação conferirem a pilha.
 * [onToggleTheme] vem do `AppTheme` da raiz (spec 13) e chega ao botão de tema da calculadora.
 */
@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    onToggleTheme: (centerInRoot: Offset) -> Unit = {},
) {
    NavHost(
        navController = navController,
        startDestination = CalculatorRoute(),
        modifier = modifier,
    ) {
        calculatorDestination(
            // Toque duplo no botão não empilha dois históricos.
            onNavigateToHistory = { navController.navigate(HistoryRoute) { launchSingleTop = true } },
            onNavigateToGraph = { navController.navigate(GraphRoute) { launchSingleTop = true } },
            onToggleTheme = onToggleTheme,
        )
        historyDestination(
            // navigateUp não sai do destino inicial: um toque duplo em voltar não deixa a pilha vazia.
            onNavigateBack = { navController.navigateUp() },
            onContinue = navController::continueInCalculator,
            onOpenLineage = navController::openLineage,
        )
        graphDestination(onNavigateBack = { navController.navigateUp() })
        lineageDestination(
            onNavigateBack = { navController.navigateUp() },
            onOpenLineage = navController::openLineage,
            onSwitchBranch = navController::switchBranch,
            onContinue = navController::continueInCalculator,
        )
    }
}

/**
 * Spec 08, R1.5: a calculadora com o argumento de continuação **substitui** a que está na pilha (e tudo acima dela),
 * então continuar várias vezes nunca empilha calculadoras. A nova entrada tem `SavedStateHandle` próprio, onde o
 * argumento é consumido uma vez.
 */
private fun NavHostController.continueInCalculator(operationId: String, mode: ContinueMode) {
    navigate(CalculatorRoute(continueFromOperationId = operationId, continueMode = mode)) {
        popUpTo<CalculatorRoute> { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Ancestral ou filha: empilha (voltar retorna à cadeia anterior). Sem `launchSingleTop`, que reaproveitaria a entrada
 * do topo (outra operação) por ser o mesmo destino.
 */
private fun NavHostController.openLineage(operationId: String) {
    navigate(OperationLineageRoute(operationId))
}

/** Outro ramo: substitui a cadeia do topo, para o voltar não percorrer todos os ramos visitados. */
private fun NavHostController.switchBranch(operationId: String) {
    navigate(OperationLineageRoute(operationId)) {
        popUpTo<OperationLineageRoute> { inclusive = true }
    }
}
