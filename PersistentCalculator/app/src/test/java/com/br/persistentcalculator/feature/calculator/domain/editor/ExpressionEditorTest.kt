package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionEditorTest {
    private val editor = ExpressionEditor()
    private val shown = EditorState(expression = "2(3+4)", isResultShown = true, lastResult = BigDecimal("14"))

    @Test
    fun `given expression when backspace then last character is removed`() {
        assertEquals("2+", editor.backspace(EditorState(expression = "2+3")).expression)
        assertEquals("", editor.backspace(EditorState(expression = "7")).expression)
        assertEquals("", editor.backspace(EditorState()).expression)
    }

    @Test
    fun `given expression when clear then state is empty`() {
        assertEquals(EditorState(), editor.clear())
    }

    @Test
    fun `given result when show result then state is marked as result shown with the full value`() {
        val result = BigDecimal("0.3333333333333333333333333333333333")

        val state = editor.showResult(EditorState(expression = "1÷3"), result)

        assertEquals("1÷3", state.expression)
        assertTrue(state.isResultShown)
        assertEquals(result, state.lastResult)
    }

    @Test
    fun `given result shown when digit is pressed then a new expression starts`() {
        val state = editor.press(shown, CalculatorKey.Digit(5))

        assertEquals(EditorState(expression = "5"), state)
    }

    @Test
    fun `given result shown when decimal point or parenthesis is pressed then a new expression starts`() {
        assertEquals(EditorState(expression = "0."), editor.press(shown, CalculatorKey.DecimalPoint))
        assertEquals(EditorState(expression = "("), editor.press(shown, CalculatorKey.Parenthesis))
    }

    @Test
    fun `given result shown when operator is pressed then expression continues from the result`() {
        val state = editor.press(shown, CalculatorKey.Operator(BinaryOperator.ADD))

        assertEquals("14+", state.expression)
        assertFalse(state.isResultShown)
        assertNull(state.lastResult)
    }

    @Test
    fun `given result shown when percent is pressed then expression continues from the result`() {
        assertEquals("14%", editor.press(shown, CalculatorKey.Percent).expression)
    }

    @Test
    fun `given long result shown when operator is pressed then the full value is used, not the rounded one`() {
        val full = BigDecimal("0.3333333333333333333333333333333333")
        val state = editor.press(shown.copy(lastResult = full), CalculatorKey.Operator(BinaryOperator.MULTIPLY))

        assertEquals("0.3333333333333333333333333333333333×", state.expression)
    }

    @Test
    fun `given negative result shown when sign is toggled then expression continues with the positive value`() {
        val state = editor.press(shown.copy(lastResult = BigDecimal("-14")), CalculatorKey.ToggleSign)

        assertEquals(EditorState(expression = "14"), state)
    }

    @Test
    fun `given result shown when backspace then the expression is edited again`() {
        val state = editor.backspace(shown)

        assertEquals(EditorState(expression = "2(3+4"), state)
    }

    @Test
    fun `given digit outside 0 to 9 when key is created then it is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { CalculatorKey.Digit(10) }
        assertThrows(IllegalArgumentException::class.java) { CalculatorKey.Digit(-1) }
    }
}
