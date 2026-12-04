package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.GraphTestFunctions
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType.MAXIMUM
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType.MINIMUM
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtremaFinderTest {
    private val finder = ExtremaFinder()

    private fun extrema(definition: String, xMin: Double = -10.0, xMax: Double = 10.0, samples: Int = 1000): List<CriticalPoint> =
        finder.find(GraphTestFunctions.of(definition), xMin, xMax, samples)

    @Test
    fun `given x squared when searched then there is one minimum at zero`() {
        listOf(1000, 999).forEach { samples ->
            val found = extrema("x^2", samples = samples).single()

            assertEquals(MINIMUM, found.type)
            assertEquals(0.0, found.x, 1e-6)
            assertEquals(0.0, found.y, 1e-12)
        }
    }

    @Test
    fun `given sine when searched then maxima are at pi over two plus two k pi`() {
        val found = extrema("sin(x)")

        val maxima = found.filter { it.type == MAXIMUM }
        assertEquals(listOf(-3 * PI / 2, PI / 2, 5 * PI / 2).size, maxima.size)
        listOf(-3 * PI / 2, PI / 2, 5 * PI / 2).zip(maxima).forEach { (expected, maximum) ->
            assertEquals(expected, maximum.x, 1e-6)
            assertEquals(1.0, maximum.y, 1e-12)
        }
        val minima = found.filter { it.type == MINIMUM }
        listOf(-5 * PI / 2, -PI / 2, 3 * PI / 2).zip(minima).forEach { (expected, minimum) -> assertEquals(expected, minimum.x, 1e-6) }
        assertEquals(6, found.size)
    }

    @Test
    fun `given sine when searched then minima and maxima alternate in order`() {
        val found = extrema("sin(x)")

        assertTrue(found.zipWithNext().all { (left, right) -> left.x < right.x && left.type != right.type })
    }

    @Test
    fun `given x cubed when searched then there are no extrema`() {
        assertTrue(extrema("x^3").isEmpty())
    }

    @Test
    fun `given poles where the derivative changes sign when searched then they are discarded`() {
        assertTrue(extrema("1/x^2").isEmpty())
        assertTrue(extrema("-1/x^2", samples = 999).isEmpty())
    }

    @Test
    fun `given corner when searched then the non smooth maximum is found`() {
        val found = extrema("-abs(x)").single()

        assertEquals(MAXIMUM, found.type)
        assertEquals(0.0, found.x, 1e-6)
    }

    @Test
    fun `given narrow but finite peak when searched then it is kept`() {
        val found = extrema("1/(x^2+0.000001)").single()

        assertEquals(MAXIMUM, found.type)
        assertEquals(1e6, found.y, 1.0)
    }

    @Test
    fun `given many extrema when searched then at most fifty are returned`() {
        assertEquals(50, extrema("sin(x)", xMin = -200.0, xMax = 200.0, samples = 4000).size)
    }

    @Test
    fun `given constant or invalid input when searched then there are no extrema`() {
        assertTrue(extrema("3").isEmpty())
        assertTrue(extrema("x^2", xMin = 2.0, xMax = -2.0).isEmpty())
    }

    @Test
    fun `given interval when searched then only extrema inside it are reported`() {
        assertEquals(listOf(MAXIMUM), extrema("sin(x)", xMin = 0.0, xMax = 3.0).map { it.type })
    }
}
