package com.br.persistentcalculator.feature.graph.data.mapper

import com.br.persistentcalculator.feature.graph.data.local.GraphFunctionEntity
import com.br.persistentcalculator.feature.graph.domain.model.StoredGraphFunction

internal fun StoredGraphFunction.toEntity(position: Int) = GraphFunctionEntity(
    id = id,
    position = position,
    source = source,
    colorIndex = colorIndex,
    isVisible = isVisible,
)

internal fun GraphFunctionEntity.toDomain() = StoredGraphFunction(id = id, source = source, colorIndex = colorIndex, isVisible = isVisible)
