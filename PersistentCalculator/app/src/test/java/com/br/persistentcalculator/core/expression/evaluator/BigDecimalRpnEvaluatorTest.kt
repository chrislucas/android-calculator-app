package com.br.persistentcalculator.core.expression.evaluator

import com.br.persistentcalculator.core.expression.assertError
import com.br.persistentcalculator.core.expression.assertValue
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.EvaluationContext
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.parser.ShuntingYardConverter
import com.br.persistentcalculator.core.expression.processedTokens
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BigDecimalRpnEvaluatorTest {
    private fun eval(expression: String, context: EvaluationContext = EvaluationContext()): ExpressionResult<BigDecimal> =
        BigDecimalRpnEvaluator.evaluate(ShuntingYardConverter.convert(processedTokens(expression, context.variables.keys)), context)

    private fun deg(expression: String) = eval(expression, EvaluationContext(angleMode = AngleMode.DEG))

    @Test
    fun `given decimal arithmetic when evaluated then there is no binary rounding error`() {
        assertValue("0.3", eval("0.1+0.2"))
        assertValue("0.3", eval("0.5-0.2"))
        assertValue("0.02", eval("0.1*0.2"))
        assertValue("0.3333333333333333333333333333333333", eval("1/3"))
    }

    @Test
    fun `given division by zero when evaluated then it is a math error`() {
        assertError(MathError.DivisionByZero, eval("1/0"))
        assertError(MathError.DivisionByZero, eval("1/(2-2)"))
    }

    @Test
    fun `given integer exponents when evaluated then power is exact`() {
        assertValue("8", eval("2^3"))
        assertValue("0.125", eval("2^-3"))
        assertValue("1", eval("0^0"))
        assertValue("1E+9999", eval("10^9999"))
    }

    @Test
    fun `given non integer exponent when evaluated then power uses double with 15 digits`() {
        assertValue("1.41421356237310", eval("2^0.5"))
    }

    @Test
    fun `given invalid powers when evaluated then they are math errors`() {
        assertError(MathError.DomainError(null), eval("(-8)^(1/3)"))
        assertError(MathError.DivisionByZero, eval("0^-1"))
        assertError(MathError.DivisionByZero, eval("0^-0.5"))
        assertError(MathError.Overflow, eval("10^99999"))
    }

    @Test
    fun `given transcendental functions when evaluated then results have 15 significant digits`() {
        assertValue("0.841470984807897", eval("sin(1)"))
        assertValue("0.540302305868140", eval("cos(1)"))
        assertValue("1.55740772465490", eval("tan(1)"))
        assertValue("2.30258509299405", eval("ln(10)"))
        assertValue("2", eval("log(100)"))
        assertValue("1.4142135623731", eval("sqrt(2)"))
        assertValue("7.38905609893065", eval("exp(2)"))
        assertValue("0.785398163397448", eval("atan(1)"))
        assertValue("1.5707963267949", eval("acos(0)"))
    }

    @Test
    fun `given abs when evaluated then it is exact`() {
        assertValue("0.1000000000000000000001", eval("abs(-0.1000000000000000000001)"))
    }

    @Test
    fun `given trig results that are float noise when evaluated then they snap to zero`() {
        assertValue("0", eval("sin(π)"))
        assertValue("0", eval("cos(π/2)"))
        assertValue("0", deg("cos(90)"))
        assertValue("0", deg("sin(180)"))
        assertValue("1E-8", eval("sin(1E-8)"))
    }

    @Test
    fun `given degree mode when evaluated then trig converts input and inverse trig returns degrees`() {
        assertValue("0.5", deg("sin(30)"))
        assertValue("1", deg("tan(45)"))
        assertValue("90", deg("asin(1)"))
        assertValue("60", deg("acos(0.5)"))
        assertValue("45", deg("atan(1)"))
    }

    @Test
    fun `given values outside the domain when evaluated then each function reports itself`() {
        assertError(MathError.DomainError(MathFunction.SQRT), eval("sqrt(-4)"))
        assertError(MathError.DomainError(MathFunction.LN), eval("ln(0)"))
        assertError(MathError.DomainError(MathFunction.LN), eval("ln(-1)"))
        assertError(MathError.DomainError(MathFunction.LOG), eval("log(0)"))
        assertError(MathError.DomainError(MathFunction.ASIN), eval("asin(2)"))
        assertError(MathError.DomainError(MathFunction.ACOS), eval("acos(-1.5)"))
        assertError(MathError.DomainError(MathFunction.TAN), deg("tan(90)"))
        assertError(MathError.DomainError(MathFunction.TAN), deg("tan(-270)"))
        assertError(MathError.DomainError(MathFunction.TAN), eval("tan(π/2)"))
    }

    @Test
    fun `given factorials when evaluated then they are exact up to 1000`() {
        assertValue("120", eval("5!"))
        assertValue("1", eval("0!"))
        assertValue("2432902008176640000", eval("20!"))
        assertEquals(2568, (eval("1000!") as ExpressionResult.Success).value.toPlainString().length)
        assertError(MathError.Overflow, eval("1001!"))
        assertError(MathError.DomainError(null), eval("2.5!"))
        assertError(MathError.DomainError(null), eval("(-1)!"))
    }

    @Test
    fun `given result beyond the magnitude limit when evaluated then it overflows`() {
        assertError(MathError.Overflow, eval("10^9999*10"))
        assertError(MathError.Overflow, eval("exp(100000)"))
    }

    @Test
    fun `given percent right after plus or minus when evaluated then it is a percentage of the left operand`() {
        assertValue("55", eval("50+10%"))
        assertValue("190", eval("200-5%"))
    }

    @Test
    fun `given percent anywhere else when evaluated then it divides by one hundred`() {
        assertValue("5", eval("50*10%"))
        assertValue("0.1", eval("10%"))
        assertValue("0.6", eval("(50+10)%"))
        assertValue("50.2", eval("50+10%*2"))
        assertValue("2.5", eval("50/20%/100"))
    }

    @Test
    fun `given constants when evaluated then they have 34 digits`() {
        assertValue("3.141592653589793238462643383279503", eval("π"))
        assertValue("2.718281828459045235360287471352662", eval("e"))
    }

    @Test
    fun `given variables when evaluated then values come from the context`() {
        val context = EvaluationContext(variables = mapOf("x" to BigDecimal("3")))

        assertValue("6", eval("2x", context))
    }

    @Test
    fun `given results with trailing zeros or negative zero when evaluated then they are normalized`() {
        assertEquals("1.5", (eval("0.50+1.00") as ExpressionResult.Success).value.toPlainString())
        val zero = (eval("-0*5") as ExpressionResult.Success).value
        assertEquals("0", zero.toPlainString())
        assertFalse(zero.signum() < 0)
    }
}
