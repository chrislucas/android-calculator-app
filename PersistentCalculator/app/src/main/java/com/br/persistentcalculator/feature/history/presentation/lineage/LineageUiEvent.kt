package com.br.persistentcalculator.feature.history.presentation.lineage

import com.br.persistentcalculator.core.navigation.ContinueMode

/** Intenções da tela da cadeia (spec 08, R2). */
sealed interface LineageUiEvent {
    /** Ancestral ou filha: abre a cadeia daquela operação. */
    data class OperationClicked(val operationId: String) : LineageUiEvent

    data object PreviousBranchClicked : LineageUiEvent

    data object NextBranchClicked : LineageUiEvent

    data class ContinueClicked(val mode: ContinueMode) : LineageUiEvent

    data object BackClicked : LineageUiEvent
}
