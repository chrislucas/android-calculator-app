package com.br.persistentcalculator.feature.history.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.navigation.HistoryRoute
import com.br.persistentcalculator.feature.history.presentation.screen.HistoryScreen

/**
 * Destino do histórico (spec 07). Registrado só no `AppNavHost`, que decide o que "voltar", "continuar" e "ver cadeia"
 * fazem com a pilha (spec 08).
 */
fun NavGraphBuilder.historyDestination(
    onNavigateBack: () -> Unit,
    onContinue: (operationId: String, mode: ContinueMode) -> Unit,
    onOpenLineage: (operationId: String) -> Unit,
) {
    composable<HistoryRoute> {
        HistoryScreen(onNavigateBack = onNavigateBack, onContinue = onContinue, onOpenLineage = onOpenLineage)
    }
}
