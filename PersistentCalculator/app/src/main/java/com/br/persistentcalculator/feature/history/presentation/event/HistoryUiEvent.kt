package com.br.persistentcalculator.feature.history.presentation.event

import com.br.persistentcalculator.core.navigation.ContinueMode

/** Intenções da tela de histórico (spec 07). Exclusão é uma família à parte: tem o ciclo pedir → desfazer/confirmar. */
sealed interface HistoryUiEvent {
    data class ItemClicked(val operationId: String) : HistoryUiEvent

    data object DetailDismissed : HistoryUiEvent

    data class CopyResultClicked(val operationId: String) : HistoryUiEvent

    data object BackPressed : HistoryUiEvent

    /** Saídas do detalhe para outras telas (spec 08): continuar na calculadora ou ver a cadeia. */
    sealed interface NavigationEvent : HistoryUiEvent {
        data class ContinueClicked(val operationId: String, val mode: ContinueMode) : NavigationEvent

        data class ViewLineageClicked(val operationId: String) : NavigationEvent
    }

    sealed interface DeleteEvent : HistoryUiEvent {
        /** Esconde na hora e oferece desfazer; nada sai do banco ainda (R3.1). */
        data class DeleteRequested(val operationId: String) : DeleteEvent

        data class UndoDeleteClicked(val operationId: String) : DeleteEvent

        /** O Snackbar sumiu sem desfazer: agora apaga no banco. */
        data class DeleteSnackbarDismissed(val operationId: String) : DeleteEvent

        /** Confirmado no diálogo: apaga banco e fita (R3.3). */
        data object ClearAllConfirmed : DeleteEvent
    }
}
