package com.br.persistentcalculator.feature.graph.presentation.state

import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** O ponto do cartão numa análise refeita (spec 12, R1.4 e R1.5): o mesmo ponto, recalculado com outro viewport. */
class AnalysisUiTest {
    private val maximum = CriticalPointUi(CriticalPointType.MAXIMUM, 1.9106332, 1.2793, listOf(0))
    private val nextMaximum = CriticalPointUi(CriticalPointType.MAXIMUM, 8.1938185, 3.674, listOf(0))
    private val root = CriticalPointUi(CriticalPointType.ROOT, 1.9106333, 0.0, listOf(0))

    private fun analysis(vararg points: CriticalPointUi) =
        AnalysisUi(listOf(FunctionPointsUi("a", 0, points.filter { it.colorIndexes == listOf(0) }, isTruncated = false)), emptyList())

    @Test
    fun `given the same point when matched then it is found as is`() {
        assertEquals(maximum, analysis(root, maximum, nextMaximum).pointMatching(maximum, tolerance = 1e-3))
    }

    @Test
    fun `given the point recalculated a little off when matched then the new one of the same type is found`() {
        val recalculated = maximum.copy(x = 1.91063321, y = 1.27930001)

        assertEquals(recalculated, analysis(root, recalculated, nextMaximum).pointMatching(maximum, tolerance = 1e-3))
    }

    @Test
    fun `given only points of another type or farther than the tolerance when matched then there is none`() {
        assertNull(analysis(root, nextMaximum).pointMatching(maximum, tolerance = 1e-3))
    }

    @Test
    fun `given an intersection when matched then it must join the same functions`() {
        val crossing = CriticalPointUi(CriticalPointType.INTERSECTION, 1.0, 1.0, listOf(0, 1))
        val other = AnalysisUi(emptyList(), listOf(crossing.copy(colorIndexes = listOf(0, 2))))

        assertNull(other.pointMatching(crossing, tolerance = 1e-3))
        assertEquals(crossing, AnalysisUi(emptyList(), listOf(crossing)).pointMatching(crossing, tolerance = 1e-3))
    }
}
