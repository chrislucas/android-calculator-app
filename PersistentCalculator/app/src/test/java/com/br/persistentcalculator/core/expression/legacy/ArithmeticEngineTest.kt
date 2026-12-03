package com.br.persistentcalculator.core.expression.legacy

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class ArithmeticEngineTest {

    @Test
    fun `given two big decimals when adding then return the correct sum`() {
        val result = ArithmeticEngine.add(BigDecimal("0.1"), BigDecimal("0.2"))
        assertEquals(BigDecimal("0.3"), result)
    }

    @Test
    fun `given two big decimals when subtracting then return the correct difference`() {
        val result = ArithmeticEngine.subtract(BigDecimal("0.5"), BigDecimal("0.2"))
        assertEquals(BigDecimal("0.3"), result)
    }

    @Test
    fun `given two big decimals when multiplying then return the correct product`() {
        val result = ArithmeticEngine.multiply(BigDecimal("0.1"), BigDecimal("0.2"))
        assertEquals(BigDecimal("0.02"), result)
    }

    @Test
    fun `given two big decimals when dividing then return the correct quotient with scale`() {
        val result = ArithmeticEngine.divide(BigDecimal("1"), BigDecimal("3"))
        // Com stripTrailingZeros(), 0.3333333333 permanece com 10 casas
        assertEquals(BigDecimal("0.3333333333"), result)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `given a divisor of zero when dividing then throw illegal argument exception`() {
        ArithmeticEngine.divide(BigDecimal("1"), BigDecimal("0"))
    }

    @Test
    fun `given two big decimals when calculating modulo then return the correct remainder`() {
        val result = ArithmeticEngine.modulo(BigDecimal("5.5"), BigDecimal("2"))
        assertEquals(BigDecimal("1.5"), result)
    }

    @Test
    fun `given base and exponent when calculating power then return the correct result`() {
        val result = ArithmeticEngine.power(BigDecimal("2"), BigDecimal("3"))
        assertEquals(BigDecimal("8"), result)
    }
}
