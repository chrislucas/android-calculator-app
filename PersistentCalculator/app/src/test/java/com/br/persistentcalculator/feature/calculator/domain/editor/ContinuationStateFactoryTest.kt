package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.operation.domain.model.Operation
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContinuationStateFactoryTest {
    private val editor = ExpressionEditor()

    private fun operation(expression: String = "2+3", result: String = "5") = Operation(
        "op-1",
        parentId = null,
        timestamp = 1L,
        expression = expression,
        postfixNotation = "2 3 +",
        result = BigDecimal(result),
        angleMode = AngleMode.DEG,
    )

    @Test
    fun `given from result when created then the result is shown and linked to the operation without a parent yet`() {
        val state = ContinuationStateFactory.create(operation(), ContinueMode.FROM_RESULT)

        assertEquals(
            EditorState(
                expression = "5",
                isResultShown = true,
                lastResult = BigDecimal(5),
                lastOperationId = "op-1",
                parentOperationId = null,
            ),
            state,
        )
    }

    @Test
    fun `given from result when an operator is pressed then the operation becomes the parent`() {
        val state = ContinuationStateFactory.create(operation(), ContinueMode.FROM_RESULT)

        val next = editor.press(state, CalculatorKey.Operator(BinaryOperator.MULTIPLY))

        assertEquals("5×", next.expression)
        assertEquals("op-1", next.parentOperationId)
    }

    @Test
    fun `given from result when a digit or clear is pressed then the link is dropped`() {
        val state = ContinuationStateFactory.create(operation(), ContinueMode.FROM_RESULT)

        assertNull(editor.press(state, CalculatorKey.Digit(7)).parentOperationId)
        assertNull(editor.clear().parentOperationId)
    }

    @Test
    fun `given full precision or negative or huge result when continued then the canonical value keeps every digit`() {
        val third = ContinuationStateFactory.create(operation(result = "0.3333333333333333333333333333333333"), ContinueMode.FROM_RESULT)
        val negative = ContinuationStateFactory.create(operation(result = "-3.50"), ContinueMode.FROM_RESULT)
        val huge = ContinuationStateFactory.create(operation(result = "1E+25"), ContinueMode.FROM_RESULT)

        assertEquals("0.3333333333333333333333333333333333", third.expression)
        assertEquals("−3.5", negative.expression)
        assertEquals("1E+25", huge.expression)
    }

    @Test
    fun `given edit expression when created then the expression is editable and already linked to the operation`() {
        val state = ContinuationStateFactory.create(operation(expression = "2(3+4)"), ContinueMode.EDIT_EXPRESSION)

        assertEquals(EditorState(expression = "2(3+4)", parentOperationId = "op-1"), state)
    }

    @Test
    fun `given edit expression when keys and backspace are pressed then the link stays`() {
        val state = ContinuationStateFactory.create(operation(), ContinueMode.EDIT_EXPRESSION)

        val edited = editor.backspace(editor.press(state, CalculatorKey.Digit(9)))

        assertEquals("2+3", edited.expression)
        assertEquals("op-1", edited.parentOperationId)
    }
}
