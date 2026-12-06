package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.FunctionAnalysis
import com.br.persistentcalculator.feature.graph.domain.model.PlotFunction
import com.br.persistentcalculator.feature.graph.domain.model.Viewport

/**
 * Análise do intervalo `x` visível (spec 12, R1.1 e R1.6), com os buscadores da spec 10: raízes e extremos de cada função
 * visível e interseções de cada par de funções visíveis. Puro e síncrono; o `GraphViewModel` chama no dispatcher DEFAULT.
 *
 * - Raiz tem `y` exatamente 0 (o `f(x)` refinado é da ordem de 1e-16 e apareceria como `1E-16` no cartão).
 * - Por função, raízes e extremos juntos ordenados por `x`, no máximo [MAX_POINTS_PER_FUNCTION]. Os buscadores param em 50
 *   resultados cada, então um buscador que devolve 50 também marca a função como truncada (pode haver mais à direita).
 * - Interseções de um par também param em 50; o par que chega lá marca as duas funções.
 */
class FunctionAnalyzer(
    private val rootFinder: RootFinder,
    private val extremaFinder: ExtremaFinder,
    private val intersectionFinder: IntersectionFinder,
) {
    fun analyze(functions: List<PlotFunction>, viewport: Viewport, angleMode: AngleMode): FunctionAnalysis {
        val visible = functions.filter { it.isVisible }
        if (visible.isEmpty()) return FunctionAnalysis.EMPTY
        val reals = visible.associate { it.id to it.asRealFunction(angleMode) }
        val truncated = mutableSetOf<String>()
        val pointsByFunction = reals.mapValues { (id, f) ->
            val roots = rootFinder.find(f, viewport.xMin, viewport.xMax, SAMPLES).map { it.copy(y = 0.0, functionIds = setOf(id)) }
            val extrema = extremaFinder.find(f, viewport.xMin, viewport.xMax, SAMPLES).map { it.copy(functionIds = setOf(id)) }
            val all = (roots + extrema).sortedBy { it.x }
            if (all.size > MAX_POINTS_PER_FUNCTION || roots.size >= MAX_POINTS_PER_FUNCTION || extrema.size >= MAX_POINTS_PER_FUNCTION) {
                truncated += id
            }
            all.take(MAX_POINTS_PER_FUNCTION)
        }
        val intersections = visible.indices.flatMap { i ->
            (i + 1 until visible.size).flatMap { j ->
                val (a, b) = visible[i].id to visible[j].id
                val found = intersectionFinder.find(reals.getValue(a), reals.getValue(b), viewport.xMin, viewport.xMax, SAMPLES)
                if (found.size >= MAX_POINTS_PER_FUNCTION) truncated += setOf(a, b)
                found.take(MAX_POINTS_PER_FUNCTION).map { it.copy(type = CriticalPointType.INTERSECTION, functionIds = setOf(a, b)) }
            }
        }
        return FunctionAnalysis(pointsByFunction, intersections.sortedBy(CriticalPoint::x), truncated)
    }

    companion object {
        const val MAX_POINTS_PER_FUNCTION = 50

        /** Intervalos da grade dos buscadores: 1000 acha raízes separadas por 1/500 da largura visível. */
        private const val SAMPLES = 1000
    }
}
