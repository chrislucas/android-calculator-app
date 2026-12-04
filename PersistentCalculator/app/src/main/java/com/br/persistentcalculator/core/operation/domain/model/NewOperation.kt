package com.br.persistentcalculator.core.operation.domain.model

import com.br.persistentcalculator.core.expression.model.AngleMode
import java.math.BigDecimal

/** Operação ainda sem `id` e `timestamp`: o repositório os atribui ao gravar. */
data class NewOperation(
    val expression: String,
    val postfixNotation: String,
    val result: BigDecimal,
    val angleMode: AngleMode,
    val parentId: String?,
) {
    fun toOperation(id: String, timestamp: Long): Operation = Operation(
        id = id,
        parentId = parentId,
        timestamp = timestamp,
        expression = expression,
        postfixNotation = postfixNotation,
        result = result,
        angleMode = angleMode,
    )
}
