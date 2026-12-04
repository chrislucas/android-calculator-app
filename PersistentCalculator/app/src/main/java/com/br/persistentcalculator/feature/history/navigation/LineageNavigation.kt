package com.br.persistentcalculator.feature.history.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.navigation.OperationLineageRoute
import com.br.persistentcalculator.feature.history.presentation.lineage.LineageScreen

/** Destino da cadeia (spec 08). O `AppNavHost` decide o que cada saída faz com a pilha. */
fun NavGraphBuilder.lineageDestination(
    onNavigateBack: () -> Unit,
    onOpenLineage: (operationId: String) -> Unit,
    onSwitchBranch: (operationId: String) -> Unit,
    onContinue: (operationId: String, mode: ContinueMode) -> Unit,
) {
    composable<OperationLineageRoute> {
        LineageScreen(
            onNavigateBack = onNavigateBack,
            onOpenLineage = onOpenLineage,
            onSwitchBranch = onSwitchBranch,
            onContinue = onContinue,
        )
    }
}
