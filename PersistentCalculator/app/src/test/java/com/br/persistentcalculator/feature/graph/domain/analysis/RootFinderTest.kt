package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.GraphTestFunctions
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RootFinderTest {
    private val finder = RootFinder()

    private fun roots(definition: String, xMin: Double = -10.0, xMax: Double = 10.0, samples: Int = 1000): List<CriticalPoint> =
        finder.find(GraphTestFunctions.of(definition), xMin, xMax, samples)

    @Test
    fun `given x squared minus two when searched then both roots are within 1e-12`() {
        val found = roots("x^2-2")

        assertEquals(2, found.size)
        assertEquals(-sqrt(2.0), found[0].x, 1e-12)
        assertEquals(sqrt(2.0), found[1].x, 1e-12)
        assertTrue(found.all { it.type == CriticalPointType.ROOT && abs(it.y) < 1e-12 })
    }

    @Test
    fun `given sine from minus ten to ten when searched then the seven multiples of pi are found`() {
        listOf(1000, 999, 64).forEach { samples ->
            val found = roots("sin(x)", samples = samples)

            assertEquals("amostras $samples", 7, found.size)
            found.forEachIndexed { index, root -> assertEquals((index - 3) * PI, root.x, 1e-12 * max(1.0, abs(root.x))) }
        }
    }

    @Test
    fun `given tan when searched then asymptotes are not reported as roots`() {
        val found = roots("tan(x)")

        assertEquals(7, found.size)
        found.forEachIndexed { index, root -> assertEquals((index - 3) * PI, root.x, 1e-12 * max(1.0, abs(root.x))) }
    }

    @Test
    fun `given one over x when searched then the sign change at the pole is discarded`() {
        assertTrue(roots("1/x").isEmpty())
        assertTrue(roots("1/x", samples = 999).isEmpty())
    }

    @Test
    fun `given x cubed when searched then the root with zero derivative is found`() {
        val found = roots("x^3")

        assertEquals(1, found.size)
        assertEquals(0.0, found.single().x, 1e-6)
    }

    @Test
    fun `given x squared when searched then the double root is reported`() {
        listOf(1000, 999).forEach { samples ->
            val found = roots("x^2", samples = samples)

            assertEquals("amostras $samples", 1, found.size)
            assertEquals(0.0, found.single().x, 1e-9)
        }
    }

    @Test
    fun `given shifted square when searched then the double root is reported`() {
        assertEquals(3.0, roots("(x-3)^2").single().x, 1e-6)
    }

    @Test
    fun `given function that only approaches zero when searched then there is no double root`() {
        assertTrue(roots("x^2+1").isEmpty())
        assertTrue(roots("x^2+0.001").isEmpty())
    }

    @Test
    fun `given exact zeros on the grid when searched then each root appears once`() {
        val found = roots("x(x-1)", xMin = -1.0, xMax = 2.0, samples = 3)

        assertEquals(listOf(0.0, 1.0), found.map { it.x })
    }

    @Test
    fun `given many roots when searched then at most fifty are returned in order`() {
        val found = roots("sin(x)", xMin = -200.0, xMax = 200.0, samples = 4000)

        assertEquals(50, found.size)
        assertTrue(found.zipWithNext().all { (left, right) -> left.x < right.x })
    }

    @Test
    fun `given interval when searched then only roots inside it are reported`() {
        assertEquals(sqrt(2.0), roots("x^2-2", xMin = 0.0, xMax = 10.0).single().x, 1e-12)
    }

    @Test
    fun `given function that is zero everywhere when searched then there are no isolated roots`() {
        assertTrue(roots("0").isEmpty())
        assertTrue(roots("x-x").isEmpty())
    }

    @Test
    fun `given invalid interval or function undefined everywhere when searched then there are no roots`() {
        assertTrue(roots("x", xMin = 1.0, xMax = 1.0).isEmpty())
        assertTrue(roots("x", xMin = Double.NaN).isEmpty())
        assertTrue(roots("sqrt(-1-x^2)").isEmpty())
    }
}
