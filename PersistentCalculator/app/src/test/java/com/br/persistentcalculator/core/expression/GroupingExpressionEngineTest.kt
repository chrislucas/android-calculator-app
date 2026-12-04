package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.expression.model.getOrNull
import org.junit.Assert.assertEquals
import org.junit.Test

/** Spec 09: colchetes e chaves no motor. */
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
}
