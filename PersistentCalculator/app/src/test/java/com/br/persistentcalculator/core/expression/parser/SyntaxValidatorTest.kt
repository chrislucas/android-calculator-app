package com.br.persistentcalculator.core.expression.parser

import com.br.persistentcalculator.core.expression.model.GroupingKind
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
        val withParentheses = listOf("2+3*4", "(2+3)*4", "-2^2", "2^-1", "--3", "sin(30)+1", "5!", "50+10%", "2(3)", "((1))")
        val withBracketsAndBraces = listOf("[2+3]*{4}", "{2×[3+(1+1)]}", "2[3+1]", "{1+1}(2)")
        (withParentheses + withBracketsAndBraces).forEach {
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
        listOf("*3", "2**3", "%5", "2+3)", "()", "sin 30", "(2+)", "(2+3]", "sin[30]", "2]").forEach {
            assertFalse(it, validate(it)?.isIncomplete ?: true)
        }
    }

    @Test
    fun `given closing of another kind when validated then grouping is mismatched at the closing`() {
        assertEquals(
            SyntaxError.MismatchedGrouping(position = 4, expected = GroupingKind.PARENTHESIS, found = GroupingKind.BRACKET),
            validate("(2+3]"),
        )
        assertEquals(
            SyntaxError.MismatchedGrouping(position = 7, expected = GroupingKind.BRACKET, found = GroupingKind.BRACE),
            validate("{2×[3+1}]"),
        )
    }

    @Test
    fun `given closing of another kind right after the opening when validated then mismatch wins over empty group`() {
        assertEquals(
            SyntaxError.MismatchedGrouping(position = 1, expected = GroupingKind.BRACE, found = GroupingKind.PARENTHESIS),
            validate("{)"),
        )
        assertEquals(
            SyntaxError.MismatchedGrouping(position = 3, expected = GroupingKind.BRACKET, found = GroupingKind.PARENTHESIS),
            validate("[2+)"),
        )
    }

    @Test
    fun `given function followed by bracket when validated then the function has no parenthesis`() {
        assertEquals(SyntaxError.FunctionWithoutParenthesis(MathFunction.SIN, 0), validate("sin[30]"))
        assertEquals(SyntaxError.FunctionWithoutParenthesis(MathFunction.SQRT, 0), validate("√{4}"))
    }

    @Test
    fun `given unclosed bracket or extra brace when validated then they are unbalanced like parentheses`() {
        assertEquals(SyntaxError.UnbalancedParentheses(position = 2, isIncomplete = true), validate("2×[3+1"))
        assertEquals(SyntaxError.UnbalancedParentheses(position = 1, isIncomplete = false), validate("2}"))
    }
}
