package com.br.persistentcalculator.feature.graph.domain.model

/** Função gravada (spec 12, R3.1): o texto como foi digitado, a cor, a visibilidade; a ordem é a da lista gravada. */
data class StoredGraphFunction(val id: String, val source: String, val colorIndex: Int, val isVisible: Boolean)
