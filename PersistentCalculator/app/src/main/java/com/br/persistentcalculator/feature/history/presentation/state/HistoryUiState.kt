package com.br.persistentcalculator.feature.history.presentation.state

/** Estado da tela de histórico (spec 07, R4.2). */
sealed class HistoryUiState {
    /** Antes da primeira leitura do banco. */
    data object Loading : HistoryUiState()

    /** Nenhuma operação visível (banco vazio ou todas com exclusão pendente). */
    data object Empty : HistoryUiState()

    /** Seções por dia e, com a *bottom sheet* aberta, o detalhe da operação tocada. */
    data class Content(val sections: List<HistorySectionUi>, val selectedDetail: OperationDetailUi? = null) : HistoryUiState()
}
