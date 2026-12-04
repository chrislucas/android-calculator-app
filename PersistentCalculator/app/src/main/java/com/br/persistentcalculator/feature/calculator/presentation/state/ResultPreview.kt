package com.br.persistentcalculator.feature.calculator.presentation.state

import com.br.persistentcalculator.core.expression.model.ExpressionError
import java.math.BigDecimal

/** O que o visor mostra abaixo da expressão (ou como valor principal, depois do `=`). */
sealed interface ResultPreview {
    data object None : ResultPreview

    data class Value(val value: BigDecimal) : ResultPreview

    /** [isFinal]: veio do `=` (cor de erro, valor principal); senão é a prévia discreta de um erro matemático. */
    data class Error(val error: ExpressionError, val isFinal: Boolean) : ResultPreview
}
