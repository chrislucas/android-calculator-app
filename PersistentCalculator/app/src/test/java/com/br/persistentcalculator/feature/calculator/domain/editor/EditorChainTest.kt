package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.MathFunction
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Encadeamento de operações (spec 05, R4.4): de qual operação gravada a expressão em edição continua. */
class EditorChainTest {
    private val editor = ExpressionEditor()
    private val shown = editor.showResult(
        EditorState(expression = "2+3", parentOperationId = "older"),
        BigDecimal(5),
        operationId = "op-5",
    )

    @Test
    fun `given equals with recorded operation when result is shown then its id is the last operation`() {
        assertEquals("op-5", shown.lastOperationId)
        assertEquals(BigDecimal(5), shown.lastResult)
    }

    @Test
    fun `given result shown when an operator, percent or postfix key is pressed then the expression continues as a child`() {
        val keys = listOf(
            CalculatorKey.Operator(BinaryOperator.MULTIPLY),
            CalculatorKey.Percent,
            CalculatorKey.ToggleSign,
            CalculatorKey.Factorial,
            CalculatorKey.Square,
            CalculatorKey.Power,
        )
        keys.forEach { key ->
            val continued = editor.press(shown, key)

            assertEquals(key.toString(), "op-5", continued.parentOperationId)
            assertNull(key.toString(), continued.lastOperationId)
        }
    }

    @Test
    fun `given result shown when a digit, point, parenthesis or function starts a new expression then it is a root`() {
        val keys = listOf(
            CalculatorKey.Digit(7),
            CalculatorKey.DecimalPoint,
            CalculatorKey.Parenthesis,
            CalculatorKey.Function(MathFunction.SIN),
        )
        keys.forEach { key -> assertNull(key.toString(), editor.press(shown, key).parentOperationId) }
    }

    @Test
    fun `given continued expression when more keys are typed then the parent is kept`() {
        val continued = editor.press(shown, CalculatorKey.Operator(BinaryOperator.MULTIPLY))

        val typed = editor.press(editor.press(continued, CalculatorKey.Digit(4)), CalculatorKey.Digit(2))

        assertEquals("5×42", typed.expression)
        assertEquals("op-5", typed.parentOperationId)
    }

    @Test
    fun `given continued expression when backspace keeps part of it then the parent is kept until it is empty`() {
        val continued = editor.press(shown, CalculatorKey.Operator(BinaryOperator.MULTIPLY))

        val backOnce = editor.backspace(continued)
        val backToEmpty = editor.backspace(backOnce)

        assertEquals("5" to "op-5", backOnce.expression to backOnce.parentOperationId)
        assertEquals("", backToEmpty.expression)
        assertNull(backToEmpty.parentOperationId)
    }

    @Test
    fun `given result shown when backspace edits the old expression then it is a new root`() {
        val edited = editor.backspace(shown)

        assertEquals("2+", edited.expression)
        assertNull(edited.parentOperationId)
        assertNull(edited.lastOperationId)
    }

    @Test
    fun `given any state when clear is pressed then both ids are gone`() {
        val cleared = editor.clear()

        assertNull(cleared.parentOperationId)
        assertNull(cleared.lastOperationId)
    }

    @Test
    fun `given save failure when result is shown without id then continuing gives a root`() {
        val unsaved = editor.showResult(EditorState(expression = "2+3"), BigDecimal(5), operationId = null)

        assertNull(editor.press(unsaved, CalculatorKey.Operator(BinaryOperator.ADD)).parentOperationId)
    }
}
