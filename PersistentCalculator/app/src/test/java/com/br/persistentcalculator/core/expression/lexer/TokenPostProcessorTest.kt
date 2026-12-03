package com.br.persistentcalculator.core.expression.lexer

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.Token
import com.br.persistentcalculator.core.expression.processedTokens
import org.junit.Assert.assertEquals
import org.junit.Test

class TokenPostProcessorTest {
    /** Forma compacta: `*̇` é a multiplicação implícita, `neg`/`pos` os unários. */
    private fun shape(expression: String, variables: Set<String> = emptySet()): String =
        processedTokens(expression, variables).joinToString(" ") {
            when (it) {
                is Token.Number -> it.value.toPlainString()
                is Token.Constant -> it.constant.symbol
                is Token.Variable -> it.name
                is Token.Binary -> if (it.isImplicit) "*̇" else it.operator.symbol.toString()
                is Token.UnaryMinus -> "neg"
                is Token.UnaryPlus -> "pos"
                is Token.Postfix -> it.operator.symbol.toString()
                is Token.Function -> it.function.symbol
                is Token.OpenGroup -> "("
                is Token.CloseGroup -> ")"
            }
        }

    @Test
    fun `given implicit multiplication cases when processed then a multiplication is inserted`() {
        assertEquals("2 *̇ ( 3 + 4 )", shape("2(3+4)"))
        assertEquals("( 1 + 2 ) *̇ ( 3 )", shape("(1+2)(3)"))
        assertEquals("2 *̇ π", shape("2π"))
        assertEquals("3 *̇ x", shape("3x", setOf("x")))
        assertEquals("2 *̇ sin ( 30 )", shape("2sin(30)"))
        assertEquals("π *̇ e", shape("πe"))
        assertEquals("2 *̇ π *̇ x", shape("2πx", setOf("x")))
        assertEquals("5 ! *̇ 2", shape("5!2"))
    }

    @Test
    fun `given operators between operands when processed then no implicit multiplication is inserted`() {
        assertEquals("2 + 3", shape("2+3"))
        assertEquals("sin ( 3 )", shape("sin(3)"))
    }

    @Test
    fun `given minus and plus in operand position when processed then they become unary`() {
        assertEquals("neg 2 ^ 2", shape("-2^2"))
        assertEquals("2 ^ neg 1", shape("2^-1"))
        assertEquals("2 * neg 3", shape("2*-3"))
        assertEquals("neg neg 3", shape("--3"))
        assertEquals("( neg 1 )", shape("(-1)"))
        assertEquals("pos 4 - 1", shape("+4-1"))
    }

    @Test
    fun `given implicit multiplication when processed then it takes the position of the right operand`() {
        val implicit = processedTokens("2(3)").filterIsInstance<Token.Binary>().single()

        assertEquals(Token.Binary(BinaryOperator.MULTIPLY, isImplicit = true, position = 1), implicit)
    }
}
