package com.br.persistentcalculator.feature.graph.domain.parser

import com.br.persistentcalculator.core.expression.CompiledExpression
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.SyntaxError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FunctionDefinitionParserTest {
    private val parser = FunctionDefinitionParser(ExpressionEngine())

    private fun parsed(definition: String): CompiledExpression {
        val result = parser.parse(definition)
        assertTrue("$definition: $result", result is ExpressionResult.Success)
        return (result as ExpressionResult.Success).value
    }

    @Test
    fun `given expression without prefix when parsed then it is evaluated with x`() {
        assertEquals(9.0, parsed("x^2").evaluateDouble(3.0), 0.0)
    }

    @Test
    fun `given y equals prefix when parsed then the prefix is removed`() {
        assertEquals(9.0, parsed("y = x^2").evaluateDouble(3.0), 0.0)
        assertEquals(9.0, parsed("y=x^2").evaluateDouble(3.0), 0.0)
    }

    @Test
    fun `given f of x prefix when parsed then the prefix is removed`() {
        assertEquals(9.0, parsed("f(x) = x^2").evaluateDouble(3.0), 0.0)
        assertEquals(9.0, parsed("  f ( x )=x^2").evaluateDouble(3.0), 0.0)
    }

    @Test
    fun `given constant expression when parsed then it is accepted`() {
        val constant = parsed("y = 3")

        assertEquals(3.0, constant.evaluateDouble(-5.0), 0.0)
        assertEquals(3.0, constant.evaluateDouble(42.0), 0.0)
    }

    @Test
    fun `given identifier other than x when parsed then the engine error is returned`() {
        assertEquals(
            ExpressionResult.Failure(SyntaxError.UnknownIdentifier("t", 0)),
            parser.parse("t^2"),
        )
    }

    @Test
    fun `given error after prefix when parsed then the position refers to the original text`() {
        assertEquals(
            ExpressionResult.Failure(SyntaxError.UnknownIdentifier("t", 4)),
            parser.parse("y = t+1"),
        )
    }

    @Test
    fun `given only a prefix when parsed then it is an empty expression`() {
        assertEquals(ExpressionResult.Failure(SyntaxError.EmptyExpression), parser.parse("y = "))
    }

    @Test
    fun `given y used inside the expression when parsed then it is not taken as prefix`() {
        assertEquals(
            ExpressionResult.Failure(SyntaxError.UnknownIdentifier("y", 0)),
            parser.parse("y+1"),
        )
    }
}
