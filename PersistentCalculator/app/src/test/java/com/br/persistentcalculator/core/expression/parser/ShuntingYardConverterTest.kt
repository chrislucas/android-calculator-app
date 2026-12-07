package com.br.persistentcalculator.core.expression.parser

import com.br.persistentcalculator.core.expression.processedTokens
import org.junit.Assert.assertEquals
import org.junit.Test

class ShuntingYardConverterTest {
    private fun rpn(expression: String, variables: Set<String> = emptySet()) =
        ShuntingYardConverter.toPostfixNotation(ShuntingYardConverter.convert(processedTokens(expression, variables)))

    @Test
    fun `given precedence when converted then multiplication comes before addition`() {
        assertEquals("2 3 4 × +", rpn("2+3*4"))
    }

    @Test
    fun `given parentheses when converted then the group is evaluated first`() {
        assertEquals("2 3 + 4 ×", rpn("(2+3)*4"))
    }

    @Test
    fun `given power chain when converted then it is right associative`() {
        assertEquals("2 3 2 ^ ^", rpn("2^3^2"))
    }

    @Test
    fun `given unary minus before power when converted then power binds tighter`() {
        assertEquals("2 2 ^ neg", rpn("-2^2"))
    }

    @Test
    fun `given function when converted then it leaves the stack at its closing parenthesis`() {
        assertEquals("30 sin 1 +", rpn("sin(30)+1"))
    }

    @Test
    fun `given implicit multiplication when converted then it is left associative with division`() {
        assertEquals("1 2 ÷ π ×", rpn("1/2π"))
    }

    @Test
    fun `given unary operators when converted then minus binds tighter than multiplication and plus disappears`() {
        assertEquals("2 3 neg ×", rpn("2*-3"))
        assertEquals("2 neg 3 ×", rpn("-2*3"))
        assertEquals("2 1 neg ^", rpn("2^-1"))
        assertEquals("4", rpn("+4"))
    }

    @Test
    fun `given postfix operators when converted then they apply to the operand on the left`() {
        assertEquals("3 ! 2 ^", rpn("3!^2"))
        assertEquals("50 10 % +", rpn("50+10%"))
        assertEquals("50 10 + %", rpn("(50+10)%"))
        assertEquals("3 ! neg", rpn("-3!"))
    }

    @Test
    fun `given variables and nested functions when converted then order is preserved`() {
        assertEquals("x sin x 2 ^ × 3 +", rpn("sin(x)*x^2+3", setOf("x")))
        assertEquals("16 sqrt abs", rpn("abs(√(16))"))
    }
}
