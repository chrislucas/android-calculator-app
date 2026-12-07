package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.EvaluationContext
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.MathConstant
import com.br.persistentcalculator.core.expression.model.MathFunction
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class ScientificEditorTest {
    private val editor = ExpressionEditor()
    private val shown = EditorState(expression = "2(3+4)", isResultShown = true, lastResult = BigDecimal("14"))

    @Test
    fun `given function at the end when backspace then the whole function name and parenthesis go`() {
        assertEquals("", editor.backspace(EditorState(expression = "sin(")).expression)
        assertEquals("2", editor.backspace(EditorState(expression = "2sin⁻¹(")).expression)
        assertEquals("1+", editor.backspace(EditorState(expression = "1+√(")).expression)
        assertEquals("π", editor.backspace(EditorState(expression = "πabs(")).expression)
        assertEquals("", editor.backspace(EditorState(expression = "log(")).expression)
    }

    @Test
    fun `given function with argument when backspace then only the last character goes`() {
        assertEquals("sin(3", editor.backspace(EditorState(expression = "sin(30")).expression)
        assertEquals("e^", editor.backspace(EditorState(expression = "e^(")).expression)
    }

    @Test
    fun `given result shown when function, constant or power of ten is pressed then a new expression starts`() {
        assertEquals("sin(", editor.press(shown, CalculatorKey.Function(MathFunction.SIN)).expression)
        assertEquals("π", editor.press(shown, CalculatorKey.Constant(MathConstant.PI)).expression)
        assertEquals("e^(", editor.press(shown, CalculatorKey.ExpOfE).expression)
        assertEquals("10^(", editor.press(shown, CalculatorKey.TenToThePower).expression)
    }

    @Test
    fun `given result shown when postfix or power key is pressed then expression continues from the result`() {
        assertEquals("14^2", editor.press(shown, CalculatorKey.Square).expression)
        assertEquals("14^", editor.press(shown, CalculatorKey.Power).expression)
        assertEquals("14^(−1)", editor.press(shown, CalculatorKey.Reciprocal).expression)
        assertEquals("14!", editor.press(shown, CalculatorKey.Factorial).expression)
    }

    @Test
    fun `given expressions built by scientific keys when evaluated then the engine accepts them`() {
        val engine = ExpressionEngine()
        val cases = mapOf(
            "2sin(30)" to "1",
            "sin⁻¹(1)" to "90",
            "√(16)" to "4",
            "abs(−3)" to "3",
            "3^2" to "9",
            "2^(−1)" to "0.5",
            "5!" to "120",
            "2×10^(3)" to "2000",
            "2π" to "6.283185307179586476925286766559006",
        )
        cases.forEach { (expression, expected) ->
            val result = engine.evaluate(expression, EvaluationContext(AngleMode.DEG))

            assertEquals(expression, 0, (result as ExpressionResult.Success).value.compareTo(BigDecimal(expected)))
        }
    }
}
