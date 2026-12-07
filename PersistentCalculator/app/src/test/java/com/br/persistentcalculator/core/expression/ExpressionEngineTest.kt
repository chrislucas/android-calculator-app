package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.EvaluationContext
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.expression.model.flatMap
import java.math.BigDecimal
import java.math.MathContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Contrato do motor: cada teste é uma linha da tabela de `design.md` (RAD salvo indicação). */
class ExpressionEngineTest {
    private val engine = ExpressionEngine()

    private fun eval(expression: String) = engine.evaluate(expression)

    private fun deg(expression: String) = engine.evaluate(expression, EvaluationContext(angleMode = AngleMode.DEG))

    private fun valueOf(expression: String) = (eval(expression) as ExpressionResult.Success).value

    @Test
    fun `given pt-BR sen and tg in degrees when evaluated then they equal sin and tan`() {
        assertEquals(deg("sin(30)"), deg("sen(30)"))
        assertEquals(deg("2tan(45)"), deg("2tg(45)"))
        assertEquals(deg("sin⁻¹(1)"), deg("sen⁻¹(1)"))
        assertEquals(deg("tan⁻¹(1)"), deg("tg⁻¹(1)"))
    }

    @Test
    fun `given 2+3x4 when evaluated then multiplication comes first`() = assertValue("14", eval("2+3*4"))

    @Test
    fun `given (2+3)x4 when evaluated then the group comes first`() = assertValue("20", eval("(2+3)*4"))

    @Test
    fun `given 2^3^2 when evaluated then power is right associative`() = assertValue("512", eval("2^3^2"))

    @Test
    fun `given -2^2 when evaluated then power binds tighter than unary minus`() = assertValue("-4", eval("-2^2"))

    @Test
    fun `given 2^-1 when evaluated then the exponent is negative`() = assertValue("0.5", eval("2^-1"))

    @Test
    fun `given 2x-3 when evaluated then the right operand is negative`() = assertValue("-6", eval("2*-3"))

    @Test
    fun `given --3 when evaluated then double negation is positive`() = assertValue("3", eval("--3"))

    @Test
    fun `given 0,1+0,2 when evaluated then there is no binary rounding error`() = assertValue("0.3", eval("0.1+0.2"))

    @Test
    fun `given 1 divided by 3 times 3 when evaluated then it is one at 30 digits`() {
        assertEquals(0, valueOf("1/3*3").round(MathContext(30)).compareTo(BigDecimal.ONE))
    }

    @Test
    fun `given 2(3+4) when evaluated then multiplication is implicit`() = assertValue("14", eval("2(3+4)"))

    @Test
    fun `given (1+2)(3+4) when evaluated then groups multiply`() = assertValue("21", eval("(1+2)(3+4)"))

    @Test
    fun `given 2pi when evaluated then pi has 34 digits`() = assertValue("6.283185307179586476925286766559006", eval("2π"))

    @Test
    fun `given 1 over 2pi when evaluated then implicit multiplication is left associative`() {
        assertEquals(eval("π/2"), eval("1/2π"))
    }

    @Test
    fun `given 2e3 when evaluated then e is the constant times 2 and 3, not scientific notation`() {
        assertEquals(eval("2×e×3"), eval("2e3"))
        assertNotEquals(eval("2000"), eval("2e3"))
    }

    @Test
    fun `given 5! when evaluated then it is 120`() = assertValue("120", eval("5!"))

    @Test
    fun `given 0! when evaluated then it is 1`() = assertValue("1", eval("0!"))

    @Test
    fun `given 3!^2 when evaluated then factorial binds tighter than power`() = assertValue("36", eval("3!^2"))

    @Test
    fun `given 50+10 percent when evaluated then it adds ten percent of 50`() = assertValue("55", eval("50+10%"))

    @Test
    fun `given 200-5 percent with display minus when evaluated then it subtracts five percent of 200`() = assertValue("190", eval("200−5%"))

    @Test
    fun `given 50x10 percent with display times when evaluated then percent is a fraction`() = assertValue("5", eval("50×10%"))

    @Test
    fun `given (50+10) percent when evaluated then percent is a fraction`() = assertValue("0.6", eval("(50+10)%"))

    @Test
    fun `given sin(30) in degrees when evaluated then it is one half`() = assertValue("0.5", deg("sin(30)"))

    @Test
    fun `given cos(90) in degrees when evaluated then it is exactly zero`() = assertValue("0", deg("cos(90)"))

    @Test
    fun `given sin(pi) when evaluated then it is exactly zero`() = assertValue("0", eval("sin(π)"))

    @Test
    fun `given asin(1) in degrees when evaluated then it is 90`() = assertValue("90", deg("asin(1)"))

    @Test
    fun `given tan(90) in degrees when evaluated then it is a tan domain error`() =
        assertError(MathError.DomainError(MathFunction.TAN), deg("tan(90)"))

