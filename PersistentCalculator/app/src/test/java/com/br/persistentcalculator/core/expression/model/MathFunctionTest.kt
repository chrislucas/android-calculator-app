package com.br.persistentcalculator.core.expression.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MathFunctionTest {
    @Test
    fun `given function with a key spelling when shown then the key spelling is preferred`() {
        assertEquals("√", MathFunction.SQRT.preferredSpelling)
        assertEquals("sin⁻¹", MathFunction.ASIN.preferredSpelling)
    }

    @Test
    fun `given function without other spellings when shown then its canonical name is used`() {
        assertEquals("ln", MathFunction.LN.preferredSpelling)
    }

    @Test
    fun `given function with a pt-BR spelling when shown then the international spelling is still preferred`() {
        assertEquals("sin", MathFunction.SIN.preferredSpelling)
        assertEquals("tan", MathFunction.TAN.preferredSpelling)
        assertEquals("sin⁻¹", MathFunction.ASIN.preferredSpelling)
        assertEquals("tan⁻¹", MathFunction.ATAN.preferredSpelling)
    }

    @Test
    fun `given pt-BR trigonometric names when listing spellings then they are accepted`() {
        assertEquals(listOf("sin", "sen"), MathFunction.SIN.spellings)
        assertEquals(listOf("tan", "tg"), MathFunction.TAN.spellings)
        assertEquals(listOf("asin", "sin⁻¹", "sen⁻¹"), MathFunction.ASIN.spellings)
        assertEquals(listOf("atan", "tan⁻¹", "tg⁻¹"), MathFunction.ATAN.spellings)
    }
}
