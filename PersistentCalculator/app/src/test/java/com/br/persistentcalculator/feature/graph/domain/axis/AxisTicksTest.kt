package com.br.persistentcalculator.feature.graph.domain.axis

import com.br.persistentcalculator.feature.graph.domain.model.AxisScale
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AxisTicksTest {
    private fun AxisScale.labels() = ticks.map { it.label }

    @Test
    fun `given minus ten to ten when computed then step is five and zero is a tick`() {
        val scale = AxisTicks.compute(-10.0, 10.0)

        assertEquals(5.0, scale.step, 0.0)
        assertEquals(listOf(-10.0, -5.0, 0.0, 5.0, 10.0), scale.ticks.map { it.value })
        assertEquals(listOf("-10", "-5", "0", "5", "10"), scale.labels())
        assertEquals(0, scale.decimals)
        assertFalse(scale.isScientific)
    }

    @Test
    fun `given range not starting on a tick when computed then zero is still included`() {
        val values = AxisTicks.compute(-3.7, 12.2).ticks.map { it.value }

        assertTrue(0.0 in values)
        assertTrue(values.all { it >= -3.7 && it <= 12.2 })
    }

    @Test
    fun `given thousandths when computed then labels have the needed decimals`() {
        val scale = AxisTicks.compute(0.001, 0.002)

        assertEquals(2e-4, scale.step, 1e-18)
        assertEquals(4, scale.decimals)
        assertEquals(listOf("0.0010", "0.0012", "0.0014", "0.0016", "0.0018", "0.0020"), scale.labels())
        assertFalse(scale.isScientific)
    }

    @Test
    fun `given tenths when computed then values and labels are exact multiples of the step`() {
        val scale = AxisTicks.compute(0.1, 1.0)

        assertEquals(listOf("0.2", "0.4", "0.6", "0.8", "1.0"), scale.labels())
        assertEquals(listOf(0.2, 0.4, 0.6, 0.8, 1.0), scale.ticks.map { it.value })
    }

    @Test
    fun `given millions when computed then labels use scientific notation`() {
        val scale = AxisTicks.compute(1e6, 1e7)

        assertTrue(scale.isScientific)
        assertEquals(listOf("2E6", "4E6", "6E6", "8E6", "1E7"), scale.labels())
    }

    @Test
    fun `given negative millions when computed then the mantissa keeps the sign`() {
        assertEquals(listOf("-1E7", "-8E6", "-6E6", "-4E6", "-2E6", "0"), AxisTicks.compute(-1e7, 0.0).labels())
    }

    @Test
    fun `given step below one ten thousandth when computed then labels use scientific notation`() {
        val scale = AxisTicks.compute(0.0, 5e-5)

        assertTrue(scale.isScientific)
        assertEquals(listOf("0", "1E-5", "2E-5", "3E-5", "4E-5", "5E-5"), scale.labels())
    }

    @Test
    fun `given half million span when computed then mantissa keeps its fraction`() {
        assertEquals(listOf("1E6", "1.5E6", "2E6", "2.5E6", "3E6"), AxisTicks.compute(1e6, 3e6).labels())
    }

    @Test
    fun `given many ranges when computed then step is one two or five times a power of ten`() {
        val ranges = listOf(-10.0 to 10.0, 0.0 to 1.0, -0.37 to 0.91, 1e-9 to 3e-9, 123.0 to 9876.0, -5e8 to 5e8, 1e12 to 1e12 + 7.0)
        ranges.forEach { (min, max) ->
            val scale = AxisTicks.compute(min, max)
            val mantissa = scale.step / 10.0.pow(floor(log10(scale.step)))

            assertTrue("$min..$max passo ${scale.step}", listOf(1.0, 2.0, 5.0).any { kotlin.math.abs(mantissa - it) < 1e-9 })
            assertTrue("$min..$max ${scale.ticks.size} marcas", scale.ticks.size in 2..9)
        }
    }

    @Test
    fun `given target count when computed then there are at most target plus one ticks`() {
        assertTrue(AxisTicks.compute(0.0, 100.0, targetCount = 4).ticks.size <= 5)
        assertTrue(AxisTicks.compute(0.0, 100.0, targetCount = 20).ticks.size <= 21)
    }

    @Test
    fun `given empty or invalid range when computed then there are no ticks`() {
        assertTrue(AxisTicks.compute(1.0, 1.0).ticks.isEmpty())
        assertTrue(AxisTicks.compute(2.0, 1.0).ticks.isEmpty())
        assertTrue(AxisTicks.compute(Double.NaN, 1.0).ticks.isEmpty())
        assertTrue(AxisTicks.compute(0.0, 1.0, targetCount = 0).ticks.isNotEmpty())
    }
}
