package com.br.persistentcalculator.core.operation.data.mapper

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.operation.data.local.OperationEntity
import com.br.persistentcalculator.core.operation.domain.model.Operation
import java.math.BigDecimal

/** Entity ↔ domínio. O resultado vai como `BigDecimal.toString()`, que volta idêntico (valor **e** escala). */
internal object OperationMapper {
    fun toEntity(operation: Operation): OperationEntity = OperationEntity(
        id = operation.id,
        parentId = operation.parentId,
        timestamp = operation.timestamp,
        expression = operation.expression,
        postfix = operation.postfixNotation,
        result = operation.result.toString(),
        angleMode = operation.angleMode.name,
    )

    fun toDomain(entity: OperationEntity): Operation = Operation(
        id = entity.id,
        parentId = entity.parentId,
        timestamp = entity.timestamp,
        expression = entity.expression,
        postfixNotation = entity.postfix,
        result = BigDecimal(entity.result),
        angleMode = AngleMode.valueOf(entity.angleMode),
    )
}
