package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import kotlin.math.abs

/**
 * Amostragem uniforme de `[xMin, xMax]` em `samples` intervalos, ponto de partida de toda análise (R5.6: nada fora do
 * intervalo). [scale] é a mediana de |f| nos pontos definidos: a "escala" das tolerâncias de falsa raiz e de raiz dupla.
 * A mediana, e não o máximo, para os valores enormes perto de uma assíntota não afrouxarem as tolerâncias.
 */
internal class SampleGrid private constructor(val xs: DoubleArray, val ys: DoubleArray, val scale: Double) {
    val lastIndex: Int get() = xs.lastIndex

    /** `f` vale exatamente 0 em todo ponto definido da grade. */
    val isIdenticallyZero: Boolean get() = ys.all { it == 0.0 || !it.isFinite() }

    companion object {
        private const val MIN_SAMPLES = 2

        /** `null` se o intervalo for inválido ou a função não estiver definida em nenhum ponto. */
        fun of(function: RealFunction, xMin: Double, xMax: Double, samples: Int): SampleGrid? {
            if (!xMin.isFinite() || !xMax.isFinite() || xMax <= xMin) return null
            val count = samples.coerceAtLeast(MIN_SAMPLES)
            val step = (xMax - xMin) / count
            val xs = DoubleArray(count + 1) { if (it == count) xMax else xMin + it * step }
            val ys = DoubleArray(count + 1) { function(xs[it]) }
            val magnitudes = ys.filter { it.isFinite() }.map { abs(it) }.sorted()
            return magnitudes.getOrNull(magnitudes.size / 2)?.let { median ->
                SampleGrid(xs, ys, scale = if (median > 0.0) median else 1.0)
            }
        }
    }
}
