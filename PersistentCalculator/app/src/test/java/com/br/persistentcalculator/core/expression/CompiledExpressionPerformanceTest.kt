package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sanidade (R7.3), não benchmark: compilar uma vez e avaliar 10 000 vezes deve ser barato. */
class CompiledExpressionPerformanceTest {
    @Test
    fun `given compiled expression when evaluated ten thousand times then it takes less than 50 ms`() {
        val compiled = (ExpressionEngine().compile("sin(x)*x^2+3", setOf("x")) as ExpressionResult.Success).value
        var sink = 0.0
        repeat(WARM_UP) { sink += compiled.evaluateDouble(it / 100.0, AngleMode.RAD) }

        val start = System.nanoTime()
        repeat(EVALUATIONS) { sink += compiled.evaluateDouble(it / 100.0, AngleMode.RAD) }
        val elapsedMillis = (System.nanoTime() - start) / 1_000_000.0

        assertTrue("sink=$sink", sink.isFinite())
        assertTrue("$EVALUATIONS avaliações levaram $elapsedMillis ms", elapsedMillis < 50.0)
    }

    private companion object {
        const val WARM_UP = 10_000
        const val EVALUATIONS = 10_000
    }
}
