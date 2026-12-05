package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import com.br.persistentcalculator.core.expression.ExpressionEngine

/** Fechamentos que faltam como texto, do mais interno ao mais externo (`2×(3+[4−1` → `])`): os fantasmas da spec 09. */
internal fun ExpressionEngine.ghostClosings(expression: String): String =
    missingClosings(expression).joinToString(separator = "") { it.close.toString() }
