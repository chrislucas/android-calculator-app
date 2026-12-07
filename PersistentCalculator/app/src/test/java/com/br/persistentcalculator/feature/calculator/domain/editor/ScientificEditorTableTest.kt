package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.MathConstant
import com.br.persistentcalculator.core.expression.model.MathFunction
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Teclas científicas (spec 04, R1.3 e R1.4): expressão + tecla → expressão resultante. */
@RunWith(Parameterized::class)
class ScientificEditorTableTest(private val initial: String, private val key: CalculatorKey, private val expected: String) {
    @Test
    fun `given expression when scientific key is pressed then expression is edited as in the table`() {
        val result = ExpressionEditor().press(EditorState(expression = initial), key)

        assertEquals("'$initial' + $key", expected, result.expression)
    }

    companion object {
        private val sin = CalculatorKey.Function(MathFunction.SIN)
        private val asin = CalculatorKey.Function(MathFunction.ASIN)
        private val sqrt = CalculatorKey.Function(MathFunction.SQRT)
        private val abs = CalculatorKey.Function(MathFunction.ABS)
        private val ln = CalculatorKey.Function(MathFunction.LN)
        private val pi = CalculatorKey.Constant(MathConstant.PI)
        private val e = CalculatorKey.Constant(MathConstant.E)

        @JvmStatic
        @Parameterized.Parameters(name = "{index}: ''{0}'' + {1} = ''{2}''")
        fun cases(): List<Array<Any>> = listOf(
            // R1.3 funções: nome( com multiplicação implícita depois de operando
            arrayOf("", sin, "sin("),
            arrayOf("2", sin, "2sin("),
            arrayOf("2+", sin, "2+sin("),
            arrayOf("(2)", ln, "(2)ln("),
            arrayOf("", asin, "sin⁻¹("),
            arrayOf("", sqrt, "√("),
            arrayOf("9", sqrt, "9√("),
            arrayOf("", abs, "abs("),
            arrayOf("π", sin, "πsin("),
            // constantes
            arrayOf("", pi, "π"),
            arrayOf("2", pi, "2π"),
            arrayOf("π", e, "πe"),
            arrayOf("2×", e, "2×e"),
            // R1.4 pós-fixos só com operando à esquerda
            arrayOf("3", CalculatorKey.Square, "3^2"),
            arrayOf("π", CalculatorKey.Square, "π^2"),
            arrayOf("(2+1)", CalculatorKey.Square, "(2+1)^2"),
            arrayOf("", CalculatorKey.Square, ""),
            arrayOf("2+", CalculatorKey.Square, "2+"),
            arrayOf("2", CalculatorKey.Reciprocal, "2^(−1)"),
            arrayOf("", CalculatorKey.Reciprocal, ""),
            arrayOf("(", CalculatorKey.Reciprocal, "("),
            arrayOf("5", CalculatorKey.Factorial, "5!"),
            arrayOf("", CalculatorKey.Factorial, ""),
            arrayOf("5×", CalculatorKey.Factorial, "5×"),
            // xʸ é o operador ^ (substitui o anterior, só depois de operando)
            arrayOf("2", CalculatorKey.Power, "2^"),
            arrayOf("2+", CalculatorKey.Power, "2^"),
            arrayOf("", CalculatorKey.Power, ""),
            // eˣ e 10ˣ
            arrayOf("", CalculatorKey.ExpOfE, "e^("),
            arrayOf("2", CalculatorKey.ExpOfE, "2e^("),
            arrayOf("", CalculatorKey.TenToThePower, "10^("),
            arrayOf("2+", CalculatorKey.TenToThePower, "2+10^("),
            arrayOf("2", CalculatorKey.TenToThePower, "2×10^("),
            arrayOf("π", CalculatorKey.TenToThePower, "π×10^("),
            // constante fecha operando para as teclas da 03
            arrayOf("π", CalculatorKey.Percent, "π%"),
            arrayOf("(π", CalculatorKey.Parenthesis, "(π)"),
            arrayOf("e", CalculatorKey.Operator(BinaryOperator.ADD), "e+"),
        )
    }
}
