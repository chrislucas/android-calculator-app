package com.br.persistentcalculator.feature.graph.domain.sampling

import com.br.persistentcalculator.feature.graph.domain.GraphTestFunctions
import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscontinuityDetectorTest {
    private val detector = DiscontinuityDetector()
    private val viewport = Viewport(-10.0, 10.0, -5.0, 5.0)

    private fun isBreak(function: RealFunction, x0: Double, x1: Double) =
        detector.isBreak(x0, function(x0), x1, function(x1), function, viewport)

    @Test
    fun `given tan across its asymptote when checked then it is a break`() {
        assertTrue(isBreak(GraphTestFunctions.of("tan(x)"), 1.5, 1.65))
    }

    @Test
    fun `given one over x across zero when checked then it is a break`() {
        assertTrue(isBreak(GraphTestFunctions.of("1/x"), -0.1, 0.1))
        assertTrue(isBreak(GraphTestFunctions.of("1/x"), -0.1, 0.13))
    }

    @Test
    fun `given step with undefined midpoint when checked then it is a break`() {
        assertTrue(isBreak(GraphTestFunctions.of("6*abs(x)/x"), -0.1, 0.1))
    }

    @Test
    fun `given step whose midpoint lands on one side when checked then the detector alone cannot tell`() {
        // O amostrador resolve este caso bissectando até o limite de profundidade (ver FunctionSamplerTest).
        assertFalse(isBreak(GraphTestFunctions.of("6*abs(x)/x"), -0.1, 0.3))
    }

    @Test
    fun `given steep but continuous function when checked then it is not a break`() {
        assertFalse(isBreak(GraphTestFunctions.of("100x"), -0.1, 0.1))
    }

    @Test
    fun `given jump smaller than the viewport height when checked then it is not a break`() {
        assertFalse(isBreak(GraphTestFunctions.of("1/x"), 0.5, 1.0))
    }
}
