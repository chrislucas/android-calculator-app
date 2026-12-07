package com.br.persistentcalculator.feature.history.presentation.lineage

import com.br.persistentcalculator.core.navigation.ContinueMode

/** Efeitos de uma vez da tela da cadeia (spec 08). Quem decide o que cada um faz com a pilha é o `AppNavHost`. */
sealed interface LineageUiEffect {
    /** Ancestral ou filha: empilha a cadeia nova (voltar retorna a esta). */
    data class NavigateToLineage(val operationId: String) : LineageUiEffect

    /** Outro ramo: substitui esta entrada, para o voltar não percorrer todos os ramos. */
    data class SwitchBranch(val operationId: String) : LineageUiEffect

    data class NavigateToCalculator(val operationId: String, val mode: ContinueMode) : LineageUiEffect

    data object NavigateBack : LineageUiEffect
}
