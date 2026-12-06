package com.br.persistentcalculator.feature.graph.data.repository

import com.br.persistentcalculator.feature.graph.data.local.GraphFunctionDao
import com.br.persistentcalculator.feature.graph.data.mapper.toDomain
import com.br.persistentcalculator.feature.graph.data.mapper.toEntity
import com.br.persistentcalculator.feature.graph.domain.model.StoredGraphFunction
import com.br.persistentcalculator.feature.graph.domain.repository.GraphFunctionRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Funções no `graph.db`; a posição na lista vira a coluna `position`. */
internal class RoomGraphFunctionRepository(private val dao: GraphFunctionDao, private val ioDispatcher: CoroutineDispatcher) :
    GraphFunctionRepository {
    override suspend fun getAll(): List<StoredGraphFunction> = withContext(ioDispatcher) { dao.getAll().map { it.toDomain() } }

    override suspend fun replaceAll(functions: List<StoredGraphFunction>) = withContext(ioDispatcher) {
        dao.replaceAll(functions.mapIndexed { position, function -> function.toEntity(position) })
    }

    override suspend fun clear() = withContext(ioDispatcher) { dao.deleteAll() }
}
