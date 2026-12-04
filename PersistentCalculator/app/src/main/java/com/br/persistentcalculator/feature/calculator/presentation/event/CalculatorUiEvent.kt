package com.br.persistentcalculator.feature.calculator.presentation.event

import com.br.persistentcalculator.core.expression.model.BinaryOperator

/** Intenções do usuário na calculadora, em famílias; o ViewModel trata cada família com `when` exaustivo. */
sealed interface CalculatorUiEvent {
    sealed interface InputEvent : CalculatorUiEvent {
        data class DigitPressed(val digit: Int) : InputEvent

        data object DecimalPointPressed : InputEvent

        data class OperatorPressed(val operator: BinaryOperator) : InputEvent

        data object ParenthesisPressed : InputEvent

        data object PercentPressed : InputEvent

        data object ToggleSignPressed : InputEvent
    }

    sealed interface EditEvent : CalculatorUiEvent {
        data object BackspacePressed : EditEvent

        data object ClearPressed : EditEvent
    }

    data object EqualsPressed : CalculatorUiEvent

    sealed interface NavigationEvent : CalculatorUiEvent {
        data object HistoryClicked : NavigationEvent

        data object GraphClicked : NavigationEvent
    }
}
