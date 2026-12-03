package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.model.MathError
import org.junit.Test

/**
 * Casos úteis dos testes de `ArithmeticEngine` e `TrigonometricFunctions` (legado removido na spec 02),
 * agora pelo motor. Não migrados: `modulo` (o motor não tem operador de resto) e `atan2` (não há função de
 * dois argumentos).
 */
class MigratedLegacyCasesTest {
    private val engine = ExpressionEngine()

    @Test
    fun `given legacy arithmetic cases when evaluated then results are exact decimals`() {
        assertValue("0.3", engine.evaluate("0.1+0.2"))
        assertValue("0.3", engine.evaluate("0.5-0.2"))
        assertValue("0.02", engine.evaluate("0.1*0.2"))
        assertValue("0.3333333333333333333333333333333333", engine.evaluate("1/3"))
        assertValue("8", engine.evaluate("2^3"))
        assertError(MathError.DivisionByZero, engine.evaluate("1/0"))
    }

    @Test
    fun `given legacy sine and cosine cases in radians when evaluated then results are exact at quadrants`() {
        listOf("sin(0)" to "0", "sin(π/2)" to "1", "sin(π)" to "0", "sin(3π/2)" to "-1").forEach { (expression, expected) ->
            assertValue(expected, engine.evaluate(expression), expression)
        }
        listOf("cos(0)" to "1", "cos(π/2)" to "0", "cos(π)" to "-1", "cos(3π/2)" to "0").forEach { (expression, expected) ->
            assertValue(expected, engine.evaluate(expression), expression)
        }
    }

    @Test
    fun `given legacy tangent and inverse cases in radians when evaluated then results match`() {
        listOf(
            "tan(0)" to "0",
            "tan(π/4)" to "1",
            "asin(0)" to "0",
            "asin(-1)" to "-1.57079632679490",
            "acos(1)" to "0",
            "acos(-1)" to "3.14159265358979",
            "atan(0)" to "0",
            "atan(-1)" to "-0.785398163397448",
        ).forEach { (expression, expected) ->
            assertValue(expected, engine.evaluate(expression), expression)
        }
    }
}
