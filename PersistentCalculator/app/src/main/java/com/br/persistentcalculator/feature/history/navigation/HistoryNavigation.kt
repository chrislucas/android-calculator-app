package com.br.persistentcalculator.feature.history.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.br.persistentcalculator.core.navigation.HistoryRoute
import com.br.persistentcalculator.feature.history.presentation.screen.HistoryScreen

/** Destino do histórico (spec 07). Registrado só no `AppNavHost`, que decide o que "voltar" faz. */
fun NavGraphBuilder.historyDestination(onNavigateBack: () -> Unit) {
    composable<HistoryRoute> {
        HistoryScreen(onNavigateBack = onNavigateBack)
    }
}
