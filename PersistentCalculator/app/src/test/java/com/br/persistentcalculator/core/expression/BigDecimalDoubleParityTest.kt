package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.EvaluationContext
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.flatMap
import java.math.BigDecimal
import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.assertTrue
import org.junit.Test

class BigDecimalDoubleParityTest {
    private val engine = ExpressionEngine()

    private val validExpressions = listOf(
        "2+3*4", "(2+3)*4", "2^3^2", "-2^2", "2^-1", "2*-3", "--3", "0.1+0.2", "1/3*3", "2(3+4)",
        "(1+2)(3+4)", "2π", "1/2π", "5!", "3!^2", "50+10%", "200-5%", "50*10%", "(50+10)%", "e^1",
        "sqrt(2)", "ln(10)", "log(1000)", "exp(1.5)", "abs(-7.25)", "2^0.5", "1.2E3+1", "sin(x)*x^2+3",
        "x^3-2x+1", "cos(x)/(1+x^2)", "atan(x)+asin(0.3)", "sqrt(x^2+1)", "tan(x)", "4!+x",
    )

    @Test
    fun `given valid expressions when evaluated as decimal and double then results agree`() {
        val x = BigDecimal("1.7")
        AngleMode.entries.forEach { angleMode ->
            validExpressions.forEach { expression ->
                val decimal = engine.compile(expression, setOf("x"))
                    .flatMap { it.evaluate(EvaluationContext(angleMode, mapOf("x" to x))) }
                val double = (engine.compile(expression, setOf("x")) as ExpressionResult.Success)
                    .value.evaluateDouble(x.toDouble(), angleMode)
                val expected = (decimal as? ExpressionResult.Success)?.value?.toDouble()
                    ?: error("$expression em $angleMode falhou: $decimal")

                val relative = abs(expected - double) / max(1.0, abs(expected))
                assertTrue("$expression ($angleMode): decimal=$expected double=$double", relative < 1e-12)
            }
        }
    }

    @Test
    fun `given expressions with math errors when evaluated as double then they are nan`() {
        listOf("sqrt(-4)", "ln(0)", "log(0)", "asin(2)", "acos(-2)", "(-8)^(1/3)", "2.5!", "(-3)!", "y+1").forEach { expression ->
            val compiled = (engine.compile(expression, setOf("y")) as ExpressionResult.Success).value

            assertTrue(expression, compiled.evaluateDouble(emptyMap(), AngleMode.RAD).isNaN())
        }
    }
}
