package com.br.persistentcalculator.core.expression.evaluator

import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.MathFunction
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext

/** Aritmética decimal do motor: DECIMAL128, potência, fatorial, arredondamento de transcendentais e limites. */
internal object BigDecimalMath {
    val CONTEXT: MathContext = MathContext.DECIMAL128

    /** Transcendentais vêm de `Double`: só 15 dígitos significativos são confiáveis. */
    private val TRANSCENDENTAL_CONTEXT = MathContext(15)
    private val MAX_MAGNITUDE = BigDecimal("1E9999")
    private val MAX_EXACT_EXPONENT = BigDecimal(9999)
    private val MAX_FACTORIAL = BigDecimal(1000)

    fun checked(value: BigDecimal): ExpressionResult<BigDecimal> =
        if (value.abs() > MAX_MAGNITUDE) ExpressionResult.Failure(MathError.Overflow) else ExpressionResult.Success(value)

    fun divide(dividend: BigDecimal, divisor: BigDecimal): ExpressionResult<BigDecimal> =
        if (divisor.signum() == 0) ExpressionResult.Failure(MathError.DivisionByZero) else checked(dividend.divide(divisor, CONTEXT))

    /** Expoente inteiro (|n| ≤ 9999) é exato; os demais usam `Math.pow` com 15 dígitos. */
    fun pow(base: BigDecimal, exponent: BigDecimal): ExpressionResult<BigDecimal> {
        val integerExponent = exponent.isInteger()
        return when {
            base.signum() == 0 && exponent.signum() < 0 -> ExpressionResult.Failure(MathError.DivisionByZero)
            integerExponent && exponent.abs() <= MAX_EXACT_EXPONENT -> checked(base.pow(exponent.intValueExact(), CONTEXT))
            !integerExponent && base.signum() < 0 -> ExpressionResult.Failure(MathError.DomainError(function = null))
            else -> fromDouble(Math.pow(base.toDouble(), exponent.toDouble()), function = null)
        }
    }

    /** `n!` exato (`BigInteger`) para inteiros 0 ≤ n ≤ 1000. */
    fun factorial(n: BigDecimal): ExpressionResult<BigDecimal> = when {
        !n.isInteger() || n.signum() < 0 -> ExpressionResult.Failure(MathError.DomainError(function = null))

        n > MAX_FACTORIAL -> ExpressionResult.Failure(MathError.Overflow)

        else -> {
            var product = BigInteger.ONE
            for (factor in 2..n.intValueExact()) product = product.multiply(BigInteger.valueOf(factor.toLong()))
            ExpressionResult.Success(BigDecimal(product))
        }
    }

    /** Resultado `Double` de uma função: `NaN` é erro de domínio, infinito é overflow; senão 15 dígitos. */
    fun fromDouble(value: Double, function: MathFunction?): ExpressionResult<BigDecimal> = when {
        value.isNaN() -> ExpressionResult.Failure(MathError.DomainError(function))
        value.isInfinite() -> ExpressionResult.Failure(MathError.Overflow)
        else -> checked(BigDecimal(value).round(TRANSCENDENTAL_CONTEXT))
    }

    /** Forma final: sem zeros à direita e sem `-0`. */
    fun normalize(value: BigDecimal): BigDecimal = if (value.signum() == 0) BigDecimal.ZERO else value.stripTrailingZeros()

    private fun BigDecimal.isInteger(): Boolean = signum() == 0 || stripTrailingZeros().scale() <= 0
}