    @Test
    fun `given sqrt(-4) when evaluated then it is a sqrt domain error`() =
        assertError(MathError.DomainError(MathFunction.SQRT), eval("sqrt(-4)"))

    @Test
    fun `given root symbol of 16 when evaluated then it is 4`() = assertValue("4", eval("√(16)"))

    @Test
    fun `given ln(0) when evaluated then it is a ln domain error`() = assertError(MathError.DomainError(MathFunction.LN), eval("ln(0)"))

    @Test
    fun `given log(1000) when evaluated then it is 3`() = assertValue("3", eval("log(1000)"))

    @Test
    fun `given e^1 when evaluated then e has 34 digits`() = assertValue("2.718281828459045235360287471352662", eval("e^1"))

    @Test
    fun `given cube root of -8 as power when evaluated then it is a power domain error`() =
        assertError(MathError.DomainError(null), eval("(-8)^(1/3)"))

    @Test
    fun `given 0^0 when evaluated then it is 1`() = assertValue("1", eval("0^0"))

    @Test
    fun `given 1 divided by 0 when evaluated then it is division by zero`() = assertError(MathError.DivisionByZero, eval("1/0"))

    @Test
    fun `given scientific notation 1,2E3+1 when evaluated then it is 1201`() = assertValue("1201", eval("1.2E3+1"))

    @Test
    fun `given 2+ when evaluated then operand is missing and incomplete`() {
        assertError(SyntaxError.MissingOperand(position = 2, isIncomplete = true), eval("2+"))
    }

    @Test
    fun `given unclosed (2+3 when evaluated then parentheses are unbalanced and incomplete`() {
        assertError(SyntaxError.UnbalancedParentheses(position = 0, isIncomplete = true), eval("(2+3"))
    }

    @Test
    fun `given extra closing 2+3) when evaluated then parentheses are unbalanced and not incomplete`() {
        assertError(SyntaxError.UnbalancedParentheses(position = 3, isIncomplete = false), eval("2+3)"))
    }

    @Test
    fun `given () when evaluated then parentheses are empty`() = assertError(SyntaxError.EmptyParentheses(position = 0), eval("()"))

    @Test
    fun `given sin 30 when evaluated then function has no parenthesis`() {
        assertError(SyntaxError.FunctionWithoutParenthesis(MathFunction.SIN, position = 0), eval("sin 30"))
    }

    @Test
    fun `given 1,2,3 when evaluated then number is malformed at position 3`() =
        assertError(SyntaxError.MalformedNumber(position = 3), eval("1.2.3"))

    @Test
    fun `given 2#3 when evaluated then character at 1 is unexpected`() =
        assertError(SyntaxError.UnexpectedCharacter(position = 1), eval("2#3"))

    @Test
    fun `given foo(2) when evaluated then identifier is unknown`() =
        assertError(SyntaxError.UnknownIdentifier("foo", position = 0), eval("foo(2)"))

    @Test
    fun `given empty input when evaluated then expression is empty`() {
        assertError(SyntaxError.EmptyExpression, eval(""))
        assertTrue(SyntaxError.EmptyExpression.isIncomplete)
    }

    @Test
    fun `given 1001! when evaluated then it overflows`() = assertError(MathError.Overflow, eval("1001!"))

    @Test
    fun `given 10^99999 when evaluated then it overflows`() = assertError(MathError.Overflow, eval("10^99999"))

    @Test
    fun `given 2x with x=3 when evaluated then it is 6`() {
        assertValue("6", engine.evaluate("2x", EvaluationContext(variables = mapOf("x" to BigDecimal("3")))))
    }

    @Test
    fun `given 2x with x not allowed when evaluated then x is an unknown identifier`() {
        assertError(SyntaxError.UnknownIdentifier("x", position = 1), eval("2x"))
    }

    @Test
    fun `given 2x with x allowed but without value when evaluated then x is undefined`() {
        assertError(MathError.UndefinedVariable("x"), engine.compile("2x", setOf("x")).flatMap { it.evaluate() })
    }

    @Test
    fun `given compiled expression when inspected then it exposes rpn and used variables`() {
        val compiled = (engine.compile("2+3*4") as ExpressionResult.Success).value
        val withX = (engine.compile("sin(x)*x^2+3", setOf("x", "y")) as ExpressionResult.Success).value

        assertEquals("2 3 4 × +", compiled.postfixNotation)
        assertEquals(emptySet<String>(), compiled.variables)
        assertEquals(setOf("x"), withX.variables)
    }

    @Test
    fun `given compiled expression when evaluated many times then each value is independent`() {
        val compiled = (engine.compile("x^2", setOf("x")) as ExpressionResult.Success).value

        assertEquals(listOf(1.0, 4.0, 9.0), listOf(1.0, 2.0, 3.0).map { compiled.evaluateDouble(it) })
        assertEquals(16.0, compiled.evaluateDouble(mapOf("x" to 4.0)), 0.0)
        assertValue("25", compiled.evaluate(EvaluationContext(variables = mapOf("x" to BigDecimal("5")))))
    }
}
