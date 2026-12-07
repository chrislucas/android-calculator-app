package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.GraphTestFunctions
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntersectionFinderTest {
    private val finder = IntersectionFinder(RootFinder())

    private fun intersections(f: String, g: String, xMin: Double = -10.0, xMax: Double = 10.0): List<CriticalPoint> =
        finder.find(GraphTestFunctions.of(f), GraphTestFunctions.of(g), xMin, xMax, samples = 1000)

    @Test
    fun `given parabola and line when searched then both crossing points are returned`() {
        val found = intersections("x^2", "x+2")

        assertEquals(2, found.size)
        assertTrue(found.all { it.type == CriticalPointType.INTERSECTION })
        assertEquals(-1.0, found[0].x, 1e-12)
        assertEquals(1.0, found[0].y, 1e-12)
        assertEquals(2.0, found[1].x, 1e-12)
        assertEquals(4.0, found[1].y, 1e-12)
    }

    @Test
    fun `given sine and cosine when searched then they meet at pi over four plus k pi`() {
        val found = intersections("sin(x)", "cos(x)")

        assertEquals(6, found.size)
        found.forEachIndexed { index, point ->
            val expected = PI / 4 + (index - 3) * PI
            // Critério de parada relativo (R5.2): 1e-12 · max(1, |x|).
            assertEquals(expected, point.x, 1e-12 * max(1.0, abs(expected)))
            assertEquals(sin(expected), point.y, 1e-11)
        }
    }

    @Test
    fun `given tangent line when searched then the touching point is reported`() {
        val found = intersections("x^2", "2x-1").single()

        assertEquals(1.0, found.x, 1e-6)
        assertEquals(1.0, found.y, 1e-6)
    }

    @Test
    fun `given parallel lines when searched then there are no intersections`() {
        assertTrue(intersections("x", "x+1").isEmpty())
    }

    @Test
    fun `given function with a pole when searched then the pole is not an intersection`() {
        assertTrue(intersections("1/x", "0").isEmpty())
    }

    @Test
    fun `given identical functions when searched then there are no isolated intersections`() {
        assertTrue(intersections("sin(x)", "sin(x)").isEmpty())
    }

    @Test
    fun `given interval when searched then only intersections inside it are reported`() {
        assertEquals(2.0, intersections("x^2", "x+2", xMin = 0.0).single().x, 1e-12)
    }
}
