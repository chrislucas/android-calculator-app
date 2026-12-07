package com.br.persistentcalculator.feature.graph.domain.analysis

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.PlotFunction
import com.br.persistentcalculator.feature.graph.domain.model.ValueTable
import com.br.persistentcalculator.feature.graph.domain.model.ValueTableRow
import java.math.BigDecimal

/**
 * Tabela `x | f₁(x) | f₂(x) …` das funções visíveis (spec 12, R2). Os `x` são `início + k · passo` em `BigDecimal`, então
 * `−1 + 13 · 0,1` é `0,3` e não `0,30000000000000004`; os valores são avaliados em `Double`, como no gráfico. Vai de
 * [build]`(start)` até `end` inclusive, no máximo [MAX_ROWS] linhas.
 */
class ValueTableBuilder {
    fun build(functions: List<PlotFunction>, start: BigDecimal, step: BigDecimal, end: BigDecimal, angleMode: AngleMode): ValueTable {
        require(step.signum() > 0) { "Passo da tabela tem de ser positivo: $step" }
        val visible = functions.filter { it.isVisible }
        val reals = visible.map { it.asRealFunction(angleMode) }
        val xs = generateSequence(0) { it + 1 }
            .map { k -> start + step * BigDecimal(k) }
            .takeWhile { it <= end }
            .take(MAX_ROWS + 1)
            .toList()
        val rows = xs.take(MAX_ROWS).map { x -> ValueTableRow(x, reals.map { f -> f(x.toDouble()) }) }
        return ValueTable(functionIds = visible.map { it.id }, rows = rows, isTruncated = xs.size > MAX_ROWS)
    }

    companion object {
        const val MAX_ROWS = 200
    }
}
