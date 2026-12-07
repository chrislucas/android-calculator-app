package com.br.persistentcalculator.feature.graph.domain.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

/** Decimal mais curto perto de um `x` achado por busca (spec 12, R1.4). */
class ShortestDecimalTest {
    @Test
    fun `given noise around zero when every candidate is as good then zero comes first`() {
        assertEquals(0.0, ShortestDecimal.near(-4.37e-11, maxShift = 1e-5) { true }, 0.0)
    }

    @Test
    fun `given candidates rejected until eight digits when cleaned then the eight digit value is kept`() {
        val x = 1.5707963397128326

        val cleaned = ShortestDecimal.near(x, maxShift = 1e-5) { it.toString().length >= "1.5707963".length }

        assertEquals(1.5707963, cleaned, 0.0)
    }

    @Test
    fun `given a shorter value farther than the allowed shift when cleaned then it is not used`() {
        assertEquals(1.0001, ShortestDecimal.near(1.0001, maxShift = 1e-6) { true }, 0.0)
    }

    @Test
    fun `given no candidate accepted when cleaned then x is returned as found`() {
        assertEquals(0.123456789, ShortestDecimal.near(0.123456789, maxShift = 1.0) { false }, 0.0)
    }

    @Test
    fun `given a value that is not finite when cleaned then it is returned unchanged`() {
        assertEquals(Double.POSITIVE_INFINITY, ShortestDecimal.near(Double.POSITIVE_INFINITY, maxShift = 1.0) { true }, 0.0)
        assert(ShortestDecimal.near(Double.NaN, maxShift = 1.0) { true }.isNaN())
    }
}
