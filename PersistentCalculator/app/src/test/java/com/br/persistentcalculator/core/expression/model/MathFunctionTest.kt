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
}
