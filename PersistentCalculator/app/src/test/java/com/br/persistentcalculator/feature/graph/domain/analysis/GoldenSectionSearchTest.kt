package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import kotlin.math.PI
import kotlin.math.cos
import org.junit.Assert.assertEquals
import org.junit.Test

class GoldenSectionSearchTest {
    @Test
    fun `given a parabola when minimized then the vertex is found`() {
        assertEquals(0.3, GoldenSectionSearch.minimize({ x -> (x - 0.3) * (x - 0.3) }, 0.0, 1.0), TOLERANCE)
    }

    @Test
    fun `given the minimum at the edge when minimized then it converges to the edge`() {
        assertEquals(1.0, GoldenSectionSearch.minimize({ x -> -x }, 0.0, 1.0), TOLERANCE)
    }

    @Test
    fun `given a minimum far from zero when minimized then the relative tolerance still finds it`() {
        assertEquals(1000.0 + PI, GoldenSectionSearch.minimize({ x -> cos(x - 1000.0) }, 1002.0, 1004.0), 1e-6)
    }

    @Test
    fun `given the function undefined on the right when minimized then the undefined side is discarded`() {
        // O primeiro ponto da direita (0,618) já é NaN; o mínimo está à esquerda.
        val leftDefined: RealFunction = { x -> if (x > 0.5) Double.NaN else (x - 0.3) * (x - 0.3) }

        assertEquals(0.3, GoldenSectionSearch.minimize(leftDefined, 0.0, 1.0), TOLERANCE)
    }

    @Test
    fun `given the function undefined on the left when minimized then the undefined side is discarded`() {
        val rightDefined: RealFunction = { x -> if (x < 0.5) Double.NaN else (x - 0.7) * (x - 0.7) }

        assertEquals(0.7, GoldenSectionSearch.minimize(rightDefined, 0.0, 1.0), TOLERANCE)
    }

    private companion object {
        const val TOLERANCE = 1e-8
    }
}
