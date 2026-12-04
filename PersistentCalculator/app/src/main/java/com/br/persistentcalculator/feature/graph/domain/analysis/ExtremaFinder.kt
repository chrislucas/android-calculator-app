package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import kotlin.math.abs
import kotlin.math.max

/**
 * Mínimos e máximos locais de `f` em `[xMin, xMax]` (spec 10, R5.3).
 *
 * 1. Derivada numérica em cada ponto da [SampleGrid]; `f' > 0` seguido de `f' ≤ 0` cerca um máximo, `f' < 0` seguido de
 *    `f' ≥ 0` cerca um mínimo (o lado `≤`/`≥` pega o extremo que cai exatamente num ponto da grade, sem contá-lo duas vezes).
 * 2. Refina pela seção áurea: minimiza `f` (mínimo) ou `−f` (máximo).
 * 3. Descarta descontinuidades: num polo como `1/x²` a derivada também troca de sinal. O teste é de continuidade:
 *    `f(x* ± δ)`, com δ um milésimo do passo da grade, tem de ficar a 10% de `f(x*)` (ou da escala, se `f(x*)` ≈ 0). Num
 *    extremo de verdade a variação é ∝ δ²; num polo, `f` despenca.
 * 4. Ordenados por `x`, no máximo 50.
 */
class ExtremaFinder {
    fun find(function: RealFunction, xMin: Double, xMax: Double, samples: Int): List<CriticalPoint> {
        val grid = SampleGrid.of(function, xMin, xMax, samples) ?: return emptyList()
        val slopes = DoubleArray(grid.lastIndex + 1) { NumericDerivative.at(function, grid.xs[it]) }
        return (0 until grid.lastIndex)
            .mapNotNull { index -> typeBetween(slopes[index], slopes[index + 1])?.let { type -> index to type } }
            .map { (index, type) -> refine(function, grid.xs[index], grid.xs[index + 1], type) }
            .filter { isContinuousAt(function, it, (grid.xs[1] - grid.xs[0]) * CONTINUITY_PROBE, grid.scale) }
            .take(MAX_RESULTS)
    }

    private fun typeBetween(left: Double, right: Double): CriticalPointType? = when {
        !left.isFinite() || !right.isFinite() -> null
        left > 0.0 && right <= 0.0 -> CriticalPointType.MAXIMUM
        left < 0.0 && right >= 0.0 -> CriticalPointType.MINIMUM
        else -> null
    }

    private fun refine(function: RealFunction, start: Double, end: Double, type: CriticalPointType): CriticalPoint {
        val objective: RealFunction = if (type == CriticalPointType.MAXIMUM) { x -> -function(x) } else function
        val x = GoldenSectionSearch.minimize(objective, start, end)
        return CriticalPoint(type, x, function(x))
    }

    private fun isContinuousAt(function: RealFunction, point: CriticalPoint, delta: Double, scale: Double): Boolean {
        val tolerance = CONTINUITY_TOLERANCE * max(abs(point.y), scale)
        return point.y.isFinite() &&
            abs(function(point.x - delta) - point.y) <= tolerance &&
            abs(function(point.x + delta) - point.y) <= tolerance
    }

    private companion object {
        const val CONTINUITY_PROBE = 1e-3
        const val CONTINUITY_TOLERANCE = 0.1
        const val MAX_RESULTS = 50
    }
}
