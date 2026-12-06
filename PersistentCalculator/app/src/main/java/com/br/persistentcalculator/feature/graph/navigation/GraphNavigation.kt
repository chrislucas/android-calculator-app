package com.br.persistentcalculator.feature.graph.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.br.persistentcalculator.core.navigation.GraphRoute
import com.br.persistentcalculator.feature.graph.presentation.screen.GraphScreen

/** Destino dos gráficos (spec 11). O `AppNavHost` decide o que "voltar" faz com a pilha. */
fun NavGraphBuilder.graphDestination(onNavigateBack: () -> Unit) {
    composable<GraphRoute> {
        GraphScreen(onNavigateBack = onNavigateBack)
    }
}
