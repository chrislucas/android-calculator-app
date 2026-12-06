package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.expression.model.getOrNull
import org.junit.Assert.assertEquals
import org.junit.Test

/** Spec 09: colchetes e chaves no motor e fechamentos que faltam. */
class GroupingExpressionEngineTest {
    private val engine = ExpressionEngine()

    private fun eval(expression: String) = engine.evaluate(expression)

    @Test
    fun `given brackets and braces when evaluated then they group like parentheses`() = assertValue("20", eval("[2+3]*{4}"))

    @Test
    fun `given nested mixed groupings when evaluated then each one closes its own kind`() = assertValue("10", eval("{2×[3+(1+1)]}"))

    @Test
    fun `given number before bracket when evaluated then multiplication is implicit`() = assertValue("8", eval("2[3+1]"))

    @Test
    fun `given brace before parenthesis when evaluated then groups multiply`() = assertValue("4", eval("{1+1}(2)"))

    @Test
    fun `given parenthesis closed by bracket when evaluated then grouping is mismatched and not incomplete`() {
        val error = SyntaxError.MismatchedGrouping(position = 4, expected = GroupingKind.PARENTHESIS, found = GroupingKind.BRACKET)

        assertError(error, eval("(2+3]"))
        assertEquals(false, error.isIncomplete)
    }

    @Test
    fun `given function with bracket when evaluated then function has no parenthesis`() {
        assertError(SyntaxError.FunctionWithoutParenthesis(MathFunction.SIN, position = 0), eval("sin[30]"))
    }

    @Test
    fun `given mixed groupings when compiled then rpn has no grouping symbols`() {
        assertEquals("2 3 + 4 ×", engine.compile("[2+3]*{4}").getOrNull()?.postfixNotation)
    }

    @Test
    fun `given open parenthesis and bracket when missing closings are read then innermost comes first`() {
        assertEquals(listOf(GroupingKind.BRACKET, GroupingKind.PARENTHESIS), engine.missingClosings("2×(3+[4−1"))
    }

    @Test
    fun `given open function and brace when missing closings are read then both are listed`() {
        assertEquals(listOf(GroupingKind.PARENTHESIS, GroupingKind.BRACE), engine.missingClosings("{2+sin("))
    }

    @Test
    fun `given balanced expression when missing closings are read then the list is empty`() {
        assertEquals(emptyList<GroupingKind>(), engine.missingClosings("2+3"))
        assertEquals(emptyList<GroupingKind>(), engine.missingClosings("[2+3]×{4}"))
        assertEquals(emptyList<GroupingKind>(), engine.missingClosings(""))
    }

    @Test
    fun `given incomplete operand inside a group when missing closings are read then only groupings matter`() {
        assertEquals(listOf(GroupingKind.PARENTHESIS), engine.missingClosings("2×(3+"))
    }

    @Test
    fun `given expression the lexer rejects when missing closings are read then the list is empty`() {
        assertEquals(emptyList<GroupingKind>(), engine.missingClosings("2#("))
    }

    @Test
    fun `given closing that appending cannot fix when missing closings are read then the list is empty`() {
        assertEquals(emptyList<GroupingKind>(), engine.missingClosings("(2+3]"))
        assertEquals(emptyList<GroupingKind>(), engine.missingClosings("2)+("))
    }
}
