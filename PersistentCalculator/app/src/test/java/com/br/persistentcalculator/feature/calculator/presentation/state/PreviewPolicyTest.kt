package com.br.persistentcalculator.feature.calculator.presentation.state

import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.SyntaxError
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewPolicyTest {
    @Test
    fun `given valid expression when previewed then value is shown`() {
        val preview = PreviewPolicy.livePreview("2+3", ExpressionResult.Success(BigDecimal(5)))

        assertEquals(ResultPreview.Value(BigDecimal(5)), preview)
    }

    @Test
    fun `given single number when previewed then preview is empty`() {
        listOf("5", "0.", "−5", "12.5", "1E+25", "1E−25").forEach { expression ->
            val preview = PreviewPolicy.livePreview(expression, ExpressionResult.Success(BigDecimal.ONE))

            assertEquals(expression, ResultPreview.None, preview)
        }
    }

    @Test
    fun `given incomplete expression when previewed then preview is empty`() {
        val error = SyntaxError.MissingOperand(position = 2, isIncomplete = true)

        assertEquals(ResultPreview.None, PreviewPolicy.livePreview("2+", ExpressionResult.Failure(error)))
    }

    @Test
    fun `given syntax error when previewed then preview is empty`() {
        val error = SyntaxError.EmptyParentheses(position = 1)

        assertEquals(ResultPreview.None, PreviewPolicy.livePreview("2()", ExpressionResult.Failure(error)))
    }

    @Test
    fun `given math error when previewed then a non final error is shown`() {
        val preview = PreviewPolicy.livePreview("1÷0", ExpressionResult.Failure(MathError.DivisionByZero))

        assertEquals(ResultPreview.Error(MathError.DivisionByZero, isFinal = false), preview)
    }
}
