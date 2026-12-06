package com.br.persistentcalculator.feature.graph.domain.repository

import com.br.persistentcalculator.feature.graph.domain.model.StoredGraphFunction

/** Funções do gráfico entre aberturas do app (spec 12, R3.1 e R3.4), no banco da própria feature. */
interface GraphFunctionRepository {
    /** Na ordem da lista. */
    suspend fun getAll(): List<StoredGraphFunction>

    /** Troca a lista inteira de uma vez (transação): nunca fica metade velha, metade nova. */
    suspend fun replaceAll(functions: List<StoredGraphFunction>)

    suspend fun clear()
}
