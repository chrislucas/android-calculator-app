package com.br.persistentcalculator.feature.calculator.domain.editor

import java.math.BigDecimal

/**
 * Estado do editor. [expression] é canônica: `.` decimal e os símbolos `× ÷ −`.
 * Com [isResultShown], [lastResult] guarda o valor completo do último `=` (até 34 dígitos), usado para continuar.
 */
data class EditorState(val expression: String = "", val isResultShown: Boolean = false, val lastResult: BigDecimal? = null)
