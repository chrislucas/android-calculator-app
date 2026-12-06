package com.br.persistentcalculator.feature.graph.presentation.state

import com.br.persistentcalculator.core.expression.model.ExpressionError

/**
 * Uma função na lista. [colorIndex] escolhe a cor na `PlotPalette` e o rótulo `fₙ` ([labelNumber]): os dois ficam com a
 * função enquanto ela existir. [error] é o da última validação (null com o campo vazio). [revision] sobe a cada
 * compilação válida e dispara a animação do traçado.
 */
data class FunctionInputUi(
    val id: String,
    val text: String,
    val colorIndex: Int,
    val isVisible: Boolean,
    val error: ExpressionError?,
    val revision: Int,
) {
    val labelNumber: Int get() = colorIndex + 1
}
