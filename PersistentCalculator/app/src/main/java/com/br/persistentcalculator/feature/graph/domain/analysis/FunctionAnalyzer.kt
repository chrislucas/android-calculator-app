package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.FunctionAnalysis
import com.br.persistentcalculator.feature.graph.domain.model.PlotFunction
import com.br.persistentcalculator.feature.graph.domain.model.RealFunction
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import kotlin.math.abs

/**
 * Análise do intervalo `x` visível (spec 12, R1.1 e R1.6), com os buscadores da spec 10: raízes e extremos de cada função
 * visível e interseções de cada par de funções visíveis. Puro e síncrono; o `GraphViewModel` chama no dispatcher DEFAULT.
 *
 * - Raiz tem `y` exatamente 0 (o `f(x)` refinado é da ordem de 1e-16 e apareceria como `1E-16` no cartão).
 * - O `x` de cada ponto vira o decimal mais curto que é solução tão boa quanto ele ([ShortestDecimal]), a até 1e-6 da
 *   largura visível: raiz e interseção com |f| (ou |f − g|) que não piora; extremo com `f` tão extrema quanto, com folga de
 *   [NOISE_ULPS] ulps. Raízes simples (precisas a 1e-12) ficam como estão; o mínimo de `x² − 4` fica em 0 exato.
 * - Por função, raízes e extremos juntos ordenados por `x`, no máximo [MAX_POINTS_PER_FUNCTION]. Os buscadores param em 50
 *   resultados cada, então um buscador que devolve 50 também marca a função como truncada (pode haver mais à direita).
 * - Interseções de um par também param em 50; o par que chega lá marca as duas funções.
 * - [analyze] chama `checkCancelled` antes de cada buscador: quem chama a partir de uma corrotina passa `ensureActive`, e
 *   uma análise que ficou obsoleta (o gráfico andou) para no próximo buscador em vez de rodar até o fim.
 */
class FunctionAnalyzer(
    private val rootFinder: RootFinder,
    private val extremaFinder: ExtremaFinder,
    private val intersectionFinder: IntersectionFinder,
) {
    fun analyze(
        functions: List<PlotFunction>,
        viewport: Viewport,
        angleMode: AngleMode,
        checkCancelled: () -> Unit = {},
    ): FunctionAnalysis {
        val visible = functions.filter { it.isVisible }
        if (visible.isEmpty()) return FunctionAnalysis.EMPTY
        val reals = visible.associate { it.id to it.asRealFunction(angleMode) }
        val maxShift = (viewport.xMax - viewport.xMin) * MAX_SHIFT_FRACTION
        val truncated = mutableSetOf<String>()
        val pointsByFunction = reals.mapValues { (id, f) ->
            checkCancelled()
            val roots = rootFinder.find(f, viewport.xMin, viewport.xMax, SAMPLES)
            checkCancelled()
            val extrema = extremaFinder.find(f, viewport.xMin, viewport.xMax, SAMPLES)
            if (roots.size >= MAX_POINTS_PER_FUNCTION || extrema.size >= MAX_POINTS_PER_FUNCTION) truncated += id
            val all = (roots.map { cleanRoot(it, f, maxShift) } + extrema.map { cleanExtremum(it, f, maxShift) })
                .map { it.copy(functionIds = setOf(id)) }
                .sortedBy { it.x }
            if (all.size > MAX_POINTS_PER_FUNCTION) truncated += id
            all.take(MAX_POINTS_PER_FUNCTION)
        }
        val intersections = visible.indices.flatMap { i ->
            (i + 1 until visible.size).flatMap { j ->
                val (a, b) = visible[i].id to visible[j].id
                checkCancelled()
                val found = intersectionFinder.find(reals.getValue(a), reals.getValue(b), viewport.xMin, viewport.xMax, SAMPLES)
                if (found.size >= MAX_POINTS_PER_FUNCTION) truncated += setOf(a, b)
                found.take(MAX_POINTS_PER_FUNCTION).map {
                    cleanIntersection(it, reals.getValue(a), reals.getValue(b), maxShift, setOf(a, b))
                }
            }
        }
        return FunctionAnalysis(pointsByFunction, intersections.sortedBy(CriticalPoint::x), truncated)
    }

    private fun cleanRoot(point: CriticalPoint, f: RealFunction, maxShift: Double): CriticalPoint {
        val residual = abs(f(point.x))
        return point.copy(x = ShortestDecimal.near(point.x, maxShift) { abs(f(it)) <= residual }, y = 0.0)
    }

    private fun cleanExtremum(point: CriticalPoint, f: RealFunction, maxShift: Double): CriticalPoint {
        val noise = NOISE_ULPS * Math.ulp(point.y)
        val isMinimum = point.type == CriticalPointType.MINIMUM
        val x = ShortestDecimal.near(point.x, maxShift) { if (isMinimum) f(it) <= point.y + noise else f(it) >= point.y - noise }
        return point.copy(x = x, y = f(x))
    }

    private fun cleanIntersection(
        point: CriticalPoint,
        f: RealFunction,
        g: RealFunction,
        maxShift: Double,
        ids: Set<String>,
    ): CriticalPoint {
        val residual = abs(f(point.x) - g(point.x))
        val x = ShortestDecimal.near(point.x, maxShift) { abs(f(it) - g(it)) <= residual }
        return point.copy(type = CriticalPointType.INTERSECTION, x = x, y = f(x), functionIds = ids)
    }

    companion object {
        const val MAX_POINTS_PER_FUNCTION = 50

        /** Quanto o `x` limpo pode andar: um milionésimo da largura visível (um milésimo do passo da grade). */
        private const val MAX_SHIFT_FRACTION = 1e-6

        /** Folga de um extremo limpo: variação de `f` que o `Double` não distingue de ruído. */
        private const val NOISE_ULPS = 16

        /** Intervalos da grade dos buscadores: 1000 acha raízes separadas por 1/500 da largura visível. */
        private const val SAMPLES = 1000
    }
}
