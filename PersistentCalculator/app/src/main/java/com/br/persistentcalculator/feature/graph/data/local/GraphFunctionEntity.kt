package com.br.persistentcalculator.feature.graph.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "graph_functions")
data class GraphFunctionEntity(
    @PrimaryKey val id: String,
    val position: Int,
    val source: String,
    @ColumnInfo(name = "color_index") val colorIndex: Int,
    @ColumnInfo(name = "is_visible") val isVisible: Boolean,
)
