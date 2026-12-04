package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Tabela do design (spec 03): expressão em edição + tecla → expressão resultante (R1). */
@RunWith(Parameterized::class)
class ExpressionEditorTableTest(private val initial: String, private val key: CalculatorKey, private val expected: String) {
    private val editor = ExpressionEditor()

    @Test
    fun `given expression when key is pressed then expression is edited as in the table`() {
        val result = editor.press(EditorState(expression = initial), key)

        assertEquals("'$initial' + $key", expected, result.expression)
    }

    companion object {
        private val digit = { value: Int -> CalculatorKey.Digit(value) }
        private val plus = CalculatorKey.Operator(BinaryOperator.ADD)
        private val minus = CalculatorKey.Operator(BinaryOperator.SUBTRACT)
        private val times = CalculatorKey.Operator(BinaryOperator.MULTIPLY)
        private val divide = CalculatorKey.Operator(BinaryOperator.DIVIDE)
        private val point = CalculatorKey.DecimalPoint
        private val parenthesis = CalculatorKey.Parenthesis
        private val percent = CalculatorKey.Percent
        private val toggleSign = CalculatorKey.ToggleSign

        @JvmStatic
        @Parameterized.Parameters(name = "{index}: ''{0}'' + {1} = ''{2}''")
        fun cases(): List<Array<Any>> = listOf(
            // R1.1 dígitos e zero à esquerda
            arrayOf("", digit(7), "7"),
            arrayOf("0", digit(0), "0"),
            arrayOf("0", digit(5), "5"),
            arrayOf("2+0", digit(0), "2+0"),
            arrayOf("2+0", digit(5), "2+5"),
            arrayOf("10", digit(0), "100"),
            arrayOf("0.", digit(0), "0.0"),
            arrayOf("1.0", digit(5), "1.05"),
            arrayOf("(2)", digit(3), "(2)3"),
            // R1.2 ponto decimal
            arrayOf("1.", point, "1."),
            arrayOf("1.5", point, "1.5"),
            arrayOf("", point, "0."),
            arrayOf("2+", point, "2+0."),
            arrayOf("12", point, "12."),
            // R1.3 operadores binários
            arrayOf("2+", times, "2×"),
            arrayOf("2", plus, "2+"),
            arrayOf("2×", minus, "2×−"),
            arrayOf("2÷", minus, "2÷−"),
            arrayOf("2×−", minus, "2×−"),
            arrayOf("2×−", plus, "2+"),
            arrayOf("2+", minus, "2−"),
            arrayOf("2−", minus, "2−"),
            arrayOf("", times, ""),
            arrayOf("", plus, ""),
            arrayOf("", divide, ""),
            arrayOf("", minus, "−"),
            arrayOf("−", times, "−"),
            arrayOf("(", minus, "(−"),
            arrayOf("(", times, "("),
            arrayOf("(−", divide, "(−"),
            arrayOf("5%", plus, "5%+"),
            arrayOf("(2)", divide, "(2)÷"),
            // R1.4 parêntese inteligente
            arrayOf("2+(3", parenthesis, "2+(3)"),
            arrayOf("2", parenthesis, "2("),
            arrayOf("", parenthesis, "("),
            arrayOf("2+", parenthesis, "2+("),
            arrayOf("((2)", parenthesis, "((2))"),
            arrayOf("(2)", parenthesis, "(2)("),
            arrayOf("(5%", parenthesis, "(5%)"),
            arrayOf("(2+", parenthesis, "(2+("),
            // R1.5 porcentagem só depois de operando
            arrayOf("50", percent, "50%"),
            arrayOf("(2)", percent, "(2)%"),
            arrayOf("", percent, ""),
            arrayOf("2+", percent, "2+"),
            arrayOf("(", percent, "("),
            // R1.6 trocar sinal do último número
            arrayOf("5+3", toggleSign, "5+(−3)"),
            arrayOf("5+(−3)", toggleSign, "5+3"),
            arrayOf("5+(−3", toggleSign, "5+3"),
            arrayOf("5+", toggleSign, "5+(−"),
            arrayOf("", toggleSign, "(−"),
            arrayOf("12.5", toggleSign, "(−12.5)"),
            arrayOf("−3", toggleSign, "3"),
            arrayOf("2×−3", toggleSign, "2×3"),
            arrayOf("(2)", toggleSign, "(2)(−"),
        )
    }
}
