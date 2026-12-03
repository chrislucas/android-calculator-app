package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class ResultSerializerTest {
    @Test
    fun `given integer when serialized then plain digits are used`() {
        assertEquals("14", ResultSerializer.toCanonical(BigDecimal("14")))
    }

    @Test
    fun `given fraction when serialized then plain decimal is used`() {
        assertEquals("0.5", ResultSerializer.toCanonical(BigDecimal("0.5")))
    }

    @Test
    fun `given trailing zeros when serialized then they are removed`() {
        assertEquals("2.5", ResultSerializer.toCanonical(BigDecimal("2.500")))
        assertEquals("100", ResultSerializer.toCanonical(BigDecimal("1E+2")))
    }

    @Test
    fun `given huge number when serialized then scientific notation is used`() {
        assertEquals("1E+25", ResultSerializer.toCanonical(BigDecimal("1E+25")))
    }

    @Test
    fun `given tiny number when serialized then scientific notation uses the display minus`() {
        assertEquals("1.5E−25", ResultSerializer.toCanonical(BigDecimal("1.5E-25")))
    }

    @Test
    fun `given negative number when serialized then the display minus is used`() {
        assertEquals("−3", ResultSerializer.toCanonical(BigDecimal("-3")))
    }

    @Test
    fun `given 34 significant digits when serialized then every digit is kept`() {
        val value = BigDecimal("1234567890.123456789012345678901234")

        assertEquals("1234567890.123456789012345678901234", ResultSerializer.toCanonical(value))
    }

    @Test
    fun `given serialized values when evaluated by the engine then the same value comes back`() {
        val engine = ExpressionEngine()
        listOf("14", "-3", "0.5", "1E+25", "-1.5E-25", "1234567890.123456789012345678901234").map(::BigDecimal).forEach { value ->
            val result = engine.evaluate(ResultSerializer.toCanonical(value))

            assertEquals(value.toString(), 0, ((result as ExpressionResult.Success).value).compareTo(value))
        }
    }
}
