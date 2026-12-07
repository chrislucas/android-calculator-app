package com.br.persistentcalculator.feature.graph.domain.model

import com.br.persistentcalculator.core.expression.CompiledExpression
import com.br.persistentcalculator.core.expression.model.AngleMode

/** Função real de uma variável: o que a amostragem e a análise numérica enxergam. Erro de domínio vira `NaN`/±∞. */
typealias RealFunction = (Double) -> Double

/**
 * Função desenhável (spec 10, R1.3). [source] é o texto digitado (com o prefixo, se houver); [compiled] foi compilado uma
 * vez com a variável `x` e é avaliado milhares de vezes. [colorIndex] aponta para a paleta do design system (spec 11).
 */
data class PlotFunction(
    val id: String,
    val source: String,
    val compiled: CompiledExpression,
    val colorIndex: Int,
    val isVisible: Boolean = true,
) {
    fun asRealFunction(angleMode: AngleMode): RealFunction = { x -> compiled.evaluateDouble(x, angleMode) }
}
