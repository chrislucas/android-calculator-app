package com.br.persistentcalculator.core

import java.math.BigDecimal
import java.math.RoundingMode

object ArithmeticEngine {

    private const val DEFAULT_SCALE = 10

    fun add(a: BigDecimal, b: BigDecimal): BigDecimal = a.add(b)

    fun subtract(a: BigDecimal, b: BigDecimal): BigDecimal = a.subtract(b)

    fun multiply(a: BigDecimal, b: BigDecimal): BigDecimal = a.multiply(b)

    fun divide(a: BigDecimal, b: BigDecimal): BigDecimal {
        require(b.signum() != 0) { "Division by zero" }
        return a.divide(b, DEFAULT_SCALE, RoundingMode.HALF_UP).stripTrailingZeros()
    }

    fun modulo(a: BigDecimal, b: BigDecimal): BigDecimal = a.remainder(b)

    fun power(a: BigDecimal, b: BigDecimal): BigDecimal {
        return a.toDouble().let { base ->
            b.toDouble().let { exponent ->
                Math.pow(base, exponent).toBigDecimal().setScale(DEFAULT_SCALE, RoundingMode.HALF_UP).stripTrailingZeros()
            }
        }
    }
}