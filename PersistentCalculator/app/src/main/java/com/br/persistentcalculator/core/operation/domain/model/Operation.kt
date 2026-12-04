package com.br.persistentcalculator.core.operation.domain.model

import com.br.persistentcalculator.core.expression.model.AngleMode
import java.math.BigDecimal

/**
 * Uma conta feita no `=`: o que o usuário viu ([expression], canônica), a RPN do motor e o resultado completo (até 34 dígitos).
 * [parentId] liga a conta à operação de cujo resultado ela continuou (cadeias, spec 08).
 */
data class Operation(
    val id: String,
    val parentId: String?,
    val timestamp: Long,
    val expression: String,
    val postfixNotation: String,
    val result: BigDecimal,
    val angleMode: AngleMode,
)
