package com.br.persistentcalculator.feature.history.presentation.effect

import androidx.annotation.StringRes

/** Efeitos de uma vez da tela de histórico (spec 07, R4.2). */
sealed interface HistoryUiEffect {
    /** Snackbar "Operação excluída" com Desfazer; o resultado volta como `UndoDeleteClicked` ou `DeleteSnackbarDismissed`. */
    data class ShowUndoDelete(val operationId: String) : HistoryUiEffect

    /** Valor completo, sem formatação de locale, para colar em qualquer lugar (R2.2). */
    data class CopyToClipboard(val plainResult: String) : HistoryUiEffect

    data class ShowMessage(@param:StringRes val messageRes: Int) : HistoryUiEffect

    data object NavigateBack : HistoryUiEffect
}
