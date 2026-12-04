package com.br.persistentcalculator.feature.graph.domain.sampling

import com.br.persistentcalculator.feature.graph.domain.GraphTestFunctions
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sanidade (spec 10, R3.5): não é benchmark, só pega regressão grosseira (algoritmo quadrático, avaliação repetida). */
class FunctionSamplerPerformanceTest {
    @Test
    fun `given 1080 px when sampling sin of x times x then it takes less than 20 ms`() {
        val sampler = FunctionSampler(DiscontinuityDetector())
        val function = GraphTestFunctions.of("sin(x)*x")
        val viewport = Viewport.standard(aspectRatio = 1920.0 / 1080.0)
        var points = 0
        repeat(WARM_UP) { points += sampler.sample(function, viewport, 1080, 1920).sumOf { it.size } }

        val start = System.nanoTime()
        repeat(RUNS) { points += sampler.sample(function, viewport, 1080, 1920).sumOf { it.size } }
        val averageMillis = (System.nanoTime() - start) / 1_000_000.0 / RUNS

        assertTrue("points=$points", points > 0)
        assertTrue("média de $averageMillis ms por amostragem", averageMillis < 20.0)
    }

    private companion object {
        const val WARM_UP = 30
        const val RUNS = 20
    }
}
