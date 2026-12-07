package com.br.persistentcalculator.feature.history.presentation.state

import com.br.persistentcalculator.core.expression.model.AngleMode
import java.math.BigDecimal
import java.time.LocalDateTime

/** Conteúdo da *bottom sheet* de detalhe (R2.1): resultado completo, RPN, modo de ângulo e data/hora no fuso do aparelho. */
data class OperationDetailUi(
    val id: String,
    val expression: String,
    val result: BigDecimal,
    val postfixNotation: String,
    val angleMode: AngleMode,
    val dateTime: LocalDateTime,
)
