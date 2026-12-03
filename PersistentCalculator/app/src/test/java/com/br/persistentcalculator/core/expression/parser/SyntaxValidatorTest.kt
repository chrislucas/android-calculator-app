package com.br.persistentcalculator.core.expression.parser

import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.expression.processedTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxValidatorTest {
    private fun validate(expression: String) = SyntaxValidator.validate(processedTokens(expression), endPosition = expression.length)

    @Test
    fun `given valid expressions when validated then there is no error`() {
        listOf("2+3*4", "(2+3)*4", "-2^2", "2^-1", "--3", "sin(30)+1", "5!", "50+10%", "2(3)", "((1))").forEach {
            assertNull(it, validate(it))
        }
    }

    @Test
    fun `given no tokens when validated then the expression is empty and incomplete`() {
        assertEquals(SyntaxError.EmptyExpression, validate(""))
        assertTrue(SyntaxError.EmptyExpression.isIncomplete)
    }

    @Test
    fun `given trailing operator when validated then operand is missing at the end and incomplete`() {
        assertEquals(SyntaxError.MissingOperand(position = 2, isIncomplete = true), validate("2+"))
    }

    @Test
    fun `given operator without left operand when validated then operand is missing and not incomplete`() {
        assertEquals(SyntaxError.MissingOperand(position = 0, isIncomplete = false), validate("*3"))
        assertEquals(SyntaxError.MissingOperand(position = 2, isIncomplete = false), validate("2**3"))
    }

    @Test
    fun `given postfix without operand when validated then operand is missing`() {
        assertEquals(SyntaxError.MissingOperand(position = 0, isIncomplete = false), validate("%5"))
        assertEquals(SyntaxError.MissingOperand(position = 0, isIncomplete = false), validate("!"))
    }

    @Test
    fun `given unclosed parenthesis when validated then it is unbalanced and incomplete`() {
        assertEquals(SyntaxError.UnbalancedParentheses(position = 0, isIncomplete = true), validate("(2+3"))
    }

    @Test
    fun `given extra closing parenthesis when validated then it is unbalanced and not incomplete`() {
        assertEquals(SyntaxError.UnbalancedParentheses(position = 3, isIncomplete = false), validate("2+3)"))
    }

    @Test
    fun `given empty parentheses when validated then error points to the opening one`() {
        assertEquals(SyntaxError.EmptyParentheses(position = 0), validate("()"))
    }

    @Test
    fun `given operator before closing parenthesis when validated then operand is missing`() {
        assertEquals(SyntaxError.MissingOperand(position = 3, isIncomplete = false), validate("(2+)"))
    }

    @Test
    fun `given function without parenthesis when validated then error names the function`() {
        assertEquals(SyntaxError.FunctionWithoutParenthesis(MathFunction.SIN, 0), validate("sin 30"))
        assertEquals(SyntaxError.FunctionWithoutParenthesis(MathFunction.SQRT, 0), validate("√16"))
    }

    @Test
    fun `given open function when validated then it is incomplete`() {
        val error = validate("sin(")

        assertTrue(error.toString(), error?.isIncomplete == true)
    }

    @Test
    fun `given errors that appending cannot fix when validated then none is incomplete`() {
        listOf("*3", "2**3", "%5", "2+3)", "()", "sin 30", "(2+)").forEach {
            assertFalse(it, validate(it)?.isIncomplete ?: true)
        }
    }
}
