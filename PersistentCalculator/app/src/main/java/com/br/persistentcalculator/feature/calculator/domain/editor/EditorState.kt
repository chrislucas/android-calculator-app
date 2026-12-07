package com.br.persistentcalculator.feature.calculator.domain.editor

import java.math.BigDecimal

/**
 * Estado do editor. [expression] é canônica: `.` decimal e os símbolos `× ÷ −`.
 * Com [isResultShown], [lastResult] guarda o valor completo do último `=` (até 34 dígitos), usado para continuar, e
 * [lastOperationId] a operação gravada nesse `=` (nulo se a gravação falhou).
 * [parentOperationId] é a operação de cujo resultado a expressão em edição continua (spec 05, R4.4); nulo numa conta nova.
 */
data class EditorState(
    val expression: String = "",
    val isResultShown: Boolean = false,
    val lastResult: BigDecimal? = null,
    val lastOperationId: String? = null,
    val parentOperationId: String? = null,
)
