package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.GraphTestFunctions
import kotlin.math.E
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Test

class NumericDerivativeTest {
    @Test
    fun `given polynomial when derived then central difference matches the exact derivative`() {
        assertEquals(6.0, NumericDerivative.at(GraphTestFunctions.of("x^2"), 3.0), 1e-8)
        assertEquals(30_000.0, NumericDerivative.at(GraphTestFunctions.of("x^3"), 100.0), 30_000.0 * 1e-9)
    }

    @Test
    fun `given sine when derived at zero then it is one`() {
        assertEquals(1.0, NumericDerivative.at(GraphTestFunctions.of("sin(x)"), 0.0), 1e-10)
    }

    @Test
    fun `given exponential when derived far from zero then the step scales with x`() {
        val expected = E.pow(10.0)

        assertEquals(expected, NumericDerivative.at(GraphTestFunctions.of("exp(x)"), 10.0), expected * 1e-9)
    }

    @Test
    fun `given line when derived then the slope is exact up to rounding`() {
        assertEquals(-2.5, NumericDerivative.at(GraphTestFunctions.of("-2.5x+7"), 1e6), 1e-9)
    }

    @Test
    fun `given function undefined around the point when derived then result is not finite`() {
        assertEquals(true, NumericDerivative.at(GraphTestFunctions.of("sqrt(x)"), 0.0).isNaN())
    }
}
