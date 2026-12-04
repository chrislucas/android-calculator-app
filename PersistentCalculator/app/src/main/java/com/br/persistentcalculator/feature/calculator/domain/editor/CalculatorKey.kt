package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.BinaryOperator

/** Teclas que editam a expressão. Apagar, limpar e `=` não editam por tecla: são operações do [ExpressionEditor]. */
sealed interface CalculatorKey {
    data class Digit(val value: Int) : CalculatorKey {
        init {
            require(value in 0..MAX_DIGIT) { "Dígito fora de 0..9: $value" }
        }

        private companion object {
            const val MAX_DIGIT = 9
        }
    }

    data object DecimalPoint : CalculatorKey

    data class Operator(val operator: BinaryOperator) : CalculatorKey

    /** Botão `( )`: abre ou fecha conforme o contexto (R1.4). */
    data object Parenthesis : CalculatorKey

    data object Percent : CalculatorKey

    /** Botão `+/−`: alterna o sinal do último número (R1.6). */
    data object ToggleSign : CalculatorKey
}
