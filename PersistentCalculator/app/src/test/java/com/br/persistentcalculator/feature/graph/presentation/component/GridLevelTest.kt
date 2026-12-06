package com.br.persistentcalculator.feature.graph.presentation.component

import kotlin.math.abs
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Papel quadriculado com zoom contínuo: quais níveis `10ᵏ` aparecem e com que opacidade. */
class GridLevelTest {
    private val fadeStart = 16f
    private val fadeEnd = 64f
    private val extent = 2000f

    private fun levels(pxPerUnit: Double) = gridLevels(pxPerUnit, extent, fadeStart, fadeEnd)

    private fun assertLevels(expected: List<Pair<Double, Float>>, actual: List<GridLevel>) {
        assertEquals(expected.size, actual.size)
        expected.zip(actual).forEach { (want, got) ->
            assertEquals(want.first, got.step, want.first * 1e-12)
            assertEquals(want.second, got.alpha, 1e-6f)
        }
    }

    @Test
    fun `given lines far apart when computed then the levels that fit the axis are fully opaque`() {
        assertLevels(listOf(1.0 to 1f, 10.0 to 1f), levels(pxPerUnit = 100.0))
    }

    @Test
    fun `given a level between the fade limits when computed then its opacity is proportional to its spacing`() {
        // 0,1 unidade = 40 px: no meio do caminho entre 16 e 64 px.
        assertLevels(listOf(0.1 to 0.5f, 1.0 to 1f), levels(pxPerUnit = 400.0))
    }

    @Test
    fun `given lines closer than the fade start when computed then that level is left out`() {
        assertTrue(levels(pxPerUnit = 100.0).none { it.step < 1.0 })
    }

    @Test
    fun `given any zoom from 1e-9 to 1e9 units on screen when zoomed a little then every level changes only a little`() {
        var pxPerUnit = extent / 1e9
        while (pxPerUnit < extent / 1e-9) {
            val before = levels(pxPerUnit).associate { it.step to it.alpha }
            val after = levels(pxPerUnit * 1.01).associate { it.step to it.alpha }
            (before.keys + after.keys).forEach { step ->
                val jump = abs((after[step] ?: 0f) - (before[step] ?: 0f))
                assertTrue("salto de $jump no passo $step com $pxPerUnit px/unidade", jump < 0.05f)
            }
            assertTrue("ao menos um nível visível com $pxPerUnit px/unidade", before.values.any { it == 1f })
            pxPerUnit *= 1.37
        }
    }

    @Test
    fun `given extreme zooms when computed then the steps follow the scale`() {
        // 1e-9 unidade no eixo de 2000 px: o primeiro passo com linhas a 16 px ou mais é 1e-11 (20 px).
        assertEquals(1e-11, levels(pxPerUnit = extent / 1e-9).first().step, 1e-23)
        assertEquals(1e8, levels(pxPerUnit = extent / 1e9).last().step, 1e-4)
    }

    @Test
    fun `given a level wider than half the axis when computed then it fades out until it no longer fits`() {
        // 1 unidade = 1500 px: entre metade (1000) e todo o eixo (2000).
        assertLevels(listOf(0.1 to 1f, 1.0 to 0.5f), levels(pxPerUnit = 1500.0))
    }

    @Test
    fun `given an invalid scale or an empty axis when computed then there are no levels`() {
        assertTrue(levels(0.0).isEmpty())
        assertTrue(levels(Double.NaN).isEmpty())
        assertTrue(levels(Double.POSITIVE_INFINITY).isEmpty())
        assertTrue(gridLevels(100.0, 0f, fadeStart, fadeEnd).isEmpty())
    }

    @Test
    fun `given levels when computed then they go from the finest to the coarsest, each 10 times the previous`() {
        val steps = levels(pxPerUnit = 3.7).map { it.step }
        steps.zipWithNext().forEach { (fine, coarse) -> assertEquals(10.0, coarse / fine, 1e-9) }
        assertTrue(steps.first() * 3.7 >= fadeStart)
        assertTrue(steps.last() * 3.7 < extent)
        assertEquals(1.0, 10.0.pow(0), 0.0)
    }
}
