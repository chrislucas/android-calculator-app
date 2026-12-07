package com.br.persistentcalculator.feature.graph.domain.model

import java.math.BigDecimal

/**
 * Tabela de valores (spec 12, R2): uma coluna por função ([functionIds], na ordem da lista) e uma linha por `x`.
 * [isTruncated] quando o intervalo pedia mais linhas que o teto.
 */
data class ValueTable(val functionIds: List<String>, val rows: List<ValueTableRow>, val isTruncated: Boolean)

/** [x] exato (`início + k · passo`); [values] na ordem de `functionIds`, `NaN` onde a função não está definida. */
data class ValueTableRow(val x: BigDecimal, val values: List<Double>)
