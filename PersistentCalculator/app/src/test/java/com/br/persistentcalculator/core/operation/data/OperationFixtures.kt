package com.br.persistentcalculator.core.operation.data

import com.br.persistentcalculator.core.operation.data.local.OperationEntity

/** Linha de teste com valores plausíveis; só o que importa ao teste é passado. */
internal fun operationEntity(id: String, parentId: String? = null, timestamp: Long = 0L, result: String = "1") = OperationEntity(
    id = id,
    parentId = parentId,
    timestamp = timestamp,
    expression = "1",
    postfix = "1",
    result = result,
    angleMode = "DEG",
)
