package com.br.persistentcalculator.core.expression.legacy

import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Test

class TrigonometricFunctionsTest {

    private val delta = 1e-10

    @Test
    fun `given angle in radians when calculating sine then return correct value`() {
        assertEquals(0.0, TrigonometricFunctions.sine(0.0), delta)
        assertEquals(1.0, TrigonometricFunctions.sine(PI / 2), delta)
        assertEquals(0.0, TrigonometricFunctions.sine(PI), delta)
        assertEquals(-1.0, TrigonometricFunctions.sine(3 * PI / 2), delta)
    }

    @Test
    fun `given angle in radians when calculating cosine then return correct value`() {
        assertEquals(1.0, TrigonometricFunctions.cosine(0.0), delta)
        assertEquals(0.0, TrigonometricFunctions.cosine(PI / 2), delta)
        assertEquals(-1.0, TrigonometricFunctions.cosine(PI), delta)
        assertEquals(0.0, TrigonometricFunctions.cosine(3 * PI / 2), delta)
    }

    @Test
    fun `given angle in radians when calculating tangent then return correct value`() {
        assertEquals(0.0, TrigonometricFunctions.tangent(0.0), delta)
        assertEquals(1.0, TrigonometricFunctions.tangent(PI / 4), delta)
        // Tangente de PI/2 é indefinida (infinito no Double)
    }

    @Test
    fun `given value when calculating arc sine then return correct angle in radians`() {
        assertEquals(0.0, TrigonometricFunctions.arcSine(0.0), delta)
        assertEquals(PI / 2, TrigonometricFunctions.arcSine(1.0), delta)
        assertEquals(-PI / 2, TrigonometricFunctions.arcSine(-1.0), delta)
    }

    @Test
    fun `given value when calculating arc cosine then return correct angle in radians`() {
        assertEquals(PI / 2, TrigonometricFunctions.arcCosine(0.0), delta)
        assertEquals(0.0, TrigonometricFunctions.arcCosine(1.0), delta)
        assertEquals(PI, TrigonometricFunctions.arcCosine(-1.0), delta)
    }

    @Test
    fun `given value when calculating arc tangent then return correct angle in radians`() {
        assertEquals(0.0, TrigonometricFunctions.arcTangent(0.0), delta)
        assertEquals(PI / 4, TrigonometricFunctions.arcTangent(1.0), delta)
        assertEquals(-PI / 4, TrigonometricFunctions.arcTangent(-1.0), delta)
    }

    @Test
    fun `given coordinates when calculating arc tangent then return correct angle in radians`() {
        // Primeiro quadrante
        assertEquals(PI / 4, TrigonometricFunctions.arcTangent(1.0, 1.0), delta)
        // Segundo quadrante
        assertEquals(3 * PI / 4, TrigonometricFunctions.arcTangent(1.0, -1.0), delta)
        // Terceiro quadrante
        assertEquals(-3 * PI / 4, TrigonometricFunctions.arcTangent(-1.0, -1.0), delta)
        // Quarto quadrante
        assertEquals(-PI / 4, TrigonometricFunctions.arcTangent(-1.0, 1.0), delta)
    }
}
