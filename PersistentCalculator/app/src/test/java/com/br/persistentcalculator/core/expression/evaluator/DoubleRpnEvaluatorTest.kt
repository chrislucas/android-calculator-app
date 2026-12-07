package com.br.persistentcalculator.core.expression.evaluator

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.parser.ShuntingYardConverter
import com.br.persistentcalculator.core.expression.processedTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleRpnEvaluatorTest {
    private fun evaluator(expression: String, variables: Set<String> = emptySet()) =
        DoubleRpnEvaluator(ShuntingYardConverter.convert(processedTokens(expression, variables)))

    private fun eval(expression: String, angleMode: AngleMode = AngleMode.RAD) = evaluator(expression).evaluate(DoubleArray(0), angleMode)

    @Test
    fun `given arithmetic and precedence when evaluated then results match the decimal semantics`() {
        assertEquals(14.0, eval("2+3*4"), 0.0)
        assertEquals(512.0, eval("2^3^2"), 0.0)
        assertEquals(-4.0, eval("-2^2"), 0.0)
        assertEquals(0.5, eval("2^-1"), 0.0)
        assertEquals(Math.PI / 2, eval("1/2π"), 1e-15)
        assertEquals(36.0, eval("3!^2"), 0.0)
    }

    @Test
    fun `given percent when evaluated then it follows the contextual rule`() {
        assertEquals(55.0, eval("50+10%"), 1e-12)
        assertEquals(190.0, eval("200-5%"), 1e-12)
        assertEquals(5.0, eval("50*10%"), 1e-12)
        assertEquals(0.6, eval("(50+10)%"), 1e-12)
    }

    @Test
    fun `given degree mode when evaluated then angles are converted`() {
        assertEquals(0.5, eval("sin(30)", AngleMode.DEG), 1e-15)
        assertEquals(90.0, eval("asin(1)", AngleMode.DEG), 1e-12)
        assertEquals(0.0, eval("cos(90)", AngleMode.DEG), 0.0)
    }

    @Test
    fun `given domain errors when evaluated then the result is nan`() {
        listOf("sqrt(-4)", "ln(0)", "log(-1)", "asin(2)", "(-8)^(1/3)", "2.5!", "(-1)!", "0/0").forEach {
            assertTrue(it, eval(it).isNaN())
        }
        assertTrue(eval("tan(90)", AngleMode.DEG).isNaN())
        assertTrue(eval("tan(π/2)").isNaN())
    }

    @Test
    fun `given division by zero or huge values when evaluated then the result is infinite`() {
        assertEquals(Double.POSITIVE_INFINITY, eval("1/0"), 0.0)
        assertEquals(Double.NEGATIVE_INFINITY, eval("-1/0"), 0.0)
        assertEquals(Double.POSITIVE_INFINITY, eval("200!"), 0.0)
        assertEquals(Double.POSITIVE_INFINITY, eval("10^400"), 0.0)
    }

    @Test
    fun `given variables when evaluated then values come by index and missing ones are nan`() {
        val compiled = evaluator("x^2+y", setOf("x", "y"))
        val values = DoubleArray(2)
        values[compiled.variableNames.indexOf("x")] = 3.0
        values[compiled.variableNames.indexOf("y")] = 1.0

        assertEquals(10.0, compiled.evaluate(values, AngleMode.RAD), 0.0)
        assertTrue(compiled.evaluate(doubleArrayOf(Double.NaN, 1.0), AngleMode.RAD).isNaN())
    }
}
