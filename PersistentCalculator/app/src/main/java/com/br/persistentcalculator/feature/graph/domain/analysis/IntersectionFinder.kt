package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.feature.graph.domain.model.CriticalPoint
import com.br.persistentcalculator.feature.graph.domain.model.CriticalPointType
import com.br.persistentcalculator.feature.graph.domain.model.RealFunction

/**
 * Interseções de `f` e `g` em `[xMin, xMax]` (spec 10, R5.5): as raízes de `h(x) = f(x) − g(x)` pelo [RootFinder], com as
 * mesmas garantias (Newton com salvaguarda, polos descartados, ponto de tangência como raiz dupla, teto de 50).
 * Devolve `(x, f(x))`.
 */
class IntersectionFinder(private val rootFinder: RootFinder) {
    fun find(f: RealFunction, g: RealFunction, xMin: Double, xMax: Double, samples: Int): List<CriticalPoint> {
        val difference: RealFunction = { x -> f(x) - g(x) }
        return rootFinder.find(difference, xMin, xMax, samples)
            .map { CriticalPoint(CriticalPointType.INTERSECTION, it.x, f(it.x)) }
    }
}
