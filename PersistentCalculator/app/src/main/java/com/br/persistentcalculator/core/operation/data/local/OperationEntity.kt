package com.br.persistentcalculator.core.operation.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Linha de `operations`. [result] é a string do `BigDecimal` (sem perder precisão); apagar o pai zera [parentId] dos filhos. */
@Entity(
    tableName = "operations",
    foreignKeys = [
        ForeignKey(
            entity = OperationEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("parent_id"), Index("timestamp")],
)
data class OperationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "parent_id") val parentId: String?,
    val timestamp: Long,
    val expression: String,
    val postfix: String,
    val result: String,
    @ColumnInfo(name = "angle_mode") val angleMode: String,
)
