package com.br.persistentcalculator.feature.graph.presentation.state

import com.br.persistentcalculator.feature.graph.domain.model.ValueTableRow

/**
 * Folha da tabela de valores (spec 12, R2). [startText] e [stepText] são o que está nos campos; com [error], a tabela
 * fica vazia até a entrada voltar a ser válida. [colorIndexes]: uma coluna por função visível.
 */
data class ValueTableUi(
    val startText: String,
    val stepText: String,
    val error: TableInputError?,
    val colorIndexes: List<Int>,
    val rows: List<ValueTableRow>,
    val isTruncated: Boolean,
)

enum class TableInputError { INVALID_START, INVALID_STEP }
