package com.br.persistentcalculator.feature.calculator.presentation.event

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.feature.calculator.domain.editor.ScientificKeyId

/** Intenções do usuário na calculadora, em famílias; o ViewModel trata cada família com `when` exaustivo. */
sealed interface CalculatorUiEvent {
    sealed interface InputEvent : CalculatorUiEvent {
        data class DigitPressed(val digit: Int) : InputEvent

        data object DecimalPointPressed : InputEvent

        data class OperatorPressed(val operator: BinaryOperator) : InputEvent

        data object ParenthesisPressed : InputEvent

        /** `(`, `[` ou `{` escolhido no menu do toque longo no `( )` (spec 09, R3.1). */
        data class OpenGroupPressed(val kind: GroupingKind) : InputEvent

        data object PercentPressed : InputEvent

        data object ToggleSignPressed : InputEvent
    }

    sealed interface EditEvent : CalculatorUiEvent {
        data object BackspacePressed : EditEvent

        data object ClearPressed : EditEvent

        /** Descarta o vínculo com a operação de onde a conta continua: o próximo `=` grava uma raiz (spec 08, R1.6). */
        data object DiscardContinuationPressed : EditEvent

        /** Desfazer/refazer da edição (spec 06, R3). */
        sealed interface HistoryEditEvent : EditEvent {
            data object UndoPressed : HistoryEditEvent

            data object RedoPressed : HistoryEditEvent
        }
    }

    /** Fita da sessão (spec 06, R2). A linha chega pela chave (timestamp); o ViewModel lê o resultado completo na fita. */
    sealed interface TapeEvent : CalculatorUiEvent {
        data class EntryClicked(val timestamp: Long) : TapeEvent
    }

    data object EqualsPressed : CalculatorUiEvent

    /** Painel científico (spec 04). A tecla chega pelo id; o ViewModel resolve com o `2nd`. */
    sealed interface ScientificEvent : CalculatorUiEvent {
        data class KeyPressed(val key: ScientificKeyId) : ScientificEvent

        data object SecondFunctionToggled : ScientificEvent

        data object AngleModeToggled : ScientificEvent

        data object ScientificPanelToggled : ScientificEvent
    }

    sealed interface NavigationEvent : CalculatorUiEvent {
        data object HistoryClicked : NavigationEvent

        data object GraphClicked : NavigationEvent
    }
}
