package com.br.persistentcalculator.core.operation.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded

/** Linha de `observeAllWithChildCount`: a operação inteira mais `child_count` do `LEFT JOIN … GROUP BY`. */
data class OperationWithChildCountRow(@Embedded val operation: OperationEntity, @ColumnInfo(name = "child_count") val childCount: Int)
