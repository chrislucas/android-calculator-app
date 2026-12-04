package com.br.persistentcalculator.feature.history.presentation.state

import java.math.BigDecimal
import java.time.LocalTime

/**
 * Linha do histórico. [expression] é canônica e [result] é o valor completo: a UI formata os dois no locale
 * (`NumberFormatter`). [isContinuation] marca a conta que continuou de outra (`parentId != null`).
 */
data class OperationItemUi(
    val id: String,
    val expression: String,
    val result: BigDecimal,
    val time: LocalTime,
    val isContinuation: Boolean,
    /** Continuações gravadas a partir desta (spec 08, R2.5). */
    val childCount: Int = 0,
)
